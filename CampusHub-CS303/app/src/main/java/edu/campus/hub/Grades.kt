package edu.campus.hub

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

@Composable fun MyGrades(){
    Page("درجاتي"){
        Data("grades/me","لم تُرصد درجات بعد"){rows->
            rows.groupBy{it.s("code")}.forEach{(code,marks)->
                Title(code)
                marks.forEach{row->Panel{Text(row.s("title"));Text(row.s("score")+" / "+row.s("total"))}}
            }
        }
    }
}
@Composable fun Book(id:Int,me:Session){
    val vm=LocalVM.current
    val path="grades/course/$id"
    Page("سجل المقرر"){
        Data(path,"لا يوجد طلاب مسجلون"){rows->
            val groups=rows.groupBy{it.n("student")}
            var student by rememberSaveable{mutableIntStateOf(0)}
            Select("الطالب",groups.map{(sid,list)->sid to list.first().s("name")+" • "+list.first().s("login")},student){student=it}
            if(student in groups)key(student){
                if(me.role=="instructor"){
                    var title by remember{mutableStateOf("")}
                    var score by remember{mutableStateOf("")};var total by remember{mutableStateOf("")}
                    Panel{
                        Field("التقييم",title){title=it}
                        Field("الدرجة",score){score=it}
                        Field("النهاية العظمى",total){total=it}
                        Action("رصد الدرجة"){
                            val x=parseMark(score);val y=parseMark(total)
                            if(title.isBlank()||!validMark(x,y))vm.message("راجع اسم التقييم والدرجة والنهاية العظمى")
                            else vm.send("grades",mapOf("course" to id,"student" to student,"title" to title,"score" to x,"total" to y),refresh=listOf(path)){title="";score=""}
                        }
                    }
                }
                val marks=groups.getValue(student).filter{it.n()>0}
                if(marks.isEmpty())Text("لا توجد درجات بعد")
                marks.forEach{a->Panel{Text(a.s("title")+" • "+a.s("score")+" / "+a.s("total"))}}
            }
        }
    }
}
fun parseMark(s:String)=s.trim().map{it.digitToIntOrNull()?.digitToChar()?:it}.joinToString("").replace('٫','.').replace(',','.').toDoubleOrNull()
fun validMark(x:Double?,y:Double?)=x!=null&&y!=null&&x.isFinite()&&y.isFinite()&&y>0&&y<=10000&&x>=0&&x<=y
