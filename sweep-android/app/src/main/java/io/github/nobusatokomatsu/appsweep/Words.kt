package io.github.nobusatokomatsu.appsweep

import java.util.Locale

/**
 * 画面の文言。スマホの言語が日本語なら JA、それ以外は EN を使う。
 * 数や名前が入るものは関数にしている（言語によって語順が違うため）
 */
class Words(
    val appName: String,
    val privacyUrl: String,
    // 並び替え
    val sortUnused: String,
    val sortUnusedNoUsage: String,
    val sortNew: String,
    val sortSize: String,
    val sortName: String,
    val resetAll: String,
    // 一覧
    val hint: String,
    val privacyPolicy: String,
    val adChoices: String,
    val loading: String,
    val summaryAllKept: (Int) -> String,
    val summary: (total: Int, keep: Int, remove: Int) -> String,
    val nothingToRemove: String,
    val pickPrompt: String,
    val deleteButton: (count: Int, size: String) -> String,
    val keep: String,
    val remove: String,
    // 2 行目の説明
    val today: String,
    val yesterday: String,
    val daysAgo: (Long) -> String,
    val monthsAgo: (Long) -> String,
    val yearsAgo: (Long) -> String,
    val added: (String) -> String,
    val lastUsed: (String) -> String,
    val usedShort: (String) -> String,
    val noUsage: String,
    val notFromPlay: String,
    val sep: String,
    // 使用状況の許可
    val bannerText: String,
    val bannerAction: String,
    val usageTitle: String,
    val usageMessage: String,
    val openSettings: String,
    val dontAllow: String,
    val usageFallback: String,
    // 削除の確認
    val confirmItem: (label: String, size: String) -> String,
    val confirmAgree: (Int) -> String,
    val confirmLead: String,
    val confirmWarning: String,
    val confirmTitle: (Int) -> String,
    val startDelete: String,
    val cancel: String,
    val skippedAsk: (Int) -> String,
    val continueLabel: String,
    val stopHere: String,
    val removedNone: String,
    val removedDone: (count: Int, size: String) -> String,
    val skippedNote: (Int) -> String,
    // 削除が終わったあとの結果の画面
    val resultTitle: String,
    val resultListHead: String,
    val resultMore: (Int) -> String,
    val resultBack: String,
    val adLabel: String,
    // 友だちに教える
    val shareApp: String,
    val shareTitle: String,
    val shareText: String,
    /** あと何回で広告が消えるか（0 は、もう消えている） */
    val shareNote: (left: Int) -> String,
    val shareThanks: String,
    /** 同じ作者のアプリ「メモる」の紹介 */
    val memoru: String,
)

