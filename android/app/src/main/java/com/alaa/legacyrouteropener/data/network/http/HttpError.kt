package com.alaa.legacyrouteropener.data.network.http

import java.io.IOException

internal class HttpError(val status: Int) : IOException("HTTP $status")
