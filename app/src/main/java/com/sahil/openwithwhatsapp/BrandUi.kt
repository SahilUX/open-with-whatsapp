package com.sahil.openwithwhatsapp

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.StateListAnimator

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.text.InputFilter
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.widget.TextViewCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * The standard components of SahilUX/sahil-design design.md 1f, built once for every page.
 * Tokens and type come from 1f.0; navigation chrome is Android's own Material 3 top app bar (1f.3).
 */
class BrandUi(val context: Context) {
    val dark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val ground = color(R.color.brand_ground)
    val ink = color(R.color.brand_ink)
    val muted = color(R.color.brand_muted)
    val surface = color(R.color.brand_surface)
    val raised = color(R.color.brand_raised)
    val primary = color(R.color.brand_primary)
    val onPrimary = color(R.color.brand_on_primary)
    val accent = color(R.color.brand_accent)
    val onAccent = color(R.color.brand_on_accent)
    val focus = Color.parseColor(if (dark) "#C6E33A" else "#1F35C9")
    val warning = Color.parseColor("#FFB000")
    private val scrimAlpha = if (dark) 0.6f else 0.5f

    private fun color(id: Int) = ContextCompat.getColor(context, id)
    fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()
    private fun dpf(value: Float) = value * context.resources.displayMetrics.density

    /** The type table of 1f.0: size, line height and cut. */
    enum class Type(val size: Int, val lineHeight: Float, val font: Int) {
        LargeTitle(44, 0.95f, R.font.archivo_heading),
        SheetTitle(28, 1.0f, R.font.archivo_heading),
        BarTitle(17, 1.2f, R.font.archivo_bold),
        Name(17, 1.25f, R.font.archivo_bold),
        Button(17, 1.0f, R.font.archivo_bold),
        Body(16, 1.45f, R.font.archivo_regular),
        Action(16, 1.0f, R.font.archivo_semibold),
        Detail(14, 1.35f, R.font.archivo_regular),
        Heading(15, 1.2f, R.font.archivo_bold),
        Label(13, 1.2f, R.font.archivo_semibold),
    }

    fun font(type: Type): Typeface? = ResourcesCompat.getFont(context, type.font)

