package com.example.mysmsapp.data.util

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import kotlin.math.abs

object ThreadIdUtil {
    fun normalizePhoneNumber(raw: String): String {
        val trimmed = raw.trim()
        val normalized = buildString(trimmed.length) {
            for (ch in trimmed) {
                if (ch == '+' || ch.isDigit()) append(ch)
            }
        }
        return normalized
    }

    fun recipientsKey(recipients: List<String>): String {
        val normalized = recipients
            .map { normalizePhoneNumber(it) }
            .filter { it.isNotEmpty() }
            .sorted()
        return normalized.joinToString(",")
    }

    fun generateThreadId(key: String): Long {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(StandardCharsets.UTF_8))
        val buffer = ByteBuffer.wrap(digest, 0, 8).order(ByteOrder.BIG_ENDIAN)
        val value = buffer.long
        return if (value == Long.MIN_VALUE) 0L else abs(value)
    }
}


