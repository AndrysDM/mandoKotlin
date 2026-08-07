package com.mando.server.auth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

class AuthManager(pinCode: String = "") {
    private val enabled = pinCode.isNotEmpty()
    private val pin = pinCode
    private val challenges = ConcurrentHashMap<String, String>()
    private val random = SecureRandom()

    val isEnabled: Boolean get() = enabled

    fun createChallenge(clientId: String): String {
        val bytes = ByteArray(8)
        random.nextBytes(bytes)
        val challenge = bytes.joinToString("") { "%02x".format(it) }
        challenges[clientId] = challenge
        return challenge
    }

    fun verify(clientId: String, responseHash: String): Boolean {
        if (!enabled) return true
        val challenge = challenges.remove(clientId) ?: return false
        val expected = sha256Hex(challenge + pin).take(16)
        return MessageDigest.isEqual(expected.toByteArray(), responseHash.toByteArray())
    }

    fun cleanup(clientId: String) {
        challenges.remove(clientId)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
