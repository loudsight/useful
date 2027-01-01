package com.loudsight.useful.entity.permission;

import com.loudsight.introspection.MetaRepository;
import com.loudsight.introspection.SchemaRepository;
import com.loudsight.introspection.model.SchemaField;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class GroupTest {

    private final Subject creator = new Subject("creator@example.com", "Creator");

    @Test
    public void newGroupHasItsOwnIdAndBothSwitchesOn() {
        var group = Group.create("Readers", creator);

        assertTrue(group.getId().startsWith("group:"));
        UUID.fromString(group.getId().substring("group:".length()));
        assertNotEquals(group.getId(), Group.create("Readers", creator).getId());
        assertEquals("Readers", group.getName());
        assertSame(creator, group.getManagedBy());
        assertTrue(group.isCanWrite());
        assertTrue(group.isCanDelete());
        assertFalse(group.isBuiltinSubject());
    }

    @Test
    public void unsetGroupAllowsNeitherWriteNorDelete() {
        var group = new Group();

        assertFalse(group.isCanWrite());
        assertFalse(group.isCanDelete());
        assertNull(group.getManagedBy());
    }

    @Test
    public void groupRebuiltWithoutSwitchesAllowsNeitherWriteNorDelete() {
        var meta = Objects.requireNonNull(MetaRepository.getInstance().getMeta(Group.class));

        // Every size from a bare id up to all fields but the switches.
        for (Map<String, Object> data : java.util.List.<Map<String, Object>>of(
                Map.of("id", "group:1"),
                Map.of("id", "group:1", "name", "Readers"),
                Map.of("id", "group:1", "name", "Readers", "managedBy", creator))) {
            Group group = meta.newInstance(data);

            assertEquals("group:1", group.getId());
            assertFalse(group.isCanWrite());
            assertFalse(group.isCanDelete());
        }
    }

    @Test
    public void switchesSurviveRebuilding() {
        var meta = Objects.requireNonNull(MetaRepository.getInstance().getMeta(Group.class));

        Group group = meta.newInstance(Map.of("id", "group:1", "canWrite", true, "canDelete", false));

        assertTrue(group.isCanWrite());
        assertFalse(group.isCanDelete());
    }

    @Test
    public void schemaCarriesInheritedAndOwnFieldsAndIsASubject() {
        var schema = SchemaRepository.getInstance().getSchema(Group.class.getName());

        assertEquals(java.util.Set.of("id", "name", "permissionGrants", "managedBy", "canWrite", "canDelete"),
                schema.fields().stream().map(SchemaField::name).collect(Collectors.toSet()));
        assertEquals(java.util.List.of("id"), schema.getIdFields().stream().map(SchemaField::name).toList());
        assertTrue(schema.typeHierarchy().contains(Subject.class.getName()));
    }
}
