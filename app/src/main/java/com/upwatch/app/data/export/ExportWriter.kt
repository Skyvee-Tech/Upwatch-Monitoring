package com.upwatch.app.data.export

import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.GroupEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.data.local.entity.MonitorEntity
import com.upwatch.app.domain.logic.MiniJson
import java.time.Instant
import java.time.format.DateTimeFormatter

/** Pilihan ekspor dari modal Ekspor Data (PRD §14.4). */
data class ExportOptions(
    val json: Boolean = true,
    val includeChecks: Boolean = true,
    val includeConfig: Boolean = true,
    val includeIncidents: Boolean = true,
    val fromMillis: Long,
    val toMillis: Long,
)

/** Penulis CSV riwayat check (streaming baris per baris). Header sesuai PRD §14.4. */
object ExportCsv {
    const val HEADER = "monitor,timestamp_iso8601,sukses,status_code,response_ms,error_type"

    fun writeHeader(out: Appendable) {
        out.append(HEADER).append('\n')
    }

    fun writeCheck(out: Appendable, monitorName: String, check: CheckResultEntity) {
        out.append(escape(monitorName)).append(',')
            .append(isoTimestamp(check.timestamp)).append(',')
            .append(if (check.isSuccess) "true" else "false").append(',')
            .append(check.statusCode?.toString().orEmpty()).append(',')
            .append(check.responseTimeMs?.toString().orEmpty()).append(',')
            .append(escape(check.errorType.orEmpty())).append('\n')
    }

    /** Escape field CSV RFC 4180: kutip kalau ada koma/kutip/newline. */
    fun escape(field: String): String =
        if (field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + field.replace("\"", "\"\"") + "\""
        } else {
            field
        }

    fun isoTimestamp(millis: Long): String = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(millis))
}

/**
 * Penulis JSON streaming: konfigurasi (grup+monitor) ditulis sekali, lalu check dan insiden
 * ditulis satu per satu supaya data besar tidak dimuat seluruhnya ke memori (PRD §14.4).
 * Rahasia (token Telegram, header webhook) tidak pernah ikut karena tidak diambil dari Settings.
 */
class ExportJsonStream(private val out: Appendable) {
    private var checksFirst = true
    private var incidentsFirst = true

    fun begin(exportedAtMillis: Long, versionName: String, options: ExportOptions) {
        out.append("{\"app\":{\"name\":\"UpWatch\",\"version\":${MiniJson.quote(versionName)}},")
        out.append("\"exportedAt\":${MiniJson.quote(iso(exportedAtMillis))},")
        out.append("\"from\":${MiniJson.quote(iso(options.fromMillis))},")
        out.append("\"to\":${MiniJson.quote(iso(options.toMillis))},")
        out.append("\"options\":{\"checks\":${options.includeChecks},\"config\":${options.includeConfig},\"incidents\":${options.includeIncidents}}")
    }

    fun writeGroups(groups: List<GroupEntity>) {
        out.append(",\"groups\":[")
        groups.forEachIndexed { index, group ->
            if (index > 0) out.append(',')
            out.append("{\"id\":${group.id},\"name\":${MiniJson.quote(group.name)},\"iconKey\":${MiniJson.quote(group.iconKey)},")
            out.append("\"sortOrder\":${group.sortOrder},\"isDefault\":${group.isDefault}}")
        }
        out.append(']')
    }

    fun writeMonitors(monitors: List<MonitorEntity>) {
        out.append(",\"monitors\":[")
        monitors.forEachIndexed { index, m ->
            if (index > 0) out.append(',')
            out.append('{')
            out.append("\"id\":${m.id},\"name\":${MiniJson.quote(m.name)},\"type\":${MiniJson.quote(m.type)},")
            out.append("\"deviceKind\":${MiniJson.quote(m.deviceKind)},\"groupId\":${m.groupId ?: "null"},")
            out.append("\"target\":${MiniJson.quote(m.target)},\"httpMethod\":${MiniJson.quote(m.httpMethod)},")
            out.append("\"intervalMinutes\":${m.intervalMinutes},\"timeoutMs\":${m.timeoutMs},")
            out.append("\"expectedStatusMin\":${m.expectedStatusMin},\"expectedStatusMax\":${m.expectedStatusMax},")
            out.append("\"keyword\":${m.keyword?.let { MiniJson.quote(it) } ?: "null"},")
            out.append("\"slowThresholdMs\":${m.slowThresholdMs},\"failureThreshold\":${m.failureThreshold},")
            out.append("\"ignoreSslErrors\":${m.ignoreSslErrors},\"checkSsl\":${m.checkSsl},\"sslWarnDays\":${m.sslWarnDays},")
            out.append("\"sslNotAfter\":${m.sslNotAfter?.let { MiniJson.quote(iso(it)) } ?: "null"},")
            out.append("\"sslIssuer\":${m.sslIssuer?.let { MiniJson.quote(it) } ?: "null"},")
            out.append("\"isActive\":${m.isActive},\"currentStatus\":${MiniJson.quote(m.currentStatus)},")
            out.append("\"lastCheckedAt\":${m.lastCheckedAt?.let { MiniJson.quote(iso(it)) } ?: "null"},")
            out.append("\"lastResponseTimeMs\":${m.lastResponseTimeMs ?: "null"},")
            out.append("\"createdAt\":${MiniJson.quote(iso(m.createdAt))}")
            out.append('}')
        }
        out.append(']')
    }

    /** Panggil sebelum menulis check pertama; array `checks` otomatis dibuka. */
    fun beginChecks() {
        out.append(",\"checks\":[")
        checksFirst = true
    }

    fun writeCheck(monitorName: String, check: CheckResultEntity) {
        if (!checksFirst) out.append(',')
        checksFirst = false
        out.append("{\"monitor\":${MiniJson.quote(monitorName)},\"monitorId\":${check.monitorId},")
        out.append("\"timestamp\":${MiniJson.quote(iso(check.timestamp))},\"success\":${check.isSuccess},")
        out.append("\"statusCode\":${check.statusCode ?: "null"},\"responseTimeMs\":${check.responseTimeMs ?: "null"},")
        out.append("\"errorType\":${check.errorType?.let { MiniJson.quote(it) } ?: "null"},")
        out.append("\"attempts\":${check.attempts}}")
    }

    fun endChecks() {
        out.append(']')
    }

    /** Panggil sebelum menulis insiden pertama; array `incidents` otomatis dibuka. */
    fun beginIncidents() {
        out.append(",\"incidents\":[")
        incidentsFirst = true
    }

    fun writeIncident(monitorName: String, incident: IncidentEntity) {
        if (!incidentsFirst) out.append(',')
        incidentsFirst = false
        out.append("{\"monitor\":${MiniJson.quote(monitorName)},\"monitorId\":${incident.monitorId},")
        out.append("\"startedAt\":${MiniJson.quote(iso(incident.startedAt))},")
        out.append("\"endedAt\":${incident.endedAt?.let { MiniJson.quote(iso(it)) } ?: "null"},")
        out.append("\"durationMs\":${incident.endedAt?.let { it - incident.startedAt } ?: "null"},")
        out.append("\"reason\":${MiniJson.quote(incident.reason)}}")
    }

    fun endIncidents() {
        out.append(']')
    }

    fun end() {
        out.append('}')
    }

    private fun iso(millis: Long): String = ExportCsv.isoTimestamp(millis)
}
