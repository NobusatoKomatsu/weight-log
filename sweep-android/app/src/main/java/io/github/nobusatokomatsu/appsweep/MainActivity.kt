package io.github.nobusatokomatsu.appsweep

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
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.concurrent.Executors

/** 結果の画面に名前を出すアプリの数の上限（多すぎると広告が画面のずっと下になるため） */
private const val RESULT_LIST_MAX = 8

class MainActivity : ComponentActivity() {

    /** 画面の文言（スマホの言語が日本語以外なら英語） */
    private val w = wordsFor()

    private val io = Executors.newSingleThreadExecutor()

    private var rows: List<AppRow> = emptyList()
    private var icons: Map<String, Drawable> = emptyMap()
    private var hasUsage = false
    private var loaded = false
    private var sort = Sort.UNUSED
    /**
     * チェックを外した（削除する）アプリ。ここに入っていないアプリはすべて残す。
     * 誤って消さないよう保存はしない。アプリを開き直すと、すべて「残す」に戻る
     */
    private val remove = HashSet<String>()

    // 連続削除の進み具合
    private val queue = ArrayDeque<String>()
    private var current: String? = null
    private var removed = 0
    private var skipped = 0
    private var freed = 0L
    /** 今回の連続削除で消したアプリ（名前と容量）。結果の画面に出す */
    private val removedApps = ArrayList<Pair<String, Long>>()

    private lateinit var summary: TextView
    private lateinit var banner: View
    private lateinit var empty: TextView
    private lateinit var list: ListView
    private lateinit var deleteButton: TextView
    private lateinit var resetChip: TextView
    private val sortChips = HashMap<Sort, TextView>()
    private val adapter = RowAdapter()
    private var adView: AdView? = null

    /** 「友だちに教える」の回数。決まった回数になったら広告を出さない */
    private lateinit var shares: ShareCount
    private lateinit var shareNote: TextView
    private lateinit var adSlot: LinearLayout

    /** 「アプリ整理」の紹介。この画面を開いてから一度でも入っていたら出さない（消した直後の人にすすめないため） */
    private var nextAppLink: View? = null
    private var hadNextApp = false
    private var adStarted = false
    private var adChoicesLink: TextView? = null

