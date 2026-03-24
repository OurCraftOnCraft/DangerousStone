package com.ourcraftoncraft.dangerousstone;

import net.minecraftforge.common.ForgeConfigSpec;

public class DSConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    // Tool tier chances
    public static final ForgeConfigSpec.DoubleValue CHANCE_WOOD;
    public static final ForgeConfigSpec.DoubleValue CHANCE_STONE;
    public static final ForgeConfigSpec.DoubleValue CHANCE_IRON;
    public static final ForgeConfigSpec.DoubleValue CHANCE_DIAMOND;
    public static final ForgeConfigSpec.DoubleValue CHANCE_NETHERITE;
    public static final ForgeConfigSpec.DoubleValue CHANCE_UNKNOWN;

    // Propagation limits
    public static final ForgeConfigSpec.IntValue MAX_CONVERTED_PER_BREAK;
    public static final ForgeConfigSpec.IntValue MAX_DISTANCE;

    // Eligibility rules
    public static final ForgeConfigSpec.BooleanValue REQUIRE_AIR_EXPOSURE;

    static {
        BUILDER.push("Dangerous Stone Configuration");

        BUILDER.push("tool_tier_chances");
        BUILDER.comment("Chance for crack propagation to continue based on tool tier (0.0 to 1.0)");
        CHANCE_WOOD = BUILDER.defineInRange("chanceWood", 0.50, 0.0, 1.0);
        CHANCE_STONE = BUILDER.defineInRange("chanceStone", 0.35, 0.0, 1.0);
        CHANCE_IRON = BUILDER.defineInRange("chanceIron", 0.10, 0.0, 1.0);
        CHANCE_DIAMOND = BUILDER.defineInRange("chanceDiamond", 0.00, 0.0, 1.0);
        CHANCE_NETHERITE = BUILDER.defineInRange("chanceNetherite", 0.00, 0.0, 1.0);
        CHANCE_UNKNOWN = BUILDER.defineInRange("chanceUnknown", 0.10, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("propagation_limits");
        BUILDER.comment("Maximum number of blocks that can be converted per break");
        MAX_CONVERTED_PER_BREAK = BUILDER.defineInRange("maxConvertedPerBreak", 24, 1, 1000);
        BUILDER.comment("Maximum distance from original break point");
        MAX_DISTANCE = BUILDER.defineInRange("maxDistance", 6, 1, 100);
        BUILDER.pop();

        BUILDER.push("eligibility_rules");
        BUILDER.comment("Require blocks to have at least one face touching air to be crackable");
        REQUIRE_AIR_EXPOSURE = BUILDER.define("requireAirExposure", true);
        BUILDER.pop();

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    // Static accessor methods
    public static double getChanceWood() {
        return CHANCE_WOOD.get();
    }

    public static double getChanceStone() {
        return CHANCE_STONE.get();
    }

    public static double getChanceIron() {
        return CHANCE_IRON.get();
    }

    public static double getChanceDiamond() {
        return CHANCE_DIAMOND.get();
    }

    public static double getChanceNetherite() {
        return CHANCE_NETHERITE.get();
    }

    public static double getChanceUnknown() {
        return CHANCE_UNKNOWN.get();
    }

    public static int getMaxConvertedPerBreak() {
        return MAX_CONVERTED_PER_BREAK.get();
    }

    public static int getMaxDistance() {
        return MAX_DISTANCE.get();
    }

    public static boolean getRequireAirExposure() {
        return REQUIRE_AIR_EXPOSURE.get();
    }
}



