package io.github.jes5199.themock;

import java.util.function.Supplier;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The Mock: a purple dimension of floating islands, reached through a frame of crying obsidian
 * lit with a Mocker pearl. Mockermen live there and sometimes drop the pearls.
 * THE-MOCK.md holds the rules as jes gave them and what is still undecided.
 */
@Mod(TheMock.MODID)
public class TheMock {
    public static final String MODID = "themock";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    /** The same size as an Enderman, and seen from as far away. */
    public static final DeferredHolder<EntityType<?>, EntityType<Mockerman>> MOCKERMAN = ENTITIES.registerEntityType("mockerman",
            Mockerman::new, MobCategory.MONSTER,
            builder -> builder.sized(0.6F, 2.9F).eyeHeight(2.55F).passengerAttachments(2.80625F).clientTrackingRange(8));

    /** Drawn and tracked like the Ender Dragon: 16 blocks wide, 8 tall, and never burns. */
    public static final DeferredHolder<EntityType<?>, EntityType<MockerDragon>> MOCKER_DRAGON = ENTITIES.registerEntityType("mocker_dragon",
            MockerDragon::new, MobCategory.MONSTER,
            builder -> builder.fireImmune().sized(16.0F, 8.0F).clientTrackingRange(10));

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MODID);

    /** Saved with the Mock: whether its dragon is waiting to appear, alive, or beaten. */
    public static final Supplier<AttachmentType<MockerDragonFight.State>> DRAGON_FIGHT = ATTACHMENTS.register("dragon_fight",
            () -> AttachmentType.builder(() -> MockerDragonFight.State.NEW).serialize(MockerDragonFight.State.CODEC).build());

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);

    /** What the Mock's islands are made of. */
    public static final DeferredBlock<Block> MOCK_STONE = BLOCKS.registerBlock("mock_stone", Block::new,
            properties -> properties.mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops().strength(1.5F, 6.0F));
    public static final DeferredItem<BlockItem> MOCK_STONE_ITEM = ITEMS.registerSimpleBlockItem("mock_stone", MOCK_STONE);
    /** Half a block of obsidian, as hard and as blast-proof as the whole. Three of them make crying obsidian. */
    public static final DeferredBlock<SlabBlock> OBSIDIAN_SLAB = BLOCKS.registerBlock("obsidian_slab", SlabBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(50.0F, 1200.0F));
    public static final DeferredItem<BlockItem> OBSIDIAN_SLAB_ITEM = ITEMS.registerSimpleBlockItem("obsidian_slab", OBSIDIAN_SLAB);

    /** Can't be broken by hand or pushed, and gives off a Nether portal's light. It has no item. */
    public static final DeferredBlock<MockPortalBlock> MOCK_PORTAL = BLOCKS.registerBlock("mock_portal", MockPortalBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_PURPLE).noCollision().strength(-1.0F).sound(SoundType.GLASS)
                    .lightLevel(state -> 11).pushReaction(PushReaction.IMMOVEABLE).noLootTable());

    public static final DeferredItem<MockerPearlItem> MOCKER_PEARL = ITEMS.registerItem("mocker_pearl", MockerPearlItem::new);
    /** Crafted like an eye of ender, from a Mocker pearl in place of the ender pearl. */
    public static final DeferredItem<EyeOfMockerItem> EYE_OF_MOCKER = ITEMS.registerItem("eye_of_mocker", EyeOfMockerItem::new);

    /** The purple frame at each corner of a stronghold's End portal. Like the game's frame, it can't be broken or picked up. */
    public static final DeferredBlock<MockerPortalFrameBlock> MOCKER_PORTAL_FRAME = BLOCKS.registerBlock("mocker_portal_frame", MockerPortalFrameBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_PURPLE).sound(SoundType.GLASS).lightLevel(state -> 1).strength(-1.0F, 3600000.0F).noLootTable());
    /** For creative mode only, as the game's own frame is. */
    public static final DeferredItem<BlockItem> MOCKER_PORTAL_FRAME_ITEM = ITEMS.registerSimpleBlockItem("mocker_portal_frame", MOCKER_PORTAL_FRAME);
    public static final DeferredItem<SpawnEggItem> MOCKERMAN_SPAWN_EGG = ITEMS.registerItem("mockerman_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(MOCKERMAN.get()));

    public TheMock(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(MockerDragonFight::onLevelTick);
        GameTests.register(modBus);
        modBus.addListener(this::addAttributes);
        modBus.addListener(this::addToCreativeTabs);
        modBus.addListener(this::addSpawnRules);
    }

    private void addAttributes(EntityAttributeCreationEvent event) {
        event.put(MOCKERMAN.get(), Mockerman.createAttributes().build());
        event.put(MOCKER_DRAGON.get(), EnderDragon.createAttributes().build());
    }

    /** Mockermen appear on the ground in any light, as Endermen do in the End. The Mock's biome asks for them. */
    private void addSpawnRules(RegisterSpawnPlacementsEvent event) {
        event.register(MOCKERMAN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.AND);
    }

    private void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(MOCKERMAN_SPAWN_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(MOCKER_PEARL);
            event.accept(EYE_OF_MOCKER);
        } else if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(MOCK_STONE_ITEM);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MOCKER_PORTAL_FRAME_ITEM);
        } else if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(OBSIDIAN_SLAB_ITEM);
        }
    }
}
