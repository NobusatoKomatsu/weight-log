package io.github.nobusatokomatsu.appsweep

import org.junit.Assert.assertEquals
import org.junit.Test

class LogicTest {
    private val now = 1_800_000_000_000L
    private fun daysAgo(d: Int) = now - d * DAY_MS

    private val old = AppRow("old", "Zebra", daysAgo(200), daysAgo(900), 5_000_000)
    private val recent = AppRow("recent", "apple", daysAgo(2), daysAgo(400), 900_000_000)
    private val neverOld = AppRow("neverOld", "Mango", 0, daysAgo(500), 50_000_000)
    private val neverNew = AppRow("neverNew", "banana", 0, daysAgo(3), 2_000_000_000)
    private val all = listOf(old, recent, neverOld, neverNew)

    @Test fun sortsByUnused() =
        assertEquals(listOf("neverOld", "old", "neverNew", "recent"), sortRows(all, Sort.UNUSED).map { it.pkg })

    @Test fun sortsByNewest() =
        assertEquals(listOf("neverNew", "recent", "neverOld", "old"), sortRows(all, Sort.NEW).map { it.pkg })

    @Test fun sortsBySize() =
        assertEquals(listOf("neverNew", "recent", "neverOld", "old"), sortRows(all, Sort.SIZE).map { it.pkg })

    @Test fun sortsByNameIgnoringCase() =
        assertEquals(listOf("apple", "banana", "Mango", "Zebra"), sortRows(all, Sort.NAME).map { it.label })

    @Test fun agoWording() {
        assertEquals("今日", ago(now - 1000, now))
        assertEquals("昨日", ago(daysAgo(1), now))
        assertEquals("29日前", ago(daysAgo(29), now))
        assertEquals("約3か月前", ago(daysAgo(100), now))
        assertEquals("約2年前", ago(daysAgo(800), now))
        assertEquals("今日", ago(now + 5000, now))
    }

    @Test fun usageWording() {
        assertEquals("最後に使用: 2日前", usageLabel(recent, now, true))
        assertEquals("使用記録なし ・ 追加: 3日前", usageLabel(neverNew, now, true))
        assertEquals("追加: 3日前", usageLabel(neverNew, now, false))
    }

    @Test fun usageWordingNewestFirst() {
        assertEquals("追加: 約1年前 ・ 使用: 2日前", usageLabel(recent, now, true, newestFirst = true))
        assertEquals("追加: 3日前 ・ 使用記録なし", usageLabel(neverNew, now, true, newestFirst = true))
        assertEquals("追加: 3日前", usageLabel(neverNew, now, false, newestFirst = true))
    }

    @Test fun marksAppsNotFromPlay() {
        assertEquals(Source.PLAY, sourceOf("com.android.vending"))
        assertEquals(Source.OTHER, sourceOf("com.google.android.packageinstaller"))
        assertEquals(Source.OTHER, sourceOf(null))
        val side = neverNew.copy(source = Source.OTHER)
        assertEquals("使用記録なし ・ 追加: 3日前 ・ Play 以外", usageLabel(side, now, true))
        assertEquals("追加: 3日前 ・ 使用記録なし ・ Play 以外", usageLabel(side, now, true, newestFirst = true))
    }

    @Test fun englishWording() {
        assertEquals("today", ago(now - 1000, now, EN))
        assertEquals("3d ago", ago(daysAgo(3), now, EN))
        assertEquals("~3mo ago", ago(daysAgo(100), now, EN))
        assertEquals("Last used 2d ago", usageLabel(recent, now, true, w = EN))
        assertEquals("Never used · Added 3d ago", usageLabel(neverNew, now, true, w = EN))
        assertEquals("Added 3d ago · Never used · Not from Play", usageLabel(neverNew.copy(source = Source.OTHER), now, true, newestFirst = true, w = EN))
        assertEquals("Delete 3 unticked (2.0 GB)", EN.deleteButton(3, sizeLabel(2_000_000_000)))
    }

    @Test fun picksLanguageFromLocale() {
        assertEquals(JA, wordsFor(java.util.Locale.JAPAN))
        assertEquals(EN, wordsFor(java.util.Locale.US))
        assertEquals(EN, wordsFor(java.util.Locale.KOREA))
    }

    @Test fun sizeWording() {
        assertEquals("1 KB", sizeLabel(10))
        assertEquals("5 MB", sizeLabel(5_000_000))
        assertEquals("2.0 GB", sizeLabel(2_000_000_000))
        assertEquals("1.5 GB", sizeLabel(1_540_000_000))
    }
}
