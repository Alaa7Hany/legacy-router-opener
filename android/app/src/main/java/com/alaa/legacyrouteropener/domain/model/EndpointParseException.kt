package com.alaa.legacyrouteropener.domain.model

class EndpointParseException(val error: ValidationError) : IllegalArgumentException(error.messageKey)
