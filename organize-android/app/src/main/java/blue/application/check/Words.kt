package blue.application.check

import java.util.Locale

/**
 * 画面の文言。スマホの言語が日本語なら JA、それ以外は EN を使う。
 * 数や名前が入るものは関数にしている（言語によって語順が違うため）
 */
class Words(
    val appName: String,
    val privacyUrl: String,
    val dateFormat: String,
    val sep: String,
    val listSep: String,
    // 点検の結果と理由
    val level: (Level) -> String,
    val confirmed: String,
    val newSinceLast: String,
    val notFromPlay: String,
    val noUsage: String,
    val idle: (days: Int) -> String,
    val recentlyUsed: String,
    val unknownUsage: String,
    // 一覧の 3 行目
    val today: String,
    val yesterday: String,
    val daysAgo: (Long) -> String,
    val monthsAgo: (Long) -> String,
    val yearsAgo: (Long) -> String,
    val added: (String) -> String,
    val used: (String) -> String,
    // 種類
    val group: (Group) -> String,
    // 一覧の画面
    val usageBanner: String,
    val usageBannerAction: String,
    val seeNewOnly: String,
    val markSeen: String,
    val tabCheck: String,
    val tabGroups: String,
    val showHomePlan: String,
    val privacyPolicy: String,
    val hintGroups: String,
    val hintCheck: String,
    val filterAll: String,
    val filterNew: String,
    val newBanner: (Int) -> String,
    val loading: String,
    val summaryNoUsage: (Int) -> String,
    val summaryClear: (Int) -> String,
    val summary: (total: Int, toCheck: Int) -> String,
    val noApps: String,
    val noMatch: String,
    val sectionHead: (group: String, count: Int, size: String) -> String,
    val sectionNote: (Int) -> String,
    // 種類を変える・ホーム画面の案
    val pickGroupTitle: (String) -> String,
    val cancel: String,
    val close: String,
    val planTitle: String,
    val planLead: String,
    val planBlock: (title: String, count: Int) -> String,
    val planFront: String,
    val planFrontNote: (days: Int) -> String,
    val planFolder: (String) -> String,
    val planReview: String,
    val planReviewNote: String,
    // 使用状況の許可
    val usageTitle: String,
    val usageMessage: String,
    val openSettings: String,
    val dontAllow: String,
    val usageFallback: String,
    // 詳細
    val factInstalled: String,
    val factLastUsed: String,
    val dayWithAgo: (date: String, ago: String) -> String,
    val lastUsedUnknown: String,
    val factSize: String,
    val sizeBreakdown: (total: String, app: String, data: String, cache: String) -> String,
    val sizeAppOnly: (String) -> String,
    val factSource: String,
    val factGroup: String,
    val factPackage: String,
    val sourceUnknown: String,
    val sourceOther: (String) -> String,
    val unconfirm: String,
    val confirm: String,
    val changeGroup: (String) -> String,
    val openStore: String,
    val openAppSettings: String,
    val settingsFailed: String,
    val deleteApp: String,
    val deleteFailed: String,
    val deleted: (label: String, size: String) -> String,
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
    appName = "アプリ整理",
    privacyUrl = "https://application.blue/privacy",
    dateFormat = "yyyy年M月d日",
    sep = " ・ ",
    listSep = "、",
    level = {
        when (it) {
            Level.OK -> "使っていい"
            Level.NONE -> "未点検"
            Level.ASK -> "大丈夫？"
            Level.BAD -> "アカンで！"
        }
    },
    confirmed = "確認済み",
    newSinceLast = "前回の点検のあとに増えた",
    notFromPlay = "Play 以外から入った",
    noUsage = "使用記録なし",
    idle = { "${it}日以上使っていない" },
    recentlyUsed = "最近使っている",
    unknownUsage = "使っているか分かりません（許可が必要）",
    today = "今日",
    yesterday = "昨日",
    daysAgo = { "${it}日前" },
    monthsAgo = { "約${it}か月前" },
    yearsAgo = { "約${it}年前" },
    added = { "追加: $it" },
    used = { "使用: $it" },
    group = { it.title },
    usageBanner = "「使用状況へのアクセス」を許可すると、最後に使った日と、データを含めた容量が分かり、" +
        "使っていないアプリを見分けられます。調べた内容は端末の外には送りません。",
    usageBannerAction = "許可する（一覧から「アプリ整理」を選ぶ）",
    seeNewOnly = "増えたアプリだけ見る",
    markSeen = "見たことにする",
    tabCheck = "気になる順に点検",
    tabGroups = "種類ごとに整理",
    showHomePlan = "ホーム画面の並べ方の案を見る",
    privacyPolicy = "プライバシーポリシー",
    hintGroups = "種類はアプリの名前などからの推測で、外れることがあります（当たらないものは「そのほか」）。アプリをタップすると種類を変えられます",
    hintCheck = "アプリをタップすると、くわしい内容を見て「確認済み」にしたり、削除したりできます",
    filterAll = "すべて",
    filterNew = "増えた",
    newBanner = { "前回の点検から ${it}個増えました" },
    loading = "調べています…",
    summaryNoUsage = { "あとから入ったアプリ ${it}個 ・ 許可すると色分けして点検できます" },
    summaryClear = { "あとから入ったアプリ ${it}個 ・ 気になるものはありません" },
    summary = { total, toCheck -> "あとから入ったアプリ ${total}個 ・ 確かめたいもの ${toCheck}個" },
    noApps = "あとから入ったアプリはありません",
    noMatch = "あてはまるアプリはありません",
    sectionHead = { group, count, size -> "$group　${count}個 ・ $size" },
    sectionNote = { "同じ種類が ${it}個あります（使っていない順）" },
    pickGroupTitle = { "「$it」の種類" },
    cancel = "やめる",
    close = "閉じる",
    planTitle = "ホーム画面の並べ方の案",
    planLead = "ホーム画面は、このアプリからは並べ替えられません。下の案を見ながら、アイコンを長押しして動かしてください。" +
        "アイコンをほかのアイコンに重ねるとフォルダになります。",
    planBlock = { title, count -> "$title（${count}個）" },
    planFront = "1 枚目に置く",
    planFrontNote = { "この ${it}日のうちに使ったアプリ" },
    planFolder = { "フォルダ「$it」" },
    planReview = "並べる前に確かめる",
    planReviewNote = "「大丈夫？」「アカンで！」のアプリ。いらなければ削除、使うなら「確認済み」に",
    usageTitle = "使用状況へのアクセスについて",
    usageMessage = "許可すると、このアプリは次の情報を読み取ります。\n\n" +
        "・各アプリを最後に使った日時\n" +
        "・各アプリが使っている容量（本体・データ・キャッシュ）\n\n" +
        "これらは、使っていないアプリや覚えのないアプリを一覧で見分けるためだけに使います。" +
        "これらの情報は端末の外には送信しません（通信は広告の表示のためだけに行います）。\n\n" +
        "次の画面で「アプリ整理」を選び、許可をオンにしてください。許可しなくてもアプリは使えます。",
    openSettings = "設定を開く",
    dontAllow = "許可しない",
    usageFallback = "設定 → アプリ → 特別なアプリアクセス → 使用状況へのアクセス から許可してください",
    factInstalled = "入った日",
    factLastUsed = "最後に使った日",
    dayWithAgo = { date, ago -> "$date（$ago）" },
    lastUsedUnknown = "分かりません（使用状況の許可が必要）",
    factSize = "容量",
    sizeBreakdown = { total, app, data, cache -> "$total（本体 $app ・ データ $data ・ キャッシュ $cache）" },
    sizeAppOnly = { "本体 $it（データは使用状況の許可が必要）" },
    factSource = "入手元",
    factGroup = "種類",
    factPackage = "パッケージ名",
    sourceUnknown = "不明（Google Play 以外）",
    sourceOther = { "$it（Google Play 以外）" },
    unconfirm = "「確認済み」を取り消す",
    confirm = "確認済みにする（使っていい）",
    changeGroup = { "種類を変える（いま：$it）" },
    openStore = "Play ストアのページを見る",
    openAppSettings = "Android の設定で見る（権限・通知など）",
    settingsFailed = "設定を開けませんでした",
    deleteApp = "このアプリを削除する",
    deleteFailed = "削除の画面を開けませんでした",
    deleted = { label, size -> "「$label」を削除しました（約 $size 空きました）" },
    shareApp = "友だちに教える",
    shareTitle = "「アプリ整理」を送る",
    shareText = "入っているアプリを、信号の色で点検できるアプリ「アプリ整理」。覚えのないアプリや、使っていないアプリがひと目でわかります。",
    shareNote = { n ->
        if (n > 0) "あと${n}回「友だちに教える」を使うと、広告が消えます"
        else "シェアありがとうございます。広告なしで使えます"
    },
    shareThanks = "シェアありがとうございます。広告を消しました",
    memoru = "同じ作者のアプリ「メモる」：話すだけで画面にメモ ›",
)

