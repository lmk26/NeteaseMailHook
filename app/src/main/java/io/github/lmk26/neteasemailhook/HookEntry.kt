package io.github.lmk26.neteasemailhook

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage

class HookEntry : IXposedHookLoadPackage {
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName !in HOST_PACKAGES || lpparam.processName != lpparam.packageName) {
            return
        }
        if (!DrawerHooks.markInstalled()) {
            return
        }
        try {
            HostInfo.packageName = lpparam.packageName
            ModuleLog.sink = { msg, t ->
                val detail = t?.let { "\n${it.stackTraceToString()}" } ?: ""
                XposedBridge.log("[NeteaseMailHook] $msg$detail")
            }
            XposedBridge.hookMethod(
                DrawerHooks.inflateMethod,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val inflater = param.thisObject as? LayoutInflater ?: return
                        val layoutId = param.args[0] as? Int ?: return
                        val root = param.args[1] as? ViewGroup
                        val attachToRoot = param.args[2] as? Boolean ?: false
                        DrawerHooks.handleInflate(inflater, layoutId, root, attachToRoot, param.result)
                    }
                }
            )
            XposedBridge.hookMethod(
                DrawerHooks.setVisibilityMethod,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val view = param.thisObject as? View ?: return
                        val visibility = param.args[0] as? Int ?: return
                        val adjusted = DrawerHooks.filterVisibility(view, visibility)
                        if (adjusted != visibility) {
                            param.args[0] = adjusted
                        }
                    }
                }
            )
            ModuleLog.log("Legacy Hook loaded in ${lpparam.packageName}")
        } catch (t: Throwable) {
            XposedBridge.log("[NeteaseMailHook] Failed to install legacy hooks: ${t.stackTraceToString()}")
        }
    }
}
