package com.loudsight.useful.entity.tag;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

/**
 * A person's own tag: the key is the owner and the name, so two people using one name have two tags.
 */
@Introspect(clazz = Tag.class)
public class Tag {

    @Id
    @SuppressWarnings("NullAway.Init") // unset only while being rebuilt from stored data
    private String ownerId;

    @Id
    @SuppressWarnings("NullAway.Init") // unset only while being rebuilt from stored data
    private String name;

    public Tag() {
        // Required for deserialization.
    }

    public Tag(String ownerId, String name) {
        this.ownerId = ownerId;
        this.name = name;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
