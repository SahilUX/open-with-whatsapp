package com.sahil.openwithwhatsapp

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar

/** Settings: the country code (a form, so Save is the pinned CTA), then Help and About as rows. */
class AppSettingsActivity : AppCompatActivity() {
    private lateinit var ui: BrandUi
    private lateinit var page: BrandUi.Page
    private lateinit var country: EditText
    private lateinit var helper: TextView
    private lateinit var save: TextView
    private lateinit var saveNote: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = BrandUi(this)
        page = ui.page(this, "Settings", back = true)
        val body = page.body
        ui.fadeBarTitle(page, ui.largeTitle(body, "Settings"))

        ui.sectionHeading(body, "Local numbers", first = true)
        val field = ui.field(body, "Country code", Settings.DEFAULT_COUNTRY_CODE, InputType.TYPE_CLASS_NUMBER,
            prefix = "+", helper = "", maxLength = 4)
        country = field.edit
        helper = field.helper
        country.setText(savedInstanceState?.getString("country") ?: Settings.countryCode(this))

        ui.sectionHeading(body, "Help and info")
        ui.row(body, "Help", "Picked Always by mistake? Two WhatsApps?") { helpSheet() }
        ui.row(body, "About Open in WhatsApp", "Version ${versionLabel(this)}") {
            startActivity(Intent(this, AboutActivity::class.java))
        }

        val (button, note) = ui.dockCta(page, "Save country code") {
            Settings.setCountryCode(this, country.text.toString())
            country.setText(Settings.countryCode(this))
            country.setSelection(country.text.length)
            Snackbar.make(page.root, getString(R.string.saved, Settings.countryCode(this)), Snackbar.LENGTH_SHORT)
                .setAnchorView(page.dock).show()
            refresh()
        }
        save = button
        saveNote = note
        country.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = refresh()
            override fun afterTextChanged(s: Editable?) = Unit
        })
        refresh()
    }

    /** Save is enabled only when the effective code changes, and the line above it says why (1f.5). */
    private fun refresh() {
        val code = country.text.toString().filter(Char::isDigit).ifEmpty { Settings.DEFAULT_COUNTRY_CODE }
        val changed = code != Settings.countryCode(this)
        save.isEnabled = changed
        saveNote.text = if (changed) "Local numbers will get +$code" else "Change the code to save it"
        val typed = intent.getStringExtra(EXTRA_NUMBER)?.trim().orEmpty()
        val example = typed.ifEmpty { "050 123 4567" }
        val preview = when (val r = PhoneNumberNormalizer.normalize(example, code)) {
            is PhoneNumberNormalizer.Result.Ok -> "With +$code, $example opens wa.me/${r.digits}."
            is PhoneNumberNormalizer.Result.Invalid -> "$example won't open: ${r.reason}."
        }
        helper.text = "A local number gets this code. Numbers with a country code keep theirs. Empty uses +971. $preview"
    }

    private fun helpSheet() {
        ui.sheet("Help", "Open Android settings" to {
            try {
                startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            } catch (_: ActivityNotFoundException) {
                Snackbar.make(page.root, "Android settings aren't available", Snackbar.LENGTH_LONG).show()
            }
        }) { body, _ ->
            ui.sectionHeading(body, "Picked Always by mistake?", first = true)
            ui.add(body, ui.text("Open Android settings and clear this app's defaults. Next time, pick Just once so you can still choose the dialler."))
            ui.sectionHeading(body, "Two WhatsApps?")
            ui.add(body, ui.text("WhatsApp opens before WhatsApp Business. Cloned apps share a package name, so Android decides which copy opens."))
            ui.sectionHeading(body, "A number won't open?")
            ui.add(body, ui.text("Short codes such as 999 and *100# aren't chat numbers. Call instead opens your dialler. It never places a call."))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("country", country.text.toString())
        super.onSaveInstanceState(outState)
    }

    companion object {
        const val EXTRA_NUMBER = "number"
    }
}

fun versionLabel(context: android.content.Context): String {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    val code = if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    return "${info.versionName} ($code)"
}
