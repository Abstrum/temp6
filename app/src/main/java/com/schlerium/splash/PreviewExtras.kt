package com.schlerium.splash
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.ui.window.*

@Composable fun MarginLine(s:PrintSettings,modifier:Modifier,index:Int){
    if(AppPrefs.line||s.perSheet>1)Canvas(modifier){
        if(s.perSheet>1){
            // Cell boundaries, using the same geometry as the page layout. Preview only.
            val columns=when(s.perSheet){4->2;9->3;16->4;else->if(s.across)2 else 1}
            val rows=(s.perSheet+columns-1)/columns
            val margin=s.marginMm*72f/25.4f;val footer=if(s.footer)18f else 0f
            val strip=if(s.duplex&&s.scale==0)s.bindingMm*72f/25.4f else 0f
            val vertical=(s.sides==Sides.LONG)!=s.landscape
            val back=index%2==1
            val x0=if(vertical&&!back)strip else 0f;val y0=if(!vertical&&!back)strip else 0f
            val width=s.width-if(vertical)strip else 0f;val height=s.height-if(vertical)0f else strip
            val cw=(width-2*margin-10f*(columns-1))/columns
            val ch=(height-2*margin-footer-10f*(rows-1))/rows
            val k=size.width/s.width;val purple=Color(0xFF9B30FF);val w=1.dp.toPx()
            for(i in 1 until columns){val x=(x0+margin+i*(cw+10f)-5f)*k;drawLine(purple,Offset(x,(y0+margin)*k),Offset(x,(y0+height-margin-footer)*k),w)}
            for(i in 1 until rows){val y=(y0+margin+i*(ch+10f)-5f)*k;drawLine(purple,Offset((x0+margin)*k,y),Offset((x0+width-margin)*k,y),w)}
        }
        if(!AppPrefs.line)return@Canvas
        val w=1.dp.toPx();val inset=maxOf(size.width*(s.marginMm*72f/25.4f)/s.width,w/2)
        val strip=if(s.duplex)size.width*(s.bindingMm*72f/25.4f)/s.width else 0f
        val vertical=(s.sides==Sides.LONG)!=s.landscape
        val atEnd=s.duplex&&index%2==1
        val l=if(vertical&&!atEnd)strip else 0f;val r=if(vertical&&atEnd)strip else 0f
        val t=if(!vertical&&!atEnd)strip else 0f;val b=if(!vertical&&atEnd)strip else 0f
        drawRect(Color.Red,Offset(inset+l,inset+t),Size(size.width-2*inset-l-r,size.height-2*inset-t-b),style=Stroke(w))
    }
}
@Composable fun FullPreview(state:PaperState,turn:(Int)->Unit,close:()->Unit){
    val c=androidx.compose.ui.platform.LocalContext.current
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){
        // Stretch the dialog window itself, so nothing shows through above the preview.
        val window=(androidx.compose.ui.platform.LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect{window?.setLayout(-1,-1)}
        Surface(Modifier.fillMaxSize(),color=Color.Black,contentColor=Color.White){Column(Modifier.systemBarsPadding()){
            var zoom by remember(state.previewIndex){mutableFloatStateOf(1f)}
            var swipe by remember(state.previewIndex){mutableFloatStateOf(0f)}
            var pan by remember(state.previewIndex){mutableStateOf(Offset.Zero)}
            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick=close){Text("Close")};Spacer(Modifier.weight(1f))
                Text("Margin line");Spacer(Modifier.width(8.dp));Switch(AppPrefs.line,{AppPrefs.save(c,l=it)})
            }
            Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Icon(Icons.Rounded.Info,null,Modifier.size(with(androidx.compose.ui.platform.LocalDensity.current){20.sp.toDp()}),tint=Color.Gray)
                Text("Red margin line and purple lines are just for preview here.\nThey are not printed on paper.",fontSize=13.sp,lineHeight=20.sp,color=Color.Gray)
            }
            Box(Modifier.weight(1f).fillMaxWidth().pointerInput(state.previewIndex){detectTransformGestures{_,p,z,_->zoom=(zoom*z).coerceIn(1f,5f);if(zoom==1f){swipe+=p.x;if(kotlin.math.abs(swipe)>120f){val d=if(swipe<0)1 else -1;swipe=0f;turn(d)}};pan=if(zoom==1f)Offset.Zero else pan+p}},contentAlignment=Alignment.Center){
                val image=state.preview
                if(image==null&&state.previewCount==0)CircularProgressIndicator() else Box(Modifier.graphicsLayer(scaleX=zoom,scaleY=zoom,translationX=pan.x,translationY=pan.y).aspectRatio(state.settings.width.toFloat()/state.settings.height)){
                    BookPage(image,state.previewIndex,Modifier.fillMaxSize());MarginLine(state.settings,Modifier.matchParentSize(),state.previewIndex)
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick={turn(-1)},enabled=state.previewIndex>0){Text("Previous")};Text("${state.previewIndex+1} / ${state.previewCount}");TextButton(onClick={turn(1)},enabled=state.previewIndex<state.previewCount-1){Text("Next")}
            }
        }}
    }
}
