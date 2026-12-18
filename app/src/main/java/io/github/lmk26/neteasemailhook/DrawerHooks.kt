package io.github.lmk26.neteasemailhook

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.roundToInt

object DrawerHooks {
    private const val TAG_ENTRY = "mailtweaks_entry"

    // Layout IDs
    @Volatile
    private var drawerLayoutId: Int = 0

    @Volatile
    private var toolsPanelLayoutId: Int = 0

    @Volatile
    private var sidebarIntegralLayoutId: Int = 0

    @Volatile
    private var mineTabLayoutId: Int = 0

    @Volatile
    private var activityMainTabLayoutId: Int = 0

    @Volatile
    private var contentTabHostLayoutId: Int = 0

    @Volatile
    private var homeTabLayoutId: Int = 0

    @Volatile
    private var mainListLayoutId: Int = 0

    @Volatile
    private var dateIndicatorLayoutId: Int = 0

    // View IDs for visibility filtering & lookup
    @Volatile
    private var rlIntegralId: Int = 0

    @Volatile
    private var includeMemberCardId: Int = 0

    @Volatile
    private var slMemberCardContainerId: Int = 0

    @Volatile
    private var clIntegralTasksId: Int = 0

    @Volatile
    private var listActivityOperatorId: Int = 0

    private val installed = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val toolsViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())
    private val integralViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())
    private val mineMemberCardViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())
    private val mineSigninCardViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())
    private val mineMailMemberViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())

    val inflateMethod: Method = LayoutInflater::class.java.getDeclaredMethod(
        "inflate",
        Int::class.javaPrimitiveType,
        ViewGroup::class.java,
        Boolean::class.javaPrimitiveType
    )

    val setVisibilityMethod: Method = View::class.java.getDeclaredMethod(
        "setVisibility",
        Int::class.javaPrimitiveType
    )

    fun markInstalled(): Boolean = installed.compareAndSet(false, true)

    fun handleInflate(
        inflater: LayoutInflater,
        layoutId: Int,
        root: ViewGroup?,
        attachToRoot: Boolean,
        result: Any?
    ) {
        try {
            if (layoutId == 0) return

            ensureIds(inflater.context)

            val isDrawer = drawerLayoutId != 0 && layoutId == drawerLayoutId
            val isToolsPanel = toolsPanelLayoutId != 0 && layoutId == toolsPanelLayoutId
            val isSidebarIntegral = sidebarIntegralLayoutId != 0 && layoutId == sidebarIntegralLayoutId
            val isMineTab = mineTabLayoutId != 0 && layoutId == mineTabLayoutId
            val isActivityMainTab = activityMainTabLayoutId != 0 && layoutId == activityMainTabLayoutId
            val isContentTabHost = contentTabHostLayoutId != 0 && layoutId == contentTabHostLayoutId
            val isHomeTab = homeTabLayoutId != 0 && layoutId == homeTabLayoutId
            val isMainList = mainListLayoutId != 0 && layoutId == mainListLayoutId
            val isDateIndicator = dateIndicatorLayoutId != 0 && layoutId == dateIndicatorLayoutId

            if (!isDrawer &&
                !isToolsPanel &&
                !isSidebarIntegral &&
                !isMineTab &&
                !isActivityMainTab &&
                !isContentTabHost &&
                !isHomeTab &&
                !isMainList &&
                !isDateIndicator
            ) {
                return
            }

            val inflated = if (attachToRoot && root != null && root.childCount > 0) {
                root.getChildAt(root.childCount - 1)
            } else {
                result as? View
            } ?: return

            when {
                isDrawer -> onDrawer(inflated)
                isToolsPanel -> trackCollapsible(inflated, toolsViews, Features.HIDE_DRAWER_TOOLS)
                isSidebarIntegral -> trackCollapsible(inflated, integralViews, Features.HIDE_DRAWER_INTEGRAL)
                isMineTab -> onMineTab(inflated)
                isActivityMainTab || isContentTabHost -> MailListHooks.onContentTabHost(inflated)
                isHomeTab -> MailListHooks.onHomeTab(inflated)
                isMainList -> MailListHooks.onMainList(inflated)
                isDateIndicator -> MailListHooks.onDateIndicatorContent(inflated)
            }
        } catch (t: Throwable) {
            ModuleLog.log("inflate hook error", t)
        }
    }

    fun filterVisibility(view: View, visibility: Int): Int {
        val id = view.id
        if (id == View.NO_ID) return visibility

        if (visibility != View.GONE) {
            when (id) {
                rlIntegralId -> if (id != 0 && Features.isEnabled(view.context, Features.HIDE_DRAWER_INTEGRAL)) {
                    return View.GONE
                }
                includeMemberCardId, slMemberCardContainerId -> if (id != 0 && Features.isEnabled(view.context, Features.HIDE_MINE_MEMBER_CARD)) {
                    return View.GONE
                }
                clIntegralTasksId -> if (id != 0 && Features.isEnabled(view.context, Features.HIDE_MINE_SIGNIN_CARD)) {
                    return View.GONE
                }
                listActivityOperatorId -> if (id != 0 && Features.isEnabled(view.context, Features.HIDE_MINE_MAIL_MEMBER_CARD)) {
                    return View.GONE
                }
            }
        }

        return MailListHooks.filterVisibility(view, visibility)
    }

    private fun ensureIds(context: Context) {
        val res = context.resources
        val hostPkg = HostInfo.packageName
        if (drawerLayoutId == 0) drawerLayoutId = res.getIdentifier("fragment_home_drawer", "layout", hostPkg)
        if (toolsPanelLayoutId == 0) toolsPanelLayoutId = res.getIdentifier("item_maillist_drawer_tools_panel", "layout", hostPkg)
        if (sidebarIntegralLayoutId == 0) sidebarIntegralLayoutId = res.getIdentifier("item_sidebar_integral_operator", "layout", hostPkg)
        if (mineTabLayoutId == 0) mineTabLayoutId = res.getIdentifier("fragment_mine_tab", "layout", hostPkg)
        if (activityMainTabLayoutId == 0) activityMainTabLayoutId = res.getIdentifier("activity_main_tab", "layout", hostPkg)
        if (contentTabHostLayoutId == 0) contentTabHostLayoutId = res.getIdentifier("content_tabhost", "layout", hostPkg)
        if (homeTabLayoutId == 0) homeTabLayoutId = res.getIdentifier("fragment_home_tab", "layout", hostPkg)
        if (mainListLayoutId == 0) mainListLayoutId = res.getIdentifier("module_mailist_mainlist", "layout", hostPkg)
        if (dateIndicatorLayoutId == 0) dateIndicatorLayoutId = res.getIdentifier("view_mail_date_indicator", "layout", hostPkg)

        if (rlIntegralId == 0) rlIntegralId = res.getIdentifier("rl_integral", "id", hostPkg)
        if (includeMemberCardId == 0) includeMemberCardId = res.getIdentifier("include_member_card", "id", hostPkg)
        if (slMemberCardContainerId == 0) slMemberCardContainerId = res.getIdentifier("sl_member_card_container", "id", hostPkg)
        if (clIntegralTasksId == 0) clIntegralTasksId = res.getIdentifier("cl_integral_tasks", "id", hostPkg)
        if (listActivityOperatorId == 0) listActivityOperatorId = res.getIdentifier("list_activity_operator", "id", hostPkg)

        MailListHooks.ensureIds(context)
    }

    private fun onMineTab(root: View) {
        val memberCard = (if (includeMemberCardId != 0) root.findViewById<View>(includeMemberCardId) else null)
            ?: (if (slMemberCardContainerId != 0) root.findViewById<View>(slMemberCardContainerId) else null)
        if (memberCard != null) {
            trackCollapsible(memberCard, mineMemberCardViews, Features.HIDE_MINE_MEMBER_CARD)
        }

        if (clIntegralTasksId != 0) {
            root.findViewById<View>(clIntegralTasksId)?.let { signinCard ->
                trackCollapsible(signinCard, mineSigninCardViews, Features.HIDE_MINE_SIGNIN_CARD)
            }
        }

        if (listActivityOperatorId != 0) {
            root.findViewById<View>(listActivityOperatorId)?.let { mailMemberList ->
                trackCollapsible(mailMemberList, mineMailMemberViews, Features.HIDE_MINE_MAIL_MEMBER_CARD)
            }
        }
    }

    private fun trackCollapsible(view: View, bucket: MutableSet<View>, feature: Features.Feature) {
        bucket.add(view)
        view.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            try {
                if (Features.isEnabled(v.context, feature) && !ViewCollapseHelper.isCollapsed(v)) {
                    v.post { ViewCollapseHelper.apply(v, Features.isEnabled(v.context, feature)) }
                }
            } catch (t: Throwable) {
                ModuleLog.log("layout listener error (${feature.key})", t)
            }
        }
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                try {
                    ViewCollapseHelper.apply(v, Features.isEnabled(v.context, feature))
                } catch (t: Throwable) {
                    ModuleLog.log("attach listener error (${feature.key})", t)
                }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })
        ViewCollapseHelper.apply(view, Features.isEnabled(view.context, feature))
    }

    fun onSettingsChanged() {
        mainHandler.post {
            try {
                reapplyBucket(toolsViews, Features.HIDE_DRAWER_TOOLS)
                reapplyBucket(integralViews, Features.HIDE_DRAWER_INTEGRAL)
                reapplyBucket(mineMemberCardViews, Features.HIDE_MINE_MEMBER_CARD)
                reapplyBucket(mineSigninCardViews, Features.HIDE_MINE_SIGNIN_CARD)
                reapplyBucket(mineMailMemberViews, Features.HIDE_MINE_MAIL_MEMBER_CARD)
            } catch (t: Throwable) {
                ModuleLog.log("onSettingsChanged error", t)
            }
        }
        MailListHooks.onSettingsChanged()
    }

    private fun reapplyBucket(bucket: Set<View>, feature: Features.Feature) {
        val snapshot = bucket.toList()
        for (view in snapshot) {
            ViewCollapseHelper.apply(view, Features.isEnabled(view.context, feature))
            view.parent?.requestLayout()
        }
    }

    private fun onDrawer(view: View) {
        val root = view as? LinearLayout ?: return
        if (root.findViewWithTag<View>(TAG_ENTRY) != null) return
        root.addView(buildEntry(root.context))
    }

    private fun buildEntry(ctx: Context): View {
        val container = LinearLayout(ctx).apply {
            tag = TAG_ENTRY
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val dividerHeight = max(1, dp(ctx, 0.5f))
        val divider = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dividerHeight)
            setBackgroundColor(resolveHostColor(ctx, "c8", 0x1F000000))
        }
        container.addView(divider)

        val entryText = TextView(ctx).apply {
            text = "UI 优化设置"
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(ctx, 50f)
            )
            setPaddingRelative(dp(ctx, 21f), 0, dp(ctx, 21f), 0)

            val textSizePx = resolveHostDimen(ctx, "font_size_content1")
            if (textSizePx > 0f) {
                setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx)
            } else {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            }

            setTextColor(resolveHostColor(ctx, "c1", 0xFF2C2C2E.toInt()))
            setBackgroundColor(resolveHostColor(ctx, "c47", 0xFFF0F0F2.toInt()))

            val icon = resolveHostDrawable(ctx, "sidebar_icon_setting")
                ?: resolveHostDrawable(ctx, "sidebar_icon_set")
            if (icon != null) {
                val size = dp(ctx, 20f)
                icon.setBounds(0, 0, size, size)
                setCompoundDrawablesRelative(icon, null, null, null)
                compoundDrawablePadding = dp(ctx, 8f)
            }

            val outValue = TypedValue()
            if (ctx.theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)) {
                foreground = ctx.getDrawable(outValue.resourceId)
            }

            setOnClickListener {
                SettingsDialog.show(context)
            }
        }
        container.addView(entryText)

        return container
    }

    private fun resolveHostColor(ctx: Context, name: String, fallback: Int): Int {
        val id = ctx.resources.getIdentifier(name, "color", HostInfo.packageName)
        return if (id != 0) ctx.getColor(id) else fallback
    }

    private fun resolveHostDimen(ctx: Context, name: String): Float {
        val id = ctx.resources.getIdentifier(name, "dimen", HostInfo.packageName)
        return if (id != 0) ctx.resources.getDimension(id) else 0f
    }

    private fun resolveHostDrawable(ctx: Context, name: String) =
        ctx.resources.getIdentifier(name, "drawable", HostInfo.packageName).let { id ->
            if (id != 0) ctx.getDrawable(id) else null
        }

    private fun dp(ctx: Context, value: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            ctx.resources.displayMetrics
        ).roundToInt()
    }
}
