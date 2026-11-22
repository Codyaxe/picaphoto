package com.picaphoto.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PicaphotoDatabaseTest {

    private lateinit var db: PicaphotoDatabase
    private lateinit var photoDao: PhotoDao
    private lateinit var faceDao: FaceDao
    private lateinit var indexStateDao: IndexStateDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PicaphotoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        photoDao = db.photoDao()
        faceDao = db.faceDao()
        indexStateDao = db.indexStateDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertsFiltersMergesSplitsAndReconciles() = runBlocking {
        val embedding = ByteArray(512) { 1 }
        val p1 = photoDao.insertPhoto(
            PhotoEntity(
                mediaStoreId = 101L,
                uri = "content://media/external/images/media/101",
                dateTaken = 1700000000000L,
                lat = 10.3157,
                lng = 123.8854,
                placeName = "Cebu City, Cebu",
                city = "Cebu City",
                embedding = embedding,
                indexedAt = 1700000001000L,
            ),
        )
        val g1 = faceDao.insertGroup(FaceGroupEntity(name = "Ana", createdAt = 1L))
        val g2 = faceDao.insertGroup(FaceGroupEntity(name = null, createdAt = 2L))
        faceDao.insertFaces(
            listOf(
                FaceEntity(photoId = p1, embedding = ByteArray(192) { 2 }, bbox = "0,0,50,50", groupId = g1),
                FaceEntity(photoId = p1, embedding = ByteArray(192) { 3 }, bbox = "50,50,100,100", groupId = g2),
            ),
        )

        val candidates = photoDao.queryCandidatesWithPeople(
            groupIds = listOf(g1),
            startMillis = 1699999999000L,
            endMillis = 1700000005000L,
            placeLike = "%cebu%",
        )
        assertEquals(1, candidates.size)
        assertEquals(512, candidates.first().embedding.size)

        faceDao.mergeGroups(sourceGroupId = g2, targetGroupId = g1)
        val mergedFaces = faceDao.getFacesInGroup(g1)
        assertEquals(2, mergedFaces.size)

        val splitGroupId = faceDao.splitFaceOut(mergedFaces.last().faceId, nowMillis = 10L)
        assertEquals(1, faceDao.getFacesInGroup(g1).size)
        assertEquals(1, faceDao.getFacesInGroup(splitGroupId).size)

        indexStateDao.upsert(IndexStateEntity(lastScanAt = 99L, totalCount = 1, indexedCount = 1))
        assertEquals(1, indexStateDao.getState()?.indexedCount)

        // Deleting photo cascades to faces
        photoDao.deleteByMediaStoreIds(listOf(101L))
        assertTrue(faceDao.getAllFaces().isEmpty())
    }
}
