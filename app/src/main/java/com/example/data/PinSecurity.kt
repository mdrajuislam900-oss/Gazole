package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom

object PinSecurity {
    private val secureRandom = SecureRandom()

    fun generateSalt(byteLength: Int = 16): String {
        val bytes = ByteArray(byteLength)
        secureRandom.nextBytes(bytes)
        return bytes.toHexString()
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val saltedInput = "$salt:$pin".toByteArray(Charsets.UTF_8)
        val hashBytes = digest.digest(saltedInput)
        return hashBytes.toHexString()
    }

    fun verifyPin(pin: String, salt: String, expectedHashHex: String): Boolean {
        if (salt.isBlank() || expectedHashHex.isBlank()) return false
        val actualHash = hashPin(pin, salt).toByteArray(Charsets.UTF_8)
        val expectedHash = expectedHashHex.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actualHash, expectedHash)
    }

    private fun ByteArray.toHexString(): String = joinToString(separator = "") { byte ->
        "%02x".format(byte)
    }
}
