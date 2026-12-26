package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Introspect(clazz= SimpleEntityWithChildren.class)
public class SimpleEntityWithChildren {

    @Id
    private int field1 = 0;

    private final Set<SimpleEntity> children = new HashSet<>();

    public int getField1() {
        return field1;
    }

    public void setField1(int field1) {
        this.field1 = field1;
    }

    public void setChildren(Collection<? extends SimpleEntity> children) {
        this.children.addAll(children);
    }

    public Collection<SimpleEntity> getChildren() {
        return children;
    }

    @Override
    public int hashCode() {
        return Objects.hash(field1, children);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof SimpleEntityWithChildren other) {
            return field1 == other.field1
                    && children.containsAll(other.children)
                    && other.children.containsAll(children)
                    ;
        }
        return false;
    }

    @Override
    public String toString() {
        return "B ["
                + " field1=" + getField1()
                + " children=" + getChildren()
                + " ]";
    }
}
