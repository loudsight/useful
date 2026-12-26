package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Introspect;

@Introspect(clazz = ItemType.class)
public enum ItemType {
    PARENT,
    CHILD,
    SUBCLASS
}
