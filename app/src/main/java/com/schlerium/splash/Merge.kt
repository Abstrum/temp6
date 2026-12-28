package com.schlerium.splash

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import java.util.UUID

/** Copies whole PDF pages (text and vectors stay as they are) into a new file. picks = (document, page). */
private fun copyPages(context:Context,docs:List<LocalDocument>,picks:List<Pair<Int,Int>>):File{
    PDFBoxResourceLoader.init(context.applicationContext)
    val file=File(context.cacheDir,"pages-${UUID.randomUUID()}.pdf")
    val sources=mutableListOf<PDDocument>()
    try{
        docs.forEach{sources.add(PDDocument.load(it.file,MemoryUsageSetting.setupTempFileOnly()))}
        PDDocument(MemoryUsageSetting.setupTempFileOnly()).use{out->
            picks.forEach{(d,i)->val page=sources[d].getPage(i);out.importPage(page).resources=page.resources}
            out.save(file)
        }
    }catch(e:java.io.IOException){throw IllegalArgumentException("One of these PDFs is protected or damaged, so its pages cannot be combined.")}
    finally{sources.forEach{it.close()}}
    return file
}
fun mergeDocuments(context:Context,docs:List<LocalDocument>):LocalDocument{
    if(docs.size==1)return docs[0]
    val total=docs.sumOf{it.pages}
    require(total<=200){"Combine up to 200 pages at a time."}
    val file=copyPages(context,docs,docs.indices.flatMap{d->(0 until docs[d].pages).map{d to it}})
    return LocalDocument(file,"${docs[0].name.substringBefore(" +")} +${total-1} pages.pdf",total,file.length())
}
fun reorderPages(context:Context,doc:LocalDocument,order:List<Int>):LocalDocument{
    val file=copyPages(context,listOf(doc),order.map{0 to it})
    return LocalDocument(file,doc.name,order.size,file.length())
}
