package com.loudsight.useful.entity.permission;

import com.loudsight.introspection.annotation.Id;
import com.loudsight.introspection.annotation.Introspect;

/**
 * One account's membership of one {@link Group}. The id is derived from both, so adding the same
 * account twice gives one record, and removing a member is deleting it. It carries no role: what a
 * member may do is set on the group.
 *
 * <p>Who may be a member is not checked here; whatever creates a membership checks it. As with
 * {@link Group}, there is only a no-argument constructor.
 */
@Introspect(clazz = Membership.class)
public class Membership {

    @Id
    private String id;
    @SuppressWarnings("NullAway.Init") // unset until of() or a rebuild from stored data
    private Subject member;
    @SuppressWarnings("NullAway.Init")
    private Group inGroup;

    public Membership() {
        this.id = "";
    }

    public static Membership of(Subject member, Group inGroup) {
        var membership = new Membership();
        // Unambiguous because a group id ("group:<uuid>") never contains the separator.
        membership.setId(inGroup.getId() + "|" + member.getId());
        membership.setMember(member);
        membership.setInGroup(inGroup);
        return membership;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Subject getMember() {
        return member;
    }

    public void setMember(Subject member) {
        this.member = member;
    }

    public Group getInGroup() {
        return inGroup;
    }

    public void setInGroup(Group inGroup) {
        this.inGroup = inGroup;
    }
}
