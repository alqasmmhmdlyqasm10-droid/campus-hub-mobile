package edu.campus.hub

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

@Composable fun AuthPage(register:Boolean,go:(String)->Unit){
    val vm=LocalVM.current
    var login by rememberSaveable{mutableStateOf("")}
    var name by rememberSaveable{mutableStateOf("")}
    var password by remember{mutableStateOf("")}
    Page(if(register)"حساب طالب جديد" else "تسجيل الدخول"){
        Text("شبكة الجامعة المحلية • استخدم بيانات مستعارة وكلمة مرور خاصة بالمشروع")
        Panel{
            Field("اسم الدخول بالإنجليزية",login){login=it}
            if(register)Field("الاسم المعروض",name){name=it}
            Field("كلمة المرور • 10 أحرف على الأقل",password,true){password=it}
            Action(if(register)"إنشاء الحساب" else "دخول"){
                vm.login(login,name,password,register)
            }
        }
        if(!register&&!BuildConfig.STAFF)OutlinedButton({go("register")}){Text("إنشاء حساب طالب")}
        if(BuildConfig.STAFF)Text("اسم الدخول faculty للمحاضر أو admin للمسؤول. استخدم هاتف المحاضر المتصل باللاب.")
    }
}
@Composable fun Profile(me:Session){
    val vm=LocalVM.current
    var name by rememberSaveable(me.name){mutableStateOf(me.name)}
    var old by remember{mutableStateOf("")};var pw by remember{mutableStateOf("")}
    Page("الملف الشخصي"){
        Text(me.login+" • ID "+me.id)
        Field("الاسم المعروض",name){name=it}
        Action("حفظ الاسم",name.isNotBlank()){vm.send("users/me",mapOf("name" to name),"PUT",emptyList())}
        Title("تغيير كلمة المرور")
        Field("الحالية",old,true){old=it}
        Field("الجديدة",pw,true){pw=it}
        Action("حفظ وتسجيل خروج",pw.length>=10&&old.isNotBlank()){
            vm.send("users/me",mapOf("name" to name,"old" to old,"password" to pw),"PUT",emptyList())
        }
    }
}
