package edu.campus.hub

import android.app.Application
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.lifecycle.*
import androidx.room.Room
import com.google.gson.JsonParser
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import retrofit2.HttpException
import java.text.DateFormat
import java.util.Date

data class Session(val id:Int,val name:String,val role:String,val login:String)
data class UiState(
    val session:Session?=null,
    val data:Map<String,List<Row>> = emptyMap(),
    val errors:Map<String,String> = emptyMap(),
    val busy:Set<String> = emptySet(),
    val sending:Boolean=false,
    val notice:String="",
    val offline:String=""
)
fun Row.session()=Session(n(),s("name"),s("role"),s("login"))

class CampusViewModel(app:Application): AndroidViewModel(app){
    private val prefs=app.getSharedPreferences("campus_v2",0)
    private val db=Room.databaseBuilder(app,TimetableDatabase::class.java,"weekly.db").build()
    private val dao=db.timetable()
    private val resolver=app.contentResolver
    @Volatile private var token=prefs.getString("token","").orEmpty()
    private val api=client { token }
    private val restored=if(token.isEmpty()) null else runCatching {
        JsonParser.parseString(prefs.getString("user","")).asJsonObject.session()
    }.getOrNull()
    private val state=MutableStateFlow(UiState(restored))
    val ui=state.asStateFlow()
    private var generation=0
    private val versions=mutableMapOf<String,Int>()
    private var announceMax:Int?=null
    private fun update(f:(UiState)->UiState){state.update(f)}
    fun message(text:String){update{it.copy(notice=text)}}
    fun consumed(){message("")}
    fun validRole(role:String)=if(BuildConfig.STAFF)role=="instructor"||role=="admin" else role=="student"
    private fun persist(user:Row){
        prefs.edit().putString("token",token).putString("user",user.toString()).apply()
        update{it.copy(session=user.session())}
    }
    private fun clear(reason:String=""){
        generation++;token="";prefs.edit().clear().apply()
        versions.clear();announceMax=null;state.value=UiState(notice=reason)
    }
    private suspend fun explain(e:Exception):String{
        if(e is CancellationException) throw e
        if(e is HttpException){
            val msg=runCatching { JsonParser.parseString(e.response()?.errorBody()?.string()).asJsonObject.s("error") }.getOrNull()
            return msg?.ifBlank { null } ?: "تعذر الطلب (${e.code()})"
        }
        return if(e is IllegalArgumentException)"راجع المدخلات أو نوع الملف" else "تعذّر الاتصال. تأكد من شبكة اللاب والخادم."
    }
    fun login(login:String,name:String,password:String,register:Boolean){
        if(login.trim().length<3||password.length !in 10..128||(register&&name.isBlank())){message("راجع الاسم وكلمة المرور، 10 أحرف على الأقل");return}
        action{
            val result=api.post(if(register)"auth/register" else "auth/login",mapOf("login" to login.trim(),"name" to name,"password" to password))
            val user=result.obj("user")
            if(!validRole(user.s("role"))){message("افتح تطبيق الدور الصحيح");return@action}
            token=result.s("token");persist(user)
            load("timetable")
        }
    }
    fun logout(){
        if(state.value.sending)return
        val old=token
        clear()
        viewModelScope.launch {runCatching {client{old}.post("auth/logout",emptyMap())}}
    }
    private fun action(block:suspend ()->Unit){
        if(state.value.sending)return
        val g=generation
        update{it.copy(sending=true)}
        viewModelScope.launch{
            try{block()}catch(e:Exception){
                if(g==generation){
                    if(e is HttpException&&e.code()==401&&token.isNotEmpty())clear("انتهت الجلسة، سجّل الدخول")
                    else message(explain(e))
                }
            }finally{if(g==generation)update{it.copy(sending=false)}}
        }
    }
    fun load(path:String,silent:Boolean=false){
        val me=state.value.session?:return
        if(path.isEmpty()||silent&&path in state.value.busy)return
        val g=generation
        val seq=(versions[path]?:0)+1;versions[path]=seq
        fun current()=g==generation&&versions[path]==seq
        val owner=me.login+"#"+me.id
        update{it.copy(busy=it.busy+path)}
        viewModelScope.launch{
            try{
                if(path=="timetable"&&state.value.data[path]==null){
                    val cached=dao.read(owner)
                    if(!current())return@launch
                    if(cached!=null){
                        val rows=JsonParser.parseString(cached.slots).rows()
                        val label=DateFormat.getDateTimeInstance().format(Date(cached.savedAt))
                        update{it.copy(data=it.data+(path to rows),offline="نسخة على الجهاز • $label")}
                    }
                }
                val rows=api.get(path).rows()
                if(!current())return@launch
                if(path=="timetable")dao.save(Weekly(owner,gson.toJson(rows),System.currentTimeMillis()))
                if(!current())return@launch
                if(path=="announcements"){
                    val latest=rows.maxOfOrNull{it.n()}?:0
                    if(announceMax!=null&&latest>announceMax!!&&me.role=="student")
                        message("إعلان جديد • "+rows.first().s("title"))
                    announceMax=latest
                }
                update{it.copy(data=it.data+(path to rows),errors=it.errors-path,offline=if(path=="timetable")"" else it.offline)}
            }catch(e:Exception){
                if(!current())return@launch
                if(e is HttpException&&e.code()==401){clear("انتهت الجلسة، سجّل الدخول");return@launch}
                val why=explain(e)
                update{it.copy(errors=it.errors+(path to why))}
            }finally{if(current())update{it.copy(busy=it.busy-path)}}
        }
    }
    fun send(path:String,fields:Fields=emptyMap(),method:String="POST",refresh:List<String> = listOf(path),success:String="تم الحفظ",done:()->Unit={}){
        action{
            val result=when(method){"PUT"->api.put(path,fields);"DELETE"->api.delete(path);else->api.post(path,fields)}
            if(path=="users/me"){
                if(fields.containsKey("password")){clear("تغيّرت كلمة المرور. سجّل الدخول");return@action}
                persist(result)
            }
            message(success)
            refresh.distinct().forEach{load(it)}
            done()
        }
    }
    fun upload(course:Int,title:String,uri:Uri){
        action{
            val encoded=withContext(Dispatchers.IO){
                val limit=3145728
                val bytes=ByteArray(limit+1)
                val size=resolver.openInputStream(uri)!!.use{stream->
                    var n=0
                    while(n<=limit){val k=stream.read(bytes,n,bytes.size-n);if(k<=0)break;n+=k}
                    n
                }
                require(size in 5..limit&&String(bytes,0,5)=="%PDF-")
                Base64.encodeToString(bytes,0,size,Base64.NO_WRAP)
            }
            val path="courses/$course/materials"
            api.post(path,mapOf("title" to title,"filename" to "material.pdf","content" to encoded))
            message("تم رفع الملف");load(path)
        }
    }
    fun download(id:Int,dest:Uri){
        action{
            val file=api.file("materials/$id/file")
            withContext(Dispatchers.IO){file.use{f->resolver.openOutputStream(dest)!!.use{f.byteStream().copyTo(it)}}}
            message("تم حفظ الملف")
        }
    }
    override fun onCleared(){db.close()}
}
