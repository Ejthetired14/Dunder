package com.agoria.app.ui.office.world

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pure JVM tests for [HotspotDef.pageTag] — the label shown over each tappable map area. */
class HotspotPageTagTest {

    private fun hotspot(id: String, label: String, route: String) =
        HotspotDef(
            id = id,
            label = label,
            blurb = "blurb for $label",
            route = route,
            x0 = 0, y0 = 0, x1 = 100, y1 = 100,
            ax = 0, ay = 0,
        )

    @Test
    fun deskMapsToApprovals() {
        assertEquals("APPROVALS", hotspot("desk", "YOUR DESK", "desk").pageTag())
    }

    @Test
    fun boardMapsToDirectory() {
        assertEquals("DIRECTORY", hotspot("board", "NOTICE BOARD", "home").pageTag())
    }

    @Test
    fun libraryMapsToDiary() {
        assertEquals("DIARY", hotspot("library", "LIBRARY", "diary").pageTag())
    }

    @Test
    fun warRoomMapsToProject() {
        assertEquals("PROJECT", hotspot("war_room", "WAR ROOM", "project").pageTag())
    }

    @Test
    fun workshopMapsToProject() {
        assertEquals("PROJECT", hotspot("workshop", "WORKSHOP", "project").pageTag())
    }

    @Test
    fun webRoomMapsToBrowsers() {
        assertEquals("BROWSERS", hotspot("web", "WEB ROOM", "browsers").pageTag())
    }

    @Test
    fun mailMapsToConnect() {
        assertEquals("CONNECT", hotspot("comms", "MAIL", "connectors").pageTag())
    }

    @Test
    fun serverMapsToConnect() {
        assertEquals("CONNECT", hotspot("server", "SERVER ROOM", "connectors").pageTag())
    }

    @Test
    fun financeMapsToSettings() {
        assertEquals("SETTINGS", hotspot("finance", "FINANCE", "settings").pageTag())
    }

    @Test
    fun unknownRouteFallsBackToLabel() {
        assertEquals("CUSTOM", hotspot("custom", "CUSTOM", "unknown_route").pageTag())
    }
}
