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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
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
/** A single leaf that curls away going forward and curls back in going backward, kept inside the page. */
@Composable fun BookPage(bitmap:Bitmap?,index:Int,modifier:Modifier){
    var shown by remember{mutableStateOf(bitmap to index)}
    var old by remember{mutableStateOf<Pair<Bitmap?,Int>?>(null)}
    val turn=remember{Animatable(1f)}
    LaunchedEffect(bitmap){
        if(bitmap==null)return@LaunchedEffect
        val moved=shown.second!=index&&shown.first!=null
        old=if(moved)shown else null;shown=bitmap to index
        if(moved){turn.snapTo(0f);turn.animateTo(1f,tween(700,easing=FastOutSlowInEasing));old=null}
    }
    Canvas(modifier){
        val o=old
        val forward=o==null||shown.second>o.second
        val leaf=if(forward)o?.first else shown.first
        val under=if(forward)shown.first else o?.first
        val p=if(forward)turn.value else 1f-turn.value
        drawIntoCanvas{canvas->
            val c=canvas.nativeCanvas;val w=size.width;val h=size.height
            val paint=android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
            val r=android.graphics.RectF(0f,0f,w,h)
            c.save();c.clipRect(r)
            under?.let{c.drawBitmap(it,null,r,paint)}
            if(o!=null&&leaf!=null){
                val lean=kotlin.math.sin(p*Math.PI).toFloat()*w*.16f
                val f=w*(1-p);val ax=f+lean;val bx=f-lean
                fun reflect(x:Float,y:Float):Pair<Float,Float>{val dx=bx-ax;val k=((x-ax)*dx+y*h)/(dx*dx+h*h);return 2*(ax+k*dx)-x to 2*k*h-y}
                c.save();c.clipPath(android.graphics.Path().apply{moveTo(0f,0f);lineTo(ax,0f);lineTo(bx,h);lineTo(0f,h);close()});c.drawBitmap(leaf,null,r,paint);c.restore()
                val top=reflect(w,0f);val bottom=reflect(w,h)
                val flap=android.graphics.Path().apply{moveTo(ax,0f);lineTo(top.first,top.second);lineTo(bottom.first,bottom.second);lineTo(bx,h);close()}
                c.drawPath(flap,android.graphics.Paint().apply{color=android.graphics.Color.WHITE;setShadowLayer(w*.07f,-w*.02f,0f,0x66000000)})
                c.save();c.clipPath(flap)
                c.drawPaint(android.graphics.Paint().apply{shader=android.graphics.LinearGradient(f,h/2,f-w*.3f,h/2,intArrayOf(0x44000000,0x00ffffff,0x1a000000),floatArrayOf(0f,.45f,1f),android.graphics.Shader.TileMode.CLAMP)})
                c.restore()
            }
            c.restore()
        }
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
