package edu.campus.hub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.*
import androidx.navigation.compose.*
import kotlinx.coroutines.*

class MainActivity: ComponentActivity(){
    private val vm by viewModels<CampusViewModel>()
    override fun onCreate(savedInstanceState: Bundle?){
        super.onCreate(savedInstanceState)
        setContent{
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl){
                MaterialTheme(colorScheme=lightColorScheme(primary=if(BuildConfig.STAFF) Color(0xff214b85) else Color(0xff006858),
                    background=Color(0xfff2f6fa),surface=Color.White)){
                    Campus(vm)
                }
            }
        }
    }
}
val LocalState=staticCompositionLocalOf<UiState>{error("Missing state")}
val LocalVM=staticCompositionLocalOf<CampusViewModel>{error("Missing model")}

@Composable fun Campus(vm:CampusViewModel){
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snack=remember{SnackbarHostState()}
    LaunchedEffect(ui.notice){
        if(ui.notice.isNotEmpty()){snack.showSnackbar(ui.notice);vm.consumed()}
    }
    val me=ui.session
    LaunchedEffect(me?.id){
        if(me!=null)vm.load("timetable")
    }
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle,me?.id){
        if(me!=null)lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED){
            while(isActive){vm.load("announcements",true);delay(5000)}
        }
    }
    CompositionLocalProvider(LocalState provides ui, LocalVM provides vm){
        Scaffold(snackbarHost={SnackbarHost(snack)}){inset->
            key(me?.id){
                val nav=rememberNavController()
                val go:(String)->Unit={route->nav.navigate(route){launchSingleTop=true}}
                Column(Modifier.padding(inset).fillMaxSize().imePadding()){
                    Row(Modifier.fillMaxWidth().background(Color(0xff112e49)).padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween){
                        val entry by nav.currentBackStackEntryAsState()
                        if(entry?.destination?.route !in listOf(null,"home","login","splash"))
                            TextButton(onClick={nav.popBackStack()}){Text("رجوع",color=Color.White)}
                        Text(if(BuildConfig.STAFF)"Campus Faculty" else "Campus Students",color=Color.White,fontSize=18.sp,modifier=Modifier.padding(vertical=11.dp))
                        if(me!=null)TextButton(onClick=vm::logout,enabled=!ui.sending){Text("خروج",color=Color.White)}
                    }
                    if(ui.sending)LinearProgressIndicator(Modifier.fillMaxWidth())
                    NavHost(nav,startDestination=if(me==null)"splash" else "home",modifier=Modifier.weight(1f)){
                        composable("splash"){
                            Page("أهلاً بك في الجامعة"){Text("اتصل بشبكة اللاب المحلية للمتابعة");Action("متابعة"){go("login")}}
                            LaunchedEffect(Unit){delay(800);nav.navigate("login"){popUpTo("splash"){inclusive=true};launchSingleTop=true}}
                        }
                        composable("login"){AuthPage(false,go)}
                        composable("register"){AuthPage(true,go)}
                        if(me!=null){
                            composable("home"){Home(me,go)}
                            composable("profile"){Profile(me)}
                            composable("news"){News(me,go)}
                            composable("story/{id}"){Story(it.arguments!!.getString("id")!!,me){nav.popBackStack()}}
                            composable("courses"){Courses(me,go)}
                            composable("course/{id}"){Course(it.arguments!!.getString("id")!!.toInt(),me,go)}
                            composable("week"){Week(me)}
                            composable("events"){Events(me,go)}
                            composable("event/{id}"){EventDetails(it.arguments!!.getString("id")!!,me){nav.popBackStack()}}
                            composable("grades"){MyGrades()}
                            composable("book/{id}"){Book(it.arguments!!.getString("id")!!.toInt(),me)}
                            if(me.role=="admin"){
                                composable("admin"){Admin(go)}
                                composable("users"){Users()}
                                composable("enroll"){Enrollments()}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable fun Home(me:Session,go:(String)->Unit){
    Page("أهلاً، "+me.name){
        val role=when(me.role){"student"->"طالب";"admin"->"مسؤول";else->"عضو هيئة التدريس"}
        Text("$role  •  "+me.login, color=MaterialTheme.colorScheme.primary)
        Action("الإعلانات والبحث"){go("news")}
        PairActions("جدول الأسبوع",{go("week")},"المقررات",{go("courses")})
        PairActions("الفعاليات",{go("events")},"حسابي",{go("profile")})
        if(me.role=="student")Action("درجاتي"){go("grades")}
        if(me.role=="admin")Action("لوحة الإدارة"){go("admin")}
        Title("أحدث الإعلانات")
        Text("تحديث تلقائي كل ٥ ثوانٍ أثناء فتح التطبيق",style=MaterialTheme.typography.bodySmall)
        Data("announcements"){rows->rows.take(8).forEach{StoryCard(it,go)}}
    }
}

