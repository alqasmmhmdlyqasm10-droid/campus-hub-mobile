package edu.campus.hub

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.*

@Composable fun Page(title:String,content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text(title,style=MaterialTheme.typography.headlineSmall,color=Color(0xff14365a))
        content()
        Spacer(Modifier.height(22.dp))
    }
}
@Composable fun Title(text:String){Text(text,style=MaterialTheme.typography.titleLarge,color=Color(0xff163955))}
@Composable fun Panel(content:@Composable ColumnScope.()->Unit){
    Surface(color=Color.White,shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
    }
}
@Composable fun Field(label:String,value:String,secret:Boolean=false,lines:Int=1,change:(String)->Unit){
    OutlinedTextField(value,change,label={Text(label)},singleLine=lines==1,minLines=lines,
        visualTransformation=if(secret)PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions=KeyboardOptions(keyboardType=if(secret)KeyboardType.Password else KeyboardType.Text),
        modifier=Modifier.fillMaxWidth())
}
@Composable fun Action(title:String,enabled:Boolean=true,click:()->Unit){
    Button(onClick=click,enabled=enabled&&!LocalState.current.sending,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),
        shape=RoundedCornerShape(14.dp)){Text(title)}
}
@Composable fun PairActions(a:String,left:()->Unit,b:String,right:()->Unit){
    val enabled=!LocalState.current.sending
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        OutlinedButton(left,Modifier.weight(1f),enabled=enabled){Text(a)}
        OutlinedButton(right,Modifier.weight(1f),enabled=enabled){Text(b)}
    }
}
@Composable fun Confirm(label:String,question:String,action:()->Unit){
    var open by remember{mutableStateOf(false)}
    OutlinedButton({open=true},enabled=!LocalState.current.sending){Text(label)}
    if(open)AlertDialog(onDismissRequest={open=false},title={Text(label)},text={Text(question)},
        confirmButton={TextButton({open=false;action()}){Text("تأكيد")}},
        dismissButton={TextButton({open=false}){Text("إلغاء")}})
}
@Composable fun Data(path:String,empty:String="لا توجد بيانات بعد",content:@Composable (List<Row>)->Unit){
    val ui=LocalState.current
    val vm=LocalVM.current
    LaunchedEffect(path){vm.load(path)}
    val rows=ui.data[path]
    if(path in ui.busy&&rows==null)LinearProgressIndicator(Modifier.fillMaxWidth())
    ui.errors[path]?.let{
        Text(it,color=MaterialTheme.colorScheme.error)
        if(rows!=null)Text("نعرض آخر بيانات متاحة")
        OutlinedButton({vm.load(path)}){Text("إعادة المحاولة")}
    }
    if(rows!=null){if(rows.isEmpty())Text(empty) else content(rows)}
}
@Composable fun Select(label:String,choices:List<Pair<Int,String>>,value:Int,onSelect:(Int)->Unit){
    var open by remember{mutableStateOf(false)}
    Box{
        OutlinedButton({open=true},modifier=Modifier.fillMaxWidth()){
            Text(label+" • "+(choices.find{it.first==value}?.second?:"اختر"))
        }
        DropdownMenu(open,{open=false}){
            choices.forEach{(key,text)->DropdownMenuItem(text={Text(text)},onClick={onSelect(key);open=false})}
        }
    }
}
fun List<Row>.options()=map{it.n() to (it.s("code")+" • "+it.s("title"))}
fun List<Row>.matching(q:String,vararg keys:String)=filter{row->keys.any{row.s(it).contains(q.trim(),true)}}
