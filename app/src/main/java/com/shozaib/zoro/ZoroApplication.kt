package com.shozaib.zoro

import android.app.Application
import com.shozaib.zoro.data.ZoroDatabase
import com.shozaib.zoro.data.ZoroRepository
import com.shozaib.zoro.playback.PlaybackManager

class ZoroApplication : Application() {
    val database by lazy { ZoroDatabase.build(this) }
    val repository by lazy { ZoroRepository(this, database.dao()) }
    val playback by lazy { PlaybackManager(this) }
}
