package com.picaphoto.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "photo",
    indices = [
        Index(value = ["mediaStoreId"], unique = true),
        Index(value = ["dateTaken"]),
        Index(value = ["placeName"]),
        Index(value = ["city"]),
    ],
)
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mediaStoreId: Long,
    val uri: String,
    val dateTaken: Long,
    val lat: Double?,
    val lng: Double?,
    val placeName: String?,
    val city: String?,
    val folderName: String? = null,
    val mimeType: String? = null,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB) val embedding: ByteArray,
    val indexedAt: Long,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PhotoEntity) return false
        return id == other.id &&
            mediaStoreId == other.mediaStoreId &&
            uri == other.uri &&
            dateTaken == other.dateTaken &&
            lat == other.lat &&
            lng == other.lng &&
            placeName == other.placeName &&
            city == other.city &&
            folderName == other.folderName &&
            mimeType == other.mimeType &&
            embedding.contentEquals(other.embedding) &&
            indexedAt == other.indexedAt
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + mediaStoreId.hashCode()
        result = 31 * result + uri.hashCode()
        result = 31 * result + dateTaken.hashCode()
        result = 31 * result + (lat?.hashCode() ?: 0)
        result = 31 * result + (lng?.hashCode() ?: 0)
        result = 31 * result + (placeName?.hashCode() ?: 0)
        result = 31 * result + (city?.hashCode() ?: 0)
        result = 31 * result + (folderName?.hashCode() ?: 0)
        result = 31 * result + (mimeType?.hashCode() ?: 0)
        result = 31 * result + embedding.contentHashCode()
        result = 31 * result + indexedAt.hashCode()
        return result
    }
}

@Entity(
    tableName = "face_group",
    indices = [
        Index(value = ["name"]),
    ],
)
data class FaceGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String?,
    val createdAt: Long,
)

@Entity(
    tableName = "face",
    foreignKeys = [
        ForeignKey(
            entity = PhotoEntity::class,
            parentColumns = ["id"],
            childColumns = ["photoId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = FaceGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["photoId"]),
        Index(value = ["groupId"]),
    ],
)
data class FaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val photoId: Long,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB) val embedding: ByteArray,
    val bbox: String,
    val groupId: Long?,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FaceEntity) return false
        return id == other.id &&
            photoId == other.photoId &&
            embedding.contentEquals(other.embedding) &&
            bbox == other.bbox &&
            groupId == other.groupId
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + photoId.hashCode()
        result = 31 * result + embedding.contentHashCode()
        result = 31 * result + bbox.hashCode()
        result = 31 * result + (groupId?.hashCode() ?: 0)
        return result
    }
}

@Entity(tableName = "index_state")
data class IndexStateEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val lastScanAt: Long,
    val totalCount: Int,
    val indexedCount: Int,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(
    tableName = "album",
    indices = [Index(value = ["name"])],
)
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "album_photo",
    primaryKeys = ["albumId", "photoId"],
    foreignKeys = [
        ForeignKey(
            entity = AlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PhotoEntity::class,
            parentColumns = ["id"],
            childColumns = ["photoId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["albumId"]),
        Index(value = ["photoId"]),
    ],
)
data class AlbumPhotoCrossRef(
    val albumId: Long,
    val photoId: Long,
    val addedAt: Long,
)

/** Lightweight projection for fast in-memory vector ranking. */
data class PhotoVectorRow(
    val id: Long,
    val uri: String,
    val dateTaken: Long,
    val placeName: String?,
    val city: String?,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB) val embedding: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PhotoVectorRow) return false
        return id == other.id &&
            uri == other.uri &&
            dateTaken == other.dateTaken &&
            placeName == other.placeName &&
            city == other.city &&
            embedding.contentEquals(other.embedding)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + uri.hashCode()
        result = 31 * result + dateTaken.hashCode()
        result = 31 * result + (placeName?.hashCode() ?: 0)
        result = 31 * result + (city?.hashCode() ?: 0)
        result = 31 * result + embedding.contentHashCode()
        return result
    }
}

data class FaceGroupCountRow(
    val id: Long,
    val name: String?,
    val createdAt: Long,
    val faceCount: Int,
    val samplePhotoUri: String?,
    val sampleFaceBbox: String? = null,
)

data class FaceWithPhotoRow(
    val faceId: Long,
    val photoId: Long,
    val photoUri: String,
    val bbox: String,
    val groupId: Long?,
)
