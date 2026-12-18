package io.github.lmk26.neteasemailhook

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.net.Uri
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.math.max
import kotlin.math.roundToInt

object SettingsDialog {
    fun show(context: Context) {
        try {
            val hostContext = unwrapActivity(context) ?: context
            val nightMode = hostContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            val themeRes = if (nightMode == Configuration.UI_MODE_NIGHT_YES) {
                android.R.style.Theme_DeviceDefault_Dialog_Alert
            } else {
                android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
            }
            val themed = ContextThemeWrapper(hostContext, themeRes)

            val primaryTextColor = resolveAttrColor(themed, android.R.attr.textColorPrimary, 0xFF222222.toInt())
            val secondaryTextColor = resolveAttrColor(themed, android.R.attr.textColorSecondary, 0xFF777777.toInt())
            val accentColor = resolveAttrColor(themed, android.R.attr.colorAccent, 0xFF1976D2.toInt())
            val dividerColor = if (nightMode == Configuration.UI_MODE_NIGHT_YES) 0x22FFFFFF else 0x18000000

            val scroll = ScrollView(themed)
            val content = LinearLayout(themed).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(themed, 24f), dp(themed, 8f), dp(themed, 24f), dp(themed, 4f))
            }
            scroll.addView(content)

            val childContainers = mutableMapOf<String, LinearLayout>()
            val topLevelFeatures = Features.ALL.filter { it.parentKey == null }
            val childrenByParent = Features.ALL.filter { it.parentKey != null }.groupBy { it.parentKey!! }

