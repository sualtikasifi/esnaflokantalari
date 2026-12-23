package com.esnaflokantalari.app.data

/** Verinin lisansları. [asset], uygulamayla dağıtılan tam metindir. */
enum class License(val label: String, val asset: String?) {
    Cdla("CDLA-Permissive-2.0", "licenses/cdla-permissive-2.0.txt"),
    Apache("Apache License 2.0", "licenses/apache-2.0.txt"),
    Cc0("CC0 1.0 (kamu malı)", null),
}

/**
 * Lokanta listesinde kaydı bulunabilecek sağlayıcılar. [key], lokantalar.tsv'nin
 * ilk satırındaki addır.
 *
 * Yeni bir veri sürümünde burada olmayan bir ad çıkarsa testler uyarır:
 * lisansına bakıp buraya eklemeden o sürüm yayınlanmamalı.
 */
enum class DataSource(val key: String, val label: String, val license: License, val note: String? = null) {
    Overture("Overture", "Overture Maps Foundation, overturemaps.org", License.Cdla),
    Meta("meta", "Meta", License.Cdla),
    Foursquare(
        "Foursquare",
        "Foursquare",
        License.Apache,
        "Copyright 2024 Foursquare Labs, Inc. All rights reserved. Overture biçimine dönüştürülmüş, " +
            "ardından bu uygulama için süzülüp düzenlenmiştir.",
    ),
    Microsoft("Microsoft", "Microsoft", License.Cdla),
    Uberall("Uberall", "Uberall", License.Cdla),
    AllThePlaces("AllThePlaces", "AllThePlaces", License.Cc0),
    ;

    companion object {
        const val FOURSQUARE_NOTICE = "licenses/foursquare-notice.txt"

        fun fromKey(key: String): DataSource? = entries.firstOrNull { it.key == key }
    }
}
