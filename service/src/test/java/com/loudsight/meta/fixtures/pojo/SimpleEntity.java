package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

import java.util.Objects;

@Introspect(clazz = SimpleEntity.class)
public class SimpleEntity {

    @Id
    private long id;

    @Id
    private int field1;

    // A bean: the setters fill it after construction.
    @SuppressWarnings("NullAway.Init")
    private String name;

    private boolean isField4;

    @SuppressWarnings("NullAway.Init")
    private ItemType itemType;

    public int getField1() {
        return field1;
    }

    public void setField1(int field1) {
        this.field1 = field1;
    }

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

    public boolean isField4() {
        return isField4;
    }

    public void setField4(boolean field4) {
        this.isField4 = field4;
    }

    public ItemType getItemType() {
        return itemType;
    }

    public void setItemType(ItemType itemType) {
        this.itemType = itemType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(field1, id, name, isField4, itemType);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof SimpleEntity other) {
            return other.getField1() == getField1()
                    && other.getId() == getId()
                    && Objects.equals(other.getName(), getName())
                    && other.isField4() == isField4()
                    && Objects.equals(other.getItemType(), getItemType())
                    ;
        }
        // Object.equals here could only ever be identity, and obj is provably not a SimpleEntity.
        return false;
    }

    @Override
    public String toString() {
        return "A ["
                + " id=" + getId()
                + " name=" + getName()
                + " field1=" + getField1()
                + " field4=" + isField4()
                + " itemType=" + getItemType()
                + " ]";
    }
}