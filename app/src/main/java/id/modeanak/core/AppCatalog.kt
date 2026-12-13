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

    /** [blockedByDefault]: dikunci otomatis di mode "Semua aplikasi". */
    data class Risk(val tag: String, val detail: String, val blockedByDefault: Boolean = false)

    /** Hasil pindai perangkat: browser, toko aplikasi/installer, dan aplikasi Pengaturan yang terpasang. */
    class Scan(val browsers: Set<String>, val stores: Set<String>, val settings: Set<String>) {
        companion object {
            val EMPTY = Scan(emptySet(), emptySet(), emptySet())
        }
    }

    fun scan(ctx: Context): Scan {
        val stores = handlers(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=id.modeanak"))) +
            handlers(
                ctx,
                Intent(Intent.ACTION_VIEW).setDataAndType(
                    Uri.parse("content://id.modeanak/app.apk"),
                    "application/vnd.android.package-archive",
                ),
            )
        return Scan(
            browsers = handlers(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE)),
            stores = stores - ctx.packageName,
            settings = handlers(ctx, Intent(android.provider.Settings.ACTION_SETTINGS)),
        )
    }

    fun risk(pkg: String, scan: Scan): Risk? = when {
        pkg in STORES || pkg in scan.stores -> Risk("Toko aplikasi", "Anak bisa memasang aplikasi dan game sendiri", true)
        pkg in SETTINGS || pkg in scan.settings -> Risk("Pengaturan", "Anak bisa mematikan perlindungan", true)
        pkg in SHOPPING_PAY -> Risk("Belanja/bayar", "Bisa terjadi transaksi", true)
        pkg in scan.browsers -> Risk("Browser", "Anak bisa membuka situs apa saja")
        pkg in FILES -> Risk("File", "Bisa membuka file APK")
        pkg in SOCIAL -> Risk("Chat/sosmed", "Berisi percakapan dan akun milik orang tua")
        else -> null
    }

    /** Dikunci otomatis di mode "Semua aplikasi", termasuk installer yang tidak punya ikon. */
    fun defaultBlocked(scan: Scan): Set<String> = STORES + SETTINGS + SHOPPING_PAY + scan.stores + scan.settings

    fun rules(ctx: Context, prefs: Prefs, scan: Scan = scan(ctx)): AppRules = AppRules(
        mode = prefs.appMode,
        listed = prefs.allowedPackages,
        defaultBlocked = defaultBlocked(scan),
        blocked = prefs.blockedPackages,
        unblocked = prefs.unblockedPackages,
    )

    @Suppress("DEPRECATION")
    private fun handlers(ctx: Context, i: Intent): Set<String> = try {
        ctx.packageManager.queryIntentActivities(i, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }.toSet()
    } catch (e: Exception) {
        emptySet()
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
