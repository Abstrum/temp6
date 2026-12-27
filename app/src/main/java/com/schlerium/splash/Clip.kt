package com.schlerium.splash

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** A silent, looping drawing from res/raw. */
@Composable fun Clip(res:Int){
    AndroidView(modifier=Modifier.fillMaxWidth().aspectRatio(4f/3f).clip(RoundedCornerShape(20.dp)),factory={c->TextureView(c).apply{
        surfaceTextureListener=object:TextureView.SurfaceTextureListener{
            var player:MediaPlayer?=null
            override fun onSurfaceTextureAvailable(t:SurfaceTexture,w:Int,h:Int){player=MediaPlayer.create(c,res)?.apply{setSurface(Surface(t));isLooping=true;start()}}
            override fun onSurfaceTextureSizeChanged(t:SurfaceTexture,w:Int,h:Int){}
            override fun onSurfaceTextureUpdated(t:SurfaceTexture){}
            override fun onSurfaceTextureDestroyed(t:SurfaceTexture):Boolean{player?.release();player=null;return true}
        }
    }})
}
