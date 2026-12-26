package com.loudsight.meta.fixtures.pojo;

import com.loudsight.introspection.annotation.Introspect;

import java.util.Objects;

/**
 * Test value object: no identity, should be flattened onto the parent node.
 */
@Introspect(clazz = Amount.class)
public record Amount(long mantissa, int exponent) {

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof Amount other) {
            return other.mantissa == mantissa && other.exponent == exponent;
        }
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hash(mantissa, exponent);
    }
}
