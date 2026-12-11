package com.sahil.openwithwhatsapp

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import androidx.appcompat.app.AppCompatActivity

/** Success draws nothing. Failure offers a dialler without ever placing a call. */
class RedirectActivity : AppCompatActivity() {
    private var errorSheet: com.google.android.material.bottomsheet.BottomSheetDialog? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        redirect()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        errorSheet?.setOnDismissListener(null)
        errorSheet?.dismiss()
        redirect()
    }

    private fun redirect() {
        val number = intent?.data?.schemeSpecificPart
        if (number.isNullOrBlank()) {
            showError(getString(R.string.error_no_number), "Try tapping a complete phone number.", null)
            return
        }
        when (val result = PhoneNumberNormalizer.normalize(number, Settings.countryCode(this))) {
            is PhoneNumberNormalizer.Result.Invalid -> showError(getString(R.string.error_invalid_number, number), result.reason, number)
            is PhoneNumberNormalizer.Result.Ok -> {
                val chat = WhatsApp.chatIntent(this, result.digits)
                if (chat == null) {
                    showError(getString(R.string.error_no_whatsapp), "No installed app can open the chat link.", number)
                } else try {
                    startActivity(chat)
                    finish()
                } catch (_: ActivityNotFoundException) {
                    showError(getString(R.string.error_no_whatsapp), "No installed app can open the chat link.", number)
                }
            }
        }
    }

    private fun dialIntent(number: String): Intent? {
        val uri = Uri.fromParts("tel", number, null)
        val dial = Intent(Intent.ACTION_DIAL, uri)
        val telecom = getSystemService(TelecomManager::class.java)
        val defaultPackage = telecom?.defaultDialerPackage
        if (defaultPackage != null && defaultPackage != packageName) {
            dial.setPackage(defaultPackage)
            if (dial.resolveActivity(packageManager) != null) return dial
        }
        // An explicit component excludes this activity even if the user picked Always.
        val target = packageManager.queryIntentActivities(Intent(Intent.ACTION_DIAL, uri), 0)
            .firstOrNull { it.activityInfo.packageName != packageName }
        return target?.let { Intent(Intent.ACTION_DIAL, uri).setClassName(it.activityInfo.packageName, it.activityInfo.name) }
    }

    private fun showError(title: String, reason: String, number: String?) {
        val ui = BrandUi(this)
        val dial = number?.let { dialIntent(it) }
        val primary = dial?.let { "Call instead" to {
            try { startActivity(it); finish() }
            catch (_: ActivityNotFoundException) { showError("Dialler unavailable", "Open your Phone app to dial this number.", null) }
        } }
        errorSheet = ui.sheet(title, primary, dismissLabel = if (primary != null) "Cancel" else "Done") { body, _ ->
            ui.add(body, ui.text(reason))
            if (number != null && dial != null) ui.add(body, ui.text("Your dialler opens with the number ready. This app never places a call.", BrandUi.Type.Detail, ui.muted), top = 12)
            if (number != null && dial == null) ui.add(body, ui.text("No dialler is available. Open your Phone app to call.", BrandUi.Type.Detail, ui.muted), top = 12)
        }.apply { setOnDismissListener { finish() } }
    }
}
