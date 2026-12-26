package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

import java.util.Objects;

@Introspect(clazz = CompositeIdEntity.class)
public class CompositeIdEntity {

    @Id
    private final SimpleEntity simpleEntity;

    public CompositeIdEntity(SimpleEntity simpleEntity) {

        this.simpleEntity = simpleEntity;
    }

    public SimpleEntity getSimpleEntity() {
        return simpleEntity;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(simpleEntity);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof CompositeIdEntity other) {
            return Objects.equals(other.simpleEntity, simpleEntity);
        } else {
            return false;
        }
    }
}