package com.esnaflokantalari.app

import android.content.Context
import android.os.Build
import java.io.File

/**
 * Uygulama internete bağlanmadığı için çökmeler kendiliğinden bize ulaşmaz.
 * Beklenmeyen bir istisna, uygulama kapanmadan önce dosyaya yazılır; bir sonraki
 * açılışta kullanıcı isterse bu kaydı iletir.
 */
object CrashReport {
    private const val FILE_NAME = "last_crash.txt"

    /** E-posta ve mesaj uygulamaları çok uzun metni açamaz. */
    private const val MAX_LENGTH = 8_000

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                File(appContext.filesDir, FILE_NAME).writeText(
                    "Gurme ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), Android ${Build.VERSION.RELEASE}, " +
                        "${Build.MANUFACTURER} ${Build.MODEL}\n" + throwable.stackTraceToString().take(MAX_LENGTH),
                )
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    /** Kaydedilmiş bir çökme varsa metnini döner ve dosyayı siler. */
    fun readAndClear(context: Context): String? {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return runCatching { file.readText() }.getOrNull()?.also { file.delete() }
    }
}
