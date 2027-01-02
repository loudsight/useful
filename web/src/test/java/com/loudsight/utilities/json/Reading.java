package com.loudsight.utilities.json;

import com.loudsight.introspection.annotation.Introspect;
import org.jspecify.annotations.Nullable;

import java.util.List;

@Introspect(clazz = Reading.class)
@edu.umd.cs.findbugs.annotations.SuppressFBWarnings(value = "EI_EXPOSE_REP",
        justification = "test fixture: a plain bean, which is the shape JsonHelper serialises")
public class Reading {
    private @Nullable Float ratio;
    private @Nullable List<Float> ratios;

    public @Nullable Float getRatio() {
        return ratio;
    }

    public void setRatio(@Nullable Float ratio) {
        this.ratio = ratio;
    }

    public @Nullable List<Float> getRatios() {
        return ratios;
    }

    public void setRatios(@Nullable List<Float> ratios) {
        this.ratios = ratios;
    }
}
