package blue.application.update

import java.util.Locale

/**
 * 画面の文言。スマホの言語が日本語なら JA、それ以外は EN を使う。
 * 数や名前が入るものは関数にしている（言語によって語順が違うため）
 */
class Words(
    val appName: String,
    val privacyUrl: String,
    val sep: String,
    val listSep: String,
    // 上の大きなボタン
    val openUpdates: String,
    val openUpdatesNote: String,
    val notPlayNote: String,
    val playMissing: String,
    val updatedBanner: (count: Int, names: String) -> String,
    // 一覧
    val loading: String,
    val summary: (total: Int, stale: Int) -> String,
    val filterAll: String,
    val filterStale: String,
    val filterNotPlay: String,
    val noMatch: String,
    val hint: String,
    val privacyPolicy: String,
    val today: String,
    val yesterday: String,
    val daysAgo: (Long) -> String,
    val monthsAgo: (Long) -> String,
    val yearsAgo: (Long) -> String,
    val lastUpdated: (String) -> String,
    val sourceSystem: String,
    val sourceOther: String,
    val openFailed: String,
)

val JA = Words(
    appName = "アプリ更新",
    privacyUrl = "https://application.blue/update/privacy",
    sep = " ・ ",
    listSep = "、",
    openUpdates = "① Play ストアの更新画面を開く",
    openUpdatesNote = "開いた画面で ②「すべて更新」を押すと、Play ストアから入れたアプリがまとめて最新になります。" +
        "更新そのものは Play ストアが行います。",
    notPlayNote = "Play ストア以外から入ったアプリは、ここでは更新されません。一覧の「Play 以外」で確かめられます。",
    playMissing = "Play ストアを開けませんでした",
    updatedBanner = { count, names -> "さきほどから ${count}個が更新されました：$names" },
    loading = "調べています…",
    summary = { total, stale -> "アプリ ${total}個 ・ ${STALE_DAYS}日以上更新なし ${stale}個" },
    filterAll = "すべて",
    filterStale = "長く更新なし",
    filterNotPlay = "Play 以外",
    noMatch = "あてはまるアプリはありません",
    hint = "更新が古い順に並んでいます。アプリをタップすると、Play ストアのページを開いて 1 個ずつ更新できます。" +
        "新しい版が出ているかどうかは、Play ストアの画面で分かります",
    privacyPolicy = "プライバシーポリシー",
    today = "今日",
    yesterday = "昨日",
    daysAgo = { "${it}日前" },
    monthsAgo = { "約${it}か月前" },
    yearsAgo = { "約${it}年前" },
    lastUpdated = { "最終更新: $it" },
    sourceSystem = "最初から入っている",
    sourceOther = "Play 以外",
    openFailed = "ページを開けませんでした",
)

private fun plural(n: Long, one: String, many: String) = if (n == 1L) "$n $one" else "$n $many"
private fun apps(n: Int) = plural(n.toLong(), "app", "apps")

val EN = Words(
    appName = "App Update",
    privacyUrl = "https://application.blue/update/en/privacy",
    sep = " · ",
    listSep = ", ",
    openUpdates = "① Open Play Store updates",
    openUpdatesNote = "On the screen that opens, tap ② \"Update all\" to bring every app from Google Play up to date. " +
        "The updating itself is done by the Play Store.",
    notPlayNote = "Apps that did not come from Google Play are not updated there. Find them under \"Not from Play\".",
    playMissing = "Couldn't open the Play Store",
    updatedBanner = { count, names -> "${apps(count)} updated since you opened the Play Store: $names" },
    loading = "Checking…",
    summary = { total, stale -> "${apps(total)} · $stale not updated for $STALE_DAYS+ days" },
    filterAll = "All",
    filterStale = "Not updated lately",
    filterNotPlay = "Not from Play",
    noMatch = "No apps match",
    hint = "Apps are listed oldest update first. Tap an app to open its Play Store page and update it on its own. " +
        "Whether a newer version exists is shown in the Play Store.",
    privacyPolicy = "Privacy Policy",
    today = "today",
    yesterday = "yesterday",
    daysAgo = { "$it days ago" },
    monthsAgo = { "about ${plural(it, "month", "months")} ago" },
    yearsAgo = { "about ${plural(it, "year", "years")} ago" },
    lastUpdated = { "Updated $it" },
    sourceSystem = "Preinstalled",
    sourceOther = "Not from Play",
    openFailed = "Couldn't open the page",
)

fun wordsFor(locale: Locale = Locale.getDefault()): Words = if (locale.language == "ja") JA else EN
