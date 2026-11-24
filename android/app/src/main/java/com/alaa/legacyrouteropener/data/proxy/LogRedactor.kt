package com.alaa.legacyrouteropener.data.proxy

internal fun redactQuery(value: String): String =
    value.substringBefore('?') + if ('?' in value) "?<redacted>" else ""
