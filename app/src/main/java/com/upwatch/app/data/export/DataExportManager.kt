package com.upwatch.app.data.export

import android.content.Context
import android.net.Uri
import com.upwatch.app.data.local.dao.CheckResultDao
import com.upwatch.app.data.local.dao.GroupDao
import com.upwatch.app.data.local.dao.IncidentDao
import com.upwatch.app.data.local.dao.MonitorDao
import com.upwatch.app.data.local.entity.MonitorEntity
import com.upwatch.app.domain.logic.ExportCoverage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.Writer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Orkestrasi ekspor ke file SAF: membaca Room per monitor lalu menulis streaming (PRD §14.4). */
@Singleton
class DataExportManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val monitorDao: MonitorDao,
    private val groupDao: GroupDao,
    private val checkResultDao: CheckResultDao,
    private val incidentDao: IncidentDao,
) {
    /** Ringkasan cakupan ekspor (jumlah monitor, check, insiden) untuk kartu Cakupan Data. */
    suspend fun estimateCoverage(fromMillis: Long, toMillis: Long): ExportCoverage {
        val checks = runCatching { checkResultDao.countBetween(fromMillis, toMillis) }.getOrDefault(0)
        val monitors = runCatching { monitorDao.getAll().size }.getOrDefault(0)
        val incidents = runCatching {
            incidentDao.getSince(fromMillis).count { it.startedAt <= toMillis }
        }.getOrDefault(0)
        return ExportCoverage(monitorCount = monitors, checkCount = checks, incidentCount = incidents)
    }

    suspend fun export(uri: Uri, options: ExportOptions, versionName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: error("Tidak bisa membuka file tujuan")
                stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    if (options.json) writeJson(writer, options, versionName)
                    else writeCsv(writer, options)
                    writer.flush()
                }
            }
        }

    private suspend fun writeCsv(writer: Writer, options: ExportOptions) {
        ExportCsv.writeHeader(writer)
        for (monitor in monitorsById()) {
            val checks = checkResultDao.getSince(monitor.id, options.fromMillis)
            for (check in checks) {
                if (check.timestamp > options.toMillis) break
                ExportCsv.writeCheck(writer, monitor.name, check)
            }
        }
    }

    private suspend fun writeJson(writer: Writer, options: ExportOptions, versionName: String) {
        val stream = ExportJsonStream(writer)
        stream.begin(System.currentTimeMillis(), versionName, options)
        val monitors = monitorsById()
        if (options.includeConfig) {
            stream.writeGroups(groupDao.getAll())
            stream.writeMonitors(monitors)
        }
        if (options.includeChecks) {
            stream.beginChecks()
            for (monitor in monitors) {
                val checks = checkResultDao.getSince(monitor.id, options.fromMillis)
                for (check in checks) {
                    if (check.timestamp > options.toMillis) break
                    stream.writeCheck(monitor.name, check)
                }
            }
            stream.endChecks()
        }
        if (options.includeIncidents) {
            stream.beginIncidents()
            for (incident in incidentDao.getSince(options.fromMillis)) {
                if (incident.startedAt > options.toMillis) continue
                val name = monitors.firstOrNull { it.id == incident.monitorId }?.name ?: "Monitor #${incident.monitorId}"
                stream.writeIncident(name, incident)
            }
            stream.endIncidents()
        }
        stream.end()
    }

    private suspend fun monitorsById(): List<MonitorEntity> =
        monitorDao.getAll().sortedBy { it.id }
}
