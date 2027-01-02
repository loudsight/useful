package com.loudsight.utilities.json;

import jakarta.json.Json;
import jakarta.json.JsonStructure;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class JsonHelperTest {

    @Test
    public void writesNullFieldAsJsonNull() {
        assertJson("{\"id\":1,\"label\":null}", JsonHelper.toJson(leaf(1, null)));
    }

    @Test
    public void readsBackNullFieldOfASingleObject() {
        var result = JsonHelper.fromJson(JsonHelper.toJson(leaf(1, null)), Leaf.class);

        assertEquals(1, result.getId());
        assertNull(result.getLabel());
    }

    @Test
    public void readsBackNullFieldOfACollection() {
        var json = JsonHelper.toJson(List.of(leaf(1, null)));

        var result = JsonHelper.fromJson(json, Leaf.class, JsonHelper.TypeToken.of()).iterator().next();

        assertEquals(1, result.getId());
        assertNull(result.getLabel());
    }

    @Test
    public void writesNestedObject() {
        var branch = new Branch();
        branch.setLeaf(leaf(1, "a"));

        assertJson("{\"leaf\":{\"id\":1,\"label\":\"a\"},\"leaves\":null}", JsonHelper.toJson(branch));
    }

    @Test
    public void writesEachObjectOfAnArrayOnce() {
        var branch = new Branch();
        branch.setLeaves(List.of(leaf(1, "a"), leaf(2, null)));

        assertJson("{\"leaf\":null,\"leaves\":[{\"id\":1,\"label\":\"a\"},{\"id\":2,\"label\":null}]}",
                JsonHelper.toJson(branch));
    }

    @Test
    public void writesNullArrayElementAsJsonNull() {
        var branch = new Branch();
        branch.setLeaves(Arrays.asList(leaf(1, "a"), null));

        assertJson("{\"leaf\":null,\"leaves\":[{\"id\":1,\"label\":\"a\"},null]}", JsonHelper.toJson(branch));
    }

    @Test
    public void writesFloatField() {
        var reading = new Reading();
        reading.setRatio(0.1f);

        assertJson("{\"ratio\":0.1,\"ratios\":null}", JsonHelper.toJson(reading));
    }

    @Test
    public void writesFloatArrayElements() {
        var reading = new Reading();
        reading.setRatios(List.of(0.1f, 2.5f));

        assertJson("{\"ratio\":null,\"ratios\":[0.1,2.5]}", JsonHelper.toJson(reading));
    }

    private static Leaf leaf(int id, @Nullable String label) {
        var leaf = new Leaf();
        leaf.setId(id);
        leaf.setLabel(label);
        return leaf;
    }

    private static void assertJson(String expected, String actual) {
        assertEquals(parse(expected), parse(actual));
    }

    private static JsonStructure parse(String json) {
        try (var reader = Json.createReader(new StringReader(json))) {
            return reader.read();
        }
    }
}