val JA = Words(
    appName = "アプリ一掃",
    privacyUrl = "https://applications.sucks/privacy",
    sortUnused = "使っていない順",
    sortUnusedNoUsage = "追加が古い順",
    sortNew = "新しい順",
    sortSize = "大きい順",
    sortName = "名前順",
    resetAll = "すべて「残す」に戻す",
    hint = "はじめは全部「残す」です。いらないアプリだけ、タップしてチェックを外してください",
    privacyPolicy = "プライバシーポリシー",
    adChoices = "広告の同意設定",
    loading = "調べています…",
    summaryAllKept = { n -> "入れたアプリ ${n}個 ・ すべて残します" },
    summary = { total, keep, remove -> "入れたアプリ ${total}個 ・ 残す ${keep}個 ・ 削除 ${remove}個" },
    nothingToRemove = "削除できるアプリはありません",
    pickPrompt = "いらないアプリのチェックを外してください",
    deleteButton = { n, size -> "チェックを外した ${n}個を削除（$size）" },
    keep = "残す",
    remove = "削除",
    today = "今日",
    yesterday = "昨日",
    daysAgo = { d -> "${d}日前" },
    monthsAgo = { m -> "約${m}か月前" },
    yearsAgo = { y -> "約${y}年前" },
    added = { a -> "追加: $a" },
    lastUsed = { a -> "最後に使用: $a" },
    usedShort = { a -> "使用: $a" },
    noUsage = "使用記録なし",
    notFromPlay = "Play 以外",
    sep = " ・ ",
    bannerText = "「使用状況へのアクセス」を許可すると、最後に使った日と、データを含めた容量が分かります。" +
        "調べた内容は端末の外には送りません。",
    bannerAction = "許可する（一覧から「アプリ一掃」を選ぶ）",
    usageTitle = "使用状況へのアクセスについて",
    usageMessage = "許可すると、このアプリは次の情報を読み取ります。\n\n" +
        "・各アプリを最後に使った日時\n" +
        "・各アプリが使っている容量（本体・データ・キャッシュ）\n\n" +
        "これらは、どのアプリを使っていないかを一覧に表示するためだけに使います。" +
        "これらの情報は端末の外には送信せず、保存もしません（通信は広告の表示のためだけに行います）。\n\n" +
        "次の画面で「アプリ一掃」を選び、許可をオンにしてください。許可しなくてもアプリは使えます。",
    openSettings = "設定を開く",
    dontAllow = "許可しない",
    usageFallback = "設定 → アプリ → 特別なアプリアクセス → 使用状況へのアクセス から許可してください",
    confirmItem = { label, size -> "・$label（$size）" },
    confirmAgree = { n -> "上の ${n}個のアプリと、そのデータが消えることを確認しました" },
    confirmLead = "次のアプリを削除します。これ以外のアプリは残します。",
    confirmWarning = "削除すると元に戻せません。アプリの中のデータ（ログイン情報・保存した内容など）も消えます。" +
        "このあと Android の確認が 1個ずつ出ます。",
    confirmTitle = { n -> "${n}個のアプリを削除しますか？" },
    startDelete = "削除を始める",
    cancel = "やめる",
    skippedAsk = { n -> "削除しませんでした。残り ${n}個を続けますか？" },
    continueLabel = "続ける",
    stopHere = "ここでやめる",
    removedNone = "削除したアプリはありません",
    removedDone = { n, size -> "${n}個を削除しました（約 $size 空きました）" },
    skippedNote = { n -> "${n}個は削除しませんでした" },
    resultTitle = "一掃が終わりました",
    resultListHead = "削除したアプリ",
    resultMore = { n -> "ほか ${n}個" },
    resultBack = "一覧にもどる",
    adLabel = "広告",
    shareApp = "友だちに教える",
    shareTitle = "「アプリ一掃」を送る",
    shareText = "いらないアプリのチェックを外して、まとめて削除できるアプリ「アプリ一掃」。使っていないアプリがひと目でわかります。",
    shareNote = { n ->
        if (n > 0) "あと${n}回「友だちに教える」を使うと、広告が消えます"
        else "シェアありがとうございます。広告なしで使えます"
    },
    shareThanks = "シェアありがとうございます。広告を消しました",
    memoru = "同じ作者のアプリ「メモる」\n話すだけで、スマホの画面にメモを出しっぱなし ›",
)

