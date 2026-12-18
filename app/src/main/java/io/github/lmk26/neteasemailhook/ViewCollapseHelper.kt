package io.github.lmk26.neteasemailhook

import android.view.View
import android.view.ViewGroup
import java.util.WeakHashMap

object ViewCollapseHelper {
    private data class SavedLayoutState(
        val visibility: Int,
        val height: Int,
        val leftMargin: Int,
        val topMargin: Int,
        val rightMargin: Int,
        val bottomMargin: Int,
        val marginStart: Int,
        val marginEnd: Int
    )

    private val savedStates: WeakHashMap<View, SavedLayoutState> = WeakHashMap()

    fun isCollapsed(view: View): Boolean {
        if (view.visibility != View.GONE) return false
        val lp = view.layoutParams ?: return true
        if (lp.height != 0) return false
        if (lp is ViewGroup.MarginLayoutParams) {
            return lp.leftMargin == 0 &&
                lp.topMargin == 0 &&
                lp.rightMargin == 0 &&
                lp.bottomMargin == 0 &&
                lp.marginStart == 0 &&
                lp.marginEnd == 0
        }
        return true
    }

    fun apply(view: View, hide: Boolean) {
        if (hide) {
            collapse(view)
        } else {
            restore(view)
        }
    }

    fun collapse(view: View) {
        val lp = view.layoutParams
        if (!savedStates.containsKey(view)) {
            val mlp = lp as? ViewGroup.MarginLayoutParams
            savedStates[view] = SavedLayoutState(
                visibility = view.visibility,
                height = lp?.height ?: ViewGroup.LayoutParams.WRAP_CONTENT,
                leftMargin = mlp?.leftMargin ?: 0,
                topMargin = mlp?.topMargin ?: 0,
                rightMargin = mlp?.rightMargin ?: 0,
                bottomMargin = mlp?.bottomMargin ?: 0,
                marginStart = mlp?.marginStart ?: 0,
                marginEnd = mlp?.marginEnd ?: 0
            )
        }

        if (view.visibility != View.GONE) {
            view.visibility = View.GONE
        }

        if (lp != null) {
            var changed = false
            if (lp.height != 0) {
                lp.height = 0
                changed = true
            }
            if (lp is ViewGroup.MarginLayoutParams) {
                if (lp.leftMargin != 0 || lp.topMargin != 0 || lp.rightMargin != 0 || lp.bottomMargin != 0) {
                    lp.setMargins(0, 0, 0, 0)
                    changed = true
                }
                if (lp.marginStart != 0) {
                    lp.marginStart = 0
                    changed = true
                }
                if (lp.marginEnd != 0) {
                    lp.marginEnd = 0
                    changed = true
                }
            }
            if (changed) {
                view.layoutParams = lp
            }
        }
    }

    fun restore(view: View) {
        val saved = savedStates.remove(view) ?: return
        if (view.visibility != saved.visibility) {
            view.visibility = saved.visibility
        }
        val lp = view.layoutParams
        if (lp != null) {
            var changed = false
            if (lp.height != saved.height) {
                lp.height = saved.height
                changed = true
            }
            if (lp is ViewGroup.MarginLayoutParams) {
                if (lp.leftMargin != saved.leftMargin ||
                    lp.topMargin != saved.topMargin ||
                    lp.rightMargin != saved.rightMargin ||
                    lp.bottomMargin != saved.bottomMargin
                ) {
                    lp.setMargins(saved.leftMargin, saved.topMargin, saved.rightMargin, saved.bottomMargin)
                    changed = true
                }
                if (lp.marginStart != saved.marginStart) {
                    lp.marginStart = saved.marginStart
                    changed = true
                }
                if (lp.marginEnd != saved.marginEnd) {
                    lp.marginEnd = saved.marginEnd
                    changed = true
                }
            }
            if (changed) {
                view.layoutParams = lp
            }
        }
    }
}
