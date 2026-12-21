package com.shozaib.zoro.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SongEntity::class, PlaylistEntity::class, PlaylistSongEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ZoroDatabase : RoomDatabase() {
    abstract fun dao(): ZoroDao

    companion object {
        fun build(context: Context): ZoroDatabase =
            Room.databaseBuilder(context.applicationContext, ZoroDatabase::class.java, "zoro.db").build()
    }
}
