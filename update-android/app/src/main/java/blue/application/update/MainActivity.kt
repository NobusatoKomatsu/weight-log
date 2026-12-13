package blue.application.update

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
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private val io = Executors.newSingleThreadExecutor()
    /** 画面の文言（スマホの言語が日本語なら日本語、それ以外は英語） */
    private val w = wordsFor()

    private var rows: List<AppRow> = emptyList()
    private var icons: Map<String, Drawable> = emptyMap()
    private var loaded = false
    private var filter = Filter.ALL
    /** Play ストアを開く直前の、各アプリの更新時刻。戻ってきたときに、どれが更新されたかを知らせるために控える */
    private var before: Map<String, Long> = emptyMap()

    private lateinit var summary: TextView
    private lateinit var updatedBanner: TextView
    private lateinit var empty: TextView
    private lateinit var list: ListView
    private val filterChips = LinkedHashMap<Filter, TextView>()
    private val adapter = RowAdapter()
    private var adView: AdView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(buildUi())
        render()
    }

    override fun onResume() {
        super.onResume()
        adView?.resume()
        reload()
    }

    override fun onPause() {
        adView?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        adView?.destroy()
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

        // いちばん大事な操作。1 回目のタップがここ、2 回目のタップは Play ストアの「すべて更新」
        root.addView(TextView(this).apply {
            text = w.openUpdates
            textSize = 18f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(CARD)
            gravity = Gravity.CENTER
            background = roundRect(ACCENT, dp(28).toFloat())
            setPadding(dp(16), dp(17), dp(16), dp(17))
            setOnClickListener { openPlayUpdates() }
        }, margins(dp(16), 0, dp(16), 0))
        root.addView(TextView(this).apply {
            text = w.openUpdatesNote + "\n" + w.notPlayNote
            textSize = 13f
            setTextColor(SUB)
            setPadding(dp(20), dp(8), dp(20), dp(8))
        })

        updatedBanner = TextView(this).apply {
            textSize = 14f
            setTextColor(INK)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            background = roundRect(0xFFDDF3E4.toInt(), dp(12).toFloat())
            setPadding(dp(14), dp(10), dp(14), dp(10))
            visibility = View.GONE
        }
        root.addView(updatedBanner, margins(dp(16), 0, dp(16), dp(8)))

        for (f in Filter.entries) {
            filterChips[f] = chip("") { filter = f; render(); list.setSelection(0) }
        }
        root.addView(chipRow(filterChips.values.toList()))

        list = ListView(this).apply {
            adapter = this@MainActivity.adapter
            divider = null
            clipToPadding = false
            setPadding(0, dp(2), 0, dp(8))
            setOnItemClickListener { _, _, pos, _ -> openApp(this@MainActivity.adapter.getItem(pos)) }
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
        root.addView(TextView(this).apply {
            text = w.privacyPolicy
            textSize = 12f
            setTextColor(SUB)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(6), dp(16), dp(10))
            setOnClickListener { openUrl(w.privacyUrl) }
        })

        addAdBanner(root)
        return root
    }

    /** 一番下の広告。広告が読み込まれたときに一覧が動かないよう、先に高さを確保しておく */
    private fun addAdBanner(root: LinearLayout) {
        try {
            val widthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
            val size = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(this, widthDp)
            root.addView(View(this).apply { setBackgroundColor(LINE) }, LinearLayout.LayoutParams(-1, dp(1)))
            val box = FrameLayout(this).apply { minimumHeight = size.getHeightInPixels(context) }
            root.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

            io.execute {
                try {
                    MobileAds.initialize(applicationContext)
                } catch (e: Throwable) {
                    return@execute
                }
                runOnUiThread {
                    if (isDestroyed) return@runOnUiThread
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
        fun count(f: Filter) = rows.count { matches(it, f, now) }
        val shown = sortRows(rows.filter { matches(it, filter, now) })
        adapter.show(shown, now)

        for ((f, chip) in filterChips) {
            val name = when (f) {
                Filter.ALL -> w.filterAll
                Filter.STALE -> w.filterStale
                Filter.NOT_PLAY -> w.filterNotPlay
            }
            chip.text = if (loaded) "$name ${count(f)}" else name
            chip.setChipOn(f == filter)
        }

        summary.text = if (loaded) w.summary(rows.size, count(Filter.STALE)) else w.loading
        empty.text = if (loaded) w.noMatch else w.loading
        empty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        list.visibility = if (shown.isEmpty()) View.GONE else View.VISIBLE

        val done = updatedSince(before, rows)
        updatedBanner.text = w.updatedBanner(done.size, done.joinToString(w.listSep) { it.label })
        updatedBanner.visibility = if (done.isEmpty()) View.GONE else View.VISIBLE
    }

    // ---------- 読み込み ----------

    private fun reload() {
        io.execute {
            val result = try {
                loadApps(applicationContext)
            } catch (e: Exception) {
                Loaded(emptyList(), emptyMap())
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                rows = result.rows
                icons = result.icons
                loaded = true
                render()
            }
        }
    }

    // ---------- Play ストアを開く ----------

    /**
     * Play ストアの「アプリとデバイスの管理」（アップデートの画面）を開く。
     * ほかのアプリを更新できるのは Play ストアだけなので、このアプリは画面を開くところまでを受け持つ。
     * 開き方は Play ストアの版によって違うので、通じるものを順に試す
     */
    private fun openPlayUpdates() {
        // 戻ってきたときに、どのアプリが更新されたかを知らせるため、いまの更新時刻を控える
        before = rows.associate { it.pkg to it.updated }
        val tries = listOf(
            Intent("com.google.android.finsky.VIEW_MY_DOWNLOADS").setPackage(PLAY_STORE),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/myapps")).setPackage(PLAY_STORE),
            packageManager.getLaunchIntentForPackage(PLAY_STORE),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/myapps")),
        )
        for (intent in tries) {
            if (intent == null) continue
            try {
                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: Exception) {
                // 次の開き方を試す
            }
        }
        Toast.makeText(this, w.playMissing, Toast.LENGTH_LONG).show()
    }

    /** 1 個ずつ更新したいとき。Play から入ったものは Play ストアのページ、それ以外は Android のアプリ情報を開く */
    private fun openApp(row: AppRow) {
        before = rows.associate { it.pkg to it.updated }
        try {
            if (row.source == Source.OTHER) {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${row.pkg}")))
            } else {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${row.pkg}")).setPackage(PLAY_STORE))
            }
        } catch (e: Exception) {
            openUrl("https://play.google.com/store/apps/details?id=${row.pkg}")
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Toast.makeText(this, w.openFailed, Toast.LENGTH_LONG).show()
        }
    }

    // ---------- 一覧の 1 件 ----------

    private class Holder(val card: View, val icon: ImageView, val name: TextView, val sub: TextView, val version: TextView)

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
            // 長く更新されていないものは黄色、Play ストアでは更新されないものは灰色で目立たせる
            val bg = when {
                row.source == Source.OTHER -> 0xFFECEFF1.toInt()
                isStale(row, now) -> 0xFFFFF1B8.toInt()
                else -> 0xFFE6F5EB.toInt()
            }
            h.card.background = roundRect(bg, dp(14).toFloat())
            h.icon.setImageDrawable(icons[row.pkg])
            h.name.text = row.label
            h.sub.text = rowLabel(row, now, w)
            h.version.text = row.version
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
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val version = TextView(c).apply {
                textSize = 12f
                setTextColor(SUB)
                maxLines = 1
                maxWidth = dp(96)
                ellipsize = TextUtils.TruncateAt.END
            }
            val texts = LinearLayout(c).apply {
                orientation = LinearLayout.VERTICAL
                addView(name)
                addView(sub)
            }
            val card = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(10), dp(14), dp(10))
                addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)))
                addView(texts, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(14); rightMargin = dp(8) })
                addView(version)
            }
            // 色のついた札のあいだに、白いすきまを空ける
            return FrameLayout(c).apply {
                setPadding(dp(12), dp(4), dp(12), dp(4))
                addView(card, FrameLayout.LayoutParams(-1, -2))
                tag = Holder(card, icon, name, sub, version)
            }
        }
    }
}
