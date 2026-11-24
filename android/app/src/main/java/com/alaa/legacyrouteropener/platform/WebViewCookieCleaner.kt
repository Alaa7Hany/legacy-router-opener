package com.alaa.legacyrouteropener.platform

import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebStorage
import com.alaa.legacyrouteropener.domain.session.SessionCookieCleaner

internal class WebViewCookieCleaner(
    private val mainHandler: Handler = Handler(Looper.getMainLooper())
) : SessionCookieCleaner {
    override fun clear(url: String, cookies: List<Pair<String, String>>) {
        mainHandler.post {
            val storage = CookieManager.getInstance()
            for ((name, path) in cookies) {
                storage.setCookie(url, "$name=; Path=$path; Max-Age=0")
            }
            storage.flush()
            WebStorage.getInstance().deleteOrigin(url.trimEnd('/'))
        }
    }
}
