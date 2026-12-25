package com.esnaflokantalari.app.data

import java.text.Collator
import java.util.Locale

internal val TURKISH: Locale = Locale.forLanguageTag("tr-TR")

/** Türk alfabesine göre sıralama: Çankırı, Zonguldak'tan sonra değil Bursa'dan sonra gelir. */
internal val TURKISH_ORDER: Comparator<String> = Collator.getInstance(TURKISH).let { collator ->
    Comparator { a, b -> collator.compare(a, b) }
}

internal fun String.equalsTr(other: String): Boolean =
    lowercase(TURKISH) == other.lowercase(TURKISH)

/**
 * Arama anahtarı: büyük/küçük harf, Türkçe karakter, şapka ve noktalama farkını
 * yok sayar. "Çiğ Köfte", "cig kofte" ile; "Ali'nin Yeri", "alinin yeri" ile eşleşir.
 */
internal fun String.searchKey(): String {
    val key = StringBuilder(length)
    for (char in this) {
        val folded = when (char) {
            'İ', 'I', 'ı', 'î', 'Î' -> 'i'
            'ş', 'Ş' -> 's'
            'ğ', 'Ğ' -> 'g'
            'ü', 'Ü', 'û', 'Û' -> 'u'
            'ö', 'Ö' -> 'o'
            'ç', 'Ç' -> 'c'
            'â', 'Â' -> 'a'
            '\'', '’', '‘', '`', '´' -> continue
            else -> if (char.isLetterOrDigit()) char.lowercaseChar() else ' '
        }
        if (folded != ' ') key.append(folded) else if (key.isNotEmpty() && key.last() != ' ') key.append(' ')
    }
    return key.trimEnd().toString()
}
