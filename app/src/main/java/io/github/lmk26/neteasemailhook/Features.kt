package io.github.lmk26.neteasemailhook

import android.content.Context
import android.content.SharedPreferences
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

val HOST_PACKAGES = setOf("com.netease.mail", "com.netease.mobimail")

object HostInfo {
    @Volatile
    var packageName: String = "com.netease.mail"
}

object Features {
    private const val PREFS_NAME = "mail_tweaks_settings"

    data class Feature(
        val key: String,
        val category: String,
        val title: String,
        val summary: String,
        val default: Boolean,
        val parentKey: String? = null
    )

    // 侧边栏
    val HIDE_DRAWER_TOOLS = Feature(
        key = "hide_drawer_tools_panel",
        category = "侧边栏",
        title = "去掉推荐工具卡片",
        summary = "隐藏侧边栏中的「推荐工具」卡片（邮件追踪、替身邮箱、企业邮箱、皮肤设置、好运签）",
        default = true
    )

    val HIDE_DRAWER_INTEGRAL = Feature(
        key = "hide_drawer_integral_card",
        category = "侧边栏",
        title = "去掉邮积分卡片",
        summary = "隐藏侧边栏顶部的「邮积分（赚积分赢会员）」卡片",
        default = true
    )

    val COMPACT_DRAWER_ACCOUNT_SPACING = Feature(
        key = "compact_drawer_account_spacing",
        category = "侧边栏",
        title = "缩小邮箱列表右侧间距",
        summary = "缩小侧边栏邮箱账号与右侧图标之间的间距，避免长邮箱地址过早截断",
        default = true
    )

    val MULTILINE_DRAWER_ACCOUNT = Feature(
        key = "multiline_drawer_account",
        category = "侧边栏",
        title = "邮箱列表最多显示两行",
        summary = "允许侧边栏邮箱账号折行显示（最多两行），避免长邮箱地址被截断",
        default = true
    )

    // 「我」页面
    val HIDE_MINE_MEMBER_CARD = Feature(
        key = "hide_mine_member_card",
        category = "「我」页面",
        title = "去掉会员卡片",
        summary = "隐藏「我」页面顶部的「开通超级会员 / 会员中心」横幅卡片",
        default = true
    )

    val HIDE_MINE_SIGNIN_CARD = Feature(
        key = "hide_mine_signin_card",
        category = "「我」页面",
        title = "去掉签到卡片",
        summary = "隐藏「我」页面中动态出现的签到 / 邮积分任务卡片",
        default = true
    )

    val HIDE_MINE_MAIL_MEMBER_CARD = Feature(
        key = "hide_mine_mail_member_card",
        category = "「我」页面",
        title = "去掉邮箱会员卡片",
        summary = "隐藏「我」页面中的邮箱大师会员、网易邮箱会员、VIP 邮箱及企业邮箱卡片",
        default = true
    )

    // 邮件列表
    val DISABLE_HIDE_TOP_BAR = Feature(
        key = "disable_hide_top_bar",
        category = "邮件列表",
        title = "禁止滚动时隐藏顶部标题栏",
        summary = "滚动邮件列表时保持顶部标题栏（「所有邮箱」与搜索/筛选/更多按钮）固定显示",
        default = true
    )

    val DISABLE_HIDE_TOP_GROUP = Feature(
        key = "disable_hide_top_group",
        category = "邮件列表",
        title = "禁止滚动时隐藏顶部分组区域",
        summary = "滚动邮件列表时保持顶部快捷分组栏与账号筛选栏固定显示",
        default = true
    )

    val DISABLE_HIDE_BOTTOM_NAV = Feature(
        key = "disable_hide_bottom_nav",
        category = "邮件列表",
        title = "禁止滚动时隐藏底部导航栏",
        summary = "滚动邮件列表时保持底部导航栏固定显示，并自动上移底部筛选栏避免遮挡",
        default = true
    )

    val OPTIMIZE_LIST_SCROLL = Feature(
        key = "optimize_list_scroll",
        category = "邮件列表",
        title = "优化列表滚动流畅度",
        summary = "扩大邮件列表 ViewHolder 复用池容量，修复滚动时反复重建列表项导致的卡顿",
        default = true
    )

    val SHOW_FILTER_BAR = Feature(
        key = "show_filter_bar",
        category = "邮件列表",
        title = "显示底部筛选栏",
        summary = "开启时显示底部筛选栏并展开下方子选项，关闭时彻底隐藏底部筛选栏",
        default = true
    )

