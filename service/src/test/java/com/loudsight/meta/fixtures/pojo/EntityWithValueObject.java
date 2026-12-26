package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

/**
 * Entity used to reproduce the value-object child-node collision bug.
 */
@Introspect(clazz = EntityWithValueObject.class)
public class EntityWithValueObject {

    @Id
    private long id;

    private @Nullable String name;

    private @Nullable Amount amount;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public @Nullable String getName() {
        return name;
    }

    public void setName(@Nullable String name) {
        this.name = name;
    }

    public @Nullable Amount getAmount() {
        return amount;
    }

    public void setAmount(@Nullable Amount amount) {
        this.amount = amount;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, amount);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof EntityWithValueObject other) {
            return other.id == id
                    && Objects.equals(other.name, name)
                    && Objects.equals(other.amount, amount);
        }
        return false;
    }
}
