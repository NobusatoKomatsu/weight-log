package io.github.nobusatokomatsu.appsweep

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** 次にすすめる、同じ作者のアプリ「アプリ整理」（一掃 → 整理 → メモる の順につなぐ） */
private const val NEXT_APP_PKG = "blue.application.check"

/** ストアに「このアプリの紹介から来た」と伝える印。決まった文字だけで、使っている人の情報は入れない */
private const val NEXT_APP_QUERY = "details?id=$NEXT_APP_PKG&referrer=utm_source%3Dapp_sweep"

/** アプリ整理が、このスマホに入っているか（ホーム画面から開けるアプリとして見えるかどうか） */
fun hasNextApp(context: Context): Boolean =
    context.packageManager.getLaunchIntentForPackage(NEXT_APP_PKG) != null

/** アプリ整理のストアのページを開く */
fun openNextApp(context: Context) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("market://$NEXT_APP_QUERY")).setPackage("com.android.vending"),
        )
    } catch (e: ActivityNotFoundException) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/$NEXT_APP_QUERY")),
            )
        } catch (e: ActivityNotFoundException) {
            // ストアもブラウザもないスマホでは、何もしない
        }
    }
}
