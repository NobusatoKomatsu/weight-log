package blue.application.update

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build

class Loaded(val rows: List<AppRow>, val icons: Map<String, Drawable>)

/**
 * ホーム画面から開けるアプリ（このアプリ自身を除く）と、それぞれが最後に更新された時刻を調べる。
 * 特別な許可はいらない。時間がかかるので画面とは別のスレッドで呼ぶ
 */
fun loadApps(c: Context): Loaded {
    val pm = c.packageManager
    val rows = ArrayList<AppRow>()
    val icons = HashMap<String, Drawable>()

    for (app in pm.getInstalledApplications(0)) {
        val pkg = app.packageName
        if (pkg == c.packageName) continue
        // ホーム画面に出ない部品（システムの裏方など）は一覧に出さない
        if (pm.getLaunchIntentForPackage(pkg) == null) continue

        val info = try {
            pm.getPackageInfo(pkg, 0)
        } catch (e: Exception) {
            continue
        }
        // 最初から入っているアプリ（Play ストアが更新していれば、入手元は Play になる）
        val preinstalled = app.flags and ApplicationInfo.FLAG_SYSTEM != 0

        rows += AppRow(
            pkg = pkg,
            label = app.loadLabel(pm).toString(),
            updated = info.lastUpdateTime,
            version = info.versionName ?: "",
            source = sourceOf(installerOf(pm, pkg), preinstalled),
        )
        try {
            icons[pkg] = app.loadIcon(pm)
        } catch (e: Exception) {
            // アイコンなしで表示する
        }
    }
    return Loaded(rows, icons)
}

/** このアプリを入れたアプリ（Google Play なら com.android.vending）。分からなければ null */
private fun installerOf(pm: PackageManager, pkg: String): String? = try {
    if (Build.VERSION.SDK_INT >= 30) {
        pm.getInstallSourceInfo(pkg).installingPackageName
    } else {
        @Suppress("DEPRECATION")
        pm.getInstallerPackageName(pkg)
    }
} catch (e: Exception) {
    null
}
