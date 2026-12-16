package io.github.nobusatokomatsu.appsweep

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** 同じ作者のアプリ「メモる」 */
private const val MEMORU_PKG = "info.memoru.app"

/** ストアに「このアプリの紹介から来た」と伝える印。決まった文字だけで、使っている人の情報は入れない */
private const val MEMORU_QUERY = "details?id=$MEMORU_PKG&referrer=utm_source%3Dapp_sweep"

/** メモるが、このスマホに入っているか（ホーム画面から開けるアプリとして見えるかどうか） */
fun hasMemoru(context: Context): Boolean =
    context.packageManager.getLaunchIntentForPackage(MEMORU_PKG) != null

/** メモるのストアのページを開く */
fun openMemoru(context: Context) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("market://$MEMORU_QUERY")).setPackage("com.android.vending"),
        )
    } catch (e: ActivityNotFoundException) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/$MEMORU_QUERY")),
            )
        } catch (e: ActivityNotFoundException) {
            // ストアもブラウザもないスマホでは、何もしない
        }
    }
}
