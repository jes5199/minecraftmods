package io.github.jes5199.pistonbreaking;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Piston Breaking. jes (tg 23201): "would we be able to make a mod that breaks a piston into two
 * parts: piston front and piston back (or sticky piston front for sticky pistons)". README.md
 * holds his answers and what is assumed.
 */
@Mod(PistonBreaking.MODID)
public class PistonBreaking {
    public static final String MODID = "pistonbreaking";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    /** As hard as a piston, and quickest to break with a pickaxe, as a piston is. */
    public static final DeferredBlock<PistonHalf> PISTON_BACK = BLOCKS.registerBlock("piston_back",
            properties -> new PistonHalf(PistonHalf.Kind.BACK, properties),
            properties -> properties.mapColor(MapColor.STONE).strength(1.5F).sound(SoundType.STONE));
    public static final DeferredBlock<PistonHalf> PISTON_FRONT = BLOCKS.registerBlock("piston_front",
            properties -> new PistonHalf(PistonHalf.Kind.FRONT, properties),
            properties -> properties.mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.STONE));
    public static final DeferredBlock<PistonHalf> STICKY_PISTON_FRONT = BLOCKS.registerBlock("sticky_piston_front",
            properties -> new PistonHalf(PistonHalf.Kind.STICKY_FRONT, properties),
            properties -> properties.mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.STONE));

    public static final DeferredItem<BlockItem> PISTON_BACK_ITEM = ITEMS.registerSimpleBlockItem("piston_back", PISTON_BACK);
    public static final DeferredItem<BlockItem> PISTON_FRONT_ITEM = ITEMS.registerSimpleBlockItem("piston_front", PISTON_FRONT);
    public static final DeferredItem<BlockItem> STICKY_PISTON_FRONT_ITEM = ITEMS.registerSimpleBlockItem("sticky_piston_front", STICKY_PISTON_FRONT);

    public PistonBreaking(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        GameTests.register(modBus);
        modBus.addListener(this::addToCreativeTabs);
    }

    private void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(PISTON_BACK_ITEM);
            event.accept(PISTON_FRONT_ITEM);
            event.accept(STICKY_PISTON_FRONT_ITEM);
        }
    }
}
