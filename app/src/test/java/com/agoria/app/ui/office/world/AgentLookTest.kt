package com.agoria.app.ui.office.world

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentLookTest {
    @Test
    fun encodeThenParseGivesTheSameLook() {
        val look = AgentLook(3, 6, 11, 5, 15, 7, 2, 7, 3, 2, 1)
        assertEquals(look, AgentLook.parse(look.encode()))
    }

    @Test
    fun parseRejectsEmptyAndMalformedText() {
        assertNull(AgentLook.parse(""))
        assertNull(AgentLook.parse("1.2.3"))
        assertNull(AgentLook.parse("a.b.c.d.e.f.g.h.i.j.k"))
    }

    @Test
    fun parseClampsOutOfRangeNumbers() {
        val look = AgentLook.parse("99.99.99.99.99.99.99.99.99.99.99")
        assertNotNull(look)
        assertEquals(AgentLook.SKIN.size - 1, look!!.skin)
        assertEquals(AgentLook.HAIR_STYLES.size - 1, look.hairStyle)
        assertEquals(AgentLook.TOP_STYLES.size - 1, look.top)
        assertEquals(AgentLook.GLASSES_STYLES.size - 1, look.glasses)
    }

    @Test
    fun everyClassicPresetIsValid() {
        for (i in 0..7) {
            val look = AgentLook.preset(i)
            assertEquals(look, AgentLook.parse(look.encode()))
        }
        assertEquals(AgentLook.preset(0), AgentLook.preset(-5))
        assertEquals(AgentLook.preset(7), AgentLook.preset(40))
    }

    @Test
    fun randomLooksStayInRange() {
        val rng = Random(7)
        repeat(500) {
            val look = AgentLook.random(rng)
            assertEquals(look, AgentLook.parse(look.encode()))
            assertTrue(look.hairStyle in 0 until AgentLook.HAIR_STYLES.size)
        }
    }

    @Test
    fun dressReplacesBottoms() {
        assertTrue(AgentLook(top = AgentLook.DRESS).isDress)
        assertTrue(!AgentLook(top = 2).isDress)
    }
}
