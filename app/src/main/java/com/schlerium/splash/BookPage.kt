package com.schlerium.splash

import android.graphics.Bitmap
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/** Swipe left for the next side, right for the previous one. */
@Composable fun Modifier.swipeTurn(turn:(Int)->Unit):Modifier{
    val latest by rememberUpdatedState(turn)
    return pointerInput(Unit){var x=0f;detectHorizontalDragGestures(onDragStart={x=0f},onDragEnd={if(kotlin.math.abs(x)>60f)latest(if(x<0)1 else -1)}){c,d->c.consume();x+=d}}
}
/** Turns like a book leaf, hinged on the left: forward lifts the old page, back lays the earlier one down. */
@Composable fun BookPage(bitmap:Bitmap?,index:Int,modifier:Modifier){
    var shown by remember{mutableStateOf(bitmap to index)}
    var old by remember{mutableStateOf<Pair<Bitmap?,Int>?>(null)}
    val turn=remember{Animatable(1f)}
    LaunchedEffect(bitmap){
        if(bitmap==null)return@LaunchedEffect
        val moved=shown.second!=index&&shown.first!=null
        old=if(moved)shown else null;shown=bitmap to index
        if(moved){turn.snapTo(0f);turn.animateTo(1f,tween(550,easing=FastOutSlowInEasing));old=null}
    }
    val forward=old?.let{shown.second>it.second}?:true
    @Composable fun leaf(b:Bitmap?,angle:Float){
        if(b!=null)Image(b.asImageBitmap(),"Print preview",Modifier.fillMaxSize().graphicsLayer(rotationY=angle,transformOrigin=TransformOrigin(0f,.5f),cameraDistance=32f,alpha=if(angle<-89f)0f else 1f).background(Color.White))
    }
    Box(modifier){
        val o=old
        if(o==null)leaf(shown.first,0f)
        else if(forward){leaf(shown.first,0f);leaf(o.first,-90f*turn.value)}
        else{leaf(o.first,0f);leaf(shown.first,-90f*(1f-turn.value))}
    }
}
@Composable fun FlowPicker(s:PrintSettings,change:(PrintSettings)->Unit){
    Row(Modifier.fillMaxWidth().padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
        listOf(false to "Top to bottom",true to "Left to right").forEach{(across,label)->
            val on=s.across==across;val tint=if(on)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Surface(onClick={change(s.copy(flow=if(across)1 else 2))},modifier=Modifier.weight(1f),shape=RoundedCornerShape(19.dp),color=if(on)tint.copy(alpha=.09f) else MaterialTheme.colorScheme.surfaceVariant,border=if(on)BorderStroke(1.4.dp,tint) else null){
                Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Canvas(Modifier.size(22.dp,28.dp)){
                        val w=if(across)size.width*.36f else size.width*.7f;val h=if(across)size.height*.7f else size.height*.34f
                        drawRect(tint,style=androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                        drawRect(tint,Offset(size.width*.1f+if(across)0f else size.width*.05f,size.height*.11f+if(across)size.height*.04f else 0f),Size(w,h))
                        drawRect(tint.copy(alpha=.45f),Offset(if(across)size.width*.54f else size.width*.15f,if(across)size.height*.15f else size.height*.55f),Size(w,h))
                    }
                    Text(label,color=tint,fontSize=13.sp)
                }
            }
        }
    }
}
@Composable fun CustomSize(s:PrintSettings,change:(PrintSettings)->Unit){
    val per=if(s.inch)25.4f else 1f
    fun show(mm:Float)=String.format(Locale.US,"%.2f",mm/per).trimEnd('0').trimEnd('.')
    var w by remember(s.inch){mutableStateOf(show(s.customWmm))};var h by remember(s.inch){mutableStateOf(show(s.customHmm))}
    fun mm(v:String)=v.toFloatOrNull()?.times(per)
    Column(Modifier.padding(top=10.dp)){
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(false to "mm",true to "inch").forEach{(i,l)->FilterChip(s.inch==i,{change(s.copy(inch=i))},{Text(l)})}}
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
            val keys=KeyboardOptions(keyboardType=KeyboardType.Decimal)
            OutlinedTextField(w,{w=it;mm(it)?.takeIf{v->v in 55f..216f}?.let{v->change(s.copy(customWmm=v))}},Modifier.weight(1f),label={Text("Width")},isError=mm(w)?.let{it !in 55f..216f}?:true,supportingText={Text("${show(55f)}–${show(216f)}")},keyboardOptions=keys,singleLine=true)
            OutlinedTextField(h,{h=it;mm(it)?.takeIf{v->v in 91f..600f}?.let{v->change(s.copy(customHmm=v))}},Modifier.weight(1f),label={Text("Length")},isError=mm(h)?.let{it !in 91f..600f}?:true,supportingText={Text("${show(91f)}–${show(600f)}")},keyboardOptions=keys,singleLine=true)
        }
    }
}

@Composable fun ContrastSlider(value:Int,commit:(Int)->Unit){
    var v by remember(value){mutableFloatStateOf(value.toFloat())}
    var open by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(false)}
    Column(Modifier.padding(top=8.dp)){
        Row(Modifier.fillMaxWidth().clickable(onClickLabel=if(open)"Hide slider" else "Show slider"){open=!open}.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
            Text("Colour contrast",fontSize=13.sp,modifier=Modifier.weight(1f));Text("${v.toInt()}%",fontSize=13.sp);Spacer(Modifier.width(8.dp))
            Text(if(open)"▲" else "▼",fontSize=11.sp,color=MaterialTheme.colorScheme.primary)
        }
        androidx.compose.animation.AnimatedVisibility(open){Slider(v,{v=it},valueRange=0f..100f,onValueChangeFinished={commit(v.toInt())})}
    }
}
