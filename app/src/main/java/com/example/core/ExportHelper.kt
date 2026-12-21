package com.example.core

import android.content.Context
import android.content.Intent
import com.example.data.AuditLog
import com.example.data.PublicProfile
import com.example.data.VideoRoom
import org.json.JSONArray
import org.json.JSONObject

object ExportHelper {
    fun buildCsvReport(
        profiles: List<PublicProfile>,
        rooms: List<VideoRoom>,
        auditLogs: List<AuditLog>,
        conversationsCount: Int,
        backupsCount: Int,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("section,id,name_or_action,role_or_status,tier_or_severity,detail")
        profiles.forEach { p ->
            sb.appendLine("profile,${p.userId},${escape(p.displayName)},${p.role},${p.tier},online=${p.onlineStatus}")
        }
        rooms.forEach { r ->
            sb.appendLine("video_room,${r.id},${escape(r.roomName)},${r.status},${r.visibility},participants=${r.participantUids.size}")
        }
        auditLogs.forEach { l ->
            sb.appendLine("audit_log,${l.id},${escape(l.action)},${l.severity},${l.actorUid},${escape(l.detail)}")
        }
        sb.appendLine("summary,totals,metrics,conversations=$conversationsCount,backups=$backupsCount,profiles=${profiles.size}")
        return sb.toString()
    }

    fun buildJsonReport(
        profiles: List<PublicProfile>,
        rooms: List<VideoRoom>,
        auditLogs: List<AuditLog>,
        conversationsCount: Int,
        backupsCount: Int,
    ): String {
        val root = JSONObject()
        root.put("app", "Pulso")
        root.put("generatedAtEpochMs", System.currentTimeMillis())
        root.put(
            "summary",
            JSONObject()
                .put("profiles", profiles.size)
                .put("onlineProfiles", profiles.count { it.onlineStatus == "online" })
                .put("conversations", conversationsCount)
                .put("videoRooms", rooms.size)
                .put("backups", backupsCount)
                .put("auditEvents", auditLogs.size)
        )
        val tierCounts = JSONObject()
        listOf("FREE", "PLUS", "PRO").forEach { tier ->
            tierCounts.put(tier, profiles.count { it.tier == tier })
        }
        root.put("tierBreakdown", tierCounts)
        val logsArr = JSONArray()
        auditLogs.take(50).forEach { l ->
            logsArr.put(
                JSONObject()
                    .put("action", l.action)
                    .put("severity", l.severity)
                    .put("target", l.target)
                    .put("detail", l.detail)
            )
        }
        root.put("recentAuditLogs", logsArr)
        return root.toString(2)
    }

    fun shareText(context: Context, title: String, content: String, mimeType: String = "text/plain") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    private fun escape(raw: String): String {
        val clean = raw.replace("\"", "'").replace("\n", " ").replace(",", ";")
        return clean
    }
}
