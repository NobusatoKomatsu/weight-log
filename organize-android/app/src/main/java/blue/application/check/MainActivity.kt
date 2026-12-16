package blue.application.check

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private val io = Executors.newSingleThreadExecutor()
    /** 画面の文言（スマホの言語が日本語なら日本語、それ以外は英語） */
    private val w = wordsFor()
    private lateinit var store: Store

    private var rows: List<AppRow> = emptyList()
    private var icons: Map<String, Drawable> = emptyMap()
    private var hasUsage = false
    private var loaded = false
    private var filter = Filter.ALL
    private var confirmed: Set<String> = emptySet()
    private var fresh: Set<String> = emptySet()
    private var judged: List<Judged> = emptyList()
    /** false＝気になる順の点検、true＝種類ごとの整理 */
    private var byGroup = false
    private var groupOverrides: Map<String, Group> = emptyMap()

    /** 削除の確認画面を出しているアプリ */
    private var deleting: AppRow? = null

    private lateinit var summary: TextView
    private lateinit var usageBanner: View
    private lateinit var newBanner: View
    private lateinit var newBannerText: TextView
    private lateinit var empty: TextView
    private lateinit var list: ListView
    private val filterChips = LinkedHashMap<Filter, TextView>()
    private lateinit var checkTab: TextView
    private lateinit var groupTab: TextView
    private lateinit var planButton: TextView
    private lateinit var hint: TextView
    private val adapter = RowAdapter()
    private var adView: AdView? = null

    /** 「友だちに教える」の回数。決まった回数になったら広告を出さない */
    private lateinit var shares: ShareCount
    private lateinit var shareNote: TextView
    private lateinit var adSlot: LinearLayout

    /** 「メモる」の紹介。この画面を開いてから一度でも入っていたら出さない（消した直後の人にすすめないため） */
    private var memoruLink: View? = null
    private var hadMemoru = false

    private val uninstaller =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { afterUninstall() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shares = ShareCount(this)
        hadMemoru = hasMemoru(this)
        store = Store(this)
        groupOverrides = store.groups
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(buildUi())
        render()
        // 開いたまま回数が変わったとき（閉じているあいだの分は onResume で反映する）
        shares.watch { if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) applyShares() }
    }

    override fun onResume() {
        super.onResume()
        adView?.resume()
        applyShares()
        reload()
    }

    override fun onPause() {
        adView?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        adView?.destroy()
        shares.unwatch()
        super.onDestroy()
        io.shutdownNow()
    }

    // ---------- 画面 ----------

    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            padForSystemBars()
        }

        root.addView(TextView(this).apply {
            text = w.appName
            textSize = 24f
            setTextColor(INK)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(dp(20), dp(16), dp(20), 0)
        })
        summary = TextView(this).apply {
            textSize = 14f
            setTextColor(SUB)
            setPadding(dp(20), dp(2), dp(20), dp(10))
        }
        root.addView(summary)
        // 広告の場所。中身は、画面の部品が全部そろってから入れる
        adSlot = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(adSlot)

        usageBanner = banner(
            w.usageBanner,
            listOf(w.usageBannerAction to { openUsageSettings() }),
        )
        root.addView(usageBanner, margins(dp(16), 0, dp(16), dp(10)))

        newBannerText = TextView(this).apply {
            textSize = 15f
            setTextColor(INK)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        }
        newBanner = banner(
            null,
            listOf(
                w.seeNewOnly to { filter = Filter.NEW; render(); list.setSelection(0) },
                w.markSeen to { markAllSeen() },
            ),
            head = newBannerText,
        )
        root.addView(newBanner, margins(dp(16), 0, dp(16), dp(10)))

        checkTab = chip(w.tabCheck) { byGroup = false; render(); list.setSelection(0) }
        groupTab = chip(w.tabGroups) { byGroup = true; render(); list.setSelection(0) }
        root.addView(chipRow(listOf(checkTab, groupTab)))

        for (f in listOf(Filter.ALL, Filter.BAD, Filter.ASK, Filter.OK, Filter.NEW)) {
            filterChips[f] = chip("") { filter = f; render(); list.setSelection(0) }
        }
        root.addView(chipRow(filterChips.values.toList()))

        list = ListView(this).apply {
            adapter = this@MainActivity.adapter
            divider = null
            clipToPadding = false
            setPadding(0, dp(2), 0, dp(8))
            setOnItemClickListener { _, _, pos, _ ->
                (this@MainActivity.adapter.getItem(pos) as? Judged)?.let { showDetail(it) }
            }
        }
        empty = TextView(this).apply {
            textSize = 15f
            setTextColor(SUB)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(empty, LinearLayout.LayoutParams(-1, 0, 1f))

        planButton = TextView(this).apply {
            text = w.showHomePlan
            textSize = 15f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(CARD)
            gravity = Gravity.CENTER
            background = roundRect(ACCENT, dp(22).toFloat())
            setPadding(dp(12), dp(11), dp(12), dp(11))
            setOnClickListener { showHomePlan() }
        }
        root.addView(planButton, margins(dp(16), dp(6), dp(16), 0))

        hint = TextView(this).apply {
            textSize = 12f
            setTextColor(SUB)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(6), dp(16), 0)
        }
        root.addView(hint)
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(TextView(context).apply {
                text = w.shareApp
                textSize = 14f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(ACCENT)
                setPadding(dp(12), dp(10), dp(12), dp(12))
                setOnClickListener { shareApp() }
            })
            addView(TextView(context).apply {
                text = w.privacyPolicy
                textSize = 12f
                setTextColor(SUB)
                setPadding(dp(12), dp(10), dp(12), dp(12))
                setOnClickListener { openUrl(w.privacyUrl) }
            })
        })

        shareNote = TextView(this).apply {
            text = w.shareNote(shares.left)
            textSize = 12f
            setTextColor(SUB)
            gravity = Gravity.CENTER
            setPadding(dp(16), 0, dp(16), dp(10))
        }
        root.addView(shareNote)
        memoruLink = TextView(this).apply {
            text = w.memoru
            textSize = 12f
            setTextColor(ACCENT)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(4), dp(16), dp(12))
            setOnClickListener { openMemoru(this@MainActivity) }
        }
        root.addView(memoruLink)
        showMemoruIfNew()

        if (!shares.adFree) addAdBanner(adSlot)
        return root
    }

    /** 枠つきのお知らせ。下に、押せる文字を横に並べる */
    private fun banner(message: String?, actions: List<Pair<String, () -> Unit>>, head: TextView? = null): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundRect(CARD, dp(14).toFloat(), dp(2), ACCENT)
            setPadding(dp(14), dp(12), dp(14), dp(8))
            if (head != null) addView(head)
            if (message != null) addView(TextView(context).apply {
                text = message
                textSize = 14f
                setTextColor(INK)
            })
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                for ((label, action) in actions) addView(TextView(context).apply {
                    text = label
                    textSize = 15f
                    setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                    setTextColor(ACCENT)
                    setPadding(0, dp(10), dp(22), dp(6))
                    setOnClickListener { action() }
                })
            })
        }

    /**
     * 上（タイトルのすぐ下）の広告。下の「ホーム画面の案」ボタンやリンクと押し間違えないよう、ボタンのそばには置かない。
     * 広告が読み込まれたときに一覧が動かないよう、先に高さを確保しておく
     */
    private fun addAdBanner(root: LinearLayout) {
        try {
            val widthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
            val size = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(this, widthDp)
            val box = FrameLayout(this).apply { minimumHeight = size.getHeightInPixels(context) }
            root.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
            root.addView(
                View(this).apply { setBackgroundColor(LINE) },
                LinearLayout.LayoutParams(-1, dp(1)).apply { bottomMargin = dp(10) },
            )

            io.execute {
                try {
                    MobileAds.initialize(applicationContext)
                } catch (e: Throwable) {
                    return@execute
                }
                runOnUiThread {
                    if (isDestroyed || shares.adFree) return@runOnUiThread
                    try {
                        val view = AdView(this).apply {
                            adUnitId = BuildConfig.ADMOB_BANNER_ID
                            setAdSize(size)
                        }
                        box.addView(view, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL))
                        adView = view
                        view.loadAd(AdRequest.Builder().build())
                    } catch (e: Throwable) {
                        // 広告が出せなくても、アプリはそのまま使える
                    }
                }
            }
        } catch (e: Throwable) {
            // 同上
        }
    }

    private fun chipRow(views: List<View>): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(16), dp(8))
        }
        for ((i, v) in views.withIndex()) {
            row.addView(v, LinearLayout.LayoutParams(-2, -2).apply { if (i > 0) leftMargin = dp(8) })
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
    }

    private fun margins(l: Int, t: Int, r: Int, b: Int) =
        LinearLayout.LayoutParams(-1, -2).apply { setMargins(l, t, r, b) }

    private fun render() {
        val now = System.currentTimeMillis()
        judged = sortJudged(rows.map {
            val isNew = it.pkg in fresh
            Judged(it, judge(it, now, hasUsage, it.pkg in confirmed, isNew, w), isNew)
        })
        fun count(f: Filter) = judged.count { matches(it, f) }
        // 増えたアプリがなくなったら、その絞り込みのままにしない
        if (filter == Filter.NEW && count(Filter.NEW) == 0) filter = Filter.ALL
        val shown = judged.filter { matches(it, filter) }
        val items: List<Any> = if (!byGroup) shown else sections(shown, ::groupFor).flatMap { listOf<Any>(it) + it.items }
        adapter.show(items, now)
        checkTab.setChipOn(!byGroup)
        groupTab.setChipOn(byGroup)
        planButton.visibility = if (byGroup && loaded && rows.isNotEmpty()) View.VISIBLE else View.GONE
        hint.text = if (byGroup) w.hintGroups else w.hintCheck

        for ((f, chip) in filterChips) {
            val name = when (f) {
                Filter.ALL -> w.filterAll
                Filter.BAD -> w.level(Level.BAD)
                Filter.ASK -> w.level(Level.ASK)
                Filter.OK -> w.level(Level.OK)
                Filter.NEW -> w.filterNew
            }
            chip.text = if (loaded) "$name ${count(f)}" else name
            chip.setChipOn(f == filter)
        }
        filterChips[Filter.NEW]?.visibility = if (count(Filter.NEW) > 0) View.VISIBLE else View.GONE

        usageBanner.visibility = if (loaded && !hasUsage) View.VISIBLE else View.GONE
        newBanner.visibility = if (count(Filter.NEW) > 0) View.VISIBLE else View.GONE
        newBannerText.text = w.newBanner(count(Filter.NEW))

        summary.text = when {
            !loaded -> w.loading
            // 許可がないあいだは点検できていないので、「気になるものはありません」とは言わない
            !hasUsage -> w.summaryNoUsage(rows.size)
            count(Filter.BAD) + count(Filter.ASK) == 0 -> w.summaryClear(rows.size)
            else -> w.summary(rows.size, count(Filter.BAD) + count(Filter.ASK))
        }
        empty.text = when {
            !loaded -> w.loading
            rows.isEmpty() -> w.noApps
            else -> w.noMatch
        }
        empty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        list.visibility = if (shown.isEmpty()) View.GONE else View.VISIBLE
    }

    // ---------- 読み込み ----------

    private fun reload() {
        io.execute {
            val result = try {
                loadApps(applicationContext)
            } catch (e: Exception) {
                Loaded(emptyList(), emptyMap(), false)
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                rows = result.rows
                icons = result.icons
                hasUsage = result.hasUsage
                loaded = true

                val current = rows.map { it.pkg }.toSet()
                // なくなったアプリの覚え書きは捨てる（入れ直したら、もう一度確かめてもらう）
                confirmed = store.confirmed.intersect(current).also { if (it != store.confirmed) store.confirmed = it }
                val seen = store.seen
                if (seen == null) {
                    // 初めての点検では、いま入っているものを基準にする
                    store.seen = current
                } else if (!current.containsAll(seen)) {
                    store.seen = seen.intersect(current)
                }
                fresh = newPackages(current, seen)
                render()
            }
        }
    }

    private fun markAllSeen() {
        store.seen = rows.map { it.pkg }.toSet()
        fresh = emptySet()
        render()
    }

    private fun setConfirmed(pkg: String, on: Boolean) {
        confirmed = if (on) confirmed + pkg else confirmed - pkg
        store.confirmed = confirmed
        if (on && pkg in fresh) {
            // 確かめたアプリは、もう「増えた」に数えない
            fresh = fresh - pkg
            store.seen = (store.seen ?: emptySet()) + pkg
        }
        render()
    }

    // ---------- 種類ごとの整理 ----------

    /** 本人が変えた種類があればそれを、なければ自動で決めた種類を使う */
    private fun groupFor(row: AppRow): Group = groupOverrides[row.pkg] ?: groupOf(row)

    private fun pickGroup(row: AppRow) {
        val groups = Group.entries
        AlertDialog.Builder(this)
            .setTitle(w.pickGroupTitle(row.label))
            .setSingleChoiceItems(groups.map { w.group(it) }.toTypedArray(), groups.indexOf(groupFor(row))) { d, which ->
                groupOverrides = groupOverrides + (row.pkg to groups[which])
                store.groups = groupOverrides
                d.dismiss()
                render()
            }
            .setNegativeButton(w.cancel, null)
            .show()
    }

    /**
     * ホーム画面の並べ方の案。ほかのアプリがホーム画面を並べ替えることは Android ではできないので、
     * 案を見せて、本人に手で並べてもらう
     */
    private fun showHomePlan() {
        val plan = homePlan(judged, System.currentTimeMillis(), ::groupFor)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(6), dp(22), dp(4))
        }
        fun block(title: String, note: String?, apps: List<AppRow>, bg: Int) {
            if (apps.isEmpty()) return
            body.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = roundRect(bg, dp(12).toFloat())
                setPadding(dp(12), dp(10), dp(12), dp(10))
                addView(TextView(context).apply {
                    text = w.planBlock(title, apps.size)
                    textSize = 15f
                    setTextColor(INK)
                    setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                })
                if (note != null) addView(TextView(context).apply { text = note; textSize = 12f; setTextColor(SUB) })
                addView(TextView(context).apply {
                    text = apps.joinToString(w.listSep) { it.label }
                    textSize = 14f
                    setTextColor(INK)
                    setPadding(0, dp(4), 0, 0)
                })
            }, margins(0, dp(8), 0, 0))
        }
        body.addView(TextView(this).apply {
            text = w.planLead
            textSize = 13f
            setTextColor(SUB)
        })
        block(w.planFront, w.planFrontNote(HOME_DAYS), plan.front, Level.OK.bg())
        for ((g, apps) in plan.folders) block(w.planFolder(w.group(g)), null, apps, 0xFFF1F3F5.toInt())
        block(w.planReview, w.planReviewNote, plan.review, Level.ASK.bg())

        AlertDialog.Builder(this)
            .setTitle(w.planTitle)
            .setView(ScrollView(this).apply { addView(body) })
            .setPositiveButton(w.close, null)
            .show()
    }

    /** 許可の画面を開く前に、何を調べて何に使うのかを伝える */
    private fun openUsageSettings() {
        AlertDialog.Builder(this)
            .setTitle(w.usageTitle)
            .setMessage(w.usageMessage)
            .setPositiveButton(w.openSettings) { _, _ ->
                try {
                    startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                } catch (e: Exception) {
                    Toast.makeText(this, w.usageFallback, Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton(w.dontAllow, null)
            .show()
    }

    /** 「友だちに教える」の回数を画面に反映する。決まった回数になっていたら、出ている広告を片づける */
    private fun applyShares() {
        shareNote.text = w.shareNote(shares.left)
        showMemoruIfNew()
        if (!shares.adFree || adSlot.childCount == 0) return
        adView?.destroy()
        adView = null
        adSlot.removeAllViews()
        Toast.makeText(this, w.shareThanks, Toast.LENGTH_LONG).show()
    }

    /** 「メモる」の紹介を出すか決める。入れている人と、広告を消した人には出さない */
    private fun showMemoruIfNew() {
        if (hasMemoru(this)) hadMemoru = true
        memoruLink?.visibility = if (hadMemoru || shares.adFree) View.GONE else View.VISIBLE
    }

    /**
     * 友だちに教える。スマホの共有メニューを開く（LINE や WhatsApp など、その人のスマホに入っているアプリが並ぶ）。
     * 送るのは紹介の文とストアのリンクだけで、調べたアプリの情報は入れない
     */
    private fun shareApp() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, w.appName)
            putExtra(Intent.EXTRA_TEXT, shareTextFor() + "\n" + SHARE_URL)
        }
        try {
            startActivity(Intent.createChooser(send, w.shareTitle, shareCallback(this)))
        } catch (e: Exception) {
            Toast.makeText(this, SHARE_URL, Toast.LENGTH_LONG).show()
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Toast.makeText(this, url, Toast.LENGTH_LONG).show()
        }
    }

    // ---------- アプリごとの詳細 ----------

    private fun showDetail(j: Judged) {
        val row = j.row
        val now = System.currentTimeMillis()
        val date = SimpleDateFormat(w.dateFormat, Locale.getDefault())
        fun day(t: Long) = w.dayWithAgo(date.format(Date(t)), ago(t, now, w))

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(4))
        }
        body.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply { setImageDrawable(icons[row.pkg]) }, LinearLayout.LayoutParams(dp(48), dp(48)))
            addView(TextView(context).apply {
                text = row.label
                textSize = 19f
                setTextColor(INK)
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(14) })
        })
        body.addView(TextView(this).apply {
            text = (listOf(w.level(j.verdict.level)) + j.verdict.reasons).joinToString(w.sep)
            textSize = 14f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(j.verdict.level.ink())
            background = roundRect(j.verdict.level.bg(), dp(10).toFloat())
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }, margins(0, dp(12), 0, dp(6)))

        fun fact(name: String, value: String) = body.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(6), 0, 0)
            addView(TextView(context).apply { text = name; textSize = 13f; setTextColor(SUB) }, LinearLayout.LayoutParams(dp(104), -2))
            addView(TextView(context).apply { text = value; textSize = 14f; setTextColor(INK) }, LinearLayout.LayoutParams(0, -2, 1f))
        })
        fact(w.factInstalled, day(row.installed))
        fact(
            w.factLastUsed, when {
                row.lastUsed > 0 -> day(row.lastUsed)
                hasUsage -> w.noUsage
                else -> w.lastUsedUnknown
            }
        )
        fact(
            w.factSize, if (hasUsage) w.sizeBreakdown(sizeLabel(row.bytes), sizeLabel(row.appBytes), sizeLabel(row.dataBytes), sizeLabel(row.cacheBytes))
            else w.sizeAppOnly(sizeLabel(row.appBytes))
        )
        fact(w.factSource, sourceLabel(this, row, w))
        fact(w.factGroup, w.group(groupFor(row)))
        fact(w.factPackage, row.pkg)

        val dialog = AlertDialog.Builder(this)
            .setView(ScrollView(this).apply { addView(body) })
            .setNegativeButton(w.close, null)
            .create()

        fun action(label: String, color: Int, filled: Boolean = false, onClick: () -> Unit) = body.addView(TextView(this).apply {
            text = label
            textSize = 15f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(if (filled) CARD else color)
            background = if (filled) roundRect(color, dp(22).toFloat()) else roundRect(CARD, dp(22).toFloat(), dp(1), color)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            setOnClickListener { dialog.dismiss(); onClick() }
        }, margins(0, dp(10), 0, 0))

        val isConfirmed = row.pkg in confirmed
        if (isConfirmed) action(w.unconfirm, ACCENT) { setConfirmed(row.pkg, false) }
        else action(w.confirm, ACCENT, filled = true) { setConfirmed(row.pkg, true) }
        action(w.changeGroup(w.group(groupFor(row))), INK) { pickGroup(row) }
        action(w.openStore, INK) { openStorePage(row.pkg) }
        action(w.openAppSettings, INK) {
            try {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${row.pkg}")))
            } catch (e: Exception) {
                Toast.makeText(this, w.settingsFailed, Toast.LENGTH_LONG).show()
            }
        }
        action(w.deleteApp, DANGER) { uninstall(row) }

        dialog.show()
    }

    private fun openStorePage(pkg: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).setPackage(PLAY_STORE))
        } catch (e: Exception) {
            openUrl("https://play.google.com/store/apps/details?id=$pkg")
        }
    }

    // ---------- 削除（1 個ずつ。確認は Android の画面が出す） ----------

    private fun uninstall(row: AppRow) {
        deleting = row
        val uri = Uri.parse("package:${row.pkg}")
        try {
            // 結果を返してもらう指定にすると、削除が終わってから戻ってくる
            @Suppress("DEPRECATION")
            uninstaller.launch(Intent(Intent.ACTION_UNINSTALL_PACKAGE, uri).putExtra(Intent.EXTRA_RETURN_RESULT, true))
        } catch (e: Exception) {
            try {
                uninstaller.launch(Intent(Intent.ACTION_DELETE, uri))
            } catch (e2: Exception) {
                deleting = null
                Toast.makeText(this, w.deleteFailed, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun afterUninstall() {
        val row = deleting ?: return
        deleting = null
        if (!isInstalled(this, row.pkg)) {
            Toast.makeText(this, w.deleted(row.label, sizeLabel(row.bytes)), Toast.LENGTH_LONG).show()
        }
        reload()
    }

    // ---------- 一覧の 1 件 ----------

    private class Holder(val card: View, val icon: ImageView, val name: TextView, val why: TextView, val facts: TextView, val mark: TextView)

    private inner class RowAdapter : BaseAdapter() {
        /** Judged（アプリ）か Section（種類の見出し） */
        private var items: List<Any> = emptyList()
        private var now = 0L

        fun show(items: List<Any>, now: Long) {
            this.items = items
            this.now = now
            notifyDataSetChanged()
        }

        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getViewTypeCount() = 2
        override fun getItemViewType(position: Int) = if (items[position] is Section) 1 else 0
        override fun isEnabled(position: Int) = items[position] is Judged
        override fun areAllItemsEnabled() = false

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val item = items[position]
            if (item is Section) return header(item, convertView)
            val view = convertView ?: newRow()
            val h = view.tag as Holder
            val j = item as Judged
            val level = j.verdict.level
            h.card.background = roundRect(level.bg(), dp(14).toFloat())
            h.icon.setImageDrawable(icons[j.row.pkg])
            h.name.text = j.row.label
            h.why.text = j.verdict.reasons.joinToString(w.sep)
            h.why.setTextColor(level.ink())
            h.why.visibility = if (j.verdict.reasons.isEmpty()) View.GONE else View.VISIBLE
            h.facts.text = factsLabel(j.row, now, w)
            h.mark.text = w.level(level)
            h.mark.setTextColor(level.ink())
            return view
        }

        /** 種類の見出し。同じ種類が 2 個以上あるときは、見くらべるよう声をかける */
        private fun header(s: Section, convertView: View?): View {
            val c = this@MainActivity
            val view = (convertView as? LinearLayout) ?: LinearLayout(c).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(14), dp(20), dp(2))
                addView(TextView(c).apply { textSize = 17f; setTextColor(INK); setTypeface(Typeface.DEFAULT, Typeface.BOLD) })
                addView(TextView(c).apply { textSize = 12f; setTextColor(SUB) })
            }
            (view.getChildAt(0) as TextView).text = w.sectionHead(w.group(s.group), s.items.size, sizeLabel(s.bytes))
            (view.getChildAt(1) as TextView).apply {
                text = w.sectionNote(s.items.size)
                visibility = if (s.items.size >= 2 && s.group != Group.OTHER) View.VISIBLE else View.GONE
            }
            return view
        }

        private fun newRow(): View {
            val c = this@MainActivity
            val icon = ImageView(c)
            val name = TextView(c).apply {
                textSize = 16f
                setTextColor(INK)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val why = TextView(c).apply {
                textSize = 13f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }
            val facts = TextView(c).apply {
                textSize = 12f
                setTextColor(SUB)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val mark = TextView(c).apply {
                textSize = 13f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            }
            val texts = LinearLayout(c).apply {
                orientation = LinearLayout.VERTICAL
                addView(name)
                addView(why)
                addView(facts)
            }
            val card = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(10), dp(14), dp(10))
                addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)))
                addView(texts, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(14); rightMargin = dp(8) })
                addView(mark)
            }
            // 色のついた札のあいだに、白いすきまを空ける
            return FrameLayout(c).apply {
                setPadding(dp(12), dp(4), dp(12), dp(4))
                addView(card, FrameLayout.LayoutParams(-1, -2))
                tag = Holder(card, icon, name, why, facts, mark)
            }
        }
    }
}