private fun plural(n: Long, one: String, many: String) = if (n == 1L) "$n $one" else "$n $many"
private fun apps(n: Int) = plural(n.toLong(), "app", "apps")

val EN = Words(
    appName = "App Check",
    privacyUrl = "https://application.blue/en/privacy",
    dateFormat = "MMM d, yyyy",
    sep = " · ",
    listSep = ", ",
    level = {
        when (it) {
            Level.OK -> "Good to go"
            Level.NONE -> "Unknown"
            Level.ASK -> "Is this OK?"
            Level.BAD -> "Watch out!"
        }
    },
    confirmed = "Checked",
    newSinceLast = "Added since your last check",
    notFromPlay = "Not from Google Play",
    noUsage = "Never opened",
    idle = { "Not used for $it+ days" },
    recentlyUsed = "Used recently",
    unknownUsage = "Usage unknown (permission needed)",
    today = "today",
    yesterday = "yesterday",
    daysAgo = { "$it days ago" },
    monthsAgo = { "about ${plural(it, "month", "months")} ago" },
    yearsAgo = { "about ${plural(it, "year", "years")} ago" },
    added = { "Added $it" },
    used = { "Used $it" },
    group = { it.titleEn },
    usageBanner = "Allow usage access to see when each app was last used and how much space it takes with its data, " +
        "so you can spot the apps you don't use. Nothing leaves your device.",
    usageBannerAction = "Allow (choose \"App Check\" in the list)",
    seeNewOnly = "Show new apps only",
    markSeen = "Mark as seen",
    tabCheck = "Check by priority",
    tabGroups = "Tidy by kind",
    showHomePlan = "See a home screen plan",
    privacyPolicy = "Privacy Policy",
    hintGroups = "Kinds are guessed from app names and can be wrong (unmatched apps go to \"Other\"). Tap an app to change its kind.",
    hintCheck = "Tap an app to see its details, mark it as checked, or uninstall it.",
    filterAll = "All",
    filterNew = "New",
    newBanner = { "${apps(it)} added since your last check" },
    loading = "Checking…",
    summaryNoUsage = { "${apps(it)} installed · Allow usage access to colour-code them" },
    summaryClear = { "${apps(it)} installed · Nothing to check" },
    summary = { total, toCheck -> "${apps(total)} installed · $toCheck to check" },
    noApps = "No installed apps found",
    noMatch = "No apps match",
    sectionHead = { group, count, size -> "$group  ${apps(count)} · $size" },
    sectionNote = { "${apps(it)} of the same kind (least used first)" },
    pickGroupTitle = { "Kind of \"$it\"" },
    cancel = "Cancel",
    close = "Close",
    planTitle = "Home screen plan",
    planLead = "This app can't rearrange your home screen. Use the plan below and move the icons yourself: " +
        "touch and hold an icon to drag it, and drop it on another icon to make a folder.",
    planBlock = { title, count -> "$title ($count)" },
    planFront = "Keep on the first page",
    planFrontNote = { "Apps you used in the last $it days" },
    planFolder = { "Folder \"$it\"" },
    planReview = "Check before arranging",
    planReviewNote = "Apps marked \"Is this OK?\" or \"Watch out!\". Uninstall them, or mark them as checked if you use them.",
    usageTitle = "About usage access",
    usageMessage = "If you allow it, this app reads:\n\n" +
        "• when each app was last used\n" +
        "• how much storage each app uses (app, data and cache)\n\n" +
        "This is used only to help you tell apart the apps you don't use or don't remember installing. " +
        "This information never leaves your device (the app connects to the internet only to show ads).\n\n" +
        "On the next screen, choose \"App Check\" and turn the permission on. The app also works without it.",
    openSettings = "Open settings",
    dontAllow = "Don't allow",
    usageFallback = "Allow it in Settings → Apps → Special app access → Usage access",
    factInstalled = "Installed",
    factLastUsed = "Last used",
    dayWithAgo = { date, ago -> "$date ($ago)" },
    lastUsedUnknown = "Unknown (usage access needed)",
    factSize = "Size",
    sizeBreakdown = { total, app, data, cache -> "$total (app $app · data $data · cache $cache)" },
    sizeAppOnly = { "App $it (data needs usage access)" },
    factSource = "Source",
    factGroup = "Kind",
    factPackage = "Package",
    sourceUnknown = "Unknown (not Google Play)",
    sourceOther = { "$it (not Google Play)" },
    unconfirm = "Remove the \"Checked\" mark",
    confirm = "Mark as checked (good to go)",
    changeGroup = { "Change kind (now: $it)" },
    openStore = "View on Google Play",
    openAppSettings = "Open in Android settings (permissions, notifications)",
    settingsFailed = "Couldn't open settings",
    deleteApp = "Uninstall this app",
    deleteFailed = "Couldn't open the uninstall screen",
    deleted = { label, size -> "Uninstalled \"$label\" (about $size freed)" },
    shareApp = "Tell a friend",
    shareTitle = "Share App Check",
    shareText = "App Check shows your installed apps in traffic-light colours, so you can spot the ones you don't use or don't remember installing.",
    shareNote = { n ->
        when (n) {
            0 -> "Thanks for sharing. The ads are off."
            1 -> "Share 1 more time to turn off the ads"
            else -> "Share $n more times to turn off the ads"
        }
    },
    shareThanks = "Thanks for sharing! The ads are now off.",
    memoru = "From the same maker: memoru, notes on your screen ›",
)

fun wordsFor(locale: Locale = Locale.getDefault()): Words = if (locale.language == "ja") JA else EN

/** ストアのページ。どこから来た人かを Play の集計で見分けられるよう、印（utm_source）だけ付ける */
const val SHARE_URL = "https://play.google.com/store/apps/details?id=blue.application.check&referrer=utm_source%3Dapp_share"

/** ヒンディー語の紹介文（画面は英語のまま、友だちに送る文だけスマホの言語に合わせる） */
private const val SHARE_TEXT_HI =
    "App Check: आपके फ़ोन के ऐप्स को ट्रैफ़िक लाइट के रंगों में दिखाता है। जो ऐप्स आप इस्तेमाल नहीं करते या जिन्हें इंस्टॉल करना याद नहीं, वे तुरंत दिख जाते हैं।"

/** 友だちに送る紹介文。スマホの言語に合わせる */
fun shareTextFor(locale: Locale = Locale.getDefault()): String = when (locale.language) {
    "ja" -> JA.shareText
    "hi" -> SHARE_TEXT_HI
    else -> EN.shareText
}
