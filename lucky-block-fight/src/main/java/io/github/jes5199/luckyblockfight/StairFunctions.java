package io.github.jes5199.luckyblockfight;

import java.util.Map;

/**
 * Which extra stairs do what their base block does, beyond looking and sounding like it.
 *
 * <p>Slipperiness, light, hardness and sound need nothing here: stairs copy those properties from
 * the base block. This table is for behaviour that lives in the base block's code, which
 * {@link ExtraStairs.ExtraStairBlock} borrows. Keys are vanilla block names, like "slime_block".
 */
public final class StairFunctions {
    public enum Function {
        NONE,
        /** Bounces whatever lands on it, and sticks to pistons. */
        BOUNCE,
        /** Softens a fall. */
        CUSHION,
        /** Gives redstone power all the time. */
        POWER,
        CRAFTING,
        LOOM,
        CARTOGRAPHY,
        SMITHING,
        /** Grows amethyst buds on its sides. */
        GROW_BUDS,
        /** Melts next to a bright light. */
        MELT
    }

    private static final Map<String, Function> BY_BASE = Map.of(
            "slime_block", Function.BOUNCE,
            "hay_block", Function.CUSHION,
            "redstone_block", Function.POWER,
            "crafting_table", Function.CRAFTING,
            "loom", Function.LOOM,
            "cartography_table", Function.CARTOGRAPHY,
            "smithing_table", Function.SMITHING,
            "budding_amethyst", Function.GROW_BUDS,
            "ice", Function.MELT);

    private StairFunctions() {
    }

    public static Function of(String basePath) {
        return BY_BASE.getOrDefault(basePath, Function.NONE);
    }

    public static Map<String, Function> all() {
        return BY_BASE;
    }

    /** Whether using the stairs opens a screen. */
    public static boolean opensScreen(Function function) {
        return function == Function.CRAFTING || function == Function.LOOM
                || function == Function.CARTOGRAPHY || function == Function.SMITHING;
    }
}