    // 結果の画面（削除が終わったあと）。一覧の画面の上に重ねて出し、もどるときに外す
    private lateinit var frame: FrameLayout
    private lateinit var mainView: View
    private var resultView: View? = null
    private var resultAd: AdView? = null
    private var resultAdSection: View? = null
    private var resultNote: TextView? = null
    private val backFromResult = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = closeResult()
    }

    private val uninstaller =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { afterUninstall() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shares = ShareCount(this)
        hadNextApp = hasNextApp(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        frame = FrameLayout(this)
        mainView = buildUi()
        frame.addView(mainView, FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)
        onBackPressedDispatcher.addCallback(this, backFromResult)
        render()
        // 開いたまま回数が変わったとき（閉じているあいだの分は onResume で反映する）
        shares.watch { if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) applyShares() }
    }

    override fun onResume() {
        super.onResume()
        adView?.resume()
        resultAd?.resume()
        applyShares()
        // 削除の確認画面から戻るたびに読み直さない（最後にまとめて読み直す）
        if (current == null) reload()
    }

    override fun onPause() {
        adView?.pause()
        resultAd?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        adView?.destroy()
        resultAd?.destroy()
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

        banner = buildBanner()
        root.addView(banner, margins(dp(16), 0, dp(16), dp(10)))

        root.addView(chipRow(
            listOf(
                Sort.UNUSED to w.sortUnused,
                Sort.NEW to w.sortNew,
                Sort.SIZE to w.sortSize,
                Sort.NAME to w.sortName,
            ).map { (s, label) ->
                chip(label) { sort = s; render(); list.setSelection(0) }.also { sortChips[s] = it }
            }
        ))

        resetChip = chip(w.resetAll) { remove.clear(); render() }
        root.addView(chipRow(listOf(resetChip)))

        list = ListView(this).apply {
            adapter = this@MainActivity.adapter
            divider = null
            clipToPadding = false
            setPadding(0, dp(4), 0, dp(8))
            setOnItemClickListener { _, _, pos, _ -> toggle(this@MainActivity.adapter.getItem(pos)) }
        }
        empty = TextView(this).apply {
            textSize = 15f
            setTextColor(SUB)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(empty, LinearLayout.LayoutParams(-1, 0, 1f))

        root.addView(TextView(this).apply {
            text = w.hint
            textSize = 12f
            setTextColor(SUB)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(6), dp(16), 0)
        })

        deleteButton = TextView(this).apply {
            textSize = 17f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(CARD)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(15), dp(16), dp(15))
            setOnClickListener { confirmDelete() }
        }
        root.addView(deleteButton, margins(dp(16), dp(8), dp(16), dp(4)))

        // 広告の同意設定は、同意の確認が必要な地域（ヨーロッパなど）でだけ出す
        val adChoices = TextView(this).apply {
            text = w.adChoices
            textSize = 12f
            setTextColor(SUB)
            setPadding(dp(10), dp(6), dp(10), dp(10))
            visibility = View.GONE
            setOnClickListener { openAdChoices() }
        }
        adChoicesLink = adChoices
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(TextView(context).apply {
                text = w.shareApp
                textSize = 14f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(INK)
                setPadding(dp(10), dp(6), dp(10), dp(10))
                setOnClickListener { shareApp() }
            })
            addView(TextView(context).apply {
                text = w.privacyPolicy
                textSize = 12f
                setTextColor(SUB)
                setPadding(dp(10), dp(6), dp(10), dp(10))
                setOnClickListener { openPrivacyPolicy() }
            })
            addView(adChoices)
        })

        shareNote = TextView(this).apply {
            text = w.shareNote(shares.left)
            textSize = 12f
            setTextColor(SUB)
            gravity = Gravity.CENTER
            setPadding(dp(16), 0, dp(16), dp(10))
        }
        root.addView(shareNote)

        if (!shares.adFree) addAdBanner(adSlot)
        return root
    }

    /**
     * 上（タイトルのすぐ下）の広告。削除ボタンと押し間違えないよう、ボタンのそばには置かない。
     * 広告が読み込まれたときに一覧やボタンが動かないよう、先に高さを確保しておく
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

            // 同意の確認が必要な地域では、先に同意の画面を出す。広告は、出してよいと分かってから読み込む
            val consent = UserMessagingPlatform.getConsentInformation(this)
            val start = { if (!shares.adFree && consent.canRequestAds()) loadBanner(box, size) }
            consent.requestConsentInfoUpdate(
                this,
                ConsentRequestParameters.Builder().build(),
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(this) {
                        showAdChoicesIfRequired(consent)
                        start()
                    }
                },
                { start() },  // 確認できなかったときは、前回までの同意の結果に従う
            )
            showAdChoicesIfRequired(consent)
            start()
        } catch (e: Throwable) {
            // 同上
        }
    }

    private fun loadBanner(box: FrameLayout, size: AdSize) {
        if (adStarted) return
        adStarted = true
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
    }

    private fun showAdChoicesIfRequired(consent: ConsentInformation) {
        val required = consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        adChoicesLink?.visibility = if (required && !shares.adFree) View.VISIBLE else View.GONE
    }

    private fun openAdChoices() {
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(this) { }
        } catch (e: Throwable) {
            // 開けなくても、アプリはそのまま使える
        }
    }

    private fun buildBanner(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundRect(CARD, dp(14).toFloat(), dp(2), INK)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        addView(TextView(context).apply {
            text = w.bannerText
            textSize = 14f
            setTextColor(INK)
        })
        addView(TextView(context).apply {
            text = w.bannerAction
            textSize = 15f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(DANGER)
            setPadding(0, dp(10), 0, dp(2))
            setOnClickListener { openUsageSettings() }
        })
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
        adapter.show(sortRows(rows, sort), now)
        for ((s, chip) in sortChips) chip.setChipOn(s == sort)
        // 使用状況の許可がないあいだは、最後に使った日が分からないので、入れた日の古い順になる
        sortChips[Sort.UNUSED]?.text = if (loaded && !hasUsage) w.sortUnusedNoUsage else w.sortUnused
        banner.visibility = if (loaded && !hasUsage) View.VISIBLE else View.GONE

        summary.text = when {
            !loaded -> w.loading
            remove.isEmpty() -> w.summaryAllKept(rows.size)
            else -> w.summary(rows.size, rows.size - remove.size, remove.size)
        }
        val nothing = loaded && rows.isEmpty()
        empty.text = if (loaded) w.nothingToRemove else w.loading
        empty.visibility = if (!loaded || nothing) View.VISIBLE else View.GONE
        list.visibility = if (!loaded || nothing) View.GONE else View.VISIBLE

        val picked = rows.filter { it.pkg in remove }
        // 出したり消したりすると一覧が上下に動いて押し間違えるので、常に出しておき、使えないときは薄くする
        resetChip.isEnabled = picked.isNotEmpty()
        resetChip.alpha = if (picked.isEmpty()) 0.4f else 1f
        deleteButton.text = when {
            !loaded -> w.loading
            picked.isEmpty() -> w.pickPrompt
            else -> w.deleteButton(picked.size, sizeLabel(picked.sumOf { it.bytes }))
        }
        deleteButton.isEnabled = picked.isNotEmpty()
        deleteButton.background = roundRect(if (picked.isEmpty()) OFF else DANGER, dp(26).toFloat())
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
                // なくなったアプリの印は捨てる
                remove.retainAll(rows.map { it.pkg }.toSet())
                render()
            }
        }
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
        resultNote?.text = w.shareNote(shares.left)
        showNextAppIfNew()
        if (!shares.adFree || adSlot.childCount == 0) return
        adView?.destroy()
        adView = null
        adSlot.removeAllViews()
        resultAd?.destroy()
        resultAd = null
        resultAdSection?.visibility = View.GONE
        adChoicesLink?.visibility = View.GONE
        Toast.makeText(this, w.shareThanks, Toast.LENGTH_LONG).show()
    }

    /** 「アプリ整理」の紹介を出すか決める。入れている人には出さない（広告を消した人にも、この紹介は出す） */
    private fun showNextAppIfNew() {
        if (hasNextApp(this)) hadNextApp = true
        nextAppLink?.visibility = if (hadNextApp) View.GONE else View.VISIBLE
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

    private fun openPrivacyPolicy() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(w.privacyUrl)))
        } catch (e: Exception) {
            Toast.makeText(this, w.privacyUrl, Toast.LENGTH_LONG).show()
        }
    }

    // ---------- 選ぶ ----------

    private fun toggle(row: AppRow) {
        if (current != null) return
        if (!remove.remove(row.pkg)) remove += row.pkg
        render()
    }

    // ---------- 削除 ----------

    /**
     * 削除の前の最終確認。消すアプリを省略せずに全部見せ、
     * 「確認しました」にチェックを入れるまで削除のボタンを押せないようにする
     */
    private fun confirmDelete() {
        if (current != null) return
        val picked = sortRows(rows, Sort.NAME).filter { it.pkg in remove }
        if (picked.isEmpty()) return

        val names = TextView(this).apply {
            text = picked.joinToString("\n") { w.confirmItem(it.label, sizeLabel(it.bytes)) }
            textSize = 15f
            setTextColor(INK)
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        // 数が多いときだけスクロールする（高さの上限つき）
        val scroll = object : ScrollView(this) {
            override fun onMeasure(widthSpec: Int, heightSpec: Int) {
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(dp(240), MeasureSpec.AT_MOST))
            }
        }.apply {
            background = roundRect(0xFFFDECEC.toInt(), dp(10).toFloat())
            addView(names)
        }
        val agree = CheckBox(this).apply {
            text = w.confirmAgree(picked.size)
            textSize = 15f
            setTextColor(INK)
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), 0)
            addView(TextView(context).apply {
                text = w.confirmLead
                textSize = 14f
                setTextColor(SUB)
                setPadding(0, 0, 0, dp(8))
            })
            addView(scroll, LinearLayout.LayoutParams(-1, -2))
            addView(TextView(context).apply {
                text = w.confirmWarning
                textSize = 13f
                setTextColor(DANGER)
                setPadding(0, dp(10), 0, dp(4))
            })
            addView(agree)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(w.confirmTitle(picked.size))
            .setView(body)
            .setPositiveButton(w.startDelete) { _, _ ->
                if (!agree.isChecked || current != null) return@setPositiveButton
                queue.clear()
                // 確認の画面に出したものだけを消す
                queue += picked.map { it.pkg }
                removed = 0
                skipped = 0
                freed = 0
                removedApps.clear()
                next()
            }
            .setNegativeButton(w.cancel, null)
            .create()
        dialog.show()
        val start = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        start.isEnabled = false
        agree.setOnCheckedChangeListener { _, checked -> start.isEnabled = checked }
    }

    private fun next() {
        val pkg = queue.removeFirstOrNull()
        if (pkg == null) {
            finishRun()
            return
        }
        // 確認のあとでチェックを戻したもの・すでにないものは消さない
        if (pkg !in remove || !isInstalled(this, pkg)) {
            next()
            return
        }
        current = pkg
        val uri = Uri.parse("package:$pkg")
        try {
            // 結果を返してもらう指定にすると、削除が終わってから戻ってくる
            @Suppress("DEPRECATION")
            uninstaller.launch(Intent(Intent.ACTION_UNINSTALL_PACKAGE, uri).putExtra(Intent.EXTRA_RETURN_RESULT, true))
        } catch (e: Exception) {
            try {
                uninstaller.launch(Intent(Intent.ACTION_DELETE, uri))
            } catch (e2: Exception) {
                skipped++
                next()
            }
        }
    }

    private fun afterUninstall() {
        val pkg = current ?: return
        if (isInstalled(this, pkg)) {
            skipped++
            if (queue.isNotEmpty()) {
                AlertDialog.Builder(this)
                    .setMessage(w.skippedAsk(queue.size))
                    .setPositiveButton(w.continueLabel) { _, _ -> next() }
                    .setNegativeButton(w.stopHere) { _, _ -> finishRun() }
                    .setCancelable(false)
                    .show()
                return
            }
        } else {
            removed++
            val row = rows.firstOrNull { it.pkg == pkg }
            freed += row?.bytes ?: 0
            if (row != null) removedApps += row.label to row.bytes
            remove -= pkg
        }
        next()
    }

    private fun finishRun() {
        current = null
        queue.clear()
        if (removed == 0) {
            Toast.makeText(this, w.removedNone, Toast.LENGTH_LONG).show()
        } else {
            showResult()
        }
        reload()
    }

    // ---------- 結果の画面 ----------

    /**
     * 削除が終わったあとの結果の画面。何を消して、どれだけ空いたかを見せる。
     * 広告は結果と「一覧にもどる」ボタンの下に、あいだを空けて 1 つだけ置く（ボタンと押し間違えないため）。
     * 広告が出せないとき（オフライン・同意なし）は、広告の場所ごと消す
     */
    private fun showResult() {
        closeResult()
        val apps = removedApps.toList()
        val shown = apps.take(RESULT_LIST_MAX)
        val lines = shown.map { (label, bytes) -> w.confirmItem(label, sizeLabel(bytes)) }.toMutableList()
        if (apps.size > shown.size) lines += w.resultMore(apps.size - shown.size)

        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(TextView(this).apply {
            text = w.resultTitle
            textSize = 24f
            setTextColor(INK)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(dp(20), dp(16), dp(20), 0)
        })
        body.addView(TextView(this).apply {
            text = w.removedDone(removed, sizeLabel(freed))
            textSize = 17f
            setTextColor(INK)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(dp(20), dp(10), dp(20), 0)
        })
        if (skipped > 0) {
            body.addView(TextView(this).apply {
                text = w.skippedNote(skipped)
                textSize = 14f
                setTextColor(SUB)
                setPadding(dp(20), dp(4), dp(20), 0)
            })
        }
        if (shown.isNotEmpty()) {
            body.addView(TextView(this).apply {
                text = w.resultListHead
                textSize = 13f
                setTextColor(SUB)
                setPadding(dp(20), dp(16), dp(20), dp(6))
            })
            body.addView(TextView(this).apply {
                text = lines.joinToString("\n")
                textSize = 15f
                setTextColor(INK)
                setLineSpacing(dp(3).toFloat(), 1f)
                background = roundRect(0xFFF2F2F2.toInt(), dp(10).toFloat())
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }, margins(dp(16), 0, dp(16), 0))
        }
        body.addView(TextView(this).apply {
            text = w.resultBack
            textSize = 17f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(CARD)
            gravity = Gravity.CENTER
            background = roundRect(ACCENT, dp(26).toFloat())
            setPadding(dp(16), dp(15), dp(16), dp(15))
            setOnClickListener { closeResult() }
        }, margins(dp(16), dp(18), dp(16), 0))
        body.addView(TextView(this).apply {
            text = w.shareApp
            textSize = 15f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(INK)
            gravity = Gravity.CENTER
            background = roundRect(CARD, dp(24).toFloat(), dp(1), INK)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener { shareApp() }
        }, margins(dp(16), dp(10), dp(16), 0))
        resultNote = TextView(this).apply {
            text = w.shareNote(shares.left)
            textSize = 12f
            setTextColor(SUB)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(6), dp(16), 0)
        }
        body.addView(resultNote)
        nextAppLink = TextView(this).apply {
            text = w.nextApp
            textSize = 14f
            setTextColor(INK)
            gravity = Gravity.CENTER
            setLineSpacing(dp(3).toFloat(), 1f)
            background = roundRect(0xFFF2F2F2.toInt(), dp(10).toFloat())
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setOnClickListener { openNextApp(this@MainActivity) }
        }
        body.addView(nextAppLink, margins(dp(16), dp(20), dp(16), 0))
        showNextAppIfNew()

        // 広告のまとまり。ボタンから十分はなし、線と「広告」の字で区切る。高さは先に確保しておく
        val adBox = FrameLayout(this).apply { minimumHeight = dp(250) }
        val adSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(View(context).apply { setBackgroundColor(LINE) }, LinearLayout.LayoutParams(-1, dp(1)))
            addView(TextView(context).apply {
                text = w.adLabel
                textSize = 11f
                setTextColor(SUB)
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(6))
            })
            addView(adBox, LinearLayout.LayoutParams(-1, -2))
        }
        if (shares.adFree) adSection.visibility = View.GONE
        resultAdSection = adSection
        body.addView(adSection, margins(0, dp(36), 0, dp(16)))

        val screen = ScrollView(this).apply {
            isFillViewport = true
            isClickable = true
            padForSystemBars()
            addView(body)
        }
        mainView.visibility = View.GONE
        frame.addView(screen, FrameLayout.LayoutParams(-1, -1))
        screen.requestApplyInsets()
        resultView = screen
        backFromResult.isEnabled = true

        // Android の削除の確認を押した指が、そのまま広告に当たらないよう、少し待ってから読み込む
        screen.postDelayed({ if (resultView === screen && !isDestroyed) loadResultAd(adSection, adBox) }, 1200)
    }

    private fun loadResultAd(section: View, box: FrameLayout) {
        try {
            if (shares.adFree || !UserMessagingPlatform.getConsentInformation(this).canRequestAds()) {
                section.visibility = View.GONE
                return
            }
            val view = AdView(this).apply {
                adUnitId = BuildConfig.ADMOB_RESULT_ID
                setAdSize(AdSize.MEDIUM_RECTANGLE)
                adListener = object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        section.visibility = View.GONE
                    }
                }
            }
            box.addView(view, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
            resultAd = view
            view.loadAd(AdRequest.Builder().build())
        } catch (e: Throwable) {
            // 広告が出せなくても、結果の画面はそのまま使える
            section.visibility = View.GONE
        }
    }

    private fun closeResult() {
        resultAd?.destroy()
        resultAd = null
        resultAdSection = null
        resultNote = null
        nextAppLink = null
        resultView?.let { frame.removeView(it) }
        resultView = null
        mainView.visibility = View.VISIBLE
        backFromResult.isEnabled = false
    }

    // ---------- 一覧の 1 行 ----------

    private class Holder(val icon: ImageView, val name: TextView, val sub: TextView, val check: CheckBox, val mark: TextView)

    private inner class RowAdapter : BaseAdapter() {
        private var items: List<AppRow> = emptyList()
        private var now = 0L

        fun show(items: List<AppRow>, now: Long) {
            this.items = items
            this.now = now
            notifyDataSetChanged()
        }

        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = items[position].pkg.hashCode().toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: newRow()
            val h = view.tag as Holder
            val row = items[position]
            val kept = row.pkg !in remove
            h.icon.setImageDrawable(icons[row.pkg])
            h.name.text = row.label
            // 容量は必ず見えるよう先に書く（長いと後ろが省略されるため）
            // 新しい順では、入った日と使用の有無を 1 行で見せたいので、容量は出さない
            h.sub.text = if (sort == Sort.NEW) usageLabel(row, now, hasUsage, newestFirst = true, w = w)
            else sizeLabel(row.bytes) + w.sep + usageLabel(row, now, hasUsage, w = w)
            h.check.isChecked = kept
            // 使い回した行で、前のアプリのチェックの動きが残って見えないようにする
            h.check.jumpDrawablesToCurrentState()
            h.mark.text = if (kept) w.keep else w.remove
            h.mark.setTextColor(if (kept) ACCENT else DANGER)
            view.setBackgroundColor(if (kept) 0 else 0xFFFDE3E3.toInt())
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
            val sub = TextView(c).apply {
                textSize = 13f
                setTextColor(SUB)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }
            // 行全体のタップを一覧側で受けるため、チェックボックス自体は押せなくする
            val check = CheckBox(c).apply {
                isClickable = false
                isFocusable = false
            }
            val mark = TextView(c).apply {
                textSize = 12f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            }
            val texts = LinearLayout(c).apply {
                orientation = LinearLayout.VERTICAL
                addView(name)
                addView(sub)
            }
            return LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(20), dp(10), dp(14), dp(10))
                addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)))
                addView(texts, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(14); rightMargin = dp(8) })
                addView(mark)
                addView(check)
                tag = Holder(icon, name, sub, check, mark)
            }
        }
    }
}
