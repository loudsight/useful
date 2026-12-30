package com.loudsight.useful.entity.tag;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

@Introspect(clazz = Tag.class)
public class Tag {

    @Id
    @SuppressWarnings("NullAway.Init") // unset only while being rebuilt from stored data
    private String name;

    public Tag() {
        // Required for deserialization.
    }

    public Tag(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
