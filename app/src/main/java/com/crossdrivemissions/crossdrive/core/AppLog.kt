package com.crossdrivemissions.crossdrive.core

import android.util.Log

/**
 * Structured error summary logger (Constitution §7).
 * Logs only domain, non-sensitive error code, and optional HTTP status — never user data, headers, or bodies.
 */
object AppLog {
    private const val TAG = "Crossdrive"

    fun summary(
        domain: String,
        code: String,
        statusCode: Int? = null,
    ): String =
        buildString {
            append("domain=")
            append(domain)
            append(" code=")
            append(code)
            if (statusCode != null) {
                append(" status=")
                append(statusCode)
            }
        }

    fun warn(
        domain: String,
        code: String,
        statusCode: Int? = null,
    ) {
        val line = summary(domain = domain, code = code, statusCode = statusCode)
        runCatching { Log.w(TAG, line) }
    }
}
