package com.stupidcure;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue SURFACE_MIN_Y = B.defineInRange("surfaceMinY", 58, -64, 320);
    public static final ModConfigSpec.BooleanValue BLOCK_SKYLIT = B.define("blockWhereSkyLightAboveZero", true);
    public static final ModConfigSpec.IntValue COUNTDOWN_SECONDS = B.defineInRange("countdownSeconds", 120, 1, 3600);
    public static final ModConfigSpec.BooleanValue FINAL_HORDE = B.define("spawnFinalHorde", true);
    public static final ModConfigSpec.DoubleValue SLUDGE_CHANCE = B.defineInRange("dropChanceSludge", 0.04, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue SPORES_CHANCE = B.defineInRange("dropChanceSpores", 0.08, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue ASH_CHANCE = B.defineInRange("dropChanceAsh", 0.08, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue HERB_CHANCE = B.defineInRange("dropChanceHerb", 0.02, 0.0, 1.0);

    public static final ModConfigSpec SPEC = B.build();
}
