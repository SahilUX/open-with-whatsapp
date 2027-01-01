package com.sahil.openwithwhatsapp

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar

/** The standard About screen (1f.15), in its fixed order. */
class AboutActivity : AppCompatActivity() {
    private lateinit var ui: BrandUi
    private lateinit var page: BrandUi.Page

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = BrandUi(this)
        page = ui.page(this, "About", back = true)
        val body = page.body
        body.addView(ui.appTile(96), LinearLayout.LayoutParams(ui.dp(96), ui.dp(96)).apply { marginStart = ui.dp(20); topMargin = ui.dp(8) })
        val title = ui.largeTitle(body, getString(R.string.app_name))
        ui.fadeBarTitle(page, title)
        ui.add(body, ui.text("Version ${versionLabel(this)}", BrandUi.Type.Detail, ui.muted), top = -4)
        ui.add(body, ui.text("Tap a phone number and it opens as a WhatsApp chat."), top = 12, bottom = 8)
        link(body, "Made by Sahil Saleem", null, "https://sahilsaleem.com")
        link(body, "Privacy policy", null, "https://sahilsaleem.com/apps/open-with-whatsapp/privacy")
        ui.row(body, "Send feedback", "support@sahilsaleem.com", BrandUi.Trailing.None) {
            open(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@sahilsaleem.com?subject=Open%20in%20WhatsApp")))
        }
        ui.row(body, "Open-source licences") { licencesSheet() }
        link(body, "GitHub", null, "https://github.com/SahilUX/open-with-whatsapp", ui.icon(R.drawable.ic_github, ui.ink))
        link(body, "Support my work", null, "https://pay.ziina.com/sahil")
        ui.add(body, ui.text("Not made by or connected to WhatsApp.", BrandUi.Type.Detail, ui.muted), top = 12)
    }

    private fun licencesSheet() {
        ui.sheet("Open-source licences") { body, _ ->
            link(body, "Open in WhatsApp", "GPL-3.0", "https://github.com/SahilUX/open-with-whatsapp/blob/main/LICENSE")
            ui.row(body, "Archivo", "SIL Open Font License 1.1") {
                ui.sheet("Archivo licence") { text, _ ->
                    ui.add(text, ui.text(assets.open("Archivo-OFL.txt").bufferedReader().use { it.readText() }, BrandUi.Type.Detail))
                }
            }
            link(body, "Material Components", "Apache-2.0", "https://github.com/material-components/material-components-android/blob/master/LICENSE")
            link(body, "AndroidX", "Apache-2.0", "https://android.googlesource.com/platform/frameworks/support/+/androidx-main/LICENSE.txt")
            link(body, "libphonenumber", "Apache-2.0", "https://github.com/google/libphonenumber/blob/master/LICENSE")
            ui.row(body, "Included libraries", "From this build's runtime dependencies") {
                ui.sheet("Included libraries") { list, _ ->
                    assets.open("dependencies.txt").bufferedReader().use { it.readLines() }.forEach { dependency ->
                        ui.add(list, ui.text(dependency, BrandUi.Type.Detail), top = 4, bottom = 4)
                    }
                }
            }
            link(body, "Kotlin", "Apache-2.0", "https://github.com/JetBrains/kotlin/blob/master/license/LICENSE.txt")
            link(body, "Gradle wrapper", "Apache-2.0", "https://github.com/gradle/gradle/blob/master/LICENSE")
        }
    }

    private fun link(body: LinearLayout, name: String, detail: String?, url: String, leading: android.graphics.drawable.Drawable? = null) =
        ui.row(body, name, detail, BrandUi.Trailing.External, leading) { open(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }

    private fun open(intent: Intent) {
        try { startActivity(intent) } catch (_: ActivityNotFoundException) {
            Snackbar.make(page.root, "No app can open this link", Snackbar.LENGTH_LONG).show()
        }
    }
}