    // 底部筛选栏子选项（parentKey = SHOW_FILTER_BAR.key）
    val PERSISTENT_FILTER_BAR = Feature(
        key = "persistent_filter_bar",
        category = "邮件列表",
        title = "底部筛选栏常驻",
        summary = "使底部筛选栏始终常驻显示（关闭时保留原生向上滚动出现的行为）",
        default = true,
        parentKey = SHOW_FILTER_BAR.key
    )

    val HIDE_FILTER_BAR_HINT = Feature(
        key = "hide_filter_bar_hint",
        category = "邮件列表",
        title = "隐藏底部筛选栏文字说明",
        summary = "隐藏底部筛选栏下方的引导提示文字",
        default = true,
        parentKey = SHOW_FILTER_BAR.key
    )

    val HIDE_FILTER_DATA = Feature(
        key = "hide_filter_data",
        category = "邮件列表",
        title = "隐藏数据",
        summary = "隐藏底部筛选栏中的「数据」按钮",
        default = false,
        parentKey = SHOW_FILTER_BAR.key
    )

    val HIDE_FILTER_DATE = Feature(
        key = "hide_filter_date",
        category = "邮件列表",
        title = "隐藏日期筛选",
        summary = "隐藏底部筛选栏中的日期 / 月份筛选按钮",
        default = false,
        parentKey = SHOW_FILTER_BAR.key
    )

    val HIDE_FILTER_ATTACH = Feature(
        key = "hide_filter_attach",
        category = "邮件列表",
        title = "隐藏附件",
        summary = "隐藏底部筛选栏中的「附件」按钮",
        default = false,
        parentKey = SHOW_FILTER_BAR.key
    )

    val HIDE_FILTER_CONTACT = Feature(
        key = "hide_filter_contact",
        category = "邮件列表",
        title = "隐藏发件人",
        summary = "隐藏底部筛选栏中的「发件人」按钮",
        default = false,
        parentKey = SHOW_FILTER_BAR.key
    )

    val HIDE_FILTER_LIST_PAGE = Feature(
        key = "hide_filter_list_page",
        category = "邮件列表",
        title = "隐藏列表显示",
        summary = "隐藏底部筛选栏中的「列表显示」按钮",
        default = false,
        parentKey = SHOW_FILTER_BAR.key
    )

    val HIDE_FILTER_RECENT = Feature(
        key = "hide_filter_recent",
        category = "邮件列表",
        title = "隐藏最近查看",
        summary = "隐藏底部筛选栏中的「最近查看」按钮",
        default = false,
        parentKey = SHOW_FILTER_BAR.key
    )

    val HIDE_FILTER_SKIN = Feature(
        key = "hide_filter_skin",
        category = "邮件列表",
        title = "隐藏皮肤",
        summary = "隐藏底部筛选栏中的「皮肤」按钮",
        default = false,
        parentKey = SHOW_FILTER_BAR.key
    )

    val ALL: List<Feature> = listOf(
        HIDE_DRAWER_TOOLS,
        HIDE_DRAWER_INTEGRAL,
        COMPACT_DRAWER_ACCOUNT_SPACING,
        MULTILINE_DRAWER_ACCOUNT,
        HIDE_MINE_MEMBER_CARD,
        HIDE_MINE_SIGNIN_CARD,
        HIDE_MINE_MAIL_MEMBER_CARD,
        DISABLE_HIDE_TOP_BAR,
        DISABLE_HIDE_TOP_GROUP,
        DISABLE_HIDE_BOTTOM_NAV,
        OPTIMIZE_LIST_SCROLL,
        SHOW_FILTER_BAR,
        PERSISTENT_FILTER_BAR,
        HIDE_FILTER_BAR_HINT,
        HIDE_FILTER_DATA,
        HIDE_FILTER_DATE,
        HIDE_FILTER_ATTACH,
        HIDE_FILTER_CONTACT,
        HIDE_FILTER_LIST_PAGE,
        HIDE_FILTER_RECENT,
        HIDE_FILTER_SKIN
    )

    private val loaded = AtomicBoolean(false)
    private val cache = ConcurrentHashMap<String, Boolean>(32)

