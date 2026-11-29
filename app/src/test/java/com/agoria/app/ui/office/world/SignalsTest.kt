package com.agoria.app.ui.office.world

import com.agoria.app.data.AgentEntity
import com.agoria.app.data.ApprovalEntity
import com.agoria.app.data.BuildEntity
import com.agoria.app.data.ConnectorLogEntity
import com.agoria.app.data.ConnectorRequestEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure JVM tests for [buildSignals] and [AgentSignal]. */
class SignalsTest {

    private const val NOW = 1_000_000_000_000L

    private fun agent(id: String, status: String = "idle") = AgentEntity(
        id = id, name = "Agent $id", role = "tester", persona = "p", goal = "g",
        avatarIndex = 0, status = status, autonomy = true, memory = "",
        lastTickAt = 0, failureCount = 0, lastError = null,
        createdAt = 0, updatedAt = 0,
    )

    private fun approval(id: String, agentId: String, status: String = "pending") = ApprovalEntity(
        id = id, agentId = agentId, type = "build_project", title = "Build", summary = "s",
        details = "d", risk = "low", status = status, createdAt = 0, decidedAt = null, result = null,
    )

    private fun request(id: String, agentId: String, connectorId: String = "github",
                        status: String = "pending") = ConnectorRequestEntity(
        id = id, agentId = agentId, connectorId = connectorId, reason = "r", scopes = "s",
        status = status, createdAt = 0, decidedAt = null,
    )

    private fun log(id: String, agentId: String, connectorId: String, createdAt: Long,
                    action: String = "run") = ConnectorLogEntity(
        id = id, connectorId = connectorId, agentId = agentId, action = action,
        status = "ok", summary = "s", createdAt = createdAt,
    )

    private fun build(id: String, agentId: String, status: String = "building",
                      completedAt: Long? = null, createdAt: Long = 0) = BuildEntity(
        id = id, agentId = agentId, name = "Build", description = "d", fileCount = 1,
        zipPath = "z", status = status, createdAt = createdAt, completedAt = completedAt,
    )

    @Test
    fun agentWithNoActivityHasNoNeeds() {
        val signals = buildSignals(
            agents = listOf(agent("a1")),
            approvals = emptyList(), requests = emptyList(),
            logs = emptyList(), builds = emptyList(), nowMs = NOW,
        )
        val s = signals["a1"]
        assertEquals("idle", s!!.status)
        assertFalse(s.needsApproval)
        assertNull(s.place)
        assertFalse(s.building)
        assertEquals("", s.detail)
    }

    @Test
    fun agentWaitingForApprovalNeedsApproval() {
        val signals = buildSignals(
            agents = listOf(agent("a1", "waiting_approval")),
            approvals = emptyList(), requests = emptyList(), logs = emptyList(),
            builds = emptyList(), nowMs = NOW,
        )
        assertTrue(signals["a1"]!!.needsApproval)
    }

    @Test
    fun pendingApprovalMakesNeedsTrue() {
        val signals = buildSignals(
            agents = listOf(agent("a1")),
            approvals = listOf(approval("ap1", "a1")),
            requests = emptyList(), logs = emptyList(), builds = emptyList(),
            nowMs = NOW,
        )
        assertTrue(signals["a1"]!!.needsApproval)
    }

    @Test
    fun pendingConnectorRequestMakesNeedsTrue() {
        val signals = buildSignals(
            agents = listOf(agent("a1")),
            approvals = emptyList(),
            requests = listOf(request("r1", "a1")),
            logs = emptyList(), builds = emptyList(), nowMs = NOW,
        )
        assertTrue(signals["a1"]!!.needsApproval)
    }

    @Test
    fun recentLogSetsPlaceAndDetail() {
        val signals = buildSignals(
            agents = listOf(agent("a1")),
            approvals = emptyList(), requests = emptyList(),
            logs = listOf(log("l1", "a1", "github", NOW - 10_000)),
            builds = emptyList(), nowMs = NOW,
        )
        val s = signals["a1"]!!
        assertEquals(SpotKind.SERVER, s.place)
        assertEquals("Github, run", s.detail)
    }

    @Test
    fun oldLogDoesNotSetPlace() {
        val signals = buildSignals(
            agents = listOf(agent("a1")),
            approvals = emptyList(), requests = emptyList(),
            logs = listOf(log("l1", "a1", "github", NOW - 30_000)),
            builds = emptyList(), nowMs = NOW,
        )
        val s = signals["a1"]!!
        assertNull(s.place)
        assertEquals("", s.detail)
    }

    @Test
    fun workingAgentWithRecentLogGetsPlace() {
        val signals = buildSignals(
            agents = listOf(agent("a1", "working")),
            approvals = emptyList(), requests = emptyList(),
            logs = listOf(log("l1", "a1", "http", NOW - 30_000)),
            builds = emptyList(), nowMs = NOW,
        )
        val s = signals["a1"]!!
        assertEquals(SpotKind.WEB, s.place)
        assertEquals("HTTP, run", s.detail)
    }

    @Test
    fun recentIncompleteBuildMeansBuilding() {
        val signals = buildSignals(
            agents = listOf(agent("a1")),
            approvals = emptyList(), requests = emptyList(), logs = emptyList(),
            builds = listOf(build("b1", "a1", "building", completedAt = null, createdAt = NOW - 100_000)),
            nowMs = NOW,
        )
        assertTrue(signals["a1"]!!.building)
    }

    @Test
    fun completedBuildIsNotBuilding() {
        val signals = buildSignals(
            agents = listOf(agent("a1")),
            approvals = emptyList(), requests = emptyList(), logs = emptyList(),
            builds = listOf(build("b1", "a1", "completed", completedAt = NOW - 50_000, createdAt = NOW - 100_000)),
            nowMs = NOW,
        )
        assertFalse(signals["a1"]!!.building)
    }

    @Test
    fun oldIncompleteBuildIsNotBuilding() {
        val signals = buildSignals(
            agents = listOf(agent("a1")),
            approvals = emptyList(), requests = emptyList(), logs = emptyList(),
            builds = listOf(build("b1", "a1", "building", completedAt = null, createdAt = NOW - 1_000_000)),
            nowMs = NOW,
        )
        assertFalse(signals["a1"]!!.building)
    }

    @Test
    fun multipleAgentsReturnSeparateSignals() {
        val signals = buildSignals(
            agents = listOf(agent("a1"), agent("a2")),
            approvals = listOf(approval("ap1", "a1")),
            requests = emptyList(),
            logs = listOf(log("l1", "a2", "github", NOW - 10_000)),
            builds = emptyList(), nowMs = NOW,
        )
        assertEquals(2, signals.size)
        assertTrue(signals["a1"]!!.needsApproval)
        assertNull(signals["a1"].place)
        assertEquals(SpotKind.SERVER, signals["a2"]!!.place)
        assertFalse(signals["a2"].needsApproval)
    }
}
