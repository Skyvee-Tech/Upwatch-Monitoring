package com.upwatch.app.domain.model

/** Penyebab kegagalan check sesuai PRD §6 dan §8.2. */
enum class CheckErrorType { TIMEOUT, DNS, CONNECTION, SSL, HTTP_STATUS, KEYWORD, UNKNOWN }
