package com.loudsight.useful.helper;

import org.jspecify.annotations.Nullable;


public final class ClassHelper {

    private ClassHelper() {
    }

    /**
     * Unchecked cast of an object to a target type.
     * Useful for situations where you need to cast an object to a generic type.
     * Example usage:
     * `
     * T typedObject = Cast.uncheckedCast(object) // where T is the target type
     * ` *
     *
     * @param <T> - target Class
     * @param entity - Object to cast
     * @return the typed object
     */
    // NullAway: a null entity comes back as null. The caller picks T, as it does for the cast itself, so
    // declaring the result nullable would force a check on every caller that passes a non-null object.
    @SuppressWarnings({"TypeParameterUnusedInFormals", "unchecked", "NullAway"})
    public static <T> T uncheckedCast(@Nullable Object entity) {
        return (T)entity;
    }


    public static String getPackageName(String qualifiedName) {
        var lastIndexOfDot = qualifiedName.lastIndexOf('.');

        return qualifiedName.substring(0, lastIndexOfDot);
    }
}
