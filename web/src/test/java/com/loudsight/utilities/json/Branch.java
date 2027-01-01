package com.loudsight.utilities.json;

import com.loudsight.introspection.annotation.Introspect;
import org.jspecify.annotations.Nullable;

import java.util.List;

@Introspect(clazz = Branch.class)
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(value = "EI_EXPOSE_REP",
        justification = "test fixture: a plain bean, which is the shape JsonHelper serialises")
public class Branch {
    private @Nullable Leaf leaf;
    private @Nullable List<Leaf> leaves;

    public @Nullable Leaf getLeaf() {
        return leaf;
    }

    public void setLeaf(@Nullable Leaf leaf) {
        this.leaf = leaf;
    }

    public @Nullable List<Leaf> getLeaves() {
        return leaves;
    }

    public void setLeaves(@Nullable List<Leaf> leaves) {
        this.leaves = leaves;
    }
}
