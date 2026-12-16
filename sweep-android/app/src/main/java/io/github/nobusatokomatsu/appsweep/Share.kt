package io.github.nobusatokomatsu.appsweep

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.SharedPreferences

/** 広告を消すのに必要な「友だちに教える」の回数 */
const val SHARE_GOAL = 5

/** あと何回で広告が消えるか（0 なら、もう消えている） */
fun sharesLeft(count: Int): Int = (SHARE_GOAL - count).coerceIn(0, SHARE_GOAL)

/**
 * 「友だちに教える」を使った回数。端末の中にだけ残し、外には送らない。
 * 数えるのは、共有メニューで送り先を選んだ回数。どのアプリで、だれに、何を送ったかは記録しない
 */
class ShareCount(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("share", Context.MODE_PRIVATE)
    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    private val count get() = prefs.getInt("count", 0)
    val left get() = sharesLeft(count)
    val adFree get() = left == 0

    fun add() = prefs.edit().putInt("count", minOf(count + 1, SHARE_GOAL)).apply()

    /** 回数が変わったら知らせる（画面を開いているあいだだけ） */
    fun watch(onChange: () -> Unit) {
        listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
            .also { prefs.registerOnSharedPreferenceChangeListener(it) }
    }

    fun unwatch() {
        listener?.let { prefs.unregisterOnSharedPreferenceChangeListener(it) }
        listener = null
    }
}

/** 共有メニューで送り先が選ばれたときに、Android から呼ばれる */
class ShareReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = ShareCount(context).add()
}

/** 共有メニューに渡す「選ばれたら知らせて」の宛先。どのアプリが選ばれたかは受け取らない */
fun shareCallback(context: Context): IntentSender = PendingIntent.getBroadcast(
    context, 0, Intent(context, ShareReceiver::class.java),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
).intentSender
