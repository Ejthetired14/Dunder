package com.agoria.app.ui.office.world

import com.agoria.app.data.AgentEntity
import com.agoria.app.data.ApprovalEntity
import com.agoria.app.data.BuildEntity
import com.agoria.app.data.ConnectorLogEntity
import com.agoria.app.data.ConnectorRequestEntity

/**
 * What the app knows an agent is doing right now. The sim turns this into a place to stand.
 * [place] is the room whose job matches the connector the agent used most recently.
 */
class AgentSignal(
    val status: String,
    val needsApproval: Boolean,
    val place: SpotKind?,
    val building: Boolean,
    val finishedBuild: Boolean,
    val detail: String,
)

private const val RECENT_LOG_MS = 20_000L
private const val WORKING_LOG_MS = 60_000L
private const val RECENT_BUILD_MS = 15L * 60_000L

private val DONE_BUILD = setOf("completed", "complete", "done", "failed", "error", "cancelled", "canceled", "ready", "success")

/** Which room a connector belongs to. Local files and the device are used at the desk. */
fun placeForConnector(connectorId: String): SpotKind? = when (connectorId) {
    "wikipedia", "hn", "search", "weather", "currency", "huggingface" -> SpotKind.LIBRARY
    "accounts", "http" -> SpotKind.WEB
    "agentmail", "resend", "slack", "discord", "telegram" -> SpotKind.MAIL
    "github", "vercel", "netlify", "cloudflare_workers", "supabase", "upstash", "linear", "notion" -> SpotKind.SERVER
    "paypal", "polar" -> SpotKind.FINANCE
    else -> null
}

private fun prettyConnector(id: String): String = when (id) {
    "hn" -> "Hacker News"
    "accounts" -> "Office Browser"
    "http" -> "HTTP"
    else -> id.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

fun buildSignals(
    agents: List<AgentEntity>,
    approvals: List<ApprovalEntity>,
    requests: List<ConnectorRequestEntity>,
    logs: List<ConnectorLogEntity>,
    builds: List<BuildEntity>,
    nowMs: Long,
): Map<String, AgentSignal> {
    val out = HashMap<String, AgentSignal>()
    val hour = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }.get(java.util.Calendar.HOUR_OF_DAY)
    for (a in agents) {
        val needs = a.status == "waiting_approval" ||
            approvals.any { it.agentId == a.id } ||
            requests.any { it.agentId == a.id }

        val lastLog = logs.filter { it.agentId == a.id }.maxByOrNull { it.createdAt }
        val age = if (lastLog == null) Long.MAX_VALUE else nowMs - lastLog.createdAt
        val logCounts = lastLog != null && (
            age < RECENT_LOG_MS || (a.status == "working" && age < WORKING_LOG_MS)
            )
        val place = if (logCounts) placeForConnector(lastLog!!.connectorId) else null
        val detail = if (logCounts) {
            val name = prettyConnector(lastLog!!.connectorId)
            val action = lastLog.action.replace('_', ' ')
            if (action.isBlank()) name else "$name, $action"
        } else {
            ""
        }

        val building = builds.any {
            it.agentId == a.id &&
                it.completedAt == null &&
                it.status.lowercase() !in DONE_BUILD &&
                nowMs - it.createdAt < RECENT_BUILD_MS
        }
        val finishedBuild = builds.any {
            it.agentId == a.id &&
                it.completedAt != null &&
                it.status.lowercase() in DONE_BUILD &&
                nowMs - it.completedAt!! < RECENT_BUILD_MS
        }

        // Check routine: if idle and routine matches current hour, set place
        var routinePlace: SpotKind? = null
        if (place == null && !building && !needs && a.routine.isNotBlank()) {
            try {
                val arr = org.json.JSONArray(a.routine)
                for (i in 0 until arr.length()) {
                    val entry = arr.getJSONObject(i)
                    val h = entry.getInt("hour")
                    val room = entry.getString("room")
                    if (h == hour) {
                        routinePlace = spotKindForRoom(room)
                        break
                    }
                }
            } catch (e: Exception) {
                // Invalid routine JSON - ignore
            }
        }
        val finalPlace = if (place != null) place else routinePlace

        out[a.id] = AgentSignal(a.status, needs, finalPlace, building, finishedBuild, detail)
    }
    return out
}

private fun spotKindForRoom(room: String): SpotKind? = when (room.lowercase()) {
    "library" -> SpotKind.LIBRARY
    "web" -> SpotKind.WEB
    "mail" -> SpotKind.MAIL
    "server" -> SpotKind.SERVER
    "workshop" -> SpotKind.WORKSHOP
    "finance" -> SpotKind.FINANCE
    "kitchen" -> SpotKind.KITCHEN
    "lounge" -> SpotKind.LOUNGE
    else -> null
}