val EN = Words(
    appName = "App Sweep",
    privacyUrl = "https://applications.sucks/en/privacy",
    sortUnused = "Least used",
    sortUnusedNoUsage = "Oldest added",
    sortNew = "Newest",
    sortSize = "Largest",
    sortName = "Name",
    resetAll = "Keep all again",
    hint = "Everything starts as \"keep\". Tap only the apps you don't need to untick them.",
    privacyPolicy = "Privacy Policy",
    adChoices = "Ad privacy settings",
    loading = "Checking…",
    summaryAllKept = { n -> "$n apps installed · keeping all" },
    summary = { total, keep, remove -> "$total apps · keep $keep · delete $remove" },
    nothingToRemove = "No apps can be removed",
    pickPrompt = "Untick the apps you don't need",
    deleteButton = { n, size -> "Delete $n unticked ($size)" },
    keep = "Keep",
    remove = "Delete",
    today = "today",
    yesterday = "yesterday",
    daysAgo = { d -> "${d}d ago" },
    monthsAgo = { m -> "~${m}mo ago" },
    yearsAgo = { y -> "~${y}y ago" },
    added = { a -> "Added $a" },
    lastUsed = { a -> "Last used $a" },
    usedShort = { a -> "used $a" },
    noUsage = "Never used",
    notFromPlay = "Not from Play",
    sep = " · ",
    bannerText = "Allow \"Usage access\" to see when each app was last used and its size including data. " +
        "Nothing leaves your device.",
    bannerAction = "Allow (choose \"App Sweep\" in the list)",
    usageTitle = "About usage access",
    usageMessage = "If you allow it, this app reads:\n\n" +
        "• When each app was last used\n" +
        "• How much storage each app uses (app, data, cache)\n\n" +
        "This is used only to show which apps you no longer use. " +
        "It is never sent off your device or stored (the app only goes online to show ads).\n\n" +
        "On the next screen, choose \"App Sweep\" and turn access on. The app also works without it.",
    openSettings = "Open settings",
    dontAllow = "Not now",
    usageFallback = "Go to Settings → Apps → Special app access → Usage access to allow it",
    confirmItem = { label, size -> "• $label ($size)" },
    confirmAgree = { n -> "I have checked that these $n apps and their data will be removed" },
    confirmLead = "These apps will be uninstalled. All other apps are kept.",
    confirmWarning = "This cannot be undone. Data inside the apps (sign-ins, saved content, etc.) is removed too. " +
        "Android will ask you to confirm each one.",
    confirmTitle = { n -> "Uninstall $n apps?" },
    startDelete = "Start",
    cancel = "Cancel",
    skippedAsk = { n -> "That app was not uninstalled. Continue with the remaining $n?" },
    continueLabel = "Continue",
    stopHere = "Stop here",
    removedNone = "No apps were uninstalled",
    removedDone = { n, size -> "Uninstalled $n apps (about $size freed)" },
    skippedNote = { n -> "$n apps were not uninstalled" },
    resultTitle = "Sweep finished",
    resultListHead = "Uninstalled apps",
    resultMore = { n -> "and $n more" },
    resultBack = "Back to the list",
    adLabel = "Advertisement",
    shareApp = "Tell a friend",
    shareTitle = "Share App Sweep",
    shareText = "App Sweep: untick the apps you don't need and uninstall them in one go. It also shows which ones you no longer use.",
    shareNote = { n ->
        when (n) {
            0 -> "Thanks for sharing. The ads are off."
            1 -> "Share 1 more time to turn off the ads"
            else -> "Share $n more times to turn off the ads"
        }
    },
    shareThanks = "Thanks for sharing! The ads are now off.",
    memoru = "From the same maker: memoru\nJust speak, and your note stays on your phone screen ›",
)

/** スマホの言語に合わせた文言 */
fun wordsFor(locale: Locale = Locale.getDefault()): Words = if (locale.language == "ja") JA else EN

/** ストアのページ。どこから来た人かを Play の集計で見分けられるよう、印（utm_source）だけ付ける */
const val SHARE_URL = "https://play.google.com/store/apps/details?id=sucks.applications.sweep&referrer=utm_source%3Dapp_share"

/** ヒンディー語の紹介文（画面は英語のまま、友だちに送る文だけスマホの言語に合わせる） */
private const val SHARE_TEXT_HI =
    "App Sweep: जिन ऐप्स की ज़रूरत नहीं, उनसे टिक हटाइए और उन्हें एक साथ अनइंस्टॉल कीजिए। यह भी दिखता है कि कौन-से ऐप्स अब इस्तेमाल नहीं होते।"

/** 友だちに送る紹介文。スマホの言語に合わせる */
fun shareTextFor(locale: Locale = Locale.getDefault()): String = when (locale.language) {
    "ja" -> JA.shareText
    "hi" -> SHARE_TEXT_HI
    else -> EN.shareText
}
