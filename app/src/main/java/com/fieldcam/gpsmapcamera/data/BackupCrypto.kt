package com.fieldcam.gpsmapcamera.data

import com.fieldcam.gpsmapcamera.model.BackupPayload
import kotlinx.serialization.json.Json
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Authenticated AES-GCM backup encryption for .gmc backups.
 *
 * v2 layout: [GMCB2 (5 bytes)][salt (16 bytes)][iv (12 bytes)][AES-256-GCM ciphertext + tag]
 * v1 layout (legacy decrypt-only): [GMC\x01 (4 bytes)][iv (12 bytes)][AES-256-GCM ciphertext + tag]
 */
object BackupCrypto {
  private val v2MagicHeader = "GMCB2".toByteArray(Charsets.UTF_8)
  private val v1MagicHeader = byteArrayOf('G'.code.toByte(), 'M'.code.toByte(), 'C'.code.toByte(), 0x01)
  private val v1Salt = "FieldCam_GMC_Backup_Salt_v1".toByteArray(Charsets.UTF_8)
  private const val DEFAULT_PASSPHRASE = "GpsMapCameraBackup"
  private const val V2_ITERATIONS = 100_000
  private const val V1_ITERATIONS = 10_000
  private const val SALT_LEN = 16
  private const val IV_LEN = 12
  private const val TAG_BITS = 128

  private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

  private fun effectivePassphrase(passphrase: String): String =
    passphrase.trim().ifBlank { DEFAULT_PASSPHRASE }

  private fun hasHeader(bytes: ByteArray, header: ByteArray): Boolean {
    if (bytes.size < header.size) return false
    for (i in header.indices) {
      if (bytes[i] != header[i]) return false
    }
    return true
  }

  private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
    val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
    return try {
      val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
      val keyBytes = factory.generateSecret(spec).encoded
      SecretKeySpec(keyBytes, "AES")
    } finally {
      spec.clearPassword()
    }
  }

  fun encrypt(payload: BackupPayload, passphrase: String = ""): ByteArray {
    val plain = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
    val random = SecureRandom()
    val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
    val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    val key = deriveKey(effectivePassphrase(passphrase), salt, V2_ITERATIONS)
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
    cipher.updateAAD(v2MagicHeader)
    cipher.updateAAD(salt)
    val encrypted = cipher.doFinal(plain)
    return ByteBuffer.allocate(v2MagicHeader.size + SALT_LEN + IV_LEN + encrypted.size)
      .put(v2MagicHeader)
      .put(salt)
      .put(iv)
      .put(encrypted)
      .array()
  }

  fun decrypt(bytes: ByteArray, passphrase: String = ""): BackupPayload? {
    val pass = effectivePassphrase(passphrase)
    return runCatching {
      val plain = when {
        hasHeader(bytes, v2MagicHeader) -> {
          val offsetSalt = v2MagicHeader.size
          val offsetIv = offsetSalt + SALT_LEN
          val offsetCipher = offsetIv + IV_LEN
          if (bytes.size <= offsetCipher) return null
          val salt = bytes.copyOfRange(offsetSalt, offsetIv)
          val iv = bytes.copyOfRange(offsetIv, offsetCipher)
          val cipherBytes = bytes.copyOfRange(offsetCipher, bytes.size)
          val cipher = Cipher.getInstance("AES/GCM/NoPadding")
          cipher.init(Cipher.DECRYPT_MODE, deriveKey(pass, salt, V2_ITERATIONS), GCMParameterSpec(TAG_BITS, iv))
          cipher.updateAAD(v2MagicHeader)
          cipher.updateAAD(salt)
          cipher.doFinal(cipherBytes)
        }
        hasHeader(bytes, v1MagicHeader) -> {
          val offsetIv = v1MagicHeader.size
          val offsetCipher = offsetIv + IV_LEN
          if (bytes.size <= offsetCipher) return null
          val iv = bytes.copyOfRange(offsetIv, offsetCipher)
          val cipherBytes = bytes.copyOfRange(offsetCipher, bytes.size)
          val cipher = Cipher.getInstance("AES/GCM/NoPadding")
          cipher.init(Cipher.DECRYPT_MODE, deriveKey(pass, v1Salt, V1_ITERATIONS), GCMParameterSpec(TAG_BITS, iv))
          cipher.doFinal(cipherBytes)
        }
        else -> return null
      }
      json.decodeFromString<BackupPayload>(String(plain, Charsets.UTF_8))
    }.getOrNull()
  }
}
