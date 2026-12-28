package com.schlerium.splash

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.*
import androidx.compose.ui.zIndex
import kotlinx.coroutines.*

@Composable fun ArrangePages(doc:LocalDocument,close:()->Unit,save:(List<Int>)->Unit){
    val thumbs by produceState<List<Bitmap>?>(null,doc.file){value=withContext(Dispatchers.IO){
        ParcelFileDescriptor.open(doc.file,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->PdfRenderer(fd).use{r->
            (0 until r.pageCount).map{PdfOutput.bitmap(r,it,20)}}}}}
    val order=remember{mutableStateListOf<Int>().apply{addAll(0 until doc.pages)}}
    var dragged by remember{mutableStateOf<Int?>(null)};var shift by remember{mutableFloatStateOf(0f)}
    val list=rememberLazyListState();val scope=rememberCoroutineScope()
    var viewing by remember{mutableStateOf<Int?>(null)}
    fun drag(dy:Float){
        shift+=dy
        val visible=list.layoutInfo.visibleItemsInfo
        val item=visible.firstOrNull{it.key==dragged}?:return
        val middle=item.offset+item.size/2+shift
        val other=visible.firstOrNull{it.key!=dragged&&middle>=it.offset&&middle<it.offset+it.size}
        if(other!=null){
            val first=list.firstVisibleItemIndex;val scroll=list.firstVisibleItemScrollOffset
            order.add(other.index,order.removeAt(item.index));shift+=item.offset-other.offset
            if(item.index==first||other.index==first)scope.launch{list.scrollToItem(first,scroll)}
        }else{
            val step=if(middle<item.size/2)-18f else if(middle>list.layoutInfo.viewportEndOffset-item.size/2)18f else 0f
            if(step!=0f)scope.launch{shift+=list.scrollBy(step)}
        }
    }
    androidx.activity.compose.BackHandler(onBack=close);run{
        Surface(Modifier.fillMaxSize()){Column(Modifier.systemBarsPadding()){
            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick=close){Text("Cancel")};Text("Drag ≡ to arrange",Modifier.weight(1f).padding(start=8.dp),fontSize=14.sp)
                Button(onClick={save(order.toList())},enabled=thumbs!=null){Text("Save")}
            }
            val pages=thumbs
            if(pages==null)CircularProgressIndicator(Modifier.padding(40.dp).align(Alignment.CenterHorizontally))
            else LazyColumn(state=list,modifier=Modifier.fillMaxSize()){
                items(order,key={it}){page->
                    val active=dragged==page
                    Row(Modifier.fillMaxWidth().height(120.dp).zIndex(if(active)1f else 0f).graphicsLayer(translationY=if(active)shift else 0f).background(if(active)MaterialTheme.colorScheme.surfaceVariant else Color.Transparent).padding(horizontal=20.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                        Image(pages[page].asImageBitmap(),"View page",Modifier.size(76.dp,104.dp).background(Color.White).clickable{viewing=page})
                        Text("Page ${order.indexOf(page)+1}",Modifier.weight(1f).clickable{viewing=page}.padding(start=18.dp,top=30.dp,bottom=30.dp))
                        Text("≡",fontSize=30.sp,modifier=Modifier.pointerInput(page){detectDragGestures(onDragStart={dragged=page;shift=0f},onDragEnd={dragged=null},onDragCancel={dragged=null}){c,d->c.consume();drag(d.y)}}.padding(18.dp))
                    }
                }
            }
        }}
    }
    viewing?.let{FullPage(doc,it){viewing=null}}
}
/** One page full screen; a tap on the blank space around it goes back. */
@Composable private fun FullPage(doc:LocalDocument,index:Int,close:()->Unit){
    val page by produceState<Bitmap?>(null,index){value=withContext(Dispatchers.IO){
        ParcelFileDescriptor.open(doc.file,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->PdfRenderer(fd).use{PdfOutput.bitmap(it,index,150)}}}}
    androidx.activity.compose.BackHandler(onBack=close)
    Surface(Modifier.fillMaxSize(),color=Color.Black){Box(Modifier.clickable(onClick=close).systemBarsPadding().padding(20.dp),contentAlignment=Alignment.Center){
        val b=page
        if(b==null)CircularProgressIndicator()
        else Image(b.asImageBitmap(),"Page preview",Modifier.aspectRatio(b.width.toFloat()/b.height).background(Color.White).pointerInput(Unit){detectTapGestures{}})
    }}
}
