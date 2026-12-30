package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.ScriptDao
import com.example.data.local.ScriptEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScriptDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: ScriptDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.scriptDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun testInsertAndCount() = runBlocking {
        assertEquals(0, dao.getScriptsCount())

        val script = ScriptEntity(
            name = "Test Script",
            content = "echo hello",
            requiresRoot = false,
            runOnBoot = false
        )
        val id = dao.insertScript(script)
        assertTrue(id > 0)
        assertEquals(1, dao.getScriptsCount())

        val retrieved = dao.getScriptById(id)
        assertNotNull(retrieved)
        assertEquals("Test Script", retrieved?.name)
    }

    @Test
    fun testDeduplicateScripts() = runBlocking {
        val s1 = ScriptEntity(name = "Dup", content = "echo 1", requiresRoot = false, runOnBoot = false)
        val s2 = ScriptEntity(name = "Dup", content = "echo 1", requiresRoot = false, runOnBoot = false)
        val s3 = ScriptEntity(name = "Unique", content = "echo 2", requiresRoot = false, runOnBoot = false)

        dao.insertScript(s1)
        dao.insertScript(s2)
        dao.insertScript(s3)

        assertEquals(3, dao.getScriptsCount())

        val deleted = dao.deduplicateScripts()
        assertEquals(1, deleted)
        assertEquals(2, dao.getScriptsCount())
    }
}
