package com.alaa.legacyrouteropener.data.network.http

internal typealias Headers = Map<String, List<String>>

internal fun Headers.first(name: String) = get(name)?.firstOrNull()
