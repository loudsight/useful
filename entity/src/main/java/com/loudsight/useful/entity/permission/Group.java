package com.loudsight.useful.entity.permission;

import com.loudsight.introspection.annotation.Introspect;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A subject that owns rows or is given them on behalf of its members (see {@link Membership}).
 * {@code canWrite} and {@code canDelete} say what every member may do with rows the group owns;
 * they do not limit what is shared with the group, where each {@link PermissionGrant} says that.
 *
 * <p>Both are off unless set: a group rebuilt from data that does not carry them allows neither.
 * That is why {@link #create} is a factory and there is only a no-argument constructor. The
 * introspector builds entities through any constructor whose parameters are named like fields, so
 * a constructor that switched them on would do so for partial data too.
 */
@Introspect(clazz = Group.class)
public class Group extends Subject {

    private static final String ID_PREFIX = "group:";

    /** The creator, who manages members and switches; absent once that account is deleted. */
    private @Nullable Subject managedBy;
    private boolean canWrite;
    private boolean canDelete;

    /** A new group with a fresh {@code group:<uuid>} id, with both switches on. */
    public static Group create(String name, Subject managedBy) {
        var group = new Group();
        group.setId(ID_PREFIX + UUID.randomUUID());
        group.setName(name);
        group.setManagedBy(managedBy);
        group.setCanWrite(true);
        group.setCanDelete(true);
        return group;
    }

    public @Nullable Subject getManagedBy() {
        return managedBy;
    }

    public void setManagedBy(@Nullable Subject managedBy) {
        this.managedBy = managedBy;
    }

    public boolean isCanWrite() {
        return canWrite;
    }

    public void setCanWrite(boolean canWrite) {
        this.canWrite = canWrite;
    }

    public boolean isCanDelete() {
        return canDelete;
    }

    public void setCanDelete(boolean canDelete) {
        this.canDelete = canDelete;
    }
}
