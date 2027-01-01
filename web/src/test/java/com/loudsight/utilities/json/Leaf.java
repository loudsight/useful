package com.loudsight.utilities.json;

import com.loudsight.introspection.annotation.Introspect;
import org.jspecify.annotations.Nullable;

@Introspect(clazz = Leaf.class)
public class Leaf {
    private int id;
    private @Nullable String label;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public @Nullable String getLabel() {
        return label;
    }

    public void setLabel(@Nullable String label) {
        this.label = label;
    }
}
