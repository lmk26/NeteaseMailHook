package io.github.lmk26.neteasemailhook

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RelativeLayout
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
    private var drawerAccountLayoutId: Int = 0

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

    @Volatile
    private var tvNameId: Int = 0

    @Volatile
    private var iconSelectId: Int = 0

    @Volatile
    private var tvCountId: Int = 0

    private val installed = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val toolsViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())
    private val integralViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())
    private val drawerAccountViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())
    private val drawerAccountStates: MutableMap<View, DrawerAccountOriginState> = WeakHashMap()
    private val mineMemberCardViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())
    private val mineSigninCardViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())
    private val mineMailMemberViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())

    private data class DrawerAccountOriginState(
        val nameContainerMarginEnd: Int,
        val nameContainerHeight: Int,
        var itemHeight: Int?,
        val itemMinHeight: Int,
        val iconSelectMarginStart: Int?,
        val tvCountMarginStart: Int?,
        val namePaddingTop: Int,
        val namePaddingBottom: Int,
        val nameMaxLines: Int,
        val nameEllipsize: TextUtils.TruncateAt?
    )

    val inflateMethod: Method = LayoutInflater::class.java.getDeclaredMethod(
        "inflate",
        Int::class.javaPrimitiveType,
        ViewGroup::class.java,
        Boolean::class.javaPrimitiveType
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
            val isDrawerAccount = drawerAccountLayoutId != 0 && layoutId == drawerAccountLayoutId
            val isMineTab = mineTabLayoutId != 0 && layoutId == mineTabLayoutId
            val isActivityMainTab = activityMainTabLayoutId != 0 && layoutId == activityMainTabLayoutId
            val isContentTabHost = contentTabHostLayoutId != 0 && layoutId == contentTabHostLayoutId
            val isHomeTab = homeTabLayoutId != 0 && layoutId == homeTabLayoutId
            val isMainList = mainListLayoutId != 0 && layoutId == mainListLayoutId
            val isDateIndicator = dateIndicatorLayoutId != 0 && layoutId == dateIndicatorLayoutId

            if (!isDrawer &&
                !isToolsPanel &&
                !isSidebarIntegral &&
                !isDrawerAccount &&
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
                isDrawerAccount -> onDrawerAccount(inflated)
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

    private fun ensureIds(context: Context) {
        val res = context.resources
        val hostPkg = HostInfo.packageName
        if (drawerLayoutId == 0) drawerLayoutId = res.getIdentifier("fragment_home_drawer", "layout", hostPkg)
        if (toolsPanelLayoutId == 0) toolsPanelLayoutId = res.getIdentifier("item_maillist_drawer_tools_panel", "layout", hostPkg)
        if (sidebarIntegralLayoutId == 0) sidebarIntegralLayoutId = res.getIdentifier("item_sidebar_integral_operator", "layout", hostPkg)
        if (drawerAccountLayoutId == 0) drawerAccountLayoutId = res.getIdentifier("item_maillist_drawer_account", "layout", hostPkg)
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
        if (tvNameId == 0) tvNameId = res.getIdentifier("tv_name", "id", hostPkg)
        if (iconSelectId == 0) iconSelectId = res.getIdentifier("icon_select", "id", hostPkg)
        if (tvCountId == 0) tvCountId = res.getIdentifier("tv_count", "id", hostPkg)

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

    private fun onDrawerAccount(itemView: View) {
        drawerAccountViews.add(itemView)
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            itemView.post {
                try {
                    applyDrawerAccountTweaks(itemView)
                } catch (t: Throwable) {
                    ModuleLog.log("drawer account layout listener error", t)
                }
            }
        }
        if (iconSelectId != 0) itemView.findViewById<View>(iconSelectId)?.addOnLayoutChangeListener(listener)
        if (tvCountId != 0) itemView.findViewById<View>(tvCountId)?.addOnLayoutChangeListener(listener)
        applyDrawerAccountTweaks(itemView)
    }

    private fun applyDrawerAccountTweaks(itemView: View) {
        val ctx = itemView.context
        val compact = Features.isEnabled(ctx, Features.COMPACT_DRAWER_ACCOUNT_SPACING)
        val multiline = Features.isEnabled(ctx, Features.MULTILINE_DRAWER_ACCOUNT)
        applyDrawerAccountState(itemView, compact, multiline)
    }

    private fun applyDrawerAccountState(itemView: View, compact: Boolean, multiline: Boolean) {
        if (tvNameId == 0) return
        val nameView = itemView.findViewById<TextView>(tvNameId) ?: return
        val nameContainer = nameView.parent as? View ?: return
        val nameLp = nameContainer.layoutParams as? RelativeLayout.LayoutParams ?: return

        val iconSelect = if (iconSelectId != 0) itemView.findViewById<View>(iconSelectId) else null
        val tvCount = if (tvCountId != 0) itemView.findViewById<View>(tvCountId) else null

        val iconLp = iconSelect?.layoutParams as? ViewGroup.MarginLayoutParams
        val countLp = tvCount?.layoutParams as? ViewGroup.MarginLayoutParams
        val itemLp = itemView.layoutParams

        val origin = drawerAccountStates.getOrPut(itemView) {
            DrawerAccountOriginState(
                nameContainerMarginEnd = nameLp.marginEnd,
                nameContainerHeight = nameLp.height,
                itemHeight = itemLp?.height,
                itemMinHeight = itemView.minimumHeight,
                iconSelectMarginStart = iconLp?.marginStart,
                tvCountMarginStart = countLp?.marginStart,
                namePaddingTop = nameView.paddingTop,
                namePaddingBottom = nameView.paddingBottom,
                nameMaxLines = nameView.maxLines,
                nameEllipsize = nameView.ellipsize
            )
        }

        var nameLpChanged = false
        if (compact) {
            val gap = dp(itemView.context, 8f)
            val iconWidth = if (iconSelect != null && iconSelect.visibility != View.GONE) {
                max(iconSelect.width, iconSelect.measuredWidth)
            } else {
                0
            }
            val countWidth = if (tvCount != null && tvCount.visibility != View.GONE) {
                max(tvCount.width, tvCount.measuredWidth)
            } else {
                0
            }
            val rightContentWidth = max(iconWidth, countWidth)
            val targetMarginEnd = if (rightContentWidth > 0) {
                rightContentWidth + gap
            } else {
                dp(itemView.context, 26f)
            }

            if (nameLp.marginEnd != targetMarginEnd) {
                nameLp.marginEnd = targetMarginEnd
                nameLpChanged = true
            }

            if (iconLp != null && iconLp.marginStart != 0) {
                iconLp.marginStart = 0
                iconSelect.layoutParams = iconLp
            }
            if (countLp != null && countLp.marginStart != 0) {
                countLp.marginStart = 0
                tvCount.layoutParams = countLp
            }
        } else {
            if (nameLp.marginEnd != origin.nameContainerMarginEnd) {
                nameLp.marginEnd = origin.nameContainerMarginEnd
                nameLpChanged = true
            }

            if (iconLp != null && origin.iconSelectMarginStart != null && iconLp.marginStart != origin.iconSelectMarginStart) {
                iconLp.marginStart = origin.iconSelectMarginStart
                iconSelect.layoutParams = iconLp
            }
            if (countLp != null && origin.tvCountMarginStart != null && countLp.marginStart != origin.tvCountMarginStart) {
                countLp.marginStart = origin.tvCountMarginStart
                tvCount.layoutParams = countLp
            }
        }

        if (multiline) {
            if (nameView.maxLines != 2 || nameView.ellipsize != TextUtils.TruncateAt.END) {
                nameView.isSingleLine = false
                nameView.maxLines = 2
                nameView.ellipsize = TextUtils.TruncateAt.END
            }
            val verticalPad = dp(itemView.context, 6f)
            if (nameView.paddingTop != verticalPad || nameView.paddingBottom != verticalPad) {
                nameView.setPaddingRelative(
                    nameView.paddingStart,
                    verticalPad,
                    nameView.paddingEnd,
                    verticalPad
                )
            }
            if (nameLp.height != ViewGroup.LayoutParams.WRAP_CONTENT) {
                nameLp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                nameLp.addRule(RelativeLayout.CENTER_VERTICAL)
                nameLpChanged = true
            }
            if (itemLp != null) {
                if (origin.itemHeight == null) {
                    origin.itemHeight = itemLp.height
                }
                val originHeight = origin.itemHeight
                if (originHeight != null && originHeight > 0) {
                    if (itemView.minimumHeight != originHeight) {
                        itemView.minimumHeight = originHeight
                    }
                    if (itemLp.height != ViewGroup.LayoutParams.WRAP_CONTENT) {
                        itemLp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                        itemView.layoutParams = itemLp
                    }
                }
            }
        } else {
            val targetMaxLines = if (origin.nameMaxLines > 0) origin.nameMaxLines else 1
            if (nameView.maxLines != targetMaxLines) {
                if (targetMaxLines == 1) {
                    nameView.isSingleLine = true
                }
                nameView.maxLines = targetMaxLines
                nameView.ellipsize = origin.nameEllipsize ?: TextUtils.TruncateAt.END
            }
            if (nameView.paddingTop != origin.namePaddingTop || nameView.paddingBottom != origin.namePaddingBottom) {
                nameView.setPaddingRelative(
                    nameView.paddingStart,
                    origin.namePaddingTop,
                    nameView.paddingEnd,
                    origin.namePaddingBottom
                )
            }
            if (nameLp.height != origin.nameContainerHeight) {
                nameLp.height = origin.nameContainerHeight
                nameLp.removeRule(RelativeLayout.CENTER_VERTICAL)
                nameLpChanged = true
            }
            val originHeight = origin.itemHeight
            if (itemLp != null && originHeight != null) {
                if (itemView.minimumHeight != origin.itemMinHeight) {
                    itemView.minimumHeight = origin.itemMinHeight
                }
                if (itemLp.height != originHeight) {
                    itemLp.height = originHeight
                    itemView.layoutParams = itemLp
                }
            }
        }

        if (nameLpChanged) {
            nameContainer.layoutParams = nameLp
        }
    }

    fun onSettingsChanged() {
        mainHandler.post {
            try {
                reapplyBucket(toolsViews, Features.HIDE_DRAWER_TOOLS)
                reapplyBucket(integralViews, Features.HIDE_DRAWER_INTEGRAL)
                for (view in drawerAccountViews.toList()) {
                    applyDrawerAccountTweaks(view)
                    view.requestLayout()
                }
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
