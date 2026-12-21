package io.github.jes5199.pistonbreaking;

import java.util.Set;
import java.util.function.Supplier;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Piston Breaking. jes (tg 23201): "would we be able to make a mod that breaks a piston into two
 * parts: piston front and piston back (or sticky piston front for sticky pistons)". README.md
 * holds his answers and what is assumed. The telescoping pistons are Bob's design: EXPANDERS.md.
 */
@Mod(PistonBreaking.MODID)
public class PistonBreaking {
    public static final String MODID = "pistonbreaking";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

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

    // Telescoping pistons (EXPANDERS.md).

    /** D8, D9: the expanders a Telescoping Piston item carries, and the way it faced when they went on. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ExpanderParts>> EXPANDERS = COMPONENTS.registerComponentType("expanders",
            builder -> builder.persistent(ExpanderParts.CODEC).networkSynchronized(ExpanderParts.STREAM_CODEC));

    /**
     * D22: expanders lying in the world, not yet part of a piston. Ordinary blocks that pistons
     * push and pull, each dropping its own item. They let the light through around the rod.
     */
    private static BlockBehaviour.Properties looseProperties(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion();
    }

    public static final DeferredBlock<LooseExpanderBlock> LOOSE_EXPANDER = BLOCKS.registerBlock("loose_expander",
            LooseExpanderBlock::new, PistonBreaking::looseProperties);
    public static final DeferredBlock<LooseBentExpanderBlock> LOOSE_BENT_EXPANDER = BLOCKS.registerBlock("loose_bent_expander",
            LooseBentExpanderBlock::new, PistonBreaking::looseProperties);

    /** The items keep their ids from 0.3.0; they now place the loose blocks too (D22). */
    public static final DeferredItem<ExpanderItem> PISTON_EXPANDER = ITEMS.registerItem("piston_expander",
            properties -> new ExpanderItem(LOOSE_EXPANDER.get(), false, properties));
    public static final DeferredItem<ExpanderItem> BENT_PISTON_EXPANDER = ITEMS.registerItem("bent_piston_expander",
            properties -> new ExpanderItem(LOOSE_BENT_EXPANDER.get(), true, properties));

    /** D8: no loot table. It falls apart into its pieces, which TelescopingPistonBlock.getDrops gives, the one place drops come from. */
    private static BlockBehaviour.Properties telescopingProperties(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.STONE).strength(1.5F).sound(SoundType.STONE).noLootTable();
    }

    public static final DeferredBlock<TelescopingPistonBlock> TELESCOPING_PISTON = BLOCKS.registerBlock("telescoping_piston",
            properties -> new TelescopingPistonBlock(false, properties), PistonBreaking::telescopingProperties);
    public static final DeferredBlock<TelescopingPistonBlock> STICKY_TELESCOPING_PISTON = BLOCKS.registerBlock("sticky_telescoping_piston",
            properties -> new TelescopingPistonBlock(true, properties), PistonBreaking::telescopingProperties);

    public static final DeferredItem<TelescopingPistonItem> TELESCOPING_PISTON_ITEM = ITEMS.registerItem("telescoping_piston",
            properties -> new TelescopingPistonItem(TELESCOPING_PISTON.get(), properties.useBlockDescriptionPrefix()));
    public static final DeferredItem<TelescopingPistonItem> STICKY_TELESCOPING_PISTON_ITEM = ITEMS.registerItem("sticky_telescoping_piston",
            properties -> new TelescopingPistonItem(STICKY_TELESCOPING_PISTON.get(), properties.useBlockDescriptionPrefix()));

    /**
     * The blocks of an unfolded telescoping piston (D8, D15, D16): no drops of their own, not
     * movable by other pistons, and see-through around their rods. They have no items and are in
     * no creative tab. Random ticks are a last check that they still belong to a piston.
     */
    private static BlockBehaviour.Properties partProperties(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.STONE).noOcclusion().noLootTable()
                .pushReaction(PushReaction.IMMOVEABLE).randomTicks();
    }

    public static final DeferredBlock<TelescopingHeadBlock> TELESCOPING_HEAD = BLOCKS.registerBlock("telescoping_head",
            properties -> new TelescopingHeadBlock(false, properties), PistonBreaking::partProperties);
    public static final DeferredBlock<TelescopingHeadBlock> STICKY_TELESCOPING_HEAD = BLOCKS.registerBlock("sticky_telescoping_head",
            properties -> new TelescopingHeadBlock(true, properties), PistonBreaking::partProperties);
    public static final DeferredBlock<ExpanderShaftBlock> EXPANDER_SHAFT = BLOCKS.registerBlock("expander_shaft",
            ExpanderShaftBlock::new, PistonBreaking::partProperties);
    public static final DeferredBlock<ExpanderElbowBlock> EXPANDER_ELBOW = BLOCKS.registerBlock("expander_elbow",
            ExpanderElbowBlock::new, PistonBreaking::partProperties);

    public static final Supplier<BlockEntityType<TelescopingPistonBlockEntity>> TELESCOPING_PISTON_ENTITY = BLOCK_ENTITIES.register("telescoping_piston",
            () -> new BlockEntityType<>(TelescopingPistonBlockEntity::new, Set.of(TELESCOPING_PISTON.get(), STICKY_TELESCOPING_PISTON.get())));

    public PistonBreaking(IEventBus modBus, ModContainer container) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        GameTests.register(modBus);
        modBus.addListener(this::addToCreativeTabs);
        container.registerConfig(ModConfig.Type.SYNCED, Expanders.SERVER_CONFIG);
        NeoForge.EVENT_BUS.addListener(Expanders::onRightClickBlock);
    }

    private void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(PISTON_BACK_ITEM);
            event.accept(PISTON_FRONT_ITEM);
            event.accept(STICKY_PISTON_FRONT_ITEM);
            event.accept(PISTON_EXPANDER);
            event.accept(BENT_PISTON_EXPANDER);
        }
    }
}
