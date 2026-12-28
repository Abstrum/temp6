package com.schlerium.splash

import android.content.Context
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import java.util.UUID

/** Joins several imported documents into one PDF, in the order given. A single one is returned untouched. */
fun mergeDocuments(context:Context,docs:List<LocalDocument>):LocalDocument{
    if(docs.size==1)return docs[0]
    val total=docs.sumOf{it.pages}
    require(total<=80){"Combine up to 80 pages at a time."}
    val file=File(context.cacheDir,"merged-${UUID.randomUUID()}.pdf")
    val pdf=PdfDocument()
    try{
        var number=1
        docs.forEach{doc->ParcelFileDescriptor.open(doc.file,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->PdfRenderer(fd).use{renderer->
            for(i in 0 until renderer.pageCount){
                var w=0;var h=0
                renderer.openPage(i).use{w=it.width;h=it.height}
                val bitmap=PdfOutput.bitmap(renderer,i,200)
                try{
                    val page=pdf.startPage(PdfDocument.PageInfo.Builder(w,h,number++).create())
                    page.canvas.drawBitmap(bitmap,null,RectF(0f,0f,w.toFloat(),h.toFloat()),android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
                    pdf.finishPage(page)
                }finally{bitmap.recycle()}
            }
        }}}
        file.outputStream().use{pdf.writeTo(it)}
    }finally{pdf.close()}
    val first=docs[0].name.substringBefore(" +")
    return LocalDocument(file,"$first +${total-1} pages.pdf",total,file.length())
}
