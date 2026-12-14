package com.eliyschool.p2p

import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * End-to-end encryption engine for ELIYSCHOOL IPv4 P2P Study Groups:
 * - Room-code authenticated ephemeral ECDH (secp256r1 / P-256) key exchange
 * - HMAC-SHA256 handshake verification (rejects intruders without the shared room code)
 * - AES-256-GCM authenticated encryption with per-message random 96-bit IV + sequence AAD
 */
class PeerCryptoEngine(private val roomCode: String) {

    private val random = SecureRandom()
    private val authKeyBytes: ByteArray = deriveAuthKey(roomCode)
    private val localKeyPair: KeyPair = generateEphemeralEcKeyPair()

    @Volatile
    private var sessionAesKey: SecretKey? = null

    @Volatile
    var safetyFingerprint: String = ""
        private set

    private var sendSeq: Long = 1L
    private var highestRecvSeq: Long = 0L

    fun localPublicKeyBase64(): String {
        return b64Encode(localKeyPair.public.encoded)
    }

    fun signHandshake(peerId: String): String {
        val payload = (peerId + "|" + localPublicKeyBase64()).toByteArray(StandardCharsets.UTF_8)
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(authKeyBytes, "HmacSHA256"))
        val tag = mac.doFinal(payload)
        return b64Encode(tag)
    }

    fun verifyAndEstablishSession(
        remotePeerId: String,
        localPeerId: String,
        remotePubKeyBase64: String,
        remoteHmacBase64: String
    ): Boolean {
        return try {
            val expectedPayload = (remotePeerId + "|" + remotePubKeyBase64).toByteArray(StandardCharsets.UTF_8)
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(authKeyBytes, "HmacSHA256"))
            val expectedTag = mac.doFinal(expectedPayload)
            val actualTag = b64Decode(remoteHmacBase64)

            if (!MessageDigest.isEqual(expectedTag, actualTag)) {
                return false
            }

            val pubBytes = b64Decode(remotePubKeyBase64)
            val remotePubKey: PublicKey = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(pubBytes))

            val keyAgreement = KeyAgreement.getInstance("ECDH")
            keyAgreement.init(localKeyPair.private)
            keyAgreement.doPhase(remotePubKey, true)
            val sharedSecret = keyAgreement.generateSecret()

            // Bind session key to ECDH shared secret, room code, and canonical peer ordering
            val sortedPeers = listOf(localPeerId, remotePeerId).sorted().joinToString(":")
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(sharedSecret)
            digest.update(roomCode.trim().uppercase().toByteArray(StandardCharsets.UTF_8))
            digest.update(sortedPeers.toByteArray(StandardCharsets.UTF_8))
            val derivedKeyBytes = digest.digest()

            sessionAesKey = SecretKeySpec(derivedKeyBytes, "AES")
            val fpDigest = MessageDigest.getInstance("SHA-256").digest(derivedKeyBytes)
            safetyFingerprint = fpDigest.take(4).joinToString("") { "%02X".format(it) }
            true
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun encryptFrame(plaintext: String): String {
        val key = sessionAesKey ?: throw IllegalStateException("Session key not established")
        val seq = sendSeq++
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val aad = ByteBuffer.allocate(8).putLong(seq).array()

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD(aad)
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))

        val ivB64 = b64Encode(iv)
        val ctB64 = b64Encode(ciphertext)
        return "ENC|$seq|$ivB64|$ctB64"
    }

    @Synchronized
    fun decryptFrame(frame: String): String? {
        val key = sessionAesKey ?: return null
        val parts = frame.split("|", limit = 4)
        if (parts.size != 4 || parts[0] != "ENC") return null
        val seq = parts[1].toLongOrNull() ?: return null
        if (seq <= highestRecvSeq) return null // Replay protection

        return try {
            val iv = b64Decode(parts[2])
            val ciphertext = b64Decode(parts[3])
            val aad = ByteBuffer.allocate(8).putLong(seq).array()

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.updateAAD(aad)
            val plainBytes = cipher.doFinal(ciphertext)
            highestRecvSeq = seq
            String(plainBytes, StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun generateEphemeralEcKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"), random)
        return kpg.generateKeyPair()
    }

    private fun deriveAuthKey(code: String): ByteArray {
        val normalized = code.trim().uppercase().toCharArray()
        val salt = "ELIYSCHOOL-IPv4-Auth-Salt-v1".toByteArray(StandardCharsets.UTF_8)
        val spec = PBEKeySpec(normalized, salt, 10_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun b64Encode(data: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val out = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val hasB1 = i + 1 < data.size
            val hasB2 = i + 2 < data.size
            val b1 = if (hasB1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) data[i + 2].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            out.append(alphabet[(triple ushr 18) and 0x3F])
            out.append(alphabet[(triple ushr 12) and 0x3F])
            out.append(if (hasB1) alphabet[(triple ushr 6) and 0x3F] else '=')
            out.append(if (hasB2) alphabet[triple and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    private fun b64Decode(input: String): ByteArray {
        val clean = input.trim()
        if (clean.isEmpty()) return ByteArray(0)
        val lookup = IntArray(128) { -1 }
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        for (idx in alphabet.indices) lookup[alphabet[idx].code] = idx

        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var i = 0
        while (i + 3 < clean.length) {
            val c0 = lookup[clean[i].code]
            val c1 = lookup[clean[i + 1].code]
            val c2 = if (clean[i + 2] == '=') -1 else lookup[clean[i + 2].code]
            val c3 = if (clean[i + 3] == '=') -1 else lookup[clean[i + 3].code]
            val v0 = c0 shl 18 or (c1 shl 12) or ((if (c2 < 0) 0 else c2) shl 6) or (if (c3 < 0) 0 else c3)
            out.add(((v0 ushr 16) and 0xFF).toByte())
            if (c2 >= 0) out.add(((v0 ushr 8) and 0xFF).toByte())
            if (c3 >= 0) out.add((v0 and 0xFF).toByte())
            i += 4
        }
        return out.toByteArray()
    }
}
