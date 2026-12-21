package edu.campus.hub

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

@Composable fun StoryCard(row:Row,go:(String)->Unit){
    Panel{
        Text((if(row.n("seen")==0)"جديد • " else "")+row.s("code").ifEmpty{"عام"}+" • "+row.s("authorName"))
        Title(row.s("title"));Text(row.s("body"))
        TextButton({go("story/"+row.n())}){Text("التفاصيل")}
    }
}
@Composable fun News(me:Session,go:(String)->Unit){
    val vm=LocalVM.current
    var query by rememberSaveable{mutableStateOf("")}
    var course by rememberSaveable{mutableIntStateOf(0)}
    Page("الإعلانات"){
        Field("بحث في العنوان والنص",query){query=it}
        Data("courses"){list->Select("المقرر",listOf(0 to "الكل")+list.options(),course){course=it}}
        if(me.role!="student")Editor(null){fields->
            vm.send("announcements",fields,success="تم النشر. جارٍ تحديث القائمة")
        }
        OutlinedButton({vm.load("announcements")}){Text("تحديث القائمة")}
        Data("announcements"){rows->
            val items=rows.matching(query,"title","body").filter{course==0||it.n("course")==course}
            if(items.isEmpty())Text("لا توجد نتائج")
            items.forEach{key(it.n()){StoryCard(it,go)}}
        }
    }
}
@Composable private fun Editor(old:Row?,save:(Fields)->Unit){
    var editing by remember{mutableStateOf(false)}
    var title by rememberSaveable{mutableStateOf(old?.s("title").orEmpty())}
    var body by rememberSaveable{mutableStateOf(old?.s("body").orEmpty())}
    var target by rememberSaveable{mutableIntStateOf(old?.n("course")?:0)}
    val courses=LocalState.current.data["courses"].orEmpty()
    Action(if(editing)"إخفاء النموذج" else if(old==null)"إعلان جديد" else "تعديل"){editing=!editing}
    if(editing)Panel{
        Select("النطاق",listOf(0 to "عام")+courses.options(),target){target=it}
        Field("العنوان",title){title=it}
        Field("النص",body,lines=3){body=it}
        if(title.isNotBlank()&&body.isNotBlank())Confirm(if(old==null)"نشر" else "حفظ","تأكيد حفظ الإعلان؟"){
            save(mapOf("title" to title,"body" to body,"course" to target.takeIf{it>0}))
            editing=false
        }
    }
}
@Composable fun Story(id:String,me:Session,back:()->Unit){
    val vm=LocalVM.current
    val path="announcements/$id"
    Page("تفاصيل الإعلان"){
        Data(path){items->
            val a=items.first()
            Title(a.s("title"));Text(a.s("authorName")+" • "+a.s("created"));Text(a.s("body"))
            if(me.role=="admin"||me.role=="instructor"&&a.n("author")==me.id){
                Editor(a){vm.send(path,it,"PUT",listOf(path,"announcements"))}
                Confirm("حذف","هل تحذف الإعلان؟"){vm.send(path,method="DELETE",refresh=listOf("announcements"),done=back)}
            }
        }
    }
}
