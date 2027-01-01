package com.loudsight.useful.helper;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;

public class JvmClassHelperTest {

    @Test
    public void resolvesPrimitiveAndBoxedNames() {
        for (Class<?> type : List.of(float.class, Float.class, long.class, Long.class)) {
            assertSame(type, JvmClassHelper.classForName(type.getName()));
        }
    }
}
