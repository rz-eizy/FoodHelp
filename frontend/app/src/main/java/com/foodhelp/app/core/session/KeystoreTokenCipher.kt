package com.foodhelp.app.core.session

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class KeystoreTokenCipher : TokenCipher {
    private val keyStore: KeyStore = KeyStore.getInstance("AndroidKeyStore").apply {
        load(null)
    }

    override fun cifrar(texto: String): String {
        val cipher = Cipher.getInstance(TRANSFORMACION)
        cipher.init(Cipher.ENCRYPT_MODE, obtenerClave())
        val iniciador = cipher.iv
        val cifrado = cipher.doFinal(texto.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iniciador + cifrado, Base64.NO_WRAP)
    }

    override fun descifrar(cifrado: String): String {
        val datos = Base64.decode(cifrado, Base64.NO_WRAP)
        require(datos.size > TAMANO_INICIADOR) { "Texto cifrado incompleto" }
        val iniciador = datos.copyOfRange(0, TAMANO_INICIADOR)
        val textoCifrado = datos.copyOfRange(TAMANO_INICIADOR, datos.size)
        val cipher = Cipher.getInstance(TRANSFORMACION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            obtenerClave(),
            GCMParameterSpec(TAMANO_ETIQUETA_BITS, iniciador)
        )
        return String(cipher.doFinal(textoCifrado), Charsets.UTF_8)
    }

    private fun obtenerClave(): SecretKey {
        keyStore.getKey(ALIAS, null)?.let { return it as SecretKey }
        val generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generador.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(TAMANO_CLAVE_BITS)
                .build()
        )
        return generador.generateKey()
    }

    private companion object {
        const val ALIAS = "foodhelp_token"
        const val TRANSFORMACION = "AES/GCM/NoPadding"
        const val TAMANO_INICIADOR = 12
        const val TAMANO_ETIQUETA_BITS = 128
        const val TAMANO_CLAVE_BITS = 256
    }
}
