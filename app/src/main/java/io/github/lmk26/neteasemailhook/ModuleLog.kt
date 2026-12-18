package io.github.lmk26.neteasemailhook

import android.util.Log

object ModuleLog {
    private const val TAG = "NeteaseMailHook"

    @Volatile
    var sink: ((String, Throwable?) -> Unit)? = null

    fun log(msg: String, t: Throwable? = null) {
        val currentSink = sink
        if (currentSink != null) {
            currentSink(msg, t)
        } else if (t != null) {
            Log.e(TAG, msg, t)
        } else {
            Log.i(TAG, msg)
        }
    }
}
