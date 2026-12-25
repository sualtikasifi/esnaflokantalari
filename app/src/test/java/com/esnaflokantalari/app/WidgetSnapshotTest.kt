package com.esnaflokantalari.app

import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.model.GeoPoint
import com.esnaflokantalari.app.widget.WidgetSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetSnapshotTest {

    private val entry = WidgetSnapshot.Entry("a1b2", "Usta'nın Yeri", FoodCategory.Kebap, "~2 km", GeoPoint(40.8, 29.43))

    @Test
    fun kaydedilenAynenOkunur() {
        val snapshot = WidgetSnapshot("Gebze", isChosen = false, savedAt = 1_798_000_000_000, entries = listOf(entry, entry))
        assertEquals(snapshot, WidgetSnapshot.decode(snapshot.encode()))
    }

    @Test
    fun addakiSekmeKaydiBozmaz() {
        val snapshot = WidgetSnapshot("Gebze", true, 1L, listOf(entry.copy(name = "İki\tParça\nAd")))
        assertEquals("İki Parça Ad", WidgetSnapshot.decode(snapshot.encode())!!.entries.single().name)
    }

    @Test
    fun bozukKayitYokSayilir() {
        assertNull(WidgetSnapshot.decode(""))
        assertNull(WidgetSnapshot.decode("Gebze\t1\tx"))
        assertNull(WidgetSnapshot.decode("Gebze\t1\t5\nid\tad"))
    }
}
