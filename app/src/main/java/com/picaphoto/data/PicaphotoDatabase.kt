package com.picaphoto.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PhotoEntity::class,
        FaceEntity::class,
        FaceGroupEntity::class,
        IndexStateEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class PicaphotoDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
    abstract fun faceDao(): FaceDao
    abstract fun indexStateDao(): IndexStateDao

    companion object {
        private const val DB_NAME = "picaphoto.db"

        fun create(context: Context): PicaphotoDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                PicaphotoDatabase::class.java,
                DB_NAME,
            ).build()
    }
}
