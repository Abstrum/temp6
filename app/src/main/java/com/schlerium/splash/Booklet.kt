package com.schlerium.splash

import android.graphics.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlinx.coroutines.*

/** Preview-only red margin and purple split lines, baked onto a page. */
private fun guides(src:Bitmap,s:PrintSettings,back:Boolean,line:Boolean):Bitmap{
    val out=Bitmap.createScaledBitmap(src,500,500*src.height/src.width,true).copy(Bitmap.Config.ARGB_8888,true)
    val c=android.graphics.Canvas(out);val k=out.width.toFloat()/s.width
    val p=Paint().apply{style=Paint.Style.STROKE;strokeWidth=2f}
    if(s.perSheet>1){
        val columns=when(s.perSheet){4->2;9->3;16->4;else->if(s.across)2 else 1};val rows=(s.perSheet+columns-1)/columns
        p.color=Color.rgb(155,48,255)
        for(i in 1 until columns){val x=out.width*i/columns.toFloat();c.drawLine(x,0f,x,out.height.toFloat(),p)}
        for(i in 1 until rows){val y=out.height*i/rows.toFloat();c.drawLine(0f,y,out.width.toFloat(),y,p)}
    }
    if(line){
        val m=maxOf(s.marginMm*72f/25.4f*k,1f);val strip=s.bindingMm*72f/25.4f*k
        val vertical=(s.sides==Sides.LONG)!=s.landscape
        p.color=Color.RED
        c.drawRect(m+if(vertical&&!back)strip else 0f,m+if(!vertical&&!back)strip else 0f,out.width-m-if(vertical&&back)strip else 0f,out.height-m-if(!vertical&&back)strip else 0f,p)
    }
    return out
}
/** An open book. Spread 0 is page 1 alone, then 2|3, 4|5 and so on, turning with a curled leaf. */
@Composable fun BookletPreview(doc:LocalDocument,s:PrintSettings,index:Int,modifier:Modifier){
    val sides=remember(doc,s){val plan=PrintPlan.build(s,doc.pages);plan.front.zip(if(s.reverseBacks)plan.back.reversed() else plan.back).flatMap{listOf(it.first,it.second.copy(rotate=false))}}
    val line=AppPrefs.line
    val pages=remember(doc,s,line){mutableStateMapOf<Int,Bitmap>()}
    val spread=(index+1)/2
    val position=remember{Animatable(spread.toFloat())}
    LaunchedEffect(spread){
        if(kotlin.math.abs(spread-position.value)>1.5f)position.snapTo(spread.toFloat())
        else position.animateTo(spread.toFloat(),tween(750,easing=FastOutSlowInEasing))
    }
    val k=position.value.toInt().coerceIn(0,sides.size/2);val turn=position.value-k
    LaunchedEffect(pages,k){withContext(Dispatchers.IO){(2*k-1..2*k+2).filter{it in sides.indices&&it !in pages}.forEach{i->
        runCatching{pages[i]=guides(PdfOutput.preview(doc,sides[i],s),s,i%2==1,line)}}}}
    Canvas(modifier.aspectRatio(2f*s.width/s.height)){
        val w=size.width/2;val h=size.height
        // A lone first or last page sits in the middle.
        val shift=when{k==0->-w/2*(1-turn);k==sides.size/2->w/2;k==sides.size/2-1->w/2*turn;else->0f}
        drawIntoCanvas{canvas->
            val c=canvas.nativeCanvas;val paint=Paint(Paint.FILTER_BITMAP_FLAG)
            fun page(i:Int,x:Float){if(i !in sides.indices)return
                val r=RectF(x,0f,x+w,h);c.drawRect(r,Paint().apply{color=Color.WHITE});pages[i]?.let{c.drawBitmap(it,null,r,paint)}}
            c.save();c.translate(shift,0f)
            page(2*k-1,0f)
            if(turn<=0.001f)page(2*k,w) else{
                page(2*k+2,w)
                // The fold runs from the outer edge to the spine, leaning while in mid-air.
                val f=2*w-turn*w;val lean=kotlin.math.sin(turn*Math.PI).toFloat()*w*.18f
                val ax=f+lean;val bx=f-lean
                c.save();c.clipPath(Path().apply{moveTo(w,0f);lineTo(ax,0f);lineTo(bx,h);lineTo(w,h);close()});page(2*k,w);c.restore()
                fun reflect(x:Float,y:Float):Pair<Float,Float>{val dx=bx-ax;val t=((x-ax)*dx+y*h)/(dx*dx+h*h);return 2*(ax+t*dx)-x to 2*t*h-y}
                val tr=reflect(2*w,0f);val br=reflect(2*w,h)
                val flap=Path().apply{moveTo(ax,0f);lineTo(tr.first,tr.second);lineTo(br.first,br.second);lineTo(bx,h);close()}
                c.drawPath(flap,Paint().apply{color=Color.WHITE;setShadowLayer(w*.08f,-w*.03f,0f,0x66000000)})
                pages[2*k+1]?.let{bm->
                    // Back of the leaf: mirrored across the spine, then across the fold.
                    val a=reflect(2*w,0f);val b=reflect(w,0f);val d=reflect(2*w,h)
                    val m=Matrix();m.setPolyToPoly(floatArrayOf(0f,0f,bm.width.toFloat(),0f,0f,bm.height.toFloat()),0,floatArrayOf(a.first,a.second,b.first,b.second,d.first,d.second),0,3)
                    c.save();c.clipPath(flap);c.drawBitmap(bm,m,paint);c.restore()
                }
                val curl=(w*.35f*kotlin.math.sin(turn*Math.PI).toFloat()).coerceAtLeast(1f)
                c.save();c.clipPath(flap)
                c.drawPaint(Paint().apply{shader=LinearGradient(f,h/2,f-curl,h/2,intArrayOf(0x55000000,0x00ffffff,0x22000000),floatArrayOf(0f,.45f,1f),Shader.TileMode.CLAMP)})
                c.restore()
            }
            if(k>0&&k<sides.size/2)c.drawLine(w,0f,w,h,Paint().apply{color=0x44000000;strokeWidth=2f})
            c.restore()
        }
    }
}
