package com.loudsight.useful.entity.permission;

import com.loudsight.introspection.MetaRepository;
import com.loudsight.introspection.SchemaRepository;
import com.loudsight.introspection.model.SchemaField;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

public class MembershipTest {

    private final Subject creator = new Subject("creator@example.com", "Creator");
    private final Subject member = new Subject("member@example.com", "Member");

    @Test
    public void idIsDerivedFromGroupAndAccount() {
        var group = Group.create("Readers", creator);

        var membership = Membership.of(member, group);

        assertSame(member, membership.getMember());
        assertSame(group, membership.getInGroup());
        assertEquals(membership.getId(), Membership.of(new Subject(member.getId(), null), group).getId());
        assertNotEquals(membership.getId(), Membership.of(creator, group).getId());
        assertNotEquals(membership.getId(), Membership.of(member, Group.create("Readers", creator)).getId());
    }

    @Test
    public void storedIdSurvivesRebuilding() {
        var meta = Objects.requireNonNull(MetaRepository.getInstance().getMeta(Membership.class));

        Membership membership = meta.newInstance(Map.of("id", "stored"));

        assertEquals("stored", membership.getId());
    }

    @Test
    public void schemaIsKeyedOnId() {
        var schema = SchemaRepository.getInstance().getSchema(Membership.class.getName());

        assertEquals(Set.of("id", "member", "inGroup"),
                schema.fields().stream().map(SchemaField::name).collect(Collectors.toSet()));
        assertEquals(List.of("id"), schema.getIdFields().stream().map(SchemaField::name).toList());
    }
}
