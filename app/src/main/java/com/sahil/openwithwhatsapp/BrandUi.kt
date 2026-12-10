package com.sahil.openwithwhatsapp

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton

/** Shared brand views. Sheets and forms keep their action outside the scrolling content. */
class BrandUi(val context: Context) {
    val dark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val ground = Color.parseColor(if (dark) "#111111" else "#FFFFFF")
    val ink = Color.parseColor(if (dark) "#FFFFFF" else "#111111")
    val muted = Color.parseColor(if (dark) "#BDBDBD" else "#555555")
    val tint = Color.parseColor(if (dark) "#3A4210" else "#F1F8CF")
    val lime = Color.parseColor("#C6E33A")
    fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()
    fun column() = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    fun shape(color: Int, radius: Int = 20) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    fun text(value: String, size: Int = 16, secondary: Boolean = false, heading: Boolean = false) = TextView(context).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(if (secondary) muted else ink)
        typeface = ResourcesCompat.getFont(context, if (heading) R.font.archivo_heading else R.font.archivo_body)
        setLineSpacing(dp(3).toFloat(), 1f)
        setPadding(0, dp(8), 0, dp(8))
    }
    fun add(parent: LinearLayout, view: View, top: Int = 0) {
        parent.addView(view, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })
    }
    fun row(parent: LinearLayout, title: String, detail: String? = null, action: () -> Unit) {
        val row = column().apply {
            minimumHeight = dp(64)
            setPadding(0, dp(8), 0, dp(8))
            isFocusable = true
            setOnClickListener { action() }
            val out = android.util.TypedValue()
            context.theme.resolveAttribute(android.R.attr.selectableItemBackground, out, true)
            setBackgroundResource(out.resourceId)
        }
        add(row, text(title, 18))
        if (detail != null) add(row, text(detail, 14, secondary = true))
        add(parent, row)
    }
    fun button(label: String, action: () -> Unit) = MaterialButton(context).apply {
        text = label
        isAllCaps = false
        textSize = 16f
        typeface = ResourcesCompat.getFont(context, R.font.archivo_body)
        setTypeface(typeface, Typeface.BOLD)
        minHeight = dp(56)
        cornerRadius = dp(28)
        backgroundTintList = android.content.res.ColorStateList(
            arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
            intArrayOf(if (dark) 0xFF444444.toInt() else 0xFFE0E0E0.toInt(), ink)
        )
        setTextColor(android.content.res.ColorStateList(
            arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
            intArrayOf(muted, ground)
        ))
        setOnClickListener { action() }
    }
    fun sheet(title: String, primary: Pair<String, () -> Unit>? = null, content: (LinearLayout, BottomSheetDialog) -> Unit): BottomSheetDialog {
        val dialog = BottomSheetDialog(context)
        val shell = column().apply {
            setBackgroundColor(ground)
            setPadding(dp(24), dp(16), dp(24), dp(16))
        }
        val body = column()
        add(body, text(title, 36, heading = true))
        content(body, dialog)
        val scroll = ScrollView(context).apply { isFillViewport = false; addView(body) }
        shell.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        if (primary != null) add(shell, button(primary.first) { primary.second() }, 12)
        row(shell, "Close") { dialog.dismiss() }
        val sheetHeight = (context.resources.displayMetrics.heightPixels * 0.85).toInt()
        dialog.setContentView(shell, ViewGroup.LayoutParams(-1, sheetHeight))
        dialog.setOnShowListener {
            val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            sheet?.layoutParams?.height = sheetHeight
            dialog.behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
        }
        dialog.show()
        return dialog
    }
}
