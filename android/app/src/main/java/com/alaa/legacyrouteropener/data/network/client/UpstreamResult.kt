package com.alaa.legacyrouteropener.data.network.client

import com.alaa.legacyrouteropener.data.network.http.RouterResponse
import com.alaa.legacyrouteropener.domain.model.Endpoint
import com.alaa.legacyrouteropener.domain.model.TlsInfo

internal data class UpstreamResult(val response: RouterResponse, val endpoint: Endpoint, val tlsInfo: TlsInfo)
