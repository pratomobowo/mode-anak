package id.modeanak.core

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri

/** Daftar aplikasi terpasang + penanda risiko untuk orang tua. */
object AppCatalog {
    data class Entry(val pkg: String, val label: String, val icon: Drawable?)

    const val YOUTUBE = "com.google.android.youtube"
    const val YOUTUBE_KIDS = "com.google.android.apps.youtube.kids"

    private val STORES = setOf(
        "com.android.vending", "com.xiaomi.mipicks", "com.xiaomi.market", "com.xiaomi.discover",
        "com.miui.packageinstaller", "com.google.android.packageinstaller", "com.android.packageinstaller",
        "com.amazon.venezia", "com.huawei.appmarket", "com.sec.android.app.samsungapps",
        "com.heytap.market", "com.oppo.market", "com.bbk.appstore", "com.aurora.store",
        "org.fdroid.fdroid", "com.uptodown", "com.apkpure.aegon", "com.miui.gamecenter",
    )
    private val SETTINGS = setOf(
        "com.android.settings", "com.miui.securitycenter", "com.xiaomi.misettings", "com.miui.securitymanager",
    )
    private val FILES = setOf(
        "com.mi.android.globalFileexplorer", "com.android.fileexplorer", "com.google.android.documentsui",
        "com.android.documentsui", "com.google.android.apps.nbu.files", "com.mi.android.globalfilemanager",
    )
    private val SHOPPING_PAY = setOf(
        "com.shopee.id", "com.tokopedia.tkpd", "com.lazada.android", "com.bukalapak.android",
        "blibli.mobile.commerce", "com.gojek.app", "com.grabtaxi.passenger", "id.dana", "ovo.id",
        "com.telkom.mwallet", "com.shopeepay.id", "com.mipay.wallet.id",
    )
    private val SOCIAL = setOf(
        "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "com.instagram.android",
        "com.facebook.katana", "com.facebook.orca", "com.facebook.lite", "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill", "com.twitter.android", "com.snapchat.android", "com.discord",
        "com.google.android.gm", "com.google.android.apps.messaging", "jp.naver.line.android",
    )

    fun risk(pkg: String, browsers: Set<String>): String? = when {
        pkg in STORES -> "Toko aplikasi: anak bisa memasang aplikasi/game sendiri"
        pkg in SETTINGS -> "Pengaturan: anak bisa mematikan perlindungan"
        pkg in browsers -> "Browser: anak bisa membuka situs apa saja"
        pkg in FILES -> "Pengelola file: bisa membuka file APK"
        pkg in SHOPPING_PAY -> "Belanja/pembayaran: bisa terjadi transaksi"
        pkg in SOCIAL -> "Chat/media sosial milik orang tua"
        else -> null
    }

    @Suppress("DEPRECATION")
    fun browsers(ctx: Context): Set<String> {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE)
        return ctx.packageManager.queryIntentActivities(i, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }.toSet()
    }

    @Suppress("DEPRECATION")
    fun launchable(ctx: Context, withIcons: Boolean = true): List<Entry> {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0)
            .asSequence()
            .filter { it.activityInfo.packageName != ctx.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { ri ->
                Entry(
                    ri.activityInfo.packageName,
                    ri.loadLabel(pm).toString(),
                    if (withIcons) ri.loadIcon(pm) else null,
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun isInstalled(ctx: Context, pkg: String): Boolean =
        ctx.packageManager.getLaunchIntentForPackage(pkg) != null

    fun label(ctx: Context, pkg: String): String = try {
        val pm = ctx.packageManager
        pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString()
    } catch (e: Exception) {
        pkg
    }

    fun icon(ctx: Context, pkg: String): Drawable? = try {
        ctx.packageManager.getApplicationIcon(pkg)
    } catch (e: Exception) {
        null
    }
}
