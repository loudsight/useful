package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Introspect;

@Introspect(clazz = SimpleEntitySubclass.class)
public class SimpleEntitySubclass extends SimpleEntity {

    private int subclassField1;

    public int getSubclassField1() {
        return subclassField1;
    }

    public void setSubclassField1(int subclassField1) {
        this.subclassField1 = subclassField1;
    }
}
