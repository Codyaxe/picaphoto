package com.picaphoto.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PhotoEntity::class,
        FaceEntity::class,
        FaceGroupEntity::class,
        IndexStateEntity::class,
        AlbumEntity::class,
        AlbumPhotoCrossRef::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class PicaphotoDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
    abstract fun faceDao(): FaceDao
    abstract fun indexStateDao(): IndexStateDao
    abstract fun albumDao(): AlbumDao

    companion object {
        private const val DB_NAME = "picaphoto.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `album` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_album_name` ON `album` (`name`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `album_photo` (
                        `albumId` INTEGER NOT NULL,
                        `photoId` INTEGER NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`albumId`, `photoId`),
                        FOREIGN KEY(`albumId`) REFERENCES `album`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`photoId`) REFERENCES `photo`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_album_photo_albumId` ON `album_photo` (`albumId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_album_photo_photoId` ON `album_photo` (`photoId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `photo` ADD COLUMN `folderName` TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `photo` ADD COLUMN `mimeType` TEXT DEFAULT NULL")
            }
        }

        fun create(context: Context): PicaphotoDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                PicaphotoDatabase::class.java,
                DB_NAME,
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
