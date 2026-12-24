package com.loudsight.useful.entity.permission;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

@Introspect(clazz = Permission.class)
public record Permission(
    @Id Grant grant
) {}
