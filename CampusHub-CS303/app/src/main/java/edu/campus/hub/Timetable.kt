package edu.campus.hub

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

private val days=listOf("الاثنين","الثلاثاء","الأربعاء","الخميس","الجمعة","السبت","الأحد")
@Composable fun Week(me:Session){
    val vm=LocalVM.current
    val ui=LocalState.current
    Page("جدول الأسبوع"){
        if(ui.offline.isNotEmpty())Text(ui.offline)
        OutlinedButton({vm.load("timetable")}){Text("تحديث الجدول")}
        if(me.role=="admin")Data("courses"){courses->
            var course by remember{mutableIntStateOf(0)}
            var day by remember{mutableIntStateOf(1)}
            var start by remember{mutableStateOf("")};var end by remember{mutableStateOf("")};var room by remember{mutableStateOf("")}
            Panel{
                Title("إضافة محاضرة")
                Select("المقرر",courses.options(),course){course=it}
                Select("اليوم",days.mapIndexed{i,s->i+1 to s},day){day=it}
                Field("من 09:00",start){start=it};Field("إلى 10:30",end){end=it}
                Field("القاعة",room){room=it}
                Action("إضافة",course>0&&room.isNotBlank()){
                    vm.send("admin/slots",mapOf("course" to course,"day" to day,"start" to start,"finish" to end,"room" to room),refresh=listOf("timetable"))
                }
            }
        }
        Data("timetable","لا توجد محاضرات"){rows->
            days.forEachIndexed{i,d->
                val items=rows.filter{it.n("day")==i+1}
                if(items.isNotEmpty())Title(d)
                items.forEach{a->Panel{
                    Text(a.s("code")+" • "+a.s("title"));Text(a.s("start")+" — "+a.s("finish")+" • "+a.s("room"))
                    if(me.role=="admin")Confirm("حذف الموعد","حذف هذه المحاضرة؟"){
                        vm.send("admin/slots/"+a.n(),method="DELETE",refresh=listOf("timetable"))
                    }
                }}
            }
        }
    }
}
@Composable fun Events(me:Session,go:(String)->Unit){
    Page("الفعاليات"){
        if(me.role=="admin")EventEditor(null)
        Data("events"){rows->rows.forEach{a->Panel{
            Title(a.s("title"));Text(a.s("starts").replace("T"," ")+" • "+a.s("place"))
            Action("التفاصيل والحضور"){go("event/"+a.n())}
        }}}
    }
}
@Composable fun EventDetails(id:String,me:Session,back:()->Unit){
    val vm=LocalVM.current
    val path="events/$id"
    Page("تفاصيل الفعالية"){
        Data(path){rows->
            val a=rows.first()
            Title(a.s("title"));Text(a.s("body"));Text(a.s("place")+" • "+a.s("starts").replace("T"," "))
            Text("عدد الحاضرين: "+a.n("attendees"))
            if(me.role=="student"){
                Text(when(a.s("going")){"1"->"ستحضر";"0"->"اعتذرت";else->"لم تحدد قرارك"})
                fun choose(yes:Boolean){vm.send("$path/rsvp",mapOf("going" to yes),refresh=listOf(path,"events"))}
                PairActions("سأحضر",{choose(true)},"لن أحضر",{choose(false)})
            }
            if(me.role=="admin"){
                EventEditor(a)
                Confirm("حذف","حذف الفعالية وردود الحضور؟"){vm.send(path,method="DELETE",refresh=listOf("events"),done=back)}
            }
        }
    }
}
@Composable private fun EventEditor(a:Row?){
    val vm=LocalVM.current
    var editing by remember{mutableStateOf(false)}
    Action(if(editing)"إخفاء النموذج" else if(a==null)"إنشاء فعالية" else "تعديل الفعالية"){editing=!editing}
    if(editing)Panel{
        var title by remember{mutableStateOf(a?.s("title").orEmpty())}
        var body by remember{mutableStateOf(a?.s("body").orEmpty())}
        var place by remember{mutableStateOf(a?.s("place").orEmpty())}
        var starts by remember{mutableStateOf(a?.s("starts").orEmpty())}
        Field("العنوان",title){title=it};Field("التفاصيل",body,lines=2){body=it}
        Field("المكان",place){place=it};Field("2027-05-20T14:00",starts){starts=it}
        Action("حفظ",listOf(title,body,place,starts).all{it.isNotBlank()}){
            val path=if(a==null)"events" else "events/"+a.n()
            vm.send(path,mapOf("title" to title,"body" to body,"place" to place,"starts" to starts),
                if(a==null)"POST" else "PUT",listOf(path,"events")){editing=false}
        }
    }
}