    // Hot-path volatile flags (zero allocation, zero lock, zero SharedPreferences I/O per frame)
    @Volatile var hideDrawerIntegral: Boolean = HIDE_DRAWER_INTEGRAL.default
        private set
    @Volatile var hideMineMemberCard: Boolean = HIDE_MINE_MEMBER_CARD.default
        private set
    @Volatile var hideMineSigninCard: Boolean = HIDE_MINE_SIGNIN_CARD.default
        private set
    @Volatile var hideMineMailMemberCard: Boolean = HIDE_MINE_MAIL_MEMBER_CARD.default
        private set
    @Volatile var disableHideTopBar: Boolean = DISABLE_HIDE_TOP_BAR.default
        private set
    @Volatile var disableHideTopGroup: Boolean = DISABLE_HIDE_TOP_GROUP.default
        private set
    @Volatile var disableHideBottomNav: Boolean = DISABLE_HIDE_BOTTOM_NAV.default
        private set
    @Volatile var optimizeListScroll: Boolean = OPTIMIZE_LIST_SCROLL.default
        private set
    @Volatile var showFilterBar: Boolean = SHOW_FILTER_BAR.default
        private set
    @Volatile var persistentFilterBar: Boolean = PERSISTENT_FILTER_BAR.default
        private set
    @Volatile var hideFilterBarHint: Boolean = HIDE_FILTER_BAR_HINT.default
        private set
    @Volatile var hideFilterData: Boolean = HIDE_FILTER_DATA.default
        private set
    @Volatile var hideFilterDate: Boolean = HIDE_FILTER_DATE.default
        private set
    @Volatile var hideFilterAttach: Boolean = HIDE_FILTER_ATTACH.default
        private set
    @Volatile var hideFilterContact: Boolean = HIDE_FILTER_CONTACT.default
        private set
    @Volatile var hideFilterListPage: Boolean = HIDE_FILTER_LIST_PAGE.default
        private set
    @Volatile var hideFilterRecent: Boolean = HIDE_FILTER_RECENT.default
        private set
    @Volatile var hideFilterSkin: Boolean = HIDE_FILTER_SKIN.default
        private set

    fun prefs(context: Context): SharedPreferences {
        val appContext = context.applicationContext ?: context
        return appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun ensureLoaded(context: Context) {
        if (loaded.get()) return
        if (loaded.compareAndSet(false, true)) {
            val sp = prefs(context)
            for (f in ALL) {
                val value = sp.getBoolean(f.key, f.default)
                cache[f.key] = value
                syncHotFlag(f.key, value)
            }
        }
    }

    fun isEnabled(context: Context, feature: Feature): Boolean {
        ensureLoaded(context)
        return cache[feature.key] ?: feature.default
    }

    fun setEnabled(context: Context, feature: Feature, enabled: Boolean) {
        ensureLoaded(context)
        cache[feature.key] = enabled
        syncHotFlag(feature.key, enabled)
        prefs(context).edit().putBoolean(feature.key, enabled).apply()
    }

    private fun syncHotFlag(key: String, value: Boolean) {
        when (key) {
            HIDE_DRAWER_INTEGRAL.key -> hideDrawerIntegral = value
            HIDE_MINE_MEMBER_CARD.key -> hideMineMemberCard = value
            HIDE_MINE_SIGNIN_CARD.key -> hideMineSigninCard = value
            HIDE_MINE_MAIL_MEMBER_CARD.key -> hideMineMailMemberCard = value
            DISABLE_HIDE_TOP_BAR.key -> disableHideTopBar = value
            DISABLE_HIDE_TOP_GROUP.key -> disableHideTopGroup = value
            DISABLE_HIDE_BOTTOM_NAV.key -> disableHideBottomNav = value
            OPTIMIZE_LIST_SCROLL.key -> optimizeListScroll = value
            SHOW_FILTER_BAR.key -> showFilterBar = value
            PERSISTENT_FILTER_BAR.key -> persistentFilterBar = value
            HIDE_FILTER_BAR_HINT.key -> hideFilterBarHint = value
            HIDE_FILTER_DATA.key -> hideFilterData = value
            HIDE_FILTER_DATE.key -> hideFilterDate = value
            HIDE_FILTER_ATTACH.key -> hideFilterAttach = value
            HIDE_FILTER_CONTACT.key -> hideFilterContact = value
            HIDE_FILTER_LIST_PAGE.key -> hideFilterListPage = value
            HIDE_FILTER_RECENT.key -> hideFilterRecent = value
            HIDE_FILTER_SKIN.key -> hideFilterSkin = value
        }
    }
}
