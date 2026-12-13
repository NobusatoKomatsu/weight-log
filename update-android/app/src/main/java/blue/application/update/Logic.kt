package blue.application.update

import java.util.Locale

/** どこから入ったアプリか。PLAY 以外は、Play ストアの「すべて更新」では更新されない */
enum class Source { PLAY, SYSTEM, OTHER }

const val PLAY_STORE = "com.android.vending"

/** 入れたアプリ（ストア）のパッケージ名と、最初から入っているかどうかから、入手元を決める */
fun sourceOf(installer: String?, preinstalled: Boolean): Source = when {
    installer == PLAY_STORE -> Source.PLAY
    preinstalled -> Source.SYSTEM
    else -> Source.OTHER
}

/** 一覧の 1 件。updated は最後に更新（または最初に導入）された時刻 */
data class AppRow(
    val pkg: String,
    val label: String,
    val updated: Long,
    val version: String = "",
    val source: Source = Source.PLAY,
)

const val DAY_MS = 24L * 60 * 60 * 1000
/** これ以上更新されていないアプリを「長く更新なし」として数える */
const val STALE_DAYS = 90

fun isStale(row: AppRow, now: Long): Boolean = now - row.updated >= STALE_DAYS * DAY_MS

/** 一覧の絞り込み */
enum class Filter { ALL, STALE, NOT_PLAY }

fun matches(row: AppRow, f: Filter, now: Long): Boolean = when (f) {
    Filter.ALL -> true
    Filter.STALE -> isStale(row, now)
    Filter.NOT_PLAY -> row.source == Source.OTHER
}

/** 更新が古いものを上に。同じなら名前順 */
fun sortRows(rows: List<AppRow>): List<AppRow> =
    rows.sortedWith(compareBy<AppRow> { it.updated }.thenBy { it.label.lowercase(Locale.ROOT) })

/**
 * Play ストアを開く前に控えた更新時刻（before）とくらべて、そのあと更新されたアプリ。
 * 控えたあとに新しく入ったアプリは数えない
 */
fun updatedSince(before: Map<String, Long>, rows: List<AppRow>): List<AppRow> =
    rows.filter { r -> before[r.pkg]?.let { r.updated > it } == true }

/** 「3日前」「約2か月前」のような言い方 */
fun ago(t: Long, now: Long, w: Words = JA): String {
    val d = ((now - t) / DAY_MS).coerceAtLeast(0)
    return when {
        d == 0L -> w.today
        d == 1L -> w.yesterday
        d < 30 -> w.daysAgo(d)
        d < 365 -> w.monthsAgo(d / 30)
        else -> w.yearsAgo(d / 365)
    }
}

/** 一覧の 2 行目：最後に更新された日と、入手元（Play 以外のときだけ） */
fun rowLabel(row: AppRow, now: Long, w: Words = JA): String {
    val parts = ArrayList<String>()
    parts += w.lastUpdated(ago(row.updated, now, w))
    when (row.source) {
        Source.PLAY -> {}
        Source.SYSTEM -> parts += w.sourceSystem
        Source.OTHER -> parts += w.sourceOther
    }
    return parts.joinToString(w.sep)
}
