package edu.campus.hub

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

@Composable fun Admin(go:(String)->Unit){
    Page("لوحة الإدارة"){
        Data("admin/stats"){rows->
            val s=rows.first()
            Panel{
                Text("الطلاب • "+s.n("students")+"     المقررات • "+s.n("courses"))
                Text("التسجيلات • "+s.n("enrolled")+"     الإعلانات • "+s.n("announcements"))
            }
        }
        Action("إدارة الحسابات"){go("users")}
        Action("المقررات والمدرسون"){go("courses")}
        Action("تسجيل الطلاب"){go("enroll")}
        Action("الجدول"){go("week")}
        Action("الفعاليات"){go("events")}
    }
}
@Composable fun Users(){
    val vm=LocalVM.current
    Page("إدارة الحسابات"){
        var q by rememberSaveable{mutableStateOf("")}
        Field("الاسم أو اسم الدخول",q){q=it}
        Data("admin/users"){rows->
            rows.matching(q,"name","login").forEach{u->key(u.n()){Panel{
                Title(u.s("name")+" • "+u.s("login"))
                val active=u.n("active")==1;val role=u.s("role")
                Text(role+if(active)" • نشط" else " • معطل")
                if(u.n()>2){
                    fun change(to:String,on:Boolean){
                        vm.send("admin/users/"+u.n(),mapOf("role" to to,"active" to on),"PUT",listOf("admin/users","admin/stats"))
                    }
                    Confirm(if(active)"تعطيل" else "تفعيل","تغيير حالة الحساب؟"){change(role,!active)}
                    Confirm(if(role=="student")"تحويل إلى مدرس" else "تحويل إلى طالب","لا يمكن تغيير الدور قبل فك الارتباط بالمقررات. هل تريد المتابعة؟"){
                        change(if(role=="student")"instructor" else "student",active)
                    }
                }
            }}}
        }
    }
}
@Composable fun CourseForm(c:Row?){
    val vm=LocalVM.current
    var edit by remember{mutableStateOf(false)}
    Action(if(edit)"إخفاء" else if(c==null)"إضافة مقرر" else "تعديل المقرر"){edit=!edit}
    if(edit)Data("admin/users"){rows->
        var code by remember{mutableStateOf(c?.s("code").orEmpty())}
        var title by remember{mutableStateOf(c?.s("title").orEmpty())}
        var teacher by remember{mutableIntStateOf(c?.n("teacher")?:0)}
        Panel{
            Field("الكود",code){code=it};Field("الاسم",title){title=it}
            Select("المدرس",rows.filter{it.s("role")=="instructor"&&it.n("active")==1}.map{it.n() to it.s("name")+" • "+it.s("login")},teacher){teacher=it}
            val path=if(c==null)"admin/courses" else "admin/courses/"+c.n()
            Action("حفظ",code.isNotBlank()&&title.isNotBlank()&&teacher>0){
                vm.send(path,mapOf("code" to code,"title" to title,"teacher" to teacher),if(c==null)"POST" else "PUT",
                    if(c==null)listOf("courses") else listOf("courses","courses/"+c.n())){edit=false}
            }
        }
    }
}
@Composable fun Enrollments(){
    val vm=LocalVM.current
    Page("تسجيل الطلاب"){
        val path="admin/enrollments"
        Data("courses"){courses->
            Data("admin/users"){users->
                var course by remember{mutableIntStateOf(0)};var student by remember{mutableIntStateOf(0)}
                Select("المقرر",courses.options(),course){course=it}
                Select("الطالب",users.filter{it.s("role")=="student"&&it.n("active")==1}.map{it.n() to it.s("name")+" • "+it.s("login")},student){student=it}
                Action("تسجيل",course>0&&student>0){vm.send(path,mapOf("course" to course,"student" to student))}
            }
        }
        Data(path){rows->rows.forEach{r->key(r.n("student"),r.n("course")){Panel{
            Text(r.s("name")+" • "+r.s("code"))
            Confirm("إلغاء القيد","السجل المرتبط بدرجات محمي. إلغاء القيد؟"){
                vm.send(path+"/"+r.n("course")+"/"+r.n("student"),method="DELETE",refresh=listOf(path))
            }
        }}}}
    }
}
