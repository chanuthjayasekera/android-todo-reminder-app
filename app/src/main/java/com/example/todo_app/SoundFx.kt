package com.example.todo_app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

class SoundFx(context: Context) {

    private val soundPool: SoundPool
    private val completeId: Int
    private val deleteId: Int

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(attrs)
            .build()

        completeId = soundPool.load(context, R.raw.complete, 1)
        deleteId = soundPool.load(context, R.raw.delete, 1)
    }

    fun playComplete(){
        soundPool.play(completeId, 1f, 1f, 1, 0, 1f)
    }

    fun playDelete(){
        soundPool.play(deleteId, 1f, 1f, 1, 0, 1f)
    }

    fun release(){
        soundPool.release()
    }
}
