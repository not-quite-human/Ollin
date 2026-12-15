package dev.ollin.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ConnectionDaoTest {
    private val db =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), OllinDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @After fun close() = db.close()

    @Test fun `insert, rename and delete`() =
        runTest {
            val dao = db.connectionDao()
            val id = dao.insert(ConnectionEntity(connectorId = "serverless.example", nickname = "API'm", createdAt = 1))
            dao.rename(id, "Benim API")
            assertEquals(
                "Benim API",
                dao
                    .observeAll()
                    .first()
                    .single()
                    .nickname,
            )
            dao.delete(id)
            assertTrue(dao.observeAll().first().isEmpty())
        }

    @Test fun `setup progress upserts per step`() =
        runTest {
            val dao = db.setupProgressDao()
            dao.upsert(SetupProgressEntity("a.b", "sign-up", true))
            dao.upsert(SetupProgressEntity("a.b", "sign-up", false))
            dao.upsert(SetupProgressEntity("a.b", "token", true))
            assertEquals(mapOf("sign-up" to false, "token" to true), dao.observe("a.b").first().associate { it.stepId to it.done })
        }
}
