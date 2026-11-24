package com.alaa.legacyrouteropener.domain.session

interface SessionCookieCleaner {
    fun clear(url: String, cookies: List<Pair<String, String>>)
}
