package com.upwatch.app.data.local.mapper

import com.upwatch.app.data.local.entity.AlertEventEntity
import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.GroupEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.data.local.entity.MonitorEntity
import com.upwatch.app.domain.model.AlertEvent
import com.upwatch.app.domain.model.AlertType
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.DeviceKind
import com.upwatch.app.domain.model.Group
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.Incident
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType

/** Konversi Entity Room <-> model domain. Nilai string DB yang nggak dikenal fallback aman, bukan crash. */

private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default

fun MonitorEntity.toDomain(): Monitor = Monitor(
    id = id,
    name = name,
    type = enumOrDefault(type, MonitorType.HTTP),
    target = target,
    httpMethod = enumOrDefault(httpMethod, HttpMethod.GET),
    intervalMinutes = intervalMinutes,
    intervalSeconds = intervalSeconds.takeIf { it > 0 } ?: (intervalMinutes.coerceAtLeast(1) * 60),
    timeoutMs = timeoutMs,
    expectedStatusMin = expectedStatusMin,
    expectedStatusMax = expectedStatusMax,
    keyword = keyword,
    slowThresholdMs = slowThresholdMs,
    failureThreshold = failureThreshold,
    ignoreSslErrors = ignoreSslErrors,
    isActive = isActive,
    currentStatus = enumOrDefault(currentStatus, MonitorStatus.UNKNOWN),
    consecutiveFailures = consecutiveFailures,
    lastCheckedAt = lastCheckedAt,
    lastStatusChangeAt = lastStatusChangeAt,
    lastResponseTimeMs = lastResponseTimeMs,
    sortOrder = sortOrder,
    createdAt = createdAt,
    deviceKind = enumOrDefault(deviceKind, DeviceKind.WEBSITE_API),
    groupId = groupId,
    checkSsl = checkSsl,
    sslWarnDays = sslWarnDays,
    sslNotAfter = sslNotAfter,
    sslIssuer = sslIssuer,
    sslCheckedAt = sslCheckedAt,
    sslProtocol = sslProtocol,
    customIconPath = customIconPath,
)

fun Monitor.toEntity(): MonitorEntity = MonitorEntity(
    id = id,
    name = name,
    type = type.name,
    target = target,
    httpMethod = httpMethod.name,
    intervalMinutes = intervalMinutes,
    intervalSeconds = intervalSeconds.takeIf { it > 0 } ?: (intervalMinutes.coerceAtLeast(1) * 60),
    timeoutMs = timeoutMs,
    expectedStatusMin = expectedStatusMin,
    expectedStatusMax = expectedStatusMax,
    keyword = keyword,
    slowThresholdMs = slowThresholdMs,
    failureThreshold = failureThreshold,
    ignoreSslErrors = ignoreSslErrors,
    isActive = isActive,
    currentStatus = currentStatus.name,
    consecutiveFailures = consecutiveFailures,
    lastCheckedAt = lastCheckedAt,
    lastStatusChangeAt = lastStatusChangeAt,
    lastResponseTimeMs = lastResponseTimeMs,
    sortOrder = sortOrder,
    createdAt = createdAt,
    deviceKind = deviceKind.name,
    groupId = groupId,
    checkSsl = checkSsl,
    sslWarnDays = sslWarnDays,
    sslNotAfter = sslNotAfter,
    sslIssuer = sslIssuer,
    sslCheckedAt = sslCheckedAt,
    sslProtocol = sslProtocol,
    customIconPath = customIconPath,
)

fun GroupEntity.toDomain(): Group = Group(
    id = id,
    name = name,
    iconKey = iconKey,
    sortOrder = sortOrder,
    isDefault = isDefault,
)

fun Group.toEntity(): GroupEntity = GroupEntity(
    id = id,
    name = name,
    iconKey = iconKey,
    sortOrder = sortOrder,
    isDefault = isDefault,
)

fun AlertEventEntity.toDomain(): AlertEvent = AlertEvent(
    id = id,
    monitorId = monitorId,
    monitorName = monitorName,
    type = enumOrDefault(type, AlertType.DOWN),
    title = title,
    message = message,
    timestamp = timestamp,
    isRead = isRead,
)

fun AlertEvent.toEntity(): AlertEventEntity = AlertEventEntity(
    id = id,
    monitorId = monitorId,
    monitorName = monitorName,
    type = type.name,
    title = title,
    message = message,
    timestamp = timestamp,
    isRead = isRead,
)

fun CheckResultEntity.toDomain(): CheckResult = CheckResult(
    timestamp = timestamp,
    isSuccess = isSuccess,
    statusCode = statusCode,
    responseTimeMs = responseTimeMs,
    errorType = errorType?.let { name -> enumValues<CheckErrorType>().firstOrNull { it.name == name } },
    errorMessage = errorMessage,
    attempts = attempts,
)

fun CheckResult.toEntity(monitorId: Long): CheckResultEntity = CheckResultEntity(
    monitorId = monitorId,
    timestamp = timestamp,
    isSuccess = isSuccess,
    statusCode = statusCode,
    responseTimeMs = responseTimeMs,
    errorType = errorType?.name,
    errorMessage = errorMessage,
    attempts = attempts,
)

fun IncidentEntity.toDomain(): Incident = Incident(
    id = id,
    monitorId = monitorId,
    startedAt = startedAt,
    endedAt = endedAt,
    reason = reason,
)

fun Incident.toEntity(): IncidentEntity = IncidentEntity(
    id = id,
    monitorId = monitorId,
    startedAt = startedAt,
    endedAt = endedAt,
    reason = reason,
)
