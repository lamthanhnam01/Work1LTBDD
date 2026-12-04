package com.example.mindjar.core.data

import java.security.MessageDigest

internal fun accountStorageName(baseName: String, accountId: String?): String {
    if (accountId == null) return baseName
    val digest = MessageDigest.getInstance("SHA-256").digest(accountId.toByteArray(Charsets.UTF_8))
    return baseName + "_" + digest.joinToString("") { "%02x".format(it) }
}
