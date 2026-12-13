package com.palana.babylonmod.block.custom.types;

import net.minecraft.util.StringIdentifiable;

/** Where along one side of a block something stands: at the low end, in the middle, or at the high end. */
public enum ThirdType implements StringIdentifiable {
    LOW("low"),
    MIDDLE("middle"),
    HIGH("high");

    private final String name;

    ThirdType(String name) {
        this.name = name;
    }

    @Override
    public String asString() {
        return name;
    }

    /** The pixel, out of 16, that something in this third is centred on. */
    public int centre() {
        return this == LOW ? 3 : this == MIDDLE ? 8 : 13;
    }

    public static ThirdType of(double fraction) {
        return fraction < 1 / 3.0 ? LOW : fraction > 2 / 3.0 ? HIGH : MIDDLE;
    }
}
