package com.loudsight.useful.service.dispatcher.bridge;

import com.loudsight.introspection.annotation.Introspect;

@Introspect(clazz = BridgeMessageType.class)
public enum BridgeMessageType {
    DIRECT,
    DIRECT_ASYNC,
    SUBSCRIPTION,
    PUBLICATION,
    REQUEST,
    RESPONSE,
    ERROR
}