package com.alaa.legacyrouteropener.data.network.client

import java.io.IOException

internal enum class UpstreamStage(val label: String) {
    CONNECT("connect"),
    TLS("tls"),
    WRITE("write"),
    READ("read")
}

internal class UpstreamStageException(
    val stage: UpstreamStage,
    val port: Int,
    override val cause: IOException
) : IOException("${stage.label} :$port", cause)
