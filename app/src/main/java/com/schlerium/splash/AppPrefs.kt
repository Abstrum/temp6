package com.schlerium.splash
import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

enum class Accent(val label:String,val light:Color,val dark:Color){
    BLUE("Blue",Color(0xFF2457D6),Color(0xFFAFC6FF)),GREEN("Green",Color(0xFF1B7F52),Color(0xFF7ED9A8)),PEACH("Peach",Color(0xFFFF928A),Color(0xFFFF928A))
}
object AppPrefs{
    var accent by mutableStateOf(Accent.BLUE);private set
    var info by mutableStateOf(false);private set
    var line by mutableStateOf(false);private set
    var backReverse by mutableStateOf(false);private set
    fun reverseBackSides(c:Context,on:Boolean){backReverse=on;c.getSharedPreferences("splash",0).edit().putBoolean("backReverse",on).apply()}
    fun load(c:Context){val p=c.getSharedPreferences("splash",0);accent=Accent.entries.firstOrNull{it.name==p.getString("accent",null)}?:Accent.BLUE;info=p.getBoolean("info",false);line=p.getBoolean("line",false);backReverse=p.getBoolean("backReverse",false)}
    fun save(c:Context,a:Accent=accent,i:Boolean=info,l:Boolean=line){accent=a;info=i;line=l;c.getSharedPreferences("splash",0).edit().putString("accent",a.name).putBoolean("info",i).putBoolean("line",l).apply()}
}
