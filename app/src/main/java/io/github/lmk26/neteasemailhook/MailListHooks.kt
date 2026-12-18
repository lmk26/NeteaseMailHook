package io.github.lmk26.neteasemailhook

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap
import kotlin.math.max
import kotlin.math.roundToInt

object MailListHooks {
    private const val LIST_EXTRA_BOTTOM_PADDING_DP = 160f

    private data class HomeTabRefs(
        val root: WeakReference<View>,
        val appBar: WeakReference<ViewGroup>,
        val mainList: WeakReference<View>,
        val dateIndicator: WeakReference<View>,
        val fabCompose: WeakReference<View>,
        val selectedMode: WeakReference<View>
    )

    private data class MainListRefs(
        val filterHelper: WeakReference<ViewGroup>,
        val groupHeader: WeakReference<View>,
        val recycler: WeakReference<View>
    )

    private data class IndicatorRefs(
        val root: WeakReference<View>,
        val hintText: WeakReference<View>,
        val buttonsScroll: WeakReference<HorizontalScrollView>,
        val buttonsLayout: WeakReference<LinearLayout>,
        val btnData: WeakReference<View>,
        val btnDate: WeakReference<View>,
        val btnAttach: WeakReference<View>,
        val btnContact: WeakReference<View>,
        val btnListPage: WeakReference<View>,
        val btnRecent: WeakReference<View>,
        val btnSkin: WeakReference<View>
    )

    private val mainHandler = Handler(Looper.getMainLooper())