            fun buildFeatureRow(
                feature: Features.Feature,
                indented: Boolean,
                onChanged: ((Boolean) -> Unit)? = null
            ): View {
                val row = LinearLayout(themed).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = dp(themed, if (indented) 48f else 56f)
                    setPadding(
                        if (indented) dp(themed, 16f) else 0,
                        dp(themed, if (indented) 4f else 6f),
                        0,
                        dp(themed, if (indented) 4f else 6f)
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }

                val textCol = LinearLayout(themed).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = dp(themed, 12f)
                    }
                }

                val titleView = TextView(themed).apply {
                    text = feature.title
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, if (indented) 14f else 15f)
                    setTextColor(primaryTextColor)
                }
                val summaryView = TextView(themed).apply {
                    text = feature.summary
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    setTextColor(secondaryTextColor)
                    setPadding(0, dp(themed, 2f), 0, 0)
                }
                textCol.addView(titleView)
                textCol.addView(summaryView)

                val switchView = Switch(themed).apply {
                    isChecked = Features.isEnabled(hostContext, feature)
                    setOnCheckedChangeListener { _, isChecked ->
                        Features.setEnabled(hostContext, feature, isChecked)
                        onChanged?.invoke(isChecked)
                        DrawerHooks.onSettingsChanged()
                    }
                }

                row.addView(textCol)
                row.addView(switchView)
                row.setOnClickListener {
                    switchView.toggle()
                }
                return row
            }

            var lastCategory: String? = null
            for (feature in topLevelFeatures) {
                if (feature.category != lastCategory) {
                    if (lastCategory != null) {
                        val divider = View(themed).apply {
                            layoutParams = LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                max(1, dp(themed, 0.5f))
                            ).apply {
                                topMargin = dp(themed, 8f)
                                bottomMargin = dp(themed, 4f)
                            }
                            setBackgroundColor(dividerColor)
                        }
                        content.addView(divider)
                    }
                    val header = TextView(themed).apply {
                        text = feature.category
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setTypeface(typeface, Typeface.BOLD)
                        setTextColor(accentColor)
                        setPadding(0, dp(themed, 8f), 0, dp(themed, 4f))
                    }
                    content.addView(header)
                    lastCategory = feature.category
                }

                val children = childrenByParent[feature.key].orEmpty()
                val parentRow = buildFeatureRow(feature, indented = false) { isChecked ->
                    childContainers[feature.key]?.visibility = if (isChecked) View.VISIBLE else View.GONE
                }
                content.addView(parentRow)

                if (children.isNotEmpty()) {
                    val subContainer = LinearLayout(themed).apply {
                        orientation = LinearLayout.VERTICAL
                        visibility = if (Features.isEnabled(hostContext, feature)) View.VISIBLE else View.GONE
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    }
                    for (child in children) {
                        subContainer.addView(buildFeatureRow(child, indented = true))
                    }
                    childContainers[feature.key] = subContainer
                    content.addView(subContainer)
                }
            }

            val aboutDivider = View(themed).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    max(1, dp(themed, 0.5f))
                ).apply {
                    topMargin = dp(themed, 8f)
                    bottomMargin = dp(themed, 4f)
                }
                setBackgroundColor(dividerColor)
            }
            content.addView(aboutDivider)

            val aboutHeader = TextView(themed).apply {
                text = "关于"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(accentColor)
                setPadding(0, dp(themed, 8f), 0, dp(themed, 4f))
            }
            content.addView(aboutHeader)

            val feedbackRow = LinearLayout(themed).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(themed, 56f)
                setPadding(0, dp(themed, 6f), 0, dp(themed, 6f))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            val feedbackTextCol = LinearLayout(themed).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(themed, 12f)
                }
            }
            val feedbackTitle = TextView(themed).apply {
                text = "反馈交流"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTextColor(primaryTextColor)
            }
            val defaultFeedbackSummary = "加入交流群，反馈问题或提出建议"
            val feedbackSummary = TextView(themed).apply {
                text = defaultFeedbackSummary
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(secondaryTextColor)
                setPadding(0, dp(themed, 2f), 0, 0)
            }
            feedbackTextCol.addView(feedbackTitle)
            feedbackTextCol.addView(feedbackSummary)

            val feedbackArrow = TextView(themed).apply {
                text = "›"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                setTextColor(secondaryTextColor)
            }
            feedbackRow.addView(feedbackTextCol)
            feedbackRow.addView(feedbackArrow)

            var fetchingFeedback = false
            feedbackRow.setOnClickListener {
                if (fetchingFeedback) return@setOnClickListener
                fetchingFeedback = true
                feedbackSummary.text = "正在获取链接…"
                RemoteConfig.fetchFeedbackUrl { url, error ->
                    fetchingFeedback = false
                    feedbackSummary.text = defaultFeedbackSummary
                    if (url != null) {
                        openUrl(hostContext, url)
                    } else {
                        val detail = if (error.isNullOrEmpty()) "unknown" else error
                        Toast.makeText(hostContext, "获取链接失败：$detail", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            content.addView(feedbackRow)

            val versionView = TextView(themed).apply {
                text = "模块版本 ${BuildConfig.VERSION_NAME}"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(secondaryTextColor)
                setPadding(0, dp(themed, 8f), 0, dp(themed, 4f))
            }
            content.addView(versionView)

            AlertDialog.Builder(themed)
                .setTitle("UI 优化设置")
                .setView(scroll)
                .setPositiveButton("完成", null)
                .show()
        } catch (t: Throwable) {
            ModuleLog.log("SettingsDialog error", t)
            Toast.makeText(context, "打开设置失败: ${t.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (t: Throwable) {
            ModuleLog.log("openUrl error: $url", t)
            Toast.makeText(context, "无法打开链接：$url", Toast.LENGTH_SHORT).show()
        }
    }

    private fun unwrapActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    private fun resolveAttrColor(context: Context, attr: Int, fallback: Int): Int {
        val ta = context.obtainStyledAttributes(intArrayOf(attr))
        return try {
            ta.getColor(0, fallback)
        } finally {
            ta.recycle()
        }
    }

    private fun dp(ctx: Context, value: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            ctx.resources.displayMetrics
        ).roundToInt()
    }
}
