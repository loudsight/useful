package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Introspect;
import org.jspecify.annotations.Nullable;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@Introspect(clazz = SelfReferencingEntity.class)
public class SelfReferencingEntity extends SimpleEntity {
    // TODO withNano(0) because HSQL does not support microseconds
    private LocalDateTime field5 = LocalDateTime.now(ZoneOffset.UTC).withNano(0);

    private @Nullable SelfReferencingEntity field6;

    Map<String, Double> field7  = new HashMap<>();

    public SelfReferencingEntity() {
        // Required by the entity-meta/persistence framework for deserialization.
    }

    public SelfReferencingEntity(@Nullable SelfReferencingEntity field6) {
        this.field6 = field6;
    }

    public LocalDateTime getField5() {
        return field5;
    }

    public void setField5(LocalDateTime field5) {
        this.field5 = field5;
    }

    public @Nullable SelfReferencingEntity getField6() {
        return field6;
    }

    public void setField6(@Nullable SelfReferencingEntity field6) {
        this.field6 = field6;
    }

    public Map<String, Double> getField7() {
        return field7;
    }

    public void setField7(Map<String, Double> field7) {
        this.field7 = field7;
    }

    @Override
    public int hashCode() {
        return Objects.hash(field5, field6) ^ super.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof SelfReferencingEntity other) {
            return super.equals(obj)
                    && Objects.equals(field5, other.field5)
                    && Objects.equals(field6, other.field6)
                    ;
        }
        return false;
    }

    @Override
    public String toString() {
        return "C ["
                + " id=" + getId()
                + " name=" + getName()
                + " field1=" + getField1()
                + " field4=" + isField4()
                + " itemType=" + getItemType()
                + " field5=" + field5
                + " field5=" + field5
                + " field6=" + field6
                + " ]";
    }
}