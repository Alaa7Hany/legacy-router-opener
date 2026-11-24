package com.alaa.legacyrouteropener.domain.model

enum class ValidationError(val messageKey: String) {
    ADDRESS_REQUIRED("address_required"),
    ADDRESS_SPACES("address_spaces"),
    ADDRESS_INVALID("address_invalid"),
    ADDRESS_SELF_BLOCKED("address_self_blocked")
}
