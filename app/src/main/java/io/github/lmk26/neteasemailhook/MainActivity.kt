package io.github.lmk26.neteasemailhook

import android.app.Activity
import android.os.Bundle
import android.util.TypedValue
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.roundToInt

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            24f,
            resources.displayMetrics
        ).roundToInt()

        val featuresList = Features.ALL.joinToString("\n") { "• ${it.title}" }
        val guideText = buildString {
            appendLine("NeteaseMailHook (${BuildConfig.VERSION_NAME})")
            appendLine()
            appendLine("作用域已通过静态作用域自动锁定：")
            appendLine("• 网易邮箱大师（com.netease.mail）")
            appendLine("• 网易邮箱（com.netease.mobimail）")
            appendLine()
            appendLine("使用说明：")
            appendLine("1. 在 LSPosed 中启用本模块（作用域自动生效）；")
            appendLine("2. 强制停止并重新打开网易邮箱大师 / 网易邮箱；")
            appendLine("3. 打开侧边栏，在最底部点击「UI 优化设置」即可开关各个功能。")
            appendLine()
            appendLine("当前支持功能：")
            append(featuresList)
        }

        val textView = TextView(this).apply {
            text = guideText
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setLineSpacing(0f, 1.3f)
        }

        val scrollView = ScrollView(this).apply {
            setPadding(pad, pad, pad, pad)
            addView(textView)
        }

        setContentView(scrollView)
    }
}
