package com.alaa.legacyrouteropener.data.network.http

import com.alaa.legacyrouteropener.data.network.io.WireBody

internal data class RouterRequest(
    val method: String,
    val path: String,
    val headers: Headers,
    val body: WireBody
)
