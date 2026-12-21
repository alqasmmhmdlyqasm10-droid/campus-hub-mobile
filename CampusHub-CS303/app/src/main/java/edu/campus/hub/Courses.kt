package edu.campus.hub

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

@Composable fun Courses(me:Session,go:(String)->Unit){
    var q by rememberSaveable{mutableStateOf("")}
    Page("المقررات"){
        Field("ابحث بالاسم أو الكود",q){q=it}
        if(me.role=="admin")CourseForm(null)
        Data("courses"){rows->
            var tutor by rememberSaveable{mutableIntStateOf(0)}
            Select("تصفية حسب المدرس",listOf(0 to "الكل")+rows.distinctBy{it.n("teacher")}.map{it.n("teacher") to it.s("teacherName")},tutor){tutor=it}
            val matched=rows.matching(q,"code","title").filter{tutor==0||it.n("teacher")==tutor}
            if(matched.isEmpty())Text("لا توجد نتائج")
            matched.forEach{a->Panel{
                Title(a.s("code")+" • "+a.s("title"));Text(a.s("teacherName"))
                Action("فتح المقرر"){go("course/"+a.n())}
            }}
        }
    }
}
@Composable fun Course(id:Int,me:Session,go:(String)->Unit){
    val vm=LocalVM.current
    val course="courses/$id"
    val path="$course/materials"
    val uri=LocalUriHandler.current
    var query by rememberSaveable{mutableStateOf("")}
    var filter by rememberSaveable{mutableIntStateOf(0)}
    var title by rememberSaveable{mutableStateOf("")}
    var url by rememberSaveable{mutableStateOf("")}
    var fileId by rememberSaveable{mutableIntStateOf(0)}
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){if(it!=null)vm.upload(id,title,it)}
    val create=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){if(it!=null)vm.download(fileId,it)}
    Page("صفحة المقرر"){
        Data(course){rows->
            val c=rows.first()
            Title(c.s("code")+" • "+c.s("title"))
            if(me.role=="admin"){ CourseForm(c); Confirm("حذف المقرر","لا يمكن حذف مقرر مرتبط بسجلات. متابعة؟"){vm.send("admin/courses/$id",method="DELETE",refresh=listOf("courses")){go("courses")}} }
        }
        if(me.role!="student"){
            Action("سجل الدرجات"){go("book/$id")}
            Panel{
                Field("عنوان المرجع",title){title=it}
                Action("رفع PDF حتى 3 ميجابايت",title.isNotBlank()){pick.launch(arrayOf("application/pdf"))}
                Field("رابط HTTPS",url){url=it}
                Action("إضافة الرابط",title.isNotBlank()&&url.startsWith("https://")){
                    vm.send(path,mapOf("title" to title,"url" to url)){title="";url=""}
                }
            }
        }
        Title("المراجع")
        Field("بحث في المراجع",query){query=it}
        Select("النوع",listOf(0 to "الكل",1 to "روابط",2 to "PDF"),filter){filter=it}
        Data(path){rows->
            val list=rows.matching(query,"title").filter{filter==0||((filter==1)==it.s("url").isNotEmpty())}
            if(list.isEmpty())Text("لا توجد نتائج")
            list.forEach{a->Panel{
                Text(a.s("title"))
                if(a.s("url").isNotEmpty()){
                    Text(a.s("url"))
                    Confirm("فتح الرابط","سيُفتح الموقع خارج التطبيق"){runCatching{uri.openUri(a.s("url"))}.onFailure{vm.message("تعذر فتح الرابط")}}
                }else Action("تنزيل PDF"){fileId=a.n();create.launch("Campus-$fileId.pdf")}
            }}
        }
        Title("نقاش المقرر")
        var text by rememberSaveable{mutableStateOf("")}
        Field("مشاركة",text){text=it}
        Action("إرسال",text.isNotBlank()){vm.send("$course/posts",mapOf("body" to text)){text=""}}
        Data("$course/posts"){rows->rows.forEach{a->Panel{Text(a.s("name"));Text(a.s("body"))}}}
    }
}


