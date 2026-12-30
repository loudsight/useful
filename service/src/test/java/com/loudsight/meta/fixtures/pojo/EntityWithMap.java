package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

import java.util.Map;
import java.util.Objects;

/**
 * Entity used to reproduce the bare Map field silently-dropped-on-save bug.
 */
@Introspect(clazz = EntityWithMap.class)
public class EntityWithMap {

    @Id
    private long id;

    // A bean: the setters fill it after construction.
    @SuppressWarnings("NullAway.Init")
    private String name;

    @SuppressWarnings("NullAway.Init")
    private Map<String, String> metadata;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Map<String, String> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, String> metadata) {
        this.metadata = metadata;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, metadata);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof EntityWithMap other) {
            return other.id == id
                    && Objects.equals(other.name, name)
                    && Objects.equals(other.metadata, metadata);
        }
        return false;
    }
}