    fun style(view: TextView, type: Type, color: Int = ink) = view.apply {
        typeface = font(type)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, type.size.toFloat())
        includeFontPadding = false
        val px = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, type.size * type.lineHeight, resources.displayMetrics)
        // Lines tighter than the font's own height would clip glyphs; the condensed cut sets its own.
        if (type.lineHeight > 1f) TextViewCompat.setLineHeight(this, px.toInt())
        if (type == Type.LargeTitle || type == Type.SheetTitle) letterSpacing = -0.01f
        setTextColor(color)
    }

    fun text(value: CharSequence, type: Type = Type.Body, color: Int = ink) = style(TextView(context), type, color).apply { text = value }

    fun column() = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = dpf(radius) }

    fun icon(id: Int, color: Int): Drawable = ContextCompat.getDrawable(context, id)!!.mutate().apply { setTint(color) }

    /** Adds [view] full width to a page column, with the 20 side padding of 1f.4 unless [edge] is set. */
    fun add(parent: LinearLayout, view: View, top: Int = 0, bottom: Int = 0, edge: Boolean = false) {
        parent.addView(view, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(top); bottomMargin = dp(bottom)
            if (!edge) { leftMargin = dp(20); rightMargin = dp(20) }
        })
    }

    // 1f.4 Large page title.
    fun largeTitle(parent: LinearLayout, value: String): TextView = text(value, Type.LargeTitle).also {
        it.maxLines = 2
        ViewCompat.setAccessibilityHeading(it, true)
        add(parent, it, top = 8, bottom = 12)
    }

    // 1f.9 Section heading: smaller and quieter than the row names under it.
    fun sectionHeading(parent: LinearLayout, value: String, first: Boolean = false): TextView = text(value, Type.Heading, muted).also {
        ViewCompat.setAccessibilityHeading(it, true)
        add(parent, it, top = if (first) 16 else 28, bottom = 6)
    }

    /** Filled buttons scale to 0.98 and drop to 85%; text actions drop to 60% (1f.0 states). */
    private fun pressFeedback(view: View, scale: Float, alpha: Float) {
        fun set(s: Float, a: Float, ms: Long) = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(view, View.SCALE_X, s),
                ObjectAnimator.ofFloat(view, View.SCALE_Y, s),
                ObjectAnimator.ofFloat(view, View.ALPHA, a),
            )
            duration = ms
        }
        view.stateListAnimator = StateListAnimator().apply {
            addState(intArrayOf(android.R.attr.state_pressed, android.R.attr.state_enabled), set(scale, alpha, 100))
            addState(intArrayOf(android.R.attr.state_enabled), set(1f, 1f, 150))
            addState(intArrayOf(), set(1f, 0.4f, 0))
        }
    }

    // 1f.5 Pinned primary CTA (also used inside sheets).
    fun cta(label: String, action: () -> Unit) = TextView(context).apply {
        style(this, Type.Button, onPrimary)
        text = label
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        gravity = Gravity.CENTER
        minHeight = dp(52)
        setPadding(dp(20), 0, dp(20), 0)
        background = rounded(primary, 26f)
        isClickable = true
        isFocusable = true
        ViewCompat.setAccessibilityDelegate(this, object : androidx.core.view.AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = android.widget.Button::class.java.name
            }
        })
        pressFeedback(this, 0.98f, 0.85f)
        setOnClickListener { action() }
    }

    // 1f.6 Plain-text secondary action.
    fun textAction(label: String, quiet: Boolean = false, action: () -> Unit) = TextView(context).apply {
        style(this, Type.Action, if (quiet) muted else ink)
        text = label
        gravity = Gravity.CENTER_VERTICAL
        minHeight = dp(48)
        setPadding(dp(14), 0, dp(14), 0)
        isClickable = true
        isFocusable = true
        ViewCompat.setAccessibilityDelegate(this, object : androidx.core.view.AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = android.widget.Button::class.java.name
            }
        })
        pressFeedback(this, 1f, 0.6f)
        setOnClickListener { action() }
    }

    enum class Trailing { Chevron, External, None }

    // 1f.8 List row: name over one detail line, chevron when it opens something. No box, no dividers.
    fun row(
        parent: LinearLayout,
        name: String,
        detail: String? = null,
        trailing: Trailing = Trailing.Chevron,
        leading: Drawable? = null,
        action: () -> Unit,
    ): View {
        val row = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(72)
            isClickable = true
            isFocusable = true
            val pressed = InsetDrawable(rounded(surface, 14f), dp(8), 0, dp(8), 0)
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_pressed), pressed)
                addState(intArrayOf(android.R.attr.state_focused), InsetDrawable(rounded(surface, 14f).apply { setStroke(dp(3), focus) }, dp(8), 0, dp(8), 0))
                addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
                setExitFadeDuration(150)
            }
            // Set after the background, whose inset would otherwise replace it.
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setOnClickListener { action() }
        }
        if (leading != null) {
            row.addView(ImageView(context).apply {
                setImageDrawable(leading)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(14) })
        }
        val words = column()
        words.addView(text(name, Type.Name).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
        if (detail != null) {
            words.addView(text(detail, Type.Detail, muted).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END },
                LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(2) })
        }
        row.addView(words, LinearLayout.LayoutParams(0, -2, 1f))
        val end = when (trailing) {
            Trailing.Chevron -> icon(R.drawable.ic_chevron, muted) to 20
            Trailing.External -> icon(R.drawable.ic_external, muted) to 18
            Trailing.None -> null
        }
        if (end != null) {
            row.addView(ImageView(context).apply {
                setImageDrawable(end.first)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(dp(end.second), dp(end.second)).apply { marginStart = dp(12) })
            if (trailing == Trailing.External) row.contentDescription = "$name${detail?.let { ", $it" } ?: ""}, opens outside the app"
        }
        add(parent, row, top = 2, bottom = 2, edge = true)
        return row
    }

    /** A 1f.12 field: label above, `surface` fill, radius 12, no outline, a 3 focus ring 2 outside the shape. */
    class Field(val box: LinearLayout, val edit: EditText, val helper: TextView)

    fun field(
        parent: LinearLayout,
        label: String,
        hint: String,
        inputType: Int,
        prefix: String? = null,
        helper: String? = null,
        maxLength: Int? = null,
    ): Field {
        val ring = 5 // 3 ring + 2 gap, drawn outside the 48 tall field
        val fill = InsetDrawable(rounded(surface, 12f), dp(ring))
        val focused = LayerDrawable(arrayOf(
            GradientDrawable().apply { setColor(Color.TRANSPARENT); cornerRadius = dpf(12f + ring); setStroke(dp(3), focus) },
            InsetDrawable(rounded(surface, 12f), dp(ring)),
        ))
        val labelView = text(label, Type.Label)
        add(parent, labelView, bottom = 6 - ring)
        val box = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(48 + ring * 2)
            setAddStatesFromChildren(true)
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), focused)
                addState(intArrayOf(), fill)
            }
            setPadding(dp(14 + ring), dp(ring), dp(14 + ring), dp(ring))
        }
        if (prefix != null) box.addView(text(prefix, Type.Body).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO })
        val edit = EditText(context).apply {
            style(this, Type.Body)
            background = null
            setPadding(0, dp(12), 0, dp(12))
            this.inputType = inputType
            this.hint = hint
            setHintTextColor(muted)
            isSingleLine = true
            if (android.os.Build.VERSION.SDK_INT >= 26) importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            if (maxLength != null) filters = arrayOf(InputFilter.LengthFilter(maxLength))
            labelView.labelFor = View.generateViewId().also { id = it }
            ViewCompat.setAccessibilityDelegate(this, object : androidx.core.view.AccessibilityDelegateCompat() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.hintText = label
                }
            })
        }
        box.addView(edit, LinearLayout.LayoutParams(0, -2, 1f))
        box.setOnClickListener { edit.requestFocus() }
        // The ring sits outside the field, so the box is widened by it on both sides.
        parent.addView(box, LinearLayout.LayoutParams(-1, -2).apply { leftMargin = dp(20 - ring); rightMargin = dp(20 - ring) })
        val helperView = text(helper ?: "", Type.Detail, muted).apply { visibility = if (helper == null) View.GONE else View.VISIBLE }
        add(parent, helperView, top = 6 - ring)
        return Field(box, edit, helperView)
    }

    /** 1f.16 app icon tile. The same accent tile in light and dark, so the tile never disappears on `ground`. */
    fun appTile(size: Int) = ImageView(context).apply {
        setImageResource(R.drawable.brand_icon)
        contentDescription = null
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
    }

    /** A page: Material 3 top app bar, a scrolling column and, for forms, the pinned CTA dock above the navigation bar. */
    class Page(
        val root: LinearLayout,
        val toolbar: MaterialToolbar,
        val barTitle: TextView,
        val scroll: ScrollView,
        val body: LinearLayout,
        val dock: LinearLayout,
    )

    fun page(activity: androidx.activity.ComponentActivity, title: String, back: Boolean, titleAlwaysShown: Boolean = false): Page {
        val window = activity.window
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = ground
        // Before API 26 the navigation buttons can't be dark, so a light bar would hide them.
        @Suppress("DEPRECATION")
        if (android.os.Build.VERSION.SDK_INT >= 26 || dark) window.navigationBarColor = ground
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
        val root = column().apply { setBackgroundColor(ground) }
        val barTitle = text(title, Type.BarTitle).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        val toolbar = MaterialToolbar(activity).apply {
            setBackgroundColor(ground)
            minimumHeight = dp(64)
            this.title = null
            addView(barTitle, androidx.appcompat.widget.Toolbar.LayoutParams(-2, -2, Gravity.START or Gravity.CENTER_VERTICAL))
            if (back) {
                navigationIcon = icon(R.drawable.ic_arrow_back, ink)
                navigationContentDescription = "Back"
                setNavigationOnClickListener { activity.onBackPressedDispatcher.onBackPressed() }
            } else {
                setContentInsetsRelative(dp(20), dp(4))
            }
        }
        root.addView(toolbar, LinearLayout.LayoutParams(-1, -2))
        val body = column().apply { setPadding(0, 0, 0, dp(32)) }
        val scroll = ScrollView(activity).apply {
            isFillViewport = true
            clipToPadding = false
            addView(body)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val dock = column().apply {
            setBackgroundColor(ground)
            visibility = View.GONE
            setPadding(dp(16), dp(12), dp(16), dp(16))
        }
        root.addView(dock, LinearLayout.LayoutParams(-1, -2))
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottom = maxOf(bars.bottom, ime.bottom)
            view.setPadding(bars.left, bars.top, bars.right, 0)
            // The dock sits above the navigation bar and the keyboard (1f.5); without one, content clears the bar.
            dock.setPadding(dp(16), dp(12), dp(16), dp(16) + bottom)
            scroll.setPadding(0, 0, 0, if (dock.visibility == View.VISIBLE) 0 else bottom)
            insets
        }
        activity.setContentView(root)
        if (!titleAlwaysShown) barTitle.alpha = 0f
        return Page(root, toolbar, barTitle, scroll, body, dock)
    }

    /** The bar title is empty while the large title shows and fades in over 150 ms once it scrolls under the bar (1f.3). */
    fun fadeBarTitle(page: Page, largeTitle: View) {
        var shown = false
        page.scroll.setOnScrollChangeListener { _, _, y, _, _ ->
            val show = y > largeTitle.bottom - dp(8)
            if (show != shown) {
                shown = show
                page.barTitle.animate().alpha(if (show) 1f else 0f).setDuration(150).start()
            }
        }
    }

    fun dockCta(page: Page, label: String, note: String? = null, action: () -> Unit): Pair<TextView, TextView> {
        val noteView = text(note ?: "", Type.Detail, muted).apply { gravity = Gravity.CENTER }
        page.dock.addView(noteView, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
        val button = cta(label, action)
        // Full width up to 560, centred (1f.5).
        val frame = object : FrameLayout(context) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val width = minOf(MeasureSpec.getSize(widthMeasureSpec), dp(560))
                (button.layoutParams as LayoutParams).width = width
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            }
        }
        frame.addView(button, FrameLayout.LayoutParams(-1, -2).apply { gravity = Gravity.CENTER_HORIZONTAL })
        page.dock.addView(frame, LinearLayout.LayoutParams(-1, -2))
        page.dock.visibility = View.VISIBLE
        ViewCompat.requestApplyInsets(page.root)
        return button to noteView
    }

    /**
     * 1f.11 bottom sheet: `raised` fill, top corners 28, grabber, Sheet title, scrolling content,
     * then its one primary and a centred text action. Drag down, tap the scrim or Back to close.
     */
    fun sheet(
        title: String,
        primary: Pair<String, () -> Unit>? = null,
        dismissLabel: String = "Done",
        content: (LinearLayout, BottomSheetDialog) -> Unit,
    ): BottomSheetDialog {
        val dialog = BottomSheetDialog(context)
        val maxHeight = (context.resources.displayMetrics.heightPixels * 0.9).toInt()
        val shell = column().apply {
            background = GradientDrawable().apply {
                setColor(raised)
                cornerRadii = floatArrayOf(dpf(28f), dpf(28f), dpf(28f), dpf(28f), 0f, 0f, 0f, 0f)
            }
        }
        val grabber = View(context).apply { background = rounded(muted, 3f).apply { alpha = 102 } }
        shell.addView(grabber, LinearLayout.LayoutParams(dp(36), dp(5)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(8) })
        val body = column().apply { setPadding(0, dp(12), 0, dp(8)) }
        add(body, text(title, Type.SheetTitle).also { ViewCompat.setAccessibilityHeading(it, true) }, bottom = 8)
        content(body, dialog)
        val scroll = object : ScrollView(context) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                // Content scrolls inside a sheet at most 90% of the screen, with the actions outside it.
                val limit = maxHeight - dp(150)
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST))
            }
        }.apply { addView(body) }
        shell.addView(scroll, LinearLayout.LayoutParams(-1, -2))
        val actions = column().apply { setPadding(dp(20), dp(8), dp(20), dp(12)) }
        if (primary != null) actions.addView(cta(primary.first) { primary.second() }, LinearLayout.LayoutParams(-1, -2))
        actions.addView(textAction(dismissLabel) { dialog.dismiss() }, LinearLayout.LayoutParams(-2, -2).apply {
            gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(4)
        })
        shell.addView(actions, LinearLayout.LayoutParams(-1, -2))
        ViewCompat.setOnApplyWindowInsetsListener(actions) { view, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            view.setPadding(dp(20), dp(8), dp(20), dp(12) + bottom)
            insets
        }
        dialog.setContentView(shell, ViewGroup.LayoutParams(-1, -2))
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.setBackgroundColor(Color.TRANSPARENT)
            dialog.window?.let { window ->
                window.setDimAmount(scrimAlpha)
                // The bar takes the sheet's `raised` fill. Android 15 and later ignore this with gesture navigation: see values-v35/themes.xml.
                @Suppress("DEPRECATION")
                if (android.os.Build.VERSION.SDK_INT >= 26 || dark) window.navigationBarColor = raised
                WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !dark
            }
            dialog.behavior.skipCollapsed = true
            dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
        dialog.show()
        return dialog
    }
}
