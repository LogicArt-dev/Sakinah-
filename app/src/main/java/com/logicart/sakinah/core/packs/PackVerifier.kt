package com.logicart.sakinah.core.packs

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

object PackVerifier {
    private const val BUFFER_SIZE = 64 * 1024

    fun sha256(file: File): String {
        if (!file.exists() || !file.isFile) return ""
        return file.inputStream().use { sha256(it) }
    }

    fun sha256(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE)
        var read = input.read(buffer)
        while (read >= 0) {
            if (read > 0) {
                digest.update(buffer, 0, read)
            }
            read = input.read(buffer)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifySha256(file: File, expectedSha256: String): Boolean {
        val expected = expectedSha256.trim().lowercase()
        if (expected.isEmpty()) return false
        val actual = sha256(file).lowercase()
        return actual == expected
    }
}
