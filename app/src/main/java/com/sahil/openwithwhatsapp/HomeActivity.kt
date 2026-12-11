package com.sahil.openwithwhatsapp

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.AbsoluteSizeSpan
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Home: one large title and one hero, the live preview of what a tapped number opens.
 * The country code, Help and About live behind the Settings icon in the top bar.
 * The launcher still points at `.SettingsActivity`, an alias of this activity, so pinned icons survive the update.
 */
class HomeActivity : AppCompatActivity() {
    private lateinit var ui: BrandUi
    private lateinit var number: EditText
    private lateinit var result: TextView
    private lateinit var codeAction: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = BrandUi(this)
        val page = ui.page(this, getString(R.string.app_name), back = false, titleAlwaysShown = true)
        page.toolbar.menu.add(0, SETTINGS, 0, "Settings").apply {
            icon = ui.icon(R.drawable.ic_settings, ui.ink)
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        }
        page.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == SETTINGS) openSettings()
            item.itemId == SETTINGS
        }
        val body = page.body
        ui.largeTitle(body, "Tap a number.\nOpen the chat.")
        ui.add(body, ui.text(WhatsApp.destination(this), BrandUi.Type.Detail, ui.muted), top = -4)

        result = ui.text("", BrandUi.Type.Body, ui.onAccent).apply {
            setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(18))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            setTextIsSelectable(true)
        }
        ui.add(body, result, top = 20, bottom = 20)
        number = ui.field(body, "Try a phone number", "050 123 4567", InputType.TYPE_CLASS_PHONE,
            helper = "A preview only. Nothing is sent or opened.").edit
        number.setText(savedInstanceState?.getString("number") ?: "050 123 4567")
        number.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = preview()
            override fun afterTextChanged(s: Editable?) = Unit
        })
        ui.row(body, "Try an example", "Local, international, extensions and short codes") { examplesSheet() }

        ui.sectionHeading(body, "How it works")
        ui.add(body, ui.text("1. Tap a phone number in any app.\n2. Choose Open in WhatsApp, then Just once.\n3. The chat opens. No contact to save."))
        codeAction = ui.textAction("") { openSettings() }
        body.addView(codeAction, android.widget.LinearLayout.LayoutParams(-2, -2).apply { topMargin = ui.dp(12); leftMargin = ui.dp(6) })
    }

    /** Settings previews the number typed here against the code being edited, before it is saved. */
    private fun openSettings() = startActivity(Intent(this, AppSettingsActivity::class.java)
        .putExtra(AppSettingsActivity.EXTRA_NUMBER, number.text.toString()))

    override fun onResume() {
        super.onResume()
        codeAction.text = "Local numbers get +${Settings.countryCode(this)}"
        preview()
    }

    private fun preview() {
        val raw = number.text.toString()
        if (raw.isBlank()) {
            show("Type a number", "The chat link it opens shows here.", ui.accent)
            return
        }
        when (val converted = PhoneNumberNormalizer.normalize(raw, Settings.countryCode(this))) {
            is PhoneNumberNormalizer.Result.Ok -> show("wa.me/${converted.digits}",
                converted.notes.joinToString(". ").ifEmpty { "Opens as it is" }, ui.accent)
            is PhoneNumberNormalizer.Result.Invalid -> show("Won't open", converted.reason, ui.warning)
        }
    }

    /** The hero block: accent fill with `#111` text in both themes (1a rule 3); amber when the number won't open. */
    private fun show(headline: String, detail: String, fill: Int) {
        val text = SpannableStringBuilder(headline)
        text.setSpan(AbsoluteSizeSpan(sp(24), false), 0, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        ui.font(BrandUi.Type.Name)?.let { text.setSpan(TypefaceSpanCompat(it), 0, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        val start = text.length
        text.append("\n").append(detail)
        text.setSpan(AbsoluteSizeSpan(sp(14), false), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        result.text = text
        result.background = ui.rounded(fill, 22f)
        result.setTextColor(0xFF111111.toInt())
    }

    private fun sp(value: Int) = android.util.TypedValue.applyDimension(
        android.util.TypedValue.COMPLEX_UNIT_SP, value.toFloat(), resources.displayMetrics).toInt()

    private fun examplesSheet() {
        ui.sheet("Try an example") { body, dialog ->
            ui.add(body, ui.text("Tap one to preview it. No chat opens.", BrandUi.Type.Detail, ui.muted), bottom = 8)
            val code = Settings.countryCode(this)
            EXAMPLES.forEach { sample ->
                val detail = when (val r = PhoneNumberNormalizer.normalize(sample, code)) {
                    is PhoneNumberNormalizer.Result.Ok -> "Opens wa.me/${r.digits}"
                    is PhoneNumberNormalizer.Result.Invalid -> "Won't open"
                }
                ui.row(body, sample, detail, BrandUi.Trailing.None) { number.setText(sample); dialog.dismiss() }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("number", number.text.toString())
        super.onSaveInstanceState(outState)
    }

    private companion object {
        const val SETTINGS = 1
        val EXAMPLES = listOf("050 123 4567", "+44 7700 900123", "0044 7700 900123", "+971 (0) 50 123 4567", "+971 4 222 3333,,101", "501234567", "999", "*100#")
    }
}

/** A typeface span that works before API 28. */
class TypefaceSpanCompat(private val typeface: android.graphics.Typeface) : android.text.style.MetricAffectingSpan() {
    override fun updateDrawState(paint: android.text.TextPaint) { paint.typeface = typeface }
    override fun updateMeasureState(paint: android.text.TextPaint) { paint.typeface = typeface }
}
