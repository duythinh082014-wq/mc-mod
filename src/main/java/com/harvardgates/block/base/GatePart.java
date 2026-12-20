package com.harvardgates.block.base;

import net.minecraft.util.StringIdentifiable;

/**
 * Xác định vị trí cánh cổng trong một bộ cổng 2 cánh đối xứng.
 */
public enum GatePart implements StringIdentifiable {
    LEFT("left"),
    RIGHT("right");

    private final String name;

    GatePart(String name) {
        this.name = name;
    }

    public GatePart opposite() {
        return this == LEFT ? RIGHT : LEFT;
    }

    @Override
    public String asString() {
        return this.name;
    }
}
