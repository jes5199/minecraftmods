package io.github.jes5199.luckyblockfight;

import java.util.Map;

/**
 * Which extra stairs do what their base block does, beyond looking and sounding like it.
 *
 * <p>Slipperiness, light, hardness and sound need nothing here: stairs copy those properties from
 * the base block. This table is for behaviour that lives in the base block's code, which
 * {@link ExtraStairs.ExtraStairBlock} borrows, or that {@link FunctionalStairs} does again for
 * stairs when it needs block state the base block's code would look for. Keys are vanilla block
 * names, like "slime_block".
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
        MELT,
        /** Lights up while it has redstone power. */
        LAMP,
        /** Switches its light on or off each time redstone power arrives. */
        BULB,
        /** Glows for a while after being walked on or hit. */
        GLOW,
        /** Gives redstone power when a projectile hits it, more for a hit near the middle. */
        TARGET,
        /** Plays a note when hit or powered, and changes note when used. */
        NOTE,
        /** Soaks up nearby water and turns into wet sponge stairs. */
        SPONGE,
        /** Dries out in the nether and turns into sponge stairs. */
        WET_SPONGE,
        /** Cooks: a furnace, smoker or blast furnace. */
        FURNACE,
        /** Holds 27 stacks: a barrel or shulker box. */
        STORAGE,
        /** Fires or uses an item when powered. */
        DISPENSER,
        /** Drops an item when powered. */
        DROPPER
    }

    private static final Map<String, Function> BY_BASE = Map.ofEntries(
            Map.entry("slime_block", Function.BOUNCE),
            Map.entry("hay_block", Function.CUSHION),
            Map.entry("redstone_block", Function.POWER),
            Map.entry("crafting_table", Function.CRAFTING),
            Map.entry("loom", Function.LOOM),
            Map.entry("cartography_table", Function.CARTOGRAPHY),
            Map.entry("smithing_table", Function.SMITHING),
            Map.entry("budding_amethyst", Function.GROW_BUDS),
            Map.entry("ice", Function.MELT),
            Map.entry("redstone_lamp", Function.LAMP),
            Map.entry("target", Function.TARGET),
            Map.entry("note_block", Function.NOTE),
            Map.entry("sponge", Function.SPONGE),
            Map.entry("wet_sponge", Function.WET_SPONGE),
            Map.entry("furnace", Function.FURNACE),
            Map.entry("smoker", Function.FURNACE),
            Map.entry("blast_furnace", Function.FURNACE),
            Map.entry("barrel", Function.STORAGE),
            Map.entry("dispenser", Function.DISPENSER),
            Map.entry("dropper", Function.DROPPER));

    /** Whole families, by how the name ends: every copper bulb, both redstone ores, every colour of shulker box. */
    private static final Map<String, Function> BY_ENDING = Map.of(
            "copper_bulb", Function.BULB,
            "redstone_ore", Function.GLOW,
            "shulker_box", Function.STORAGE);

    private StairFunctions() {
    }

    public static Function of(String basePath) {
        Function exact = BY_BASE.get(basePath);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, Function> ending : BY_ENDING.entrySet()) {
            if (basePath.equals(ending.getKey()) || basePath.endsWith("_" + ending.getKey())) {
                return ending.getValue();
            }
        }
        return Function.NONE;
    }

    /**
     * The redstone power a target gives for a hit, 1 at the edge to 15 in the middle.
     *
     * @param x where on the block the hit landed, 0 to 1 along each axis
     * @param face the axis of the face that was hit: 'x', 'y' or 'z'
     */
    public static int targetPower(double x, double y, double z, char face) {
        double dx = Math.abs(x - 0.5);
        double dy = Math.abs(y - 0.5);
        double dz = Math.abs(z - 0.5);
        double off = face == 'y' ? Math.max(dx, dz) : face == 'z' ? Math.max(dx, dy) : Math.max(dy, dz);
        double closeness = Math.max(0.0, Math.min(1.0, (0.5 - off) / 0.5));
        return Math.max(1, (int) Math.ceil(15.0 * closeness));
    }

    /** Whether using the stairs opens a screen. */
    public static boolean opensScreen(Function function) {
        return function == Function.CRAFTING || function == Function.LOOM
                || function == Function.CARTOGRAPHY || function == Function.SMITHING;
    }
}
