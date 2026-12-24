package com.esnaflokantalari.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import com.esnaflokantalari.app.R
import com.esnaflokantalari.app.data.TURKISH
import com.esnaflokantalari.app.model.Distance
import com.esnaflokantalari.app.model.GeoPoint
import com.esnaflokantalari.app.model.Restaurant
import java.net.URLEncoder
import java.text.DateFormatSymbols
import java.text.NumberFormat
import kotlin.math.roundToInt

private val numberFormat: NumberFormat = NumberFormat.getIntegerInstance(TURKISH)

/** 18823 → "18.823" */
fun Int.formatCount(): String = numberFormat.format(this)

/** 643.0 → "640 m", 2350.0 → "2,4 km", 12300.0 → "12 km"; en az "10 m" */
fun Double.formatDistance(): String = when {
    this < 995 -> "${(this / 10).roundToInt().coerceAtLeast(1) * 10} m"
    this < 9_950 -> String.format(TURKISH, "%.1f km", this / 1000)
    else -> "${(this / 1000).roundToInt()} km"
}

/**
 * Seçilen ilçenin merkezinden ölçüldüyse "640 m"; cihazın konumundan ölçüldüyse
 * "yaklaşık 2 km", çünkü yaklaşık konum bir kilometreyi bulan bir payla gelir ve
 * daha ince bir sayı yanıltırdı.
 */
fun Distance.format(): String = format(approximately = "yaklaşık ")

/** Liste satırındaki kısa yazım: "640 m" ya da "~2 km". */
fun Distance.formatShort(): String = format(approximately = "~")

private fun Distance.format(approximately: String): String =
    if (fromDistrict != null) meters.formatDistance() else "$approximately${(meters / 1000).roundToInt().coerceAtLeast(1)} km"

/** "Kebap & Izgara, Çorba" */
fun Restaurant.categoryLabel(): String = categories.joinToString(", ") { it.label }

/** "Gebze/Kocaeli" */
fun Restaurant.areaLabel(): String = listOf(district, city).filter { it.isNotBlank() }.joinToString("/")

/** Listede: "İstanbul Cd No:4, Gebze"; adres bilinmiyorsa "Gebze/Kocaeli". */
fun Restaurant.addressLabel(): String =
    if (address.isBlank()) areaLabel() else listOf(address, district).filter { it.isNotBlank() }.joinToString(", ")

/** "2026-12-16.0" → "16 Aralık 2026" */
fun formatRelease(release: String): String {
    val (year, month, day) = release.substringBefore('.').split('-').map(String::toInt)
    val months = DateFormatSymbols.getInstance(TURKISH).months
    return "$day ${months[month - 1]} $year"
}

/** 2621234567 → "0262 123 45 67", 4441234 → "444 1 234" */
fun formatPhone(phone: String): String = when (phone.length) {
    10 -> "0${phone.substring(0, 3)} ${phone.substring(3, 6)} ${phone.substring(6, 8)} ${phone.substring(8)}"
    7 -> "${phone.substring(0, 3)} ${phone.substring(3, 4)} ${phone.substring(4)}"
    else -> phone
}

/** 444'lü numaralar başına 0 konmadan aranır. */
fun phoneUri(phone: String): String = if (phone.length == 10) "tel:0$phone" else "tel:$phone"

/**
 * Yol tarifi: Google Haritalar varsa onda, yoksa tarayıcıda açılır. Hedef yalnızca
 * koordinattır; bizim bulduğumuz nokta neyse oraya götürür.
 */
fun directionsUrl(destination: GeoPoint): String =
    "https://www.google.com/maps/dir/?api=1&destination=${destination.latitude}%2C${destination.longitude}"

/** Mekanı haritada adıyla arar; güncel yorum, fotoğraf ve çalışma saati oradadır. */
fun reviewsUrl(restaurant: Restaurant): String {
    val query = listOf(restaurant.name, restaurant.district, restaurant.city).filter { it.isNotBlank() }.joinToString(" ")
    return "https://www.google.com/maps/search/?api=1&query=" + URLEncoder.encode(query, "UTF-8")
}

/** Yol tarifini açar; bağlantıyı açacak uygulama yoksa kurulu harita uygulamasını dener. */
fun Context.openDirections(restaurant: Restaurant) {
    val point = "${restaurant.location.latitude},${restaurant.location.longitude}"
    open(Intent.ACTION_VIEW, directionsUrl(restaurant.location)) ||
        open(Intent.ACTION_VIEW, "geo:$point?q=$point(${Uri.encode(restaurant.name)})") ||
        toast("Harita uygulaması bulunamadı.")
}

fun Context.openReviews(restaurant: Restaurant) = openLink(reviewsUrl(restaurant))

fun Context.openLink(url: String) {
    open(Intent.ACTION_VIEW, url) || toast("Bağlantıyı açacak uygulama bulunamadı.")
}

/** Telefon uygulamasını numarayla açar (aramayı kullanıcı başlatır). */
fun Context.dial(phone: String) {
    open(Intent.ACTION_DIAL, phoneUri(phone)) || toast("Telefon uygulaması bulunamadı.")
}

/**
 * Bize yazılanlar (öneri, hata kaydı): destek adresine e-posta taslağı açar, adres
 * tanımlı değilse paylaşım menüsünü. Açılabildiyse true. Sunucu maliyeti olmaması
 * için bilinçli olarak telefonun uygulamaları kullanılıyor.
 */
fun Context.sendToSupport(subject: String, body: String): Boolean {
    val address = getString(R.string.support_email)
    return if (address.isNotBlank()) sendEmail(address, subject, body) else share(subject, body)
}

/** E-posta uygulamasını dolu bir taslakla açar; açılabildiyse true. */
fun Context.sendEmail(address: String, subject: String = "", body: String = ""): Boolean {
    val opened = open(Intent.ACTION_SENDTO, "mailto:$address?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}")
    if (!opened) toast("E-posta uygulaması bulunamadı.")
    return opened
}

/** Konum izni kalıcı olarak kapatıldıysa yalnızca buradan açılabilir. */
fun Context.openAppSettings() {
    open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName") || toast("Ayarlar açılamadı.")
}

fun Context.openLocationSettings() {
    open(Settings.ACTION_LOCATION_SOURCE_SETTINGS, null) || toast("Ayarlar açılamadı.")
}

/** Lokantayı WhatsApp/mesaj vb. ile paylaşır. */
fun Context.shareRestaurant(restaurant: Restaurant) {
    val text = buildString {
        appendLine(restaurant.name)
        appendLine(listOf(restaurant.address, restaurant.areaLabel()).filter { it.isNotBlank() }.joinToString(", "))
        if (restaurant.phone.isNotBlank()) appendLine("Tel: ${formatPhone(restaurant.phone)}")
        appendLine("Yol tarifi: ${directionsUrl(restaurant.location)}")
        append("\nGurme uygulamasından paylaşıldı.")
    }
    share(restaurant.name, text)
}

private fun Context.share(subject: String, text: String): Boolean {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return try {
        startActivity(Intent.createChooser(intent, "Paylaş"))
        true
    } catch (e: ActivityNotFoundException) {
        toast("Paylaşmak için uygulama bulunamadı.")
        false
    }
}

/** Açabildiyse true. */
private fun Context.open(action: String, uri: String?): Boolean = try {
    startActivity(Intent(action, uri?.let(Uri::parse)))
    true
} catch (e: ActivityNotFoundException) {
    false
}

private fun Context.toast(message: String): Boolean {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    return true
}
