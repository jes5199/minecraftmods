package io.github.jes5199.luckyblockfight;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Two players fight on two balls of lucky blocks. Breaking a lucky block drops a random reward, and
 * every death scores a point for the other player.
 *
 * <p>The empty world comes from the data pack override of {@code minecraft:normal}, and
 * {@link Arena} builds everything in it when the world is created.
 */
@Mod(LuckyBlockFight.MODID)
public class LuckyBlockFight {
    public static final String MODID = "luckyblockfight";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static final DeferredBlock<LuckyBlock> LUCKY_BLOCK = BLOCKS.registerBlock("lucky_block", LuckyBlock::new,
            p -> p.mapColor(MapColor.COLOR_YELLOW).strength(0.5F).sound(SoundType.WOOD));
    public static final DeferredItem<BlockItem> LUCKY_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("lucky_block", LUCKY_BLOCK);

    public static final DeferredBlock<ArenaButtonBlock> BALL_1_BUTTON = button("ball_1_button", ArenaButtonBlock.Action.BALL_1);
    public static final DeferredBlock<ArenaButtonBlock> RESET_BUTTON = button("reset_button", ArenaButtonBlock.Action.RESET);
    public static final DeferredBlock<ArenaButtonBlock> BALL_2_BUTTON = button("ball_2_button", ArenaButtonBlock.Action.BALL_2);

    /** Wooden buttons that nothing can break or push. They have no item, so they only exist on the platform. */
    private static DeferredBlock<ArenaButtonBlock> button(String name, ArenaButtonBlock.Action action) {
        return BLOCKS.registerBlock(name, p -> new ArenaButtonBlock(action, p),
                p -> p.noCollision().strength(-1.0F, 3600000.0F).pushReaction(PushReaction.IMMOVEABLE));
    }

    public LuckyBlockFight(IEventBus modBus) {
        ExtraStairs.register();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ContainerStairs.TYPES.register(modBus);
        GameTests.register(modBus);
        modBus.addListener(this::addToCreativeTab);
        modBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.register(new GameEvents());
    }

    /** The client side registers its handler in {@link LuckyBlockFightClient}. */
    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(FacesPayload.TYPE, FacesPayload.STREAM_CODEC);
    }

    private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(LUCKY_BLOCK_ITEM);
            ExtraStairs.BLOCKS.forEach(event::accept);
        }
    }
}
