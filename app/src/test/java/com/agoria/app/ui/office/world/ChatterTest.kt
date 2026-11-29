package com.agoria.app.ui.office.world

import com.agoria.app.core.AgentPolicy
import com.agoria.app.data.AgentEntity
import com.agoria.app.data.DiaryEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure JVM tests for [parseChatter] (agent-to-agent `say` lines stored as diary entries). */
class ChatterTest {

    private fun agent(id: String, name: String) = AgentEntity(
        id = id,
        name = name,
        role = "tester",
        persona = "p",
        goal = "g",
        avatarIndex = 0,
        status = "idle",
        autonomy = true,
        memory = "",
        lastTickAt = 0L,
        failureCount = 0,
        lastError = null,
        createdAt = 0L,
        updatedAt = 0L,
    )

    private fun diary(agentId: String, content: String, at: Long, kind: String = "say") =
        DiaryEntryEntity(
            id = "d$at",
            agentId = agentId,
            kind = kind,
            content = content,
            importance = 1,
            pinned = false,
            createdAt = at,
        )

    private val ada = agent("a1", "Ada")
    private val bob = agent("a2", "Bob")
    private val agents = listOf(ada, bob)

    @Test
    fun parsesAValidSayLine() {
        val lines = parseChatter(listOf(diary("a1", "To Bob: hello there", 100L)), agents)
        assertEquals(1, lines.size)
        val l = lines[0]
        assertEquals("a1", l.speakerId)
        assertEquals("Ada", l.speakerName)
        assertEquals("a2", l.listenerId)
        assertEquals("Bob", l.listenerName)
        assertEquals("hello there", l.text)
        assertEquals(100L, l.at)
        assertEquals("a1-100", l.id)
    }

    @Test
    fun ignoresEntriesThatAreNotSay() {
        val lines = parseChatter(listOf(diary("a1", "To Bob: hi", 100L, kind = "note")), agents)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun ignoresTextThatDoesNotMatchTheFormat() {
        val lines = parseChatter(listOf(diary("a1", "Hello Bob", 100L)), agents)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun ignoresNamesLongerThanFortyCharacters() {
        val longName = "x".repeat(41)
        val lines = parseChatter(listOf(diary("a1", "To $longName: hi", 100L)), agents)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun ignoresUnknownListener() {
        val lines = parseChatter(listOf(diary("a1", "To Zed: hi", 100L)), agents)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun ignoresUnknownSpeaker() {
        val lines = parseChatter(listOf(diary("ghost", "To Bob: hi", 100L)), agents)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun listenerNameIsMatchedIgnoringCase() {
        val lines = parseChatter(listOf(diary("a1", "To bob: hi", 100L)), agents)
        assertEquals(1, lines.size)
        assertEquals("Bob", lines[0].listenerName)
    }

    @Test
    fun anAgentCannotTalkToItself() {
        val lines = parseChatter(listOf(diary("a1", "To Ada: hi", 100L)), agents)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun newestLineComesFirst() {
        val lines = parseChatter(
            listOf(
                diary("a1", "To Bob: first", 100L),
                diary("a2", "To Ada: third", 300L),
                diary("a1", "To Bob: second", 200L),
            ),
            agents,
        )
        assertEquals(listOf("third", "second", "first"), lines.map { it.text })
    }

    @Test
    fun multiLineTextIsKeptAndTrimmed() {
        val lines = parseChatter(listOf(diary("a1", "  To Bob: line one\nline two  ", 100L)), agents)
        assertEquals(1, lines.size)
        assertEquals("line one\nline two", lines[0].text)
    }

    @Test
    fun sayLineRoundTripsThroughParseChatter() {
        val stored = AgentPolicy.sayLine("Bob", "  hello  ")
        assertEquals("To Bob: hello", stored)
        val lines = parseChatter(listOf(diary("a1", stored, 100L)), agents)
        assertEquals("hello", lines.single().text)
    }

    @Test
    fun sayLineCapsTheTextAtFourHundredCharacters() {
        val stored = AgentPolicy.sayLine("Bob", "a".repeat(500))
        assertEquals(400, stored.length - "To Bob: ".length)
    }
}