    private val homeTabs = Collections.synchronizedList(mutableListOf<HomeTabRefs>())
    private val mainLists = Collections.synchronizedList(mutableListOf<MainListRefs>())
    private val indicators = Collections.synchronizedList(mutableListOf<IndicatorRefs>())
    private val tabLayouts: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())

    private val savedBottomMargins: WeakHashMap<View, Int> = WeakHashMap()
    private val savedEndMargins: WeakHashMap<View, Int> = WeakHashMap()
    private val savedButtonVisibilities: WeakHashMap<View, Int> = WeakHashMap()

    @Volatile
    private var minRecyclerBottomPaddingPx: Int = 0

    @Volatile
    private var lastKnownTabHeightPx: Int = 0

    @Volatile
    private var activeTabLayoutRef: WeakReference<View>? = null

    @Volatile
    private var activeSelectedModeRef: WeakReference<View>? = null

    private fun isMultiSelectActive(): Boolean {
        val sm = activeSelectedModeRef?.get() ?: return false
        return sm.isAttachedToWindow && sm.visibility == View.VISIBLE
    }

    // Home / TabHost IDs
    @Volatile
    private var moduleNavigationId: Int = 0

    @Volatile
    private var moduleMainListId: Int = 0

    @Volatile
    private var dateIndicatorId: Int = 0

    @Volatile
    private var fabComposeId: Int = 0

    @Volatile
    private var selectedModeId: Int = 0

    @Volatile
    private var tabLayoutId: Int = 0

    @Volatile
    private var recyclerId: Int = 0

    // 筛选栏子视图 ID
    @Volatile
    private var tvIndicatorHintId: Int = 0

    @Volatile
    private var layoutButtonsId: Int = 0

    @Volatile
    private var btnDataId: Int = 0

    @Volatile
    private var btnDateId: Int = 0

    @Volatile
    private var btnAttachId: Int = 0

    @Volatile
    private var btnContactId: Int = 0

    @Volatile
    private var btnListPageId: Int = 0

    @Volatile
    private var btnRecentId: Int = 0

    @Volatile
    private var btnSkinId: Int = 0

    fun ensureIds(context: Context) {
        Features.ensureLoaded(context)
        val res = context.resources
        val pkg = HostInfo.packageName
        if (moduleNavigationId == 0) moduleNavigationId = res.getIdentifier("module_navigation", "id", pkg)
        if (moduleMainListId == 0) moduleMainListId = res.getIdentifier("module_mainlist", "id", pkg)
        if (dateIndicatorId == 0) dateIndicatorId = res.getIdentifier("date_indicator", "id", pkg)
        if (fabComposeId == 0) fabComposeId = res.getIdentifier("fab_compose", "id", pkg)
        if (selectedModeId == 0) selectedModeId = res.getIdentifier("vs_selected_mode", "id", pkg)
        if (tabLayoutId == 0) tabLayoutId = res.getIdentifier("tab_layout", "id", pkg)
        if (recyclerId == 0) recyclerId = res.getIdentifier("recycler", "id", pkg)

        if (tvIndicatorHintId == 0) tvIndicatorHintId = res.getIdentifier("tv_indicator_hint", "id", pkg)
        if (layoutButtonsId == 0) layoutButtonsId = res.getIdentifier("layout_buttons", "id", pkg)
        if (btnDataId == 0) btnDataId = res.getIdentifier("btn_data", "id", pkg)
        if (btnDateId == 0) btnDateId = res.getIdentifier("btn_date", "id", pkg)
        if (btnAttachId == 0) btnAttachId = res.getIdentifier("btn_attach", "id", pkg)
        if (btnContactId == 0) btnContactId = res.getIdentifier("btn_contact", "id", pkg)
        if (btnListPageId == 0) btnListPageId = res.getIdentifier("btn_list_page", "id", pkg)
        if (btnRecentId == 0) btnRecentId = res.getIdentifier("btn_recent", "id", pkg)
        if (btnSkinId == 0) btnSkinId = res.getIdentifier("btn_skin", "id", pkg)
    }

    fun onContentTabHost(root: View) {
        ensureIds(root.context)
        if (tabLayoutId == 0) return
        val tabLayout = root.findViewById<View>(tabLayoutId) ?: return
        if (!tabLayouts.add(tabLayout)) return
        activeTabLayoutRef = WeakReference(tabLayout)

        tabLayout.addOnLayoutChangeListener { v, _, top, _, bottom, _, _, _, _ ->
            val h = bottom - top
            if (h > 0 && h != lastKnownTabHeightPx) {
                lastKnownTabHeightPx = h
                refreshAllBottomOffsets()
            }
        }

        var lastObservedTabTransY = Float.NaN
        var lastObservedTabVis = -1
        tabLayout.viewTreeObserver.addOnPreDrawListener(ViewTreeObserver.OnPreDrawListener {
            if (isMultiSelectActive()) return@OnPreDrawListener true

            if (Features.disableHideBottomNav) {
                if (tabLayout.visibility != View.VISIBLE) {
                    tabLayout.visibility = View.VISIBLE
                }
                if (tabLayout.translationY != 0f) {
                    tabLayout.animate().cancel()
                    tabLayout.translationY = 0f
                }
                if (tabLayout.alpha != 1f) {
                    tabLayout.alpha = 1f
                }
            } else if (Features.showFilterBar && Features.persistentFilterBar) {
                val ty = tabLayout.translationY
                val vis = tabLayout.visibility
                if (ty != lastObservedTabTransY || vis != lastObservedTabVis) {
                    lastObservedTabTransY = ty
                    lastObservedTabVis = vis
                    refreshAllBottomOffsets()
                }
            }
            true
        })

        applyTabLayoutState(tabLayout)
    }

    fun onHomeTab(root: View) {
        ensureIds(root.context)
        val appBar = if (moduleNavigationId != 0) root.findViewById<ViewGroup>(moduleNavigationId) else null
        val mainList = if (moduleMainListId != 0) root.findViewById<View>(moduleMainListId) else null
        val dateIndicator = if (dateIndicatorId != 0) root.findViewById<View>(dateIndicatorId) else null
        val fabCompose = if (fabComposeId != 0) root.findViewById<View>(fabComposeId) else null
        val selectedMode = if (selectedModeId != 0) root.findViewById<View>(selectedModeId) else null

        val refs = HomeTabRefs(
            root = WeakReference(root),
            appBar = WeakReference(appBar),
            mainList = WeakReference(mainList),
            dateIndicator = WeakReference(dateIndicator),
            fabCompose = WeakReference(fabCompose),
            selectedMode = WeakReference(selectedMode)
        )
        synchronized(homeTabs) {
            homeTabs.removeAll { it.root.get() == null || it.root.get() === root }
            homeTabs.add(refs)
        }

        if (selectedMode != null) {
            activeSelectedModeRef = WeakReference(selectedMode)
            var lastSmVis = selectedMode.visibility
            selectedMode.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                if (v.visibility != lastSmVis) {
                    lastSmVis = v.visibility
                    v.post { onMultiSelectVisibilityChanged() }
                }
            }
        }
        if (appBar != null) {
            setupAppBarPin(appBar, mainList)
        }
        if (dateIndicator != null) {
            setupDateIndicator(dateIndicator, refs)
        }
        if (fabCompose != null) {
            saveOriginalBottomMargin(fabCompose)
        }

        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.post { applyHomeTab(refs) }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })

        root.post { applyHomeTab(refs) }
    }

    fun onMainList(root: View) {
        ensureIds(root.context)
        val filterHelper = root as? ViewGroup ?: return
        val groupHeader = if (filterHelper.childCount > 0) filterHelper.getChildAt(0) else null
        val recycler = (if (recyclerId != 0) filterHelper.findViewById<View>(recyclerId) else null)
            ?: if (filterHelper.childCount > 1) filterHelper.getChildAt(1) else null

        val refs = MainListRefs(
            filterHelper = WeakReference(filterHelper),
            groupHeader = WeakReference(groupHeader),
            recycler = WeakReference(recycler)
        )
        synchronized(mainLists) {
            mainLists.removeAll { it.filterHelper.get() == null || it.filterHelper.get() === filterHelper }
            mainLists.add(refs)
        }

        if (recycler != null) {
            applyRecyclerBottomPadding(recycler)
            applyRecyclerPoolOptimization(recycler)
            recycler.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                applyRecyclerBottomPadding(v)
                if (Features.optimizeListScroll) {
                    ensureRecycledPoolCapacity(v)
                }
            }
        }

        if (groupHeader != null) {
            var lastHeaderTop = Int.MIN_VALUE
            filterHelper.viewTreeObserver.addOnPreDrawListener(ViewTreeObserver.OnPreDrawListener {
                if (Features.disableHideTopGroup) {
                    val top = groupHeader.top
                    if (top != lastHeaderTop || groupHeader.translationY != -top.toFloat()) {
                        lastHeaderTop = top
                        val counterOffset = -top.toFloat()
                        if (groupHeader.translationY != counterOffset) {
                            groupHeader.translationY = counterOffset
                        }
                        if (groupHeader.translationZ < 1f) {
                            groupHeader.translationZ = 1f
                        }
                        if (recycler != null && recycler.translationY != counterOffset) {
                            recycler.translationY = counterOffset
                        }
                    }
                } else if (lastHeaderTop != Int.MIN_VALUE) {
                    lastHeaderTop = Int.MIN_VALUE
                    if (groupHeader.translationY != 0f) groupHeader.translationY = 0f
                    if (groupHeader.translationZ != 0f) groupHeader.translationZ = 0f
                    if (recycler != null && recycler.translationY != 0f) recycler.translationY = 0f
                }
                true
            })
        }
    }

    private const val RECYCLER_CACHE_SIZE = 12
    private const val RECYCLER_POOL_MAX_SCRAP = 24

    private val optimizedPoolTypes: MutableSet<Int> = Collections.synchronizedSet(mutableSetOf())

    private fun applyRecyclerPoolOptimization(recycler: View) {
        if (!Features.optimizeListScroll) return
        try {
            val rvClass = recycler.javaClass
            rvClass.getMethod("setItemViewCacheSize", Int::class.javaPrimitiveType)
                .invoke(recycler, RECYCLER_CACHE_SIZE)
            ensureRecycledPoolCapacity(recycler)
        } catch (t: Throwable) {
            ModuleLog.log("applyRecyclerPoolOptimization error", t)
        }
    }

    private fun ensureRecycledPoolCapacity(recycler: View) {
        try {
            val rvClass = recycler.javaClass
            val pool = rvClass.getMethod("getRecycledViewPool").invoke(recycler) ?: return
            val setMax = pool.javaClass.getMethod(
                "setMaxRecycledViews",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            )

            // Expand maxScrap for all viewTypes currently present in visible children
            if (recycler is ViewGroup && recycler.childCount > 0) {
                val getVh = rvClass.getMethod("getChildViewHolder", View::class.java)
                val firstVh = getVh.invoke(recycler, recycler.getChildAt(0))
                if (firstVh != null) {
                    val getVt = firstVh.javaClass.getMethod("getItemViewType")
                    for (i in 0 until recycler.childCount) {
                        val vh = getVh.invoke(recycler, recycler.getChildAt(i)) ?: continue
                        val vt = getVt.invoke(vh) as? Int ?: continue
                        if (optimizedPoolTypes.add(vt)) {
                            setMax.invoke(pool, vt, RECYCLER_POOL_MAX_SCRAP)
                        }
                    }
                }
            }

            // Also expand any viewTypes already registered in pool's mScrap
            var c: Class<*>? = pool.javaClass
            var scrapField: java.lang.reflect.Field? = null
            while (c != null && scrapField == null) {
                scrapField = runCatching { c.getDeclaredField("mScrap") }.getOrNull()
                c = c.superclass
            }
            if (scrapField != null) {
                scrapField.isAccessible = true
                val sparse = scrapField.get(pool) as? android.util.SparseArray<*>
                if (sparse != null) {
                    for (i in 0 until sparse.size()) {
                        val vt = sparse.keyAt(i)
                        if (optimizedPoolTypes.add(vt)) {
                            setMax.invoke(pool, vt, RECYCLER_POOL_MAX_SCRAP)
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Best-effort pool expansion
        }
    }

    private fun applyRecyclerBottomPadding(recycler: View) {
        var minBottom = minRecyclerBottomPaddingPx
        if (minBottom == 0) {
            minBottom = dp(recycler.context, LIST_EXTRA_BOTTOM_PADDING_DP)
            minRecyclerBottomPaddingPx = minBottom
        }
        if (recycler is ViewGroup && recycler.clipToPadding) {
            recycler.clipToPadding = false
        }
        if (recycler.paddingBottom < minBottom) {
            recycler.setPadding(
                recycler.paddingLeft,
                recycler.paddingTop,
                recycler.paddingRight,
                minBottom
            )
        }
    }

    fun onDateIndicatorContent(root: View) {
        ensureIds(root.context)
        val hintText = if (tvIndicatorHintId != 0) root.findViewById<View>(tvIndicatorHintId) else null
        val buttonsScroll = findFirstHorizontalScrollView(root)
        val buttonsLayout = (if (layoutButtonsId != 0) root.findViewById<LinearLayout>(layoutButtonsId) else null)
            ?: (buttonsScroll?.getChildAt(0) as? LinearLayout)
        if (buttonsScroll != null) {
            saveOriginalBottomMargin(buttonsScroll)
            buttonsScroll.isHorizontalScrollBarEnabled = false
            buttonsScroll.isFillViewport = true
        }
        if (buttonsLayout != null) {
            buttonsLayout.gravity = Gravity.CENTER
        }

        val btnData = if (btnDataId != 0) root.findViewById<View>(btnDataId) else null
        val btnDate = if (btnDateId != 0) root.findViewById<View>(btnDateId) else null
        val btnAttach = if (btnAttachId != 0) root.findViewById<View>(btnAttachId) else null
        val btnContact = if (btnContactId != 0) root.findViewById<View>(btnContactId) else null
        val btnListPage = if (btnListPageId != 0) root.findViewById<View>(btnListPageId) else null
        val btnRecent = if (btnRecentId != 0) root.findViewById<View>(btnRecentId) else null
        val btnSkin = if (btnSkinId != 0) root.findViewById<View>(btnSkinId) else null

        val allButtons = listOfNotNull(btnData, btnDate, btnAttach, btnContact, btnListPage, btnRecent, btnSkin)
        for (btn in allButtons) {
            saveOriginalEndMargin(btn)
        }

        val refs = IndicatorRefs(
            root = WeakReference(root),
            hintText = WeakReference(hintText),
            buttonsScroll = WeakReference(buttonsScroll),
            buttonsLayout = WeakReference(buttonsLayout),
            btnData = WeakReference(btnData),
            btnDate = WeakReference(btnDate),
            btnAttach = WeakReference(btnAttach),
            btnContact = WeakReference(btnContact),
            btnListPage = WeakReference(btnListPage),
            btnRecent = WeakReference(btnRecent),
            btnSkin = WeakReference(btnSkin)
        )
        synchronized(indicators) {
            indicators.removeAll { it.root.get() == null || it.root.get() === root }
            indicators.add(refs)
        }

        // 在绘制前守住文字说明与各筛选按钮的隐藏状态（始终返回 true，避免阻塞整窗绘制）
        root.viewTreeObserver.addOnPreDrawListener(ViewTreeObserver.OnPreDrawListener {
            if (buttonsScroll != null && buttonsScroll.isHorizontalScrollBarEnabled) {
                buttonsScroll.isHorizontalScrollBarEnabled = false
            }

            if (hintText != null && Features.hideFilterBarHint && hintText.visibility != View.GONE) {
                hintText.visibility = View.GONE
            }

            enforceFilterButtonHidden(btnData, Features.hideFilterData)
            enforceFilterButtonHidden(btnDate, Features.hideFilterDate)
            enforceFilterButtonHidden(btnAttach, Features.hideFilterAttach)
            enforceFilterButtonHidden(btnContact, Features.hideFilterContact)
            enforceFilterButtonHidden(btnListPage, Features.hideFilterListPage)
            enforceFilterButtonHidden(btnRecent, Features.hideFilterRecent)
            enforceFilterButtonHidden(btnSkin, Features.hideFilterSkin)

            syncVisibleButtonsEndMargin(refs)
            true
        })

        applyIndicatorContent(refs)
    }

    fun onSettingsChanged() {
        mainHandler.post {
            try {
                for (tabLayout in tabLayouts.toList()) {
                    applyTabLayoutState(tabLayout)
                }
                val indicatorSnapshot = synchronized(indicators) {
                    indicators.removeAll { it.root.get() == null }
                    indicators.toList()
                }
                for (ind in indicatorSnapshot) {
                    applyIndicatorContent(ind)
                }
                val mainListSnapshot = synchronized(mainLists) {
                    mainLists.removeAll { it.filterHelper.get() == null }
                    mainLists.toList()
                }
                for (ml in mainListSnapshot) {
                    applyTopGroupVisualPin(ml)
                    ml.recycler.get()?.let { applyRecyclerPoolOptimization(it) }
                }
                val homeSnapshot = synchronized(homeTabs) {
                    homeTabs.removeAll { it.root.get() == null }
                    homeTabs.toList()
                }
                for (tab in homeSnapshot) {
                    applyHomeTab(tab)
                }
            } catch (t: Throwable) {
                ModuleLog.log("MailListHooks.onSettingsChanged error", t)
            }
        }
    }

    private fun onMultiSelectVisibilityChanged() {
        try {
            for (tabLayout in tabLayouts.toList()) {
                applyTabLayoutState(tabLayout)
            }
            val homeSnapshot = synchronized(homeTabs) {
                homeTabs.removeAll { it.root.get() == null }
                homeTabs.toList()
            }
            for (tab in homeSnapshot) {
                applyDateIndicatorAndOffsets(tab)
            }
        } catch (t: Throwable) {
            ModuleLog.log("onMultiSelectVisibilityChanged error", t)
        }
    }

    /**
     * Keep AppBarLayout's native scrollFlags intact so host OnOffsetChangedListener still fires
     * (driving bottom nav hide and native date_indicator scroll-to-show independently).
     * Visually pin AppBarLayout and SmartRefreshLayout by counter-translating AppBarLayout's top offset.
     */
    private fun setupAppBarPin(appBar: ViewGroup, mainList: View?) {
        var lastAppBarTop = Int.MIN_VALUE
        appBar.viewTreeObserver.addOnPreDrawListener(ViewTreeObserver.OnPreDrawListener {
            if (Features.disableHideTopBar) {
                val top = appBar.top
                if (top != lastAppBarTop || appBar.translationY != -top.toFloat()) {
                    lastAppBarTop = top
                    val counterOffset = -top.toFloat()
                    if (appBar.translationY != counterOffset) {
                        appBar.translationY = counterOffset
                    }
                    if (appBar.translationZ < 2f) {
                        appBar.translationZ = 2f
                    }
                    if (mainList != null && mainList.translationY != counterOffset) {
                        mainList.translationY = counterOffset
                    }
                }
            } else if (lastAppBarTop != Int.MIN_VALUE) {
                lastAppBarTop = Int.MIN_VALUE
                if (appBar.translationY != 0f) appBar.translationY = 0f
                if (appBar.translationZ != 0f) appBar.translationZ = 0f
                if (mainList != null && mainList.translationY != 0f) mainList.translationY = 0f
            }
            true
        })
    }

    private fun applyTopBarVisualPin(refs: HomeTabRefs) {
        val appBar = refs.appBar.get() ?: return
        val mainList = refs.mainList.get()
        if (Features.disableHideTopBar) {
            val counterOffset = -appBar.top.toFloat()
            if (appBar.translationY != counterOffset) appBar.translationY = counterOffset
            if (appBar.translationZ < 2f) appBar.translationZ = 2f
            if (mainList != null && mainList.translationY != counterOffset) mainList.translationY = counterOffset
        } else {
            if (appBar.translationY != 0f) appBar.translationY = 0f
            if (appBar.translationZ != 0f) appBar.translationZ = 0f
            if (mainList != null && mainList.translationY != 0f) mainList.translationY = 0f
        }
    }

    private fun applyTopGroupVisualPin(refs: MainListRefs) {
        val header = refs.groupHeader.get() ?: return
        val recycler = refs.recycler.get()
        if (Features.disableHideTopGroup) {
            val counterOffset = -header.top.toFloat()
            if (header.translationY != counterOffset) header.translationY = counterOffset
            if (header.translationZ < 1f) header.translationZ = 1f
            if (recycler != null && recycler.translationY != counterOffset) recycler.translationY = counterOffset
        } else {
            if (header.translationY != 0f) header.translationY = 0f
            if (header.translationZ != 0f) header.translationZ = 0f
            if (recycler != null && recycler.translationY != 0f) recycler.translationY = 0f
        }
    }

    private fun setupDateIndicator(dateIndicator: View, refs: HomeTabRefs) {
        saveOriginalBottomMargin(dateIndicator)

        dateIndicator.viewTreeObserver.addOnPreDrawListener(ViewTreeObserver.OnPreDrawListener {
            if (!Features.showFilterBar) {
                if (dateIndicator.visibility != View.GONE) {
                    dateIndicator.visibility = View.GONE
                }
                return@OnPreDrawListener true
            }
            val multiSelect = isMultiSelectActive()
            if (Features.persistentFilterBar && !multiSelect) {
                if (dateIndicator.translationY != 0f) {
                    dateIndicator.animate().cancel()
                    dateIndicator.translationY = 0f
                }
                if (dateIndicator.alpha != 1f) {
                    dateIndicator.alpha = 1f
                }
                if (dateIndicator.visibility != View.VISIBLE) {
                    dateIndicator.visibility = View.VISIBLE
                }
            } else if (!multiSelect && Features.disableHideBottomNav && dateIndicator.visibility == View.VISIBLE) {
                val baseIndicatorMargin = savedBottomMargins[dateIndicator] ?: 0
                val targetMargin = baseIndicatorMargin + resolveTabHeight(dateIndicator.context)
                setBottomMarginIfChanged(dateIndicator, targetMargin)
            }
            true
        })
    }

    private fun applyHomeTab(refs: HomeTabRefs) {
        applyTopBarVisualPin(refs)
        applyDateIndicatorAndOffsets(refs)
    }

    private fun applyTabLayoutState(tabLayout: View) {
        if (Features.disableHideBottomNav && !isMultiSelectActive()) {
            if (tabLayout.visibility != View.VISIBLE) {
                tabLayout.visibility = View.VISIBLE
            }
            if (tabLayout.translationY != 0f) {
                tabLayout.animate().cancel()
                tabLayout.translationY = 0f
            }
            if (tabLayout.alpha != 1f) {
                tabLayout.alpha = 1f
            }
        }
    }

    private fun applyDateIndicatorAndOffsets(refs: HomeTabRefs) {
        val dateIndicator = refs.dateIndicator.get() ?: return
        val showFilter = Features.showFilterBar
        val persistent = showFilter && Features.persistentFilterBar

        val multiSelect = isMultiSelectActive()
        if (!showFilter || multiSelect) {
            if (dateIndicator.visibility != View.GONE) {
                dateIndicator.visibility = View.GONE
            }
        } else if (persistent) {
            if (dateIndicator.visibility != View.VISIBLE) {
                dateIndicator.visibility = View.VISIBLE
            }
            if (dateIndicator.translationY != 0f) {
                dateIndicator.animate().cancel()
                dateIndicator.translationY = 0f
            }
            if (dateIndicator.alpha != 1f) {
                dateIndicator.alpha = 1f
            }
        } else {
            // Persistent turned off: hide once so native scroll-to-show behavior takes over cleanly
            if (dateIndicator.visibility == View.VISIBLE) {
                dateIndicator.visibility = View.GONE
            }
        }

        updateBottomOffsets(refs)
    }

    private fun updateBottomOffsets(refs: HomeTabRefs) {
        val dateIndicator = refs.dateIndicator.get() ?: return
        val ctx = dateIndicator.context
        val showFilter = Features.showFilterBar
        val disableHideBottomNav = Features.disableHideBottomNav
        val persistentFilter = showFilter && Features.persistentFilterBar
        val hideHint = Features.hideFilterBarHint

        val tabHeight = resolveTabHeight(ctx)
        val visibleTabHeight = resolveVisibleTabHeight(ctx)

        val multiSelect = isMultiSelectActive()
        val baseIndicatorMargin = savedBottomMargins[dateIndicator] ?: 0
        val targetIndicatorMargin = when {
            !showFilter || multiSelect -> baseIndicatorMargin
            disableHideBottomNav -> baseIndicatorMargin + tabHeight
            persistentFilter -> baseIndicatorMargin + visibleTabHeight
            else -> baseIndicatorMargin
        }
        setBottomMarginIfChanged(dateIndicator, targetIndicatorMargin)

        val fabCompose = refs.fabCompose.get()
        if (fabCompose != null) {
            val baseFabMargin = savedBottomMargins[fabCompose] ?: dp(ctx, 76f)
            val targetFabMargin = if (persistentFilter && !multiSelect) {
                val filterClearance = if (hideHint) dp(ctx, 68f) else dp(ctx, 96f)
                val navOffset = if (disableHideBottomNav) tabHeight else visibleTabHeight
                max(baseFabMargin, navOffset + filterClearance)
            } else {
                baseFabMargin
            }
            setBottomMarginIfChanged(fabCompose, targetFabMargin)
        }
    }

    private fun refreshAllBottomOffsets() {
        val homeSnapshot = synchronized(homeTabs) {
            homeTabs.removeAll { it.root.get() == null }
            homeTabs.toList()
        }
        for (tab in homeSnapshot) {
            updateBottomOffsets(tab)
        }
    }

    private fun applyIndicatorContent(refs: IndicatorRefs) {
        val root = refs.root.get() ?: return
        val ctx = root.context
        val hideHint = Features.hideFilterBarHint

        val hintText = refs.hintText.get()
        if (hintText != null) {
            val targetVis = if (hideHint) View.GONE else View.VISIBLE
            if (hintText.visibility != targetVis) {
                hintText.visibility = targetVis
            }
        }

        val buttonsScroll = refs.buttonsScroll.get()
        if (buttonsScroll != null) {
            buttonsScroll.isHorizontalScrollBarEnabled = false
            buttonsScroll.isFillViewport = true
            val baseMargin = savedBottomMargins[buttonsScroll] ?: dp(ctx, 45f)
            val targetMargin = if (hideHint) dp(ctx, 16f) else baseMargin
            setBottomMarginIfChanged(buttonsScroll, targetMargin)
        }
        refs.buttonsLayout.get()?.let { layout ->
            if (layout.gravity != Gravity.CENTER) {
                layout.gravity = Gravity.CENTER
            }
        }

        applyFilterButtonVisibility(refs.btnData.get(), Features.hideFilterData)
        applyFilterButtonVisibility(refs.btnDate.get(), Features.hideFilterDate)
        applyFilterButtonVisibility(refs.btnAttach.get(), Features.hideFilterAttach)
        applyFilterButtonVisibility(refs.btnContact.get(), Features.hideFilterContact)
        applyFilterButtonVisibility(refs.btnListPage.get(), Features.hideFilterListPage)
        applyFilterButtonVisibility(refs.btnRecent.get(), Features.hideFilterRecent)
        applyFilterButtonVisibility(refs.btnSkin.get(), Features.hideFilterSkin)

        syncVisibleButtonsEndMargin(refs)
        buttonsScroll?.scrollTo(0, 0)
    }

    private fun enforceFilterButtonHidden(btn: View?, hide: Boolean): Boolean {
        if (btn == null || !hide) return false
        if (btn.visibility != View.GONE) {
            // 宿主主动将其设为可见时记录真实可见状态，便于关闭隐藏开关后恢复
            savedButtonVisibilities[btn] = btn.visibility
            btn.visibility = View.GONE
            return true
        }
        return false
    }

    private fun applyFilterButtonVisibility(btn: View?, hide: Boolean) {
        if (btn == null) return
        if (hide) {
            if (!savedButtonVisibilities.containsKey(btn)) {
                savedButtonVisibilities[btn] = btn.visibility
            }
            if (btn.visibility != View.GONE) {
                btn.visibility = View.GONE
            }
        } else {
            val saved = savedButtonVisibilities.remove(btn)
            if (saved != null && btn.visibility != saved) {
                btn.visibility = saved
            }
        }
    }

    /**
     * 让最后一个可见按钮的右边距归零，其余可见按钮保持原右边距，确保按钮组视觉上严格水平居中。
     */
    private fun syncVisibleButtonsEndMargin(refs: IndicatorRefs): Boolean {
        val buttons = arrayOf(
            refs.btnData.get(),
            refs.btnDate.get(),
            refs.btnAttach.get(),
            refs.btnContact.get(),
            refs.btnListPage.get(),
            refs.btnRecent.get(),
            refs.btnSkin.get()
        )
        var lastVisible: View? = null
        for (b in buttons) {
            if (b != null && b.visibility == View.VISIBLE) {
                lastVisible = b
            }
        }
        var changed = false
        for (b in buttons) {
            if (b == null || b.visibility != View.VISIBLE) continue
            val mlp = b.layoutParams as? ViewGroup.MarginLayoutParams ?: continue
            val targetEnd = if (b === lastVisible) 0 else (savedEndMargins[b] ?: mlp.marginEnd)
            if (mlp.marginEnd != targetEnd) {
                mlp.marginEnd = targetEnd
                b.layoutParams = mlp
                changed = true
            }
        }
        return changed
    }

    private fun saveOriginalEndMargin(view: View) {
        if (savedEndMargins.containsKey(view)) return
        val mlp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        savedEndMargins[view] = mlp.marginEnd
    }

    private fun resolveTabHeight(ctx: Context): Int {
        val tab = activeTabLayoutRef?.get()
        if (tab != null && tab.height > 0) {
            lastKnownTabHeightPx = tab.height
            return tab.height
        }
        return if (lastKnownTabHeightPx > 0) lastKnownTabHeightPx else dp(ctx, 56f)
    }

    private fun resolveVisibleTabHeight(ctx: Context): Int {
        val tab = activeTabLayoutRef?.get() ?: return resolveTabHeight(ctx)
        if (tab.visibility != View.VISIBLE || tab.alpha <= 0.05f) {
            return 0
        }
        val h = if (tab.height > 0) tab.height else resolveTabHeight(ctx)
        return max(0, h - tab.translationY.roundToInt())
    }

    private fun saveOriginalBottomMargin(view: View) {
        if (savedBottomMargins.containsKey(view)) return
        val mlp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        savedBottomMargins[view] = mlp.bottomMargin
    }

    private fun setBottomMarginIfChanged(view: View, bottomMargin: Int) {
        val mlp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (mlp.bottomMargin != bottomMargin) {
            mlp.bottomMargin = bottomMargin
            view.layoutParams = mlp
        }
    }

    private fun findFirstHorizontalScrollView(view: View): HorizontalScrollView? {
        if (view is HorizontalScrollView) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findFirstHorizontalScrollView(view.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    private fun dp(ctx: Context, value: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            ctx.resources.displayMetrics
        ).roundToInt()
    }
}
