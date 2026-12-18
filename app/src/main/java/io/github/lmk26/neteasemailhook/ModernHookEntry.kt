package io.github.lmk26.neteasemailhook

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface

class ModernHookEntry : XposedModule() {

    @Volatile
    private var processName: String? = null

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        processName = param.processName
    }

    override fun onPackageLoaded(param: XposedModuleInterface.PackageLoadedParam) {
        if (!param.isFirstPackage ||
            param.packageName !in HOST_PACKAGES ||
            (processName != null && processName != param.packageName)
        ) {
            return
        }
        if (!DrawerHooks.markInstalled()) {
            return
        }

        HostInfo.packageName = param.packageName
        ModuleLog.sink = { msg, t ->
            if (t != null) {
                log(Log.ERROR, TAG, msg, t)
            } else {
                log(Log.INFO, TAG, msg, null)
            }
        }

        runCatching {
            hook(DrawerHooks.inflateMethod).intercept { chain ->
                val result = chain.proceed()
                val inflater = chain.thisObject as? LayoutInflater
                val layoutId = chain.getArg(0) as? Int
                val root = chain.getArg(1) as? ViewGroup
                val attachToRoot = chain.getArg(2) as? Boolean ?: false
                if (inflater != null && layoutId != null) {
                    DrawerHooks.handleInflate(inflater, layoutId, root, attachToRoot, result)
                }
                result
            }
            hook(DrawerHooks.setVisibilityMethod).intercept { chain ->
                val view = chain.thisObject as? View
                val visibility = chain.getArg(0) as? Int
                if (view != null && visibility != null) {
                    val adjusted = DrawerHooks.filterVisibility(view, visibility)
                    if (adjusted != visibility) {
                        return@intercept chain.proceed(arrayOf(adjusted))
                    }
                }
                chain.proceed()
            }
            ModuleLog.log("Modern Hook loaded in ${param.packageName} (api=$apiVersion)")
        }.onFailure {
            ModuleLog.log("Failed to install modern hooks", it)
        }
    }

    companion object {
        private const val TAG = "NeteaseMailHook"
    }
}
