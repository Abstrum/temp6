package com.schlerium.splash

import android.graphics.Bitmap
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*

private fun DrawScope.shape(color:Color,vararg p:Float){
    val path=Path().apply{moveTo(p[0],p[1]);for(i in 2 until p.size step 2)lineTo(p[i],p[i+1]);close()}
    drawPath(path,color)
}
private fun DrawScope.word(text:String,x:Float,y:Float,size:Float,alpha:Int){
    val paint=android.graphics.Paint().apply{color=android.graphics.Color.argb(alpha,220,20,20);textSize=size;textAlign=android.graphics.Paint.Align.CENTER;isFakeBoldText=true}
    drawContext.canvas.nativeCanvas.drawText(text,x,y,paint)
}
/** One sheet, 30 x 42 units around (x,y). flip runs 1 (printed face) to -1 (blank back). */
private fun DrawScope.sheet(x:Float,y:Float,angle:Float,sx:Float,sy:Float,label:String,flip:Float=1f){
    withTransform({translate(x,y);rotate(angle,Offset.Zero);scale(sx*kotlin.math.abs(flip).coerceAtLeast(.03f),sy,Offset.Zero)}){
        drawRect(Color.White,Offset(-15f,-21f),Size(30f,42f))
        drawRect(Color.Black,Offset(-15f,-21f),Size(30f,42f),style=Stroke(.35f))
        val alpha=if(flip>0)255 else 45
        withTransform({if(flip<0)scale(-1f,1f,Offset.Zero)}){
            word("↑up",-9f,-16f,3.5f,alpha);word("up↑",9f,-16f,3.5f,alpha)
            "MARGIN".forEachIndexed{i,c->word("$c",-12.5f,-8f+i*3.2f,2.6f,alpha)}
            word("P",0f,6f,22f,alpha);word(label,1f,14f,5f,alpha);word("→",-6f,19f,5f,alpha)
        }
    }
}
/** Feed, stack, enlarge, turn left to right, rotate, back into the rear tray. */
@Composable fun PrinterAnimation(modifier:Modifier=Modifier){
    val t by rememberInfiniteTransition(label="printer").animateFloat(0f,1f,infiniteRepeatable(tween(9000,easing=LinearEasing)),label="time")
    val ink=MaterialTheme.colorScheme.onSurface;val gap=MaterialTheme.colorScheme.background
    Canvas(modifier.aspectRatio(1.3f)){
        fun at(a:Float,b:Float)=((t-a)/(b-a)).coerceIn(0f,1f)
        fun mix(a:Float,b:Float,f:Float)=a+(b-a)*f
        scale(size.width/130f,size.height/100f,Offset.Zero){
            val loading=t>.95f||t<.12f
            shape(ink,66f,33f,70f,21f,76f,22f,72f,35f);shape(ink,104f,42f,108f,30f,113f,31f,109f,44f)
            if(loading)sheet(90f,27f,14f,.9f,.65f,"",-1f) else shape(ink,77f,33f,84f,12f,108f,17f,101f,38f)
            shape(ink,52f,37f,66f,32f,118f,44f,106f,50f)
            shape(ink,50f,39f,105f,52f,103f,58f,49f,45f)
            shape(ink,49f,47f,103f,60f,96f,86f,84f,83f,86f,75f,61f,69f,58f,77f,45f,74f)
            shape(ink,108f,52f,120f,46f,112f,76f,99f,85f)
            drawLine(gap,Offset(52f,42f),Offset(104f,55f),.8f)
            // two sheets feed out one after the other
            listOf("FIRST" to .02f,"THIRD" to .17f).forEachIndexed{i,(name,start)->
                val f=at(start,start+.14f)
                if(f>0&&t<.35f)sheet(mix(66f,42f,f),mix(68f,84f,f)-i*2f,62f,.75f,mix(.1f,.75f,f),name)
            }
            val grow=at(.35f,.48f);val flip=kotlin.math.cos(at(.62f,.74f)*Math.PI).toFloat();val back=at(.78f,.93f)
            if(t>=.35f&&t<.95f){
                val x=mix(mix(42f,26f,grow),90f,back);val y=mix(mix(83f,52f,grow),24f,back)-kotlin.math.sin(back*Math.PI).toFloat()*12f
                val k=mix(mix(.75f,1.6f,grow),.75f,back);val a=mix(mix(62f,0f,grow),194f,back)
                sheet(x+2f,y+2f,a,k,k,"THIRD",flip);sheet(x,y,a,k,k,"FIRST",flip)
            }
        }
    }
}
@Composable private fun Booklet(doc:LocalDocument,s:PrintSettings,sides:List<SheetSide>){
    val pager=rememberPagerState{sides.size}
    HorizontalPager(pager,Modifier.fillMaxWidth().height(230.dp)){i->
        val bitmap by produceState<Bitmap?>(null,i){value=withContext(Dispatchers.IO){runCatching{PdfOutput.preview(doc,sides[i],s)}.getOrNull()}}
        val turn=(pager.currentPage-i)+pager.currentPageOffsetFraction
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){
            Box(Modifier.graphicsLayer(rotationY=(-turn*75f).coerceIn(-90f,90f),transformOrigin=TransformOrigin(0f,.5f),cameraDistance=24f).fillMaxHeight().aspectRatio(s.width.toFloat()/s.height).background(Color.White),contentAlignment=Alignment.Center){
                bitmap?.let{Image(it.asImageBitmap(),null,Modifier.fillMaxSize(),alpha=.35f)}
                Text("${if(i%2==0)"FRONT" else "BACK"}\nSheet ${i/2+1}",color=Color.Black,fontSize=20.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
    Text("Swipe to turn · ${pager.currentPage+1} / ${sides.size}",fontSize=12.sp)
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun TwoSidedFlow(document:LocalDocument,settings:PrintSettings,onClose:()->Unit,prepare:(List<SheetSide>,PrintSettings,OutputTarget,String)->Unit,busy:Boolean,cancel:()->Unit,usb:UsbStatus,connect:()->Unit){
    val s=remember{settings};val plan=remember{PrintPlan.build(s,document.pages)}
    val natural=remember{if(s.reverseBacks)plan.back.reversed() else plan.back}
    val context=LocalContext.current
    var target by rememberSaveable{mutableStateOf<OutputTarget?>(null)}
    var turnPopup by rememberSaveable{mutableStateOf(false)}
    var backsSent by rememberSaveable{mutableStateOf(false)}
    val job=UsbJobs.state
    LaunchedEffect(job){if(target==OutputTarget.USB&&!backsSent&&!job.active&&job.sent){UsbJobs.dismiss();turnPopup=true}}
    fun fronts(to:OutputTarget){UsbJobs.dismiss();target=to;prepare(plan.front,s,to," - fronts")}
    ModalBottomSheet(onDismissRequest={if(!busy)onClose()},containerColor=MaterialTheme.colorScheme.background){
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=23.dp).navigationBarsPadding().padding(bottom=24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text("Two-sided printing",fontSize=26.sp)
            PrinterAnimation(Modifier.fillMaxWidth())
            Booklet(document,s,remember{plan.front.zip(natural).flatMap{listOf(it.first,it.second.copy(rotate=false))}})
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("Reverse back-side order",Modifier.weight(1f));Switch(AppPrefs.backReverse,{AppPrefs.reverseBackSides(context,it)},enabled=!busy)}
            Button(onClick={fronts(OutputTarget.USB)},enabled=!busy&&usb.canPrint&&!backsSent,modifier=Modifier.fillMaxWidth().heightIn(min=55.dp),shape=CircleShape){Text("Print front sides via USB")}
            if(!usb.detected||!usb.authorized)TextButton(onClick=connect){Text("Check USB connection")}
            OutlinedButton(onClick={fronts(OutputTarget.EXPORT)},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Save front sides as PDF")}
            TextButton(onClick={fronts(OutputTarget.ANDROID)},enabled=!busy){Text("Use Android print service")}
            if(target!=null&&target!=OutputTarget.USB&&!backsSent)TextButton(onClick={turnPopup=true},enabled=!busy){Text("Fronts done · continue")}
            if(busy){LinearProgressIndicator(Modifier.fillMaxWidth());TextButton(onClick=cancel){Text("Cancel preparation")}}
            if(backsSent)TextButton(onClick=onClose,enabled=!busy){Text("Close")}
        }
    }
    if(turnPopup)AlertDialog(onDismissRequest={},title={Text("Turn the pages")},
        text={Column{Text("When every front has printed, flip the whole stack left to right and put it back in the rear tray.");PrinterAnimation(Modifier.fillMaxWidth())}},
        confirmButton={Button(onClick={turnPopup=false;backsSent=true;prepare(if(AppPrefs.backReverse)natural.reversed() else natural,s,target?:OutputTarget.USB," - backs")},enabled=!busy&&(target!=OutputTarget.USB||usb.canPrint)){Text("Print")}},
        dismissButton={TextButton(onClick={turnPopup=false;cancel();UsbJobs.cancel();onClose()}){Text("Cancel")}})
}
