package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

import java.util.List;
import java.util.Objects;

/**
 * Entity used to verify that collections of value objects are rejected at save time
 * (unsupported: silently mishandling them re-creates the shared-node collision).
 */
@Introspect(clazz = EntityWithValueObjectList.class)
public class EntityWithValueObjectList {

    @Id
    private long id;

    // A bean: the setters fill it after construction.
    @SuppressWarnings("NullAway.Init")
    private String name;

    @SuppressWarnings("NullAway.Init")
    private List<Amount> amounts;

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

    public List<Amount> getAmounts() {
        return amounts;
    }

    public void setAmounts(List<Amount> amounts) {
        this.amounts = amounts;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, amounts);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof EntityWithValueObjectList other) {
            return other.id == id
                    && Objects.equals(other.name, name)
                    && Objects.equals(other.amounts, amounts);
        }
        return false;
    }
}
