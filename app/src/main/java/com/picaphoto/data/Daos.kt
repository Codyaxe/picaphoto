package com.picaphoto.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: PhotoEntity): Long

    @Query("SELECT * FROM photo WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PhotoEntity?

    @Query("SELECT mediaStoreId FROM photo")
    suspend fun getAllIndexedMediaStoreIds(): List<Long>

    @Query("SELECT COUNT(*) FROM photo")
    suspend fun countPhotos(): Int

    @Query("SELECT COUNT(*) FROM photo")
    fun observePhotoCount(): Flow<Int>

    @Query("SELECT * FROM photo ORDER BY dateTaken DESC LIMIT :limit")
    suspend fun getRecentPhotos(limit: Int): List<PhotoEntity>

    @Query("SELECT * FROM photo ORDER BY dateTaken DESC LIMIT :limit")
    fun observeRecentPhotos(limit: Int): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photo ORDER BY dateTaken DESC")
    fun observeAllPhotos(): Flow<List<PhotoEntity>>

    @Query("SELECT id FROM photo ORDER BY dateTaken DESC")
    suspend fun getAllPhotoIdsDesc(): List<Long>

    @Query("DELETE FROM photo WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM photo WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query(
        """
        SELECT p.id, p.uri, p.dateTaken, p.placeName, p.city, p.embedding
        FROM photo p
        WHERE (:startMillis IS NULL OR p.dateTaken >= :startMillis)
          AND (:endMillis IS NULL OR p.dateTaken <= :endMillis)
          AND (
              :placeLike IS NULL
              OR LOWER(COALESCE(p.placeName, '')) LIKE :placeLike
              OR LOWER(COALESCE(p.city, '')) LIKE :placeLike
          )
        ORDER BY p.dateTaken DESC
        """,
    )
    suspend fun queryCandidates(
        startMillis: Long?,
        endMillis: Long?,
        placeLike: String?,
    ): List<PhotoVectorRow>

    @Query(
        """
        SELECT DISTINCT p.id, p.uri, p.dateTaken, p.placeName, p.city, p.embedding
        FROM photo p
        INNER JOIN face f ON f.photoId = p.id
        WHERE f.groupId IN (:groupIds)
          AND (:startMillis IS NULL OR p.dateTaken >= :startMillis)
          AND (:endMillis IS NULL OR p.dateTaken <= :endMillis)
          AND (
              :placeLike IS NULL
              OR LOWER(COALESCE(p.placeName, '')) LIKE :placeLike
              OR LOWER(COALESCE(p.city, '')) LIKE :placeLike
          )
        ORDER BY p.dateTaken DESC
        """,
    )
    suspend fun queryCandidatesWithPeople(
        groupIds: List<Long>,
        startMillis: Long?,
        endMillis: Long?,
        placeLike: String?,
    ): List<PhotoVectorRow>

    @Query("DELETE FROM photo WHERE mediaStoreId IN (:mediaStoreIds)")
    suspend fun deleteByMediaStoreIds(mediaStoreIds: List<Long>)

    @Query("UPDATE photo SET folderName = :folderName WHERE mediaStoreId = :mediaStoreId AND (folderName IS NULL OR folderName = '')")
    suspend fun backfillFolderName(mediaStoreId: Long, folderName: String?)

    @Query("UPDATE photo SET mimeType = :mimeType WHERE mediaStoreId = :mediaStoreId AND (mimeType IS NULL OR mimeType = '')")
    suspend fun backfillMimeType(mediaStoreId: Long, mimeType: String?)

    @Query("DELETE FROM photo")
    suspend fun deleteAll()
}

data class PhotoPersonRow(
    val photoId: Long,
    val name: String,
)

