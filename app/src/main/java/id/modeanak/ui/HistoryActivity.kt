package id.modeanak.ui

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import id.modeanak.core.AppCatalog
import id.modeanak.core.HistoryEntry
import id.modeanak.core.HistoryStore
import id.modeanak.core.TimeText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Context.buildHistoryPage(items: List<HistoryEntry>, labelOf: (String) -> String, onClear: () -> Unit, onBack: () -> Unit): View {
    val p = page(spacingDp = 18)
    val col = p.column
    col.addView(subpageHeader("Laporan", "Riwayat sesi.", "Disimpan hanya di $deviceNoun ini (100 sesi terakhir).", onBack), matchWrap())

    // Ringkasan
    val totalMin = items.sumOf { ((it.endedAt - it.startedAt) / 60_000L).toInt() }
    val stats = hbox(if (isCompact) 10 else 14).apply { gravity = Gravity.TOP }
    val statLp = { android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1f) }
    stats.addView(statTile("${items.size}", "sesi"), statLp())
    stats.addView(statTile(shortDuration(totalMin), "total main"), statLp())
    stats.addView(statTile("${items.sumOf { it.blockedCount }}", "diblokir", Palette.CORAL), statLp())
    col.addView(stats, matchWrap())

    if (items.isEmpty()) {
        val empty = surface(10, 28, 28f).apply { gravity = Gravity.CENTER_HORIZONTAL }
        empty.addView(badge(Glyph.Kind.CHART, Palette.SUNKEN, Palette.INK, 56, 24))
        empty.addView(heading("Belum ada sesi.", 20f).apply { gravity = Gravity.CENTER }, matchWrap())
        empty.addView(body("Riwayat muncul setelah sesi anak pertama selesai.", 14f).apply { gravity = Gravity.CENTER }, matchWrap())
        col.addView(empty, matchWrap())
        return p.root
    }

    val id = Locale.forLanguageTag("id-ID")
    val dayFmt = SimpleDateFormat("d", id)
    val monFmt = SimpleDateFormat("MMM", id)
    val dowFmt = SimpleDateFormat("EEEE", id)
    val timeFmt = SimpleDateFormat("HH.mm", id)
    col.addView(eyebrow("Sesi terakhir"))
    for (e in items) {
        val card = hbox(if (isCompact) 14 else 18).apply {
            background = rounded(Palette.SURFACE, dpf(26f), Palette.LINE, dp(1))
            setPadding(dp(16), dp(16), dp(18), dp(16))
            gravity = Gravity.TOP
        }
        val date = vbox(0).apply {
            gravity = Gravity.CENTER
            background = rounded(Palette.INK, dpf(18f))
            setPadding(0, dp(10), 0, dp(10))
        }
        date.addView(display(dayFmt.format(Date(e.startedAt)), 26f, Palette.WHITE).apply { gravity = Gravity.CENTER }, matchWrap())
        date.addView(eyebrow(monFmt.format(Date(e.startedAt)), Palette.LIME).apply { gravity = Gravity.CENTER }, matchWrap())
        card.addView(date, android.widget.LinearLayout.LayoutParams(dp(if (isCompact) 56 else 64), android.view.ViewGroup.LayoutParams.WRAP_CONTENT))

        val info = vbox(6)
        val actual = ((e.endedAt - e.startedAt) / 60_000L).toInt()
        info.addView(
            text(
                "${dowFmt.format(Date(e.startedAt)).replaceFirstChar { it.uppercase() }} · ${timeFmt.format(Date(e.startedAt))}–${timeFmt.format(Date(e.endedAt))}",
                15.5f, Palette.INK, W.SEMI,
            ),
        )
        val plan = TimeText.minutesLabel(e.plannedMinutes) + if (e.extendedMinutes > 0) " + ${TimeText.minutesLabel(e.extendedMinutes)}" else ""
        info.addView(body("Main ${TimeText.minutesLabel(actual)} · rencana $plan", 13.5f))
        if (e.apps.isNotEmpty() || e.blockedCount > 0) {
            val tags = FlowLayout(this, dp(6), dp(6)).apply { setPadding(0, dp(2), 0, 0) }
            if (e.blockedCount > 0) tags.addView(tag("${e.blockedCount} diblokir", Palette.CORAL_SOFT, Palette.CORAL, Glyph.Kind.LOCK))
            val names = e.apps.map(labelOf).sorted()
            names.take(4).forEach { tags.addView(tag(it, Palette.SUNKEN, Palette.INK)) }
            if (names.size > 4) tags.addView(tag("+${names.size - 4}", Palette.SUNKEN, Palette.MUTED))
            info.addView(tags, matchWrap())
        }
        card.addView(info, weighted())
        col.addView(card, matchWrap())
    }
    col.addView(pill("Hapus riwayat", Btn.DANGER, icon = Glyph.Kind.TRASH) { onClear() }, wrap())
    return p.root
}

private fun Context.statTile(value: String, label: String, accent: Int = Palette.INK): View {
    val t = surface(6, if (isCompact) 16 else 20, 26f)
    t.addView(display(value, if (isCompact) 26f else 34f, accent).singleLineEllipsis())
    t.addView(text(label, 13f, Palette.MUTED, W.SEMI).singleLineEllipsis())
    return t
}

private fun shortDuration(min: Int): String = when {
    min < 60 -> "${min}m"
    min % 60 == 0 -> "${min / 60}j"
    else -> "${min / 60}j ${min % 60}m"
}

/** Riwayat sesi anak di tablet ini. */
class HistoryActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    private fun render() {
        setContentView(
            buildHistoryPage(
                HistoryStore(this).all(),
                labelOf = { AppCatalog.label(this, it) },
                onClear = {
                    Sheet.confirm(
                        this, Glyph.Kind.TRASH, "Hapus semua riwayat?", "Riwayat yang dihapus tidak bisa dikembalikan.",
                        yes = "Hapus", yesStyle = Btn.DANGER,
                    ) {
                        HistoryStore(this).clear()
                        window.decorView.postDelayed({ render() }, 200)
                    }
                },
                onBack = { finish() },
            ),
        )
    }
}
