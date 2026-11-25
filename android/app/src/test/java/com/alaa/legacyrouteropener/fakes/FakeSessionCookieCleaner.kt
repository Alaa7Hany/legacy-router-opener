package com.alaa.legacyrouteropener.fakes

import com.alaa.legacyrouteropener.domain.session.SessionCookieCleaner

class FakeSessionCookieCleaner : SessionCookieCleaner {
    val cleared = mutableListOf<Pair<String, List<Pair<String, String>>>>()

    override fun clear(url: String, cookies: List<Pair<String, String>>) {
        cleared += url to cookies
    }
}
