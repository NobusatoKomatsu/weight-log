package blue.application.update

import org.junit.Assert.assertEquals
import org.junit.Test

class LogicTest {
    private val now = 1_800_000_000_000L
    private fun daysAgo(d: Int) = now - d * DAY_MS

    private val fresh = AppRow("fresh", "apple", daysAgo(2))
    private val old = AppRow("old", "Zebra", daysAgo(200))
    private val edge = AppRow("edge", "mango", daysAgo(90))
    private val side = AppRow("side", "Banana", daysAgo(400), source = Source.OTHER)
    private val sys = AppRow("sys", "Clock", daysAgo(700), source = Source.SYSTEM)
    private val all = listOf(fresh, old, edge, side, sys)

    @Test fun sources() {
        assertEquals(Source.PLAY, sourceOf("com.android.vending", false))
        // 最初から入っていても、Play ストアが更新したものは Play 扱い
        assertEquals(Source.PLAY, sourceOf("com.android.vending", true))
        assertEquals(Source.SYSTEM, sourceOf(null, true))
        assertEquals(Source.OTHER, sourceOf(null, false))
        assertEquals(Source.OTHER, sourceOf("com.example.store", false))
    }

    @Test fun staleFromNinetyDays() {
        assertEquals(false, isStale(fresh, now))
        assertEquals(false, isStale(AppRow("p", "l", daysAgo(89)), now))
        assertEquals(true, isStale(edge, now))
        assertEquals(true, isStale(old, now))
    }

    @Test fun filters() {
        fun pick(f: Filter) = all.filter { matches(it, f, now) }.map { it.pkg }
        assertEquals(listOf("fresh", "old", "edge", "side", "sys"), pick(Filter.ALL))
        assertEquals(listOf("old", "edge", "side", "sys"), pick(Filter.STALE))
        // 最初から入っているアプリは「Play 以外」に数えない
        assertEquals(listOf("side"), pick(Filter.NOT_PLAY))
    }

    @Test fun sortsOldestUpdateFirst() =
        assertEquals(listOf("sys", "side", "old", "edge", "fresh"), sortRows(all).map { it.pkg })

    @Test fun findsAppsUpdatedSinceSnapshot() {
        val before = mapOf("fresh" to daysAgo(2), "old" to daysAgo(200))
        val after = listOf(fresh, old.copy(updated = now), AppRow("new", "New", now))
        assertEquals(listOf("old"), updatedSince(before, after).map { it.pkg })
        assertEquals(emptyList<AppRow>(), updatedSince(emptyMap(), after))
    }

    @Test fun wording() {
        assertEquals("最終更新: 2日前", rowLabel(fresh, now))
        assertEquals("最終更新: 約1年前 ・ Play 以外", rowLabel(side, now))
        assertEquals("最終更新: 約1年前 ・ 最初から入っている", rowLabel(sys, now))
        assertEquals("Updated about 6 months ago", rowLabel(old, now, EN))
        assertEquals("Updated about 1 year ago · Not from Play", rowLabel(side, now, EN))
        assertEquals("アプリ 5個 ・ 90日以上更新なし 4個", JA.summary(5, 4))
        assertEquals("1 app updated since you opened the Play Store: Zebra", EN.updatedBanner(1, "Zebra"))
        assertEquals("アプリ更新", wordsFor(java.util.Locale.JAPAN).appName)
        assertEquals("App Update", wordsFor(java.util.Locale.GERMANY).appName)
    }
}
