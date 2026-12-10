package com.sahil.openwithwhatsapp

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.text.Editable
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputLayout

class SettingsActivity : AppCompatActivity() {
    private lateinit var ui: BrandUi
    private lateinit var country: EditText
    private lateinit var number: EditText
    private lateinit var result: TextView
    private lateinit var save: com.google.android.material.button.MaterialButton
    private lateinit var root: LinearLayout
    private val examples = listOf("050 123 4567", "+44 7700 900123", "0044 7700 900123", "+971 (0) 50 123 4567", "+971 4 222 3333,,101", "501234567", "999", "*100#")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = BrandUi(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = ui.ground
        window.navigationBarColor = ui.ground
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !ui.dark
            isAppearanceLightNavigationBars = !ui.dark
        }
        root = ui.column().apply { setBackgroundColor(ui.ground) }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(root)
        val body = ui.column().apply { setPadding(ui.dp(24), ui.dp(8), ui.dp(24), ui.dp(32)) }
        val scroll = ScrollView(this).apply { addView(body); isFillViewport = true }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val identity = LinearLayout(this).apply { gravity = android.view.Gravity.CENTER_VERTICAL }
        identity.addView(ImageView(this).apply { setImageResource(R.drawable.brand_icon); contentDescription = null }, LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)))
        identity.addView(ui.text("Open in WhatsApp", 18).apply { setPadding(ui.dp(12), 0, 0, 0) }, LinearLayout.LayoutParams(0, -2, 1f))
        ui.add(body, identity)
        ui.add(body, ui.text("Tap a number.\nOpen the chat.", 48, heading = true), 24)
        ui.add(body, ui.text(WhatsApp.destination(this), 14, secondary = true))
        ui.add(body, ui.text("How it works", 26, heading = true), 24)
        ui.add(body, ui.text("1. Tap a phone number in any app.\n2. Choose Open in WhatsApp, then Just once.\n3. The chat opens. No contact to save."))
        ui.add(body, ui.text("Country code for local numbers", 26, heading = true), 24)
        country = field(body, "Country code", "971", true).apply {
            filters = arrayOf(InputFilter.LengthFilter(4))
            setText(savedInstanceState?.getString("country") ?: Settings.countryCode(this@SettingsActivity))
        }
        ui.add(body, ui.text("A local number gets this code. International numbers keep theirs. Empty uses +971.", 14, secondary = true))
        ui.add(body, ui.text("Try a number", 30, heading = true), 24)
        ui.add(body, ui.text("A preview only. Nothing is sent or opened.", 14, secondary = true))
        number = field(body, "Phone number", "050 123 4567").apply { setText(savedInstanceState?.getString("number") ?: "050 123 4567") }
        result = ui.text("", 20).apply {
            setPadding(ui.dp(20), ui.dp(16), ui.dp(20), ui.dp(16))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            setTextIsSelectable(true)
        }
        ui.add(body, result, 16)
        ui.row(body, "Try an example →", "Local, international, extensions and short codes") { examplesSheet() }
        ui.row(body, "Help →", "Picked Always? Have two WhatsApps?") { helpSheet() }
        ui.row(body, "About →", "Version ${versionLabel()}") { aboutSheet() }
        val footer = ui.column().apply { setPadding(ui.dp(24), ui.dp(8), ui.dp(24), ui.dp(8)) }
        save = ui.button("Save country code") {
            Settings.setCountryCode(this, country.text.toString())
            country.setText(Settings.countryCode(this))
            Snackbar.make(root, getString(R.string.saved, Settings.countryCode(this)), Snackbar.LENGTH_SHORT).show()
            preview()
        }
        ui.add(footer, save)
        ui.add(root, footer)
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { preview() }
            override fun afterTextChanged(s: Editable?) = Unit
        }
        country.addTextChangedListener(watcher)
        number.addTextChangedListener(watcher)
        preview()
    }

    private fun field(parent: LinearLayout, label: String, hint: String, code: Boolean = false): EditText {
        val layout = TextInputLayout(this).apply {
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_FILLED
            boxBackgroundColor = ui.tint
            this.hint = label
            if (code) prefixText = "+"
        }
        val edit = com.google.android.material.textfield.TextInputEditText(layout.context).apply {
            inputType = if (code) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_PHONE
            textSize = 20f
            setTextColor(ui.ink)
            setSingleLine(true)
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            typeface = androidx.core.content.res.ResourcesCompat.getFont(this@SettingsActivity, R.font.archivo_body)
            this.hint = hint
        }
        layout.addView(edit)
        ui.add(parent, layout, 8)
        return edit
    }
    private fun preview() {
        val code = country.text.toString().filter(Char::isDigit).ifEmpty { Settings.DEFAULT_COUNTRY_CODE }
        val unsaved = code != Settings.countryCode(this)
        save.isEnabled = unsaved
        val raw = number.text.toString()
        if (raw.isBlank()) {
            result.text = "Your preview appears here."
            result.background = ui.shape(ui.tint)
            result.setTextColor(ui.ink)
            return
        }
        when (val converted = PhoneNumberNormalizer.normalize(raw, code)) {
            is PhoneNumberNormalizer.Result.Ok -> {
                result.text = "wa.me/${converted.digits}\n\n${converted.notes.joinToString(". ")}" + if (unsaved) "\nUsing +$code. Not saved yet." else ""
                val styled = android.text.SpannableString(result.text)
                val detailStart = styled.indexOf("\n\n") + 2
                styled.setSpan(android.text.style.RelativeSizeSpan(0.7f), detailStart, styled.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                result.text = styled
                result.background = ui.shape(ui.lime)
                result.setTextColor(0xFF111111.toInt())
            }
            is PhoneNumberNormalizer.Result.Invalid -> {
                result.text = "Won't open\n\n${converted.reason}"
                result.background = ui.shape(if (ui.dark) 0xFF4A3500.toInt() else 0xFFFFF0C2.toInt())
                result.setTextColor(ui.ink)
            }
        }
    }
    private fun examplesSheet() {
        ui.sheet("Try an example") { body, dialog ->
            ui.add(body, ui.text("Tap a number to preview it. No chat opens.", 14, secondary = true))
            examples.forEach { sample -> ui.row(body, sample) { number.setText(sample); dialog.dismiss() } }
        }
    }
    private fun helpSheet() {
        ui.sheet("A little help", "Open Android settings" to {
            open(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }) { body, _ ->
            ui.add(body, ui.text("Picked Always by mistake?", 25, heading = true), 16)
            ui.add(body, ui.text("Open Android settings and clear this app's defaults. Next time, pick Just once so you can still choose the dialler."))
            ui.add(body, ui.text("Two WhatsApps?", 25, heading = true), 16)
            ui.add(body, ui.text("WhatsApp opens before WhatsApp Business. Cloned apps share a package name, so Android decides which copy opens."))
            ui.add(body, ui.text("A number won't open?", 25, heading = true), 16)
            ui.add(body, ui.text("Short codes such as 999 and *100# aren't chat numbers. Call instead opens your dialler. It never places a call."))
        }
    }
    private fun versionLabel(): String {
        val info = packageManager.getPackageInfo(packageName, 0)
        return "${info.versionName} (build ${info.longVersionCodeCompat()})"
    }
    private fun android.content.pm.PackageInfo.longVersionCodeCompat(): Long =
        if (android.os.Build.VERSION.SDK_INT >= 28) longVersionCode else @Suppress("DEPRECATION") versionCode.toLong()
    private fun aboutSheet() {
        ui.sheet("Open in WhatsApp") { body, _ ->
            ui.add(body, ImageView(this).apply { setImageResource(R.drawable.brand_icon); contentDescription = null; minimumHeight = ui.dp(88); adjustViewBounds = true; maxHeight = ui.dp(88) })
            ui.add(body, ui.text("Version ${versionLabel()}", 14, secondary = true))
            ui.add(body, ui.text("Tap a phone number and it opens as a WhatsApp chat."))
            link(body, "Made by Sahil Saleem ↗", "https://sahilsaleem.com")
            ui.row(body, "Privacy policy →") { privacySheet() }
            link(body, "Send feedback ↗", "mailto:hello@sahilsaleem.com?subject=Open%20in%20WhatsApp")
            ui.row(body, "Open-source licences →") { licencesSheet() }
            link(body, "Source on GitHub ↗", "https://github.com/SahilUX/open-with-whatsapp")
            ui.add(body, ui.text("Not made by or connected to WhatsApp.", 14, secondary = true))
        }
    }
    private fun privacySheet() {
        ui.sheet("Your number stays yours") { body, _ ->
            ui.add(body, ui.text("This app has no analytics, accounts, ads or network permission. It saves only your country code on this device."))
            ui.add(body, ui.text("Previewing a number stays on your phone. Opening a chat passes the number to WhatsApp or your browser through a wa.me link. Their privacy policies apply there."), 16)
        }
    }
    private fun licencesSheet() {
        ui.sheet("Open-source licences") { body, _ ->
            link(body, "Open in WhatsApp · GPL-3.0 ↗", "https://github.com/SahilUX/open-with-whatsapp/blob/main/LICENSE")
            ui.row(body, "Archivo · SIL Open Font License 1.1 →") {
                ui.sheet("Archivo licence") { text, _ -> ui.add(text, ui.text(assets.open("Archivo-OFL.txt").bufferedReader().use { it.readText() }, 14)) }
            }
            link(body, "Material Components · Apache-2.0 ↗", "https://github.com/material-components/material-components-android/blob/master/LICENSE")
            link(body, "AndroidX · Apache-2.0 ↗", "https://android.googlesource.com/platform/frameworks/support/+/androidx-main/LICENSE.txt")
            ui.row(body, "Included libraries →", "Generated from this build's runtime dependencies") {
                ui.sheet("Included libraries") { list, _ ->
                    assets.open("dependencies.txt").bufferedReader().use { it.readLines() }.forEach { dependency ->
                        ui.add(list, ui.text(dependency, 14))
                    }
                }
            }
            link(body, "Kotlin · Apache-2.0 ↗", "https://github.com/JetBrains/kotlin/blob/master/license/LICENSE.txt")
            link(body, "Gradle wrapper · Apache-2.0 ↗", "https://github.com/gradle/gradle/blob/master/LICENSE")
        }
    }
    private fun link(body: LinearLayout, label: String, url: String) = ui.row(body, label) { open(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    private fun open(intent: Intent) {
        try { startActivity(intent) } catch (_: ActivityNotFoundException) { Snackbar.make(root, "No app can open this link", Snackbar.LENGTH_LONG).show() }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("country", country.text.toString())
        outState.putString("number", number.text.toString())
        super.onSaveInstanceState(outState)
    }
}
