package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AgentType
import com.example.data.JarvisDatabase
import com.example.data.MessageEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JarvisRobolectricTest {

    private lateinit var db: JarvisDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, JarvisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `conversation history persists separately across all three AI agents`() = runTest {
        val dao = db.messageDao()
        dao.insert(MessageEntity(agentId = AgentType.VOICE.id, isUser = true, text = "नमस्ते", timestampMs = 1L))
        dao.insert(MessageEntity(agentId = AgentType.CONTROL.id, isUser = true, text = "Open Camera", timestampMs = 2L))
        dao.insert(MessageEntity(agentId = AgentType.SMART.id, isUser = true, text = "Write Kotlin", timestampMs = 3L))

        assertEquals(3, dao.observeTotalCount().first())
        assertEquals(1, dao.observeByAgent(AgentType.VOICE.id).first().size)
        assertEquals(1, dao.observeByAgent(AgentType.CONTROL.id).first().size)
        assertEquals(1, dao.observeByAgent(AgentType.SMART.id).first().size)

        dao.clearAgent(AgentType.CONTROL.id)
        assertEquals(2, dao.observeTotalCount().first())
        assertEquals(0, dao.observeByAgent(AgentType.CONTROL.id).first().size)

        dao.clearAll()
        assertEquals(0, dao.observeTotalCount().first())
    }

    @Test
    fun `app label matches Jarvis AI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Jarvis AI", context.getString(R.string.app_name))
    }
}