@Dao
interface FaceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaces(faces: List<FaceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: FaceGroupEntity): Long

    @Query("SELECT * FROM face")
    suspend fun getAllFaces(): List<FaceEntity>

    @Query("SELECT * FROM face_group ORDER BY createdAt ASC")
    suspend fun getAllGroups(): List<FaceGroupEntity>

    @Query("SELECT name FROM face_group WHERE name IS NOT NULL AND TRIM(name) != ''")
    suspend fun getAllNamedPeople(): List<String>

    @Query(
        """
        SELECT DISTINCT f.photoId AS photoId, fg.name AS name
        FROM face f
        INNER JOIN face_group fg ON f.groupId = fg.id
        WHERE fg.name IS NOT NULL AND TRIM(fg.name) != ''
        """,
    )
    fun observePhotoNamedPeople(): Flow<List<PhotoPersonRow>>

    @Query("SELECT id FROM face_group WHERE LOWER(name) IN (:lowerNames)")
    suspend fun findGroupIdsByNames(lowerNames: List<String>): List<Long>

    @Query(
        """
        SELECT fg.*
        FROM face_group fg
        INNER JOIN face f ON f.groupId = fg.id
        WHERE f.photoId = :photoId
        GROUP BY fg.id
        """,
    )
    suspend fun getGroupsForPhoto(photoId: Long): List<FaceGroupEntity>

    @Query(
        """
        SELECT
            fg.id AS id,
            fg.name AS name,
            fg.createdAt AS createdAt,
            COUNT(f.id) AS faceCount,
            (
                SELECT p.uri
                FROM face f2
                INNER JOIN photo p ON p.id = f2.photoId
                WHERE f2.groupId = fg.id
                ORDER BY p.dateTaken DESC
                LIMIT 1
            ) AS samplePhotoUri,
            (
                SELECT f2.bbox
                FROM face f2
                INNER JOIN photo p ON p.id = f2.photoId
                WHERE f2.groupId = fg.id
                ORDER BY p.dateTaken DESC
                LIMIT 1
            ) AS sampleFaceBbox
        FROM face_group fg
        LEFT JOIN face f ON f.groupId = fg.id
        GROUP BY fg.id
        HAVING faceCount > 0
        ORDER BY faceCount DESC, fg.createdAt ASC
        """,
    )
    fun observeGroupSummaries(): Flow<List<FaceGroupCountRow>>

    @Query(
        """
        SELECT f.id AS faceId, f.photoId AS photoId, p.uri AS photoUri, f.bbox AS bbox, f.groupId AS groupId
        FROM face f
        INNER JOIN photo p ON p.id = f.photoId
        WHERE f.groupId = :groupId
        ORDER BY p.dateTaken DESC
        """,
    )
    suspend fun getFacesInGroup(groupId: Long): List<FaceWithPhotoRow>

    @Query(
        """
        SELECT f.id AS faceId, f.photoId AS photoId, p.uri AS photoUri, f.bbox AS bbox, f.groupId AS groupId
        FROM face f
        INNER JOIN photo p ON p.id = f.photoId
        WHERE f.groupId = :groupId
        ORDER BY p.dateTaken DESC
        """,
    )
    fun observeFacesInGroup(groupId: Long): Flow<List<FaceWithPhotoRow>>

    @Query("UPDATE face SET groupId = :groupId WHERE id = :faceId")
    suspend fun updateFaceGroup(faceId: Long, groupId: Long?)

    @Query("UPDATE face SET groupId = :targetGroupId WHERE groupId = :sourceGroupId")
    suspend fun reassignGroup(sourceGroupId: Long, targetGroupId: Long)

    @Query("UPDATE face_group SET name = :name WHERE id = :groupId")
    suspend fun renameGroup(groupId: Long, name: String?)

    @Query("DELETE FROM face_group WHERE id = :groupId")
    suspend fun deleteGroup(groupId: Long)

    @Query("DELETE FROM face_group WHERE id NOT IN (SELECT DISTINCT groupId FROM face WHERE groupId IS NOT NULL)")
    suspend fun deleteEmptyGroups()

    @Query("DELETE FROM face")
    suspend fun deleteAllFaces()

    @Query("DELETE FROM face_group")
    suspend fun deleteAllGroups()

    @Transaction
    suspend fun mergeGroups(sourceGroupId: Long, targetGroupId: Long) {
        if (sourceGroupId == targetGroupId) return
        reassignGroup(sourceGroupId, targetGroupId)
        deleteGroup(sourceGroupId)
    }

    @Transaction
    suspend fun splitFaceOut(faceId: Long, nowMillis: Long): Long {
        val newGroupId = insertGroup(FaceGroupEntity(name = null, createdAt = nowMillis))
        updateFaceGroup(faceId, newGroupId)
        deleteEmptyGroups()
        return newGroupId
    }

    @Transaction
    suspend fun clearAllFaceData() {
        deleteAllFaces()
        deleteAllGroups()
    }
}

@Dao
interface IndexStateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: IndexStateEntity)

    @Query("SELECT * FROM index_state WHERE id = ${IndexStateEntity.SINGLETON_ID} LIMIT 1")
    fun observeState(): Flow<IndexStateEntity?>

    @Query("SELECT * FROM index_state WHERE id = ${IndexStateEntity.SINGLETON_ID} LIMIT 1")
    suspend fun getState(): IndexStateEntity?

    @Query("DELETE FROM index_state")
    suspend fun clear()
}

@Dao
interface AlbumDao {
    @Query("SELECT * FROM album ORDER BY createdAt DESC")
    fun observeAllAlbums(): Flow<List<AlbumEntity>>

    @Query("SELECT * FROM album_photo")
    fun observeAllAlbumPhotos(): Flow<List<AlbumPhotoCrossRef>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbum(album: AlbumEntity): Long

    @Query("UPDATE album SET name = :newName WHERE id = :albumId")
    suspend fun renameAlbum(albumId: Long, newName: String)

    @Query("DELETE FROM album WHERE id = :albumId")
    suspend fun deleteAlbum(albumId: Long)

    @Query("DELETE FROM album_photo WHERE photoId IN (:photoIds)")
    suspend fun removePhotosFromAllAlbums(photoIds: List<Long>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbumPhotos(refs: List<AlbumPhotoCrossRef>)

    @Transaction
    suspend fun movePhotosToAlbum(photoIds: List<Long>, targetAlbumId: Long, nowMillis: Long) {
        if (photoIds.isEmpty()) return
        removePhotosFromAllAlbums(photoIds)
        insertAlbumPhotos(photoIds.map { AlbumPhotoCrossRef(albumId = targetAlbumId, photoId = it, addedAt = nowMillis) })
    }

    @Query("DELETE FROM album_photo")
    suspend fun deleteAllAlbumPhotos()

    @Query("DELETE FROM album")
    suspend fun deleteAllAlbums()

    @Transaction
    suspend fun clearAll() {
        deleteAllAlbumPhotos()
        deleteAllAlbums()
    }
}
