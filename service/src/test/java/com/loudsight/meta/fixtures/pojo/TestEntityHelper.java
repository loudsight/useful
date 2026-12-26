package com.loudsight.meta.fixtures.pojo;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@SuppressWarnings("PMD.TestClassWithoutTestCases") // fixture helper, not a test class - name predates the PMD rule
public class TestEntityHelper {
    private static final AtomicInteger nextInt = new AtomicInteger(0);

    public static List<SimpleEntityWithChildren> createManyNonexistentEntitiesWithNonExistentChildren(int numberOfParents, int numberOfChildren) {
        ArrayList<SimpleEntityWithChildren> entities = new ArrayList<>();

        for (int i = 0; i < numberOfParents; i++) {
            SimpleEntityWithChildren parent = createOneChildlessNonexistentEntity();
            List<SimpleEntity> children = new ArrayList<>();
            for (int j = 0; j < numberOfChildren; j++) {
                SimpleEntity child = createOneNonexistentSimpleEntity();
                children.add(child);
            }
            parent.setChildren(children);
            entities.add(parent);
        }

        return entities;
    }

    private static SimpleEntityWithChildren createOneChildlessNonexistentEntity() {
        SimpleEntityWithChildren a = new SimpleEntityWithChildren();
        a.setField1(nextInt.incrementAndGet());

        return a;
    }


    public static SimpleEntity createOneNonexistentSimpleEntity() {
        SimpleEntity a = new SimpleEntity();
        a.setItemType(ItemType.PARENT);
        a.setField1(nextInt.incrementAndGet());
        a.setId(nextInt.incrementAndGet());
        a.setName("123457");

        return a;
    }

    public static List<SimpleEntity> createNonexistentSimpleEntities(int numberOfEntities) {
        List<SimpleEntity> entities = new ArrayList<>();

        while (numberOfEntities > 0) {
            entities.add(createOneNonexistentSimpleEntity());
            --numberOfEntities;
        }

        return entities;
    }

    public static int nextId() {
        return nextInt.incrementAndGet();
    }
}
