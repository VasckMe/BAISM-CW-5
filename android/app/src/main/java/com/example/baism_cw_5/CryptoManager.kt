package com.example.baism_cw_5

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.spec.MGF1ParameterSpec
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec

object CryptoManager {
    private const val ALIAS = "baism_rsa_key"
    private const val IV_SIZE = 12      // bajty, standard dla GCM
    private const val TAG_BITS = 128    // długość tagu uwierzytelniającego

    private val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    // AES trzymany tylko w pamięci aplikacji
    var aesKey: SecretKey? = null
        private set

    /** Przycisk 1: generuje (albo bierze istniejącą) parę RSA w Keystore, zwraca publiczny w Base64. */
    fun getPublicKeyBase64(): String {
        if (!keyStore.containsAlias(ALIAS)) {
            val generator = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_RSA, "AndroidKeyStore"
            )
            generator.initialize(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_DECRYPT)
                    .setKeySize(2048)
                    .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
                    .build()
            )
            generator.generateKeyPair()
        }
        val publicKey = keyStore.getCertificate(ALIAS).publicKey
        // publicKey.encoded = format X.509 (DER), serwer czyta go przez load_der_public_key
        return Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)
    }

    /** Przycisk 2: odszyfrowuje klucz AES kluczem prywatnym RSA (który nigdy nie opuszcza Keystore). */
    fun decryptAesKey(encryptedSecretB64: String): Int {
        val encrypted = Base64.decode(encryptedSecretB64, Base64.NO_WRAP)
        val privateKey = keyStore.getKey(ALIAS, null) as PrivateKey

        val cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
        // Keystore: OAEP z SHA-256, ale MGF1 z SHA-1 (tak samo musi być na serwerze)
        val oaep = OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT
        )
        cipher.init(Cipher.DECRYPT_MODE, privateKey, oaep)
        val keyBytes = cipher.doFinal(encrypted)

        aesKey = SecretKeySpec(keyBytes, "AES")
        return keyBytes.size * 8
    }

    /** Przycisk 3: dzieli iv||ciphertext||tag i odszyfrowuje AES-GCM. */
    fun decryptMessage(ciphertextB64: String): String {
        val key = aesKey ?: error("Brak klucza AES")
        val all = Base64.decode(ciphertextB64, Base64.NO_WRAP)
        val iv = all.copyOfRange(0, IV_SIZE)
        val ciphertextAndTag = all.copyOfRange(IV_SIZE, all.size)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        // doFinal sam sprawdza tag – przy zmianie danych rzuci AEADBadTagException
        return String(cipher.doFinal(ciphertextAndTag), Charsets.UTF_8)
    }
}
