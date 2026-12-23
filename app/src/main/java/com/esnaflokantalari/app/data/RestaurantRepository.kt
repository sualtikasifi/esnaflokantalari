package com.esnaflokantalari.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStream

/**
 * Tüm lokanta bilgisi uygulamanın içindeki `assets/lokantalar.tsv` dosyasından
 * okunur: ağ isteği yok, API anahtarı yok, internetsiz de tam çalışır.
 *
 * Listeyi yenilemek için `python3 tools/build_dataset.py` (bkz. README).
 */
class RestaurantRepository(private val open: () -> InputStream) {

    private val mutex = Mutex()
    private var cached: Dataset? = null

    suspend fun dataset(): Dataset = mutex.withLock {
        cached ?: withContext(Dispatchers.IO) {
            open().bufferedReader().useLines(RestaurantParser::parse)
        }.also { cached = it }
    }

    companion object {
        const val FILE_NAME = "lokantalar.tsv"
    }
}
