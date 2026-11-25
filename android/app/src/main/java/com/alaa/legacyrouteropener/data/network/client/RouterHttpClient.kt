package com.alaa.legacyrouteropener.data.network.client

import com.alaa.legacyrouteropener.data.network.http.RouterRequest

internal interface RouterHttpClient {
    fun send(request: RouterRequest, cookies: String): UpstreamResult
}
