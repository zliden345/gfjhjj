package com.yosip.client.module.render;

import com.yosip.client.mixin.SimpleOptionAccessor;
import com.yosip.client.core.Category;
import com.yosip.client.core.Module;
import com.yosip.client.core.Setting;

public class FullBright extends Module {
    private final Setting.Num level = num("Brightness", 15, 2, 15, 1);
    private Double previous;

    public FullBright() { super("FullBright", Category.RENDER, "Видно в темноте"); }

    @Override public void onTick() {
        if (previous == null) previous = Math.min(1.0, mc.options.getGamma().getValue());
        write(level.get());
    }

    @Override protected void onDisable() { restore(); }

    /** Also used on shutdown and before options.txt is written, so the boost is never stored. */
    public void restore() {
        if (previous != null) write(previous);
        previous = null;
    }

    @SuppressWarnings("unchecked")
    private void write(double value) {
        ((SimpleOptionAccessor<Double>) (Object) mc.options.getGamma()).yosip$setValue(value);
    }
}
