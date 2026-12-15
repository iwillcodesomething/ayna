package io.github.iwillcodesomething.ayna.veri

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Veritabanı parolasını korur.
 *
 * Rastgele 32 baytlık parola, Android Keystore'da duran ve cihazdan çıkarılamayan bir AES-256
 * anahtarıyla (GCM) şifrelenip uygulamanın yedeklenmeyen klasörüne yazılır. Anahtar silinirse
 * parola ve veritabanı kurtarılamaz; tam silme bunu kullanır.
 */
object AnahtarKasasi {
    private const val TAKMA_AD = "ayna_vt_sarmalama_anahtari"
    private const val DOSYA = "vt_parolasi.bin"
    private const val IV_BOYU = 12

    private fun keystore(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun dosya(ctx: Context) = File(ctx.noBackupFilesDir, DOSYA)

    /** Parola varsa çözer, yoksa yenisini üretir. Dönen diziyi kullandıktan sonra sıfırlayın. */
    @Synchronized
    fun parola(ctx: Context): ByteArray {
        val ks = keystore()
        val f = dosya(ctx)
        if (f.exists() && ks.containsAlias(TAKMA_AD)) {
            val icerik = f.readBytes()
            val anahtar = ks.getKey(TAKMA_AD, null) as SecretKey
            val sifre = Cipher.getInstance("AES/GCM/NoPadding")
            sifre.init(Cipher.DECRYPT_MODE, anahtar, GCMParameterSpec(128, icerik, 0, IV_BOYU))
            return sifre.doFinal(icerik, IV_BOYU, icerik.size - IV_BOYU)
        }
        // Parçalardan biri eksikse eski veritabanı açılamaz; temiz başlangıç yapılır.
        if (ks.containsAlias(TAKMA_AD)) ks.deleteEntry(TAKMA_AD)
        f.delete()
        ctx.deleteDatabase(SifreliVeritabani.DOSYA)

        val uretec = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        uretec.init(
            KeyGenParameterSpec.Builder(TAKMA_AD, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        val anahtar = uretec.generateKey()
        val parola = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val sifre = Cipher.getInstance("AES/GCM/NoPadding")
        sifre.init(Cipher.ENCRYPT_MODE, anahtar)
        val iv = sifre.iv
        check(iv.size == IV_BOYU)
        f.writeBytes(iv + sifre.doFinal(parola))
        return parola
    }

    /** Anahtarı ve şifreli parolayı yok eder. Geri dönüşü yoktur. */
    @Synchronized
    fun yokEt(ctx: Context) {
        dosya(ctx).delete()
        val ks = keystore()
        if (ks.containsAlias(TAKMA_AD)) ks.deleteEntry(TAKMA_AD)
    }

    fun anahtarVarMi(): Boolean = keystore().containsAlias(TAKMA_AD)
}
