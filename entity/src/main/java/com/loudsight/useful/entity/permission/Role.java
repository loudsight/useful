package com.loudsight.useful.entity.permission;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

@Introspect(clazz = Role.class)
public class Role {
    @Id
    private final String name;

    public Role(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
