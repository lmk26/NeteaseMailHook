package io.github.lmk26.neteasemailhook

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.math.max
import kotlin.math.roundToInt

class MainActivity : Activity() {
    companion object {
        private const val LAUNCHER_ALIAS_SUFFIX = ".LauncherActivity"
    }

    private var hideIconSwitch: Switch? = null
    private var fetchingFeedback = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val pageBgColor = if (isNight) 0xFF121212.toInt() else 0xFFF5F6F8.toInt()
        val cardBgColor = if (isNight) 0xFF1E1E1E.toInt() else Color.WHITE
        val primaryTextColor = if (isNight) 0xFFF2F2F2.toInt() else 0xFF1C1C1E.toInt()
        val secondaryTextColor = if (isNight) 0xFFA0A0A6.toInt() else 0xFF6E6E73.toInt()
        val accentColor = if (isNight) 0xFF64B5F6.toInt() else 0xFF1976D2.toInt()
        val dividerColor = if (isNight) 0x1FFFFFFF else 0x14000000

        window.decorView.setBackgroundColor(pageBgColor)

        val horizontalPad = dp(16f)
        val verticalPad = dp(16f)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(horizontalPad, verticalPad, horizontalPad, verticalPad)
        }

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(pageBgColor)
            clipToPadding = false
            isVerticalScrollBarEnabled = false
            addView(
                content,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        // 适配 Android 15+ Edge-to-Edge，避免顶部内容被状态栏/挖孔遮挡、底部被导航栏遮挡
        scrollView.setOnApplyWindowInsetsListener { v, insets ->
            val topInset: Int
            val bottomInset: Int
            val leftInset: Int
            val rightInset: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val sys = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                topInset = sys.top
                bottomInset = sys.bottom
                leftInset = sys.left
                rightInset = sys.right
            } else {
                @Suppress("DEPRECATION")
                topInset = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                bottomInset = insets.systemWindowInsetBottom
                @Suppress("DEPRECATION")
                leftInset = insets.systemWindowInsetLeft
                @Suppress("DEPRECATION")
                rightInset = insets.systemWindowInsetRight
            }
            v.setPadding(leftInset, topInset, rightInset, bottomInset)
            insets
        }

        // 顶部标题区
        val titleView = TextView(this).apply {
            text = "NeteaseMailHook"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(primaryTextColor)
            setPadding(dp(4f), dp(4f), dp(4f), dp(2f))
        }
        val versionView = TextView(this).apply {
            text = "版本 ${BuildConfig.VERSION_NAME} · 网易邮箱界面精简与增强模块"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(secondaryTextColor)
            setPadding(dp(4f), 0, dp(4f), dp(14f))
        }
        content.addView(titleView)
        content.addView(versionView)

        // 模块设置卡片（隐藏桌面图标 + 反馈交流）
        content.addView(buildSectionTitle("模块设置", accentColor))
        val settingsCard = buildCard(cardBgColor)

        val hideIconRow = buildSettingRow(
            title = "隐藏桌面图标",
            summary = "隐藏启动器图标，隐藏后请从模块管理器打开",
            primaryTextColor = primaryTextColor,
            secondaryTextColor = secondaryTextColor,
            trailing = Switch(this).apply {
                isChecked = isLauncherIconHidden()
                setOnCheckedChangeListener { _, isChecked ->
                    setLauncherIconHidden(isChecked)
                }
                hideIconSwitch = this
            }
        )
        hideIconRow.setOnClickListener {
            hideIconSwitch?.toggle()
        }
        settingsCard.addView(hideIconRow)
        settingsCard.addView(buildDivider(dividerColor))

        val defaultFeedbackSummary = "加入交流群，反馈问题或提出建议"
        var feedbackSummaryView: TextView? = null
        val feedbackArrow = TextView(this).apply {
            text = "›"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTextColor(secondaryTextColor)
        }
        val feedbackRow = buildSettingRow(
            title = "反馈交流",
            summary = defaultFeedbackSummary,
            primaryTextColor = primaryTextColor,
            secondaryTextColor = secondaryTextColor,
            trailing = feedbackArrow,
            onSummaryCreated = { feedbackSummaryView = it }
        )
        feedbackRow.setOnClickListener {
            if (fetchingFeedback) return@setOnClickListener
            fetchingFeedback = true
            feedbackSummaryView?.text = "正在获取链接…"
            RemoteConfig.fetchFeedbackUrl { url, error ->
                fetchingFeedback = false
                if (isFinishing || isDestroyed) return@fetchFeedbackUrl
                feedbackSummaryView?.text = defaultFeedbackSummary
                if (url != null) {
                    openUrl(url)
                } else {
                    val detail = if (error.isNullOrEmpty()) "unknown" else error
                    Toast.makeText(this, "获取链接失败：$detail", Toast.LENGTH_SHORT).show()
                }
            }
        }
        settingsCard.addView(feedbackRow)
        content.addView(settingsCard)

        // 使用说明卡片
        content.addView(buildSectionTitle("使用说明", accentColor))
        val guideCard = buildCard(cardBgColor)
        val guideText = buildString {
            appendLine("作用域已通过静态作用域自动锁定：")
            appendLine("• 网易邮箱大师（com.netease.mail）")
            appendLine("• 网易邮箱（com.netease.mobimail）")
            appendLine()
            appendLine("使用步骤：")
            appendLine("1. 在 LSPosed 中启用本模块（作用域自动生效）；")
            appendLine("2. 强制停止并重新打开网易邮箱大师 / 网易邮箱；")
            append("3. 打开侧边栏，在最底部点击「UI 优化设置」即可开关各个功能。")
        }
        guideCard.addView(
            TextView(this).apply {
                text = guideText
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(primaryTextColor)
                setLineSpacing(0f, 1.35f)
                setPadding(dp(16f), dp(14f), dp(16f), dp(14f))
            }
        )
        content.addView(guideCard)

        // 当前支持功能卡片
        content.addView(buildSectionTitle("当前支持功能", accentColor))
        val featuresCard = buildCard(cardBgColor)
        val grouped = Features.ALL.groupBy { it.category }
        val featuresText = buildString {
            grouped.entries.forEachIndexed { idx, (category, items) ->
                if (idx > 0) appendLine()
                appendLine(category)
                items.forEach { feature ->
                    val prefix = if (feature.parentKey != null) "    • " else "• "
                    appendLine("$prefix${feature.title}")
                }
            }
        }.trimEnd()
        featuresCard.addView(
            TextView(this).apply {
                text = featuresText
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(primaryTextColor)
                setLineSpacing(0f, 1.35f)
                setPadding(dp(16f), dp(14f), dp(16f), dp(14f))
            }
        )
        content.addView(featuresCard)

        setContentView(scrollView)
        scrollView.requestApplyInsets()
    }

    override fun onResume() {
        super.onResume()
        hideIconSwitch?.let { sw ->
            val actual = isLauncherIconHidden()
            if (sw.isChecked != actual) {
                sw.isChecked = actual
            }
        }
    }

    private fun buildSectionTitle(title: String, color: Int): TextView {
        return TextView(this).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(color)
            setPadding(dp(4f), dp(12f), dp(4f), dp(6f))
        }
    }

    private fun buildCard(bgColor: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(14f).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(6f)
            }
        }
    }

    private fun buildDivider(color: Int): View {
        return View(this).apply {
            setBackgroundColor(color)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                max(1, dp(0.5f))
            ).apply {
                marginStart = dp(16f)
                marginEnd = dp(16f)
            }
        }
    }

    private fun buildSettingRow(
        title: String,
        summary: String,
        primaryTextColor: Int,
        secondaryTextColor: Int,
        trailing: View,
        onSummaryCreated: ((TextView) -> Unit)? = null
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(60f)
            setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            val outValue = TypedValue()
            if (theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)) {
                foreground = getDrawable(outValue.resourceId)
            }
        }

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(12f)
            }
        }

        val titleView = TextView(this).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(primaryTextColor)
        }
        val summaryView = TextView(this).apply {
            text = summary
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(secondaryTextColor)
            setPadding(0, dp(2f), 0, 0)
        }
        onSummaryCreated?.invoke(summaryView)

        textCol.addView(titleView)
        textCol.addView(summaryView)

        row.addView(textCol)
        row.addView(trailing)
        return row
    }

    private fun launcherAliasComponent(): ComponentName {
        return ComponentName(packageName, packageName + LAUNCHER_ALIAS_SUFFIX)
    }

    private fun isLauncherIconHidden(): Boolean {
        return try {
            val state = packageManager.getComponentEnabledSetting(launcherAliasComponent())
            state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        } catch (_: Throwable) {
            false
        }
    }

    private fun setLauncherIconHidden(hidden: Boolean) {
        try {
            packageManager.setComponentEnabledSetting(
                launcherAliasComponent(),
                if (hidden) {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                },
                PackageManager.DONT_KILL_APP
            )
        } catch (t: Throwable) {
            Toast.makeText(this, "设置失败：${t.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Throwable) {
            Toast.makeText(this, "无法打开链接：$url", Toast.LENGTH_SHORT).show()
        }
    }

    private fun dp(value: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            resources.displayMetrics
        ).roundToInt()
    }
}