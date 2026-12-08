package io.github.jes5199.themock;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Mock. So far it adds the Mockerman, its spawn egg, the Mocker pearl it sometimes drops, and
 * the eye of mocker made from the pearl.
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

    public static final DeferredItem<Item> MOCKER_PEARL = ITEMS.registerSimpleItem("mocker_pearl");
    /** Crafted like an eye of ender, from a Mocker pearl in place of the ender pearl. */
    public static final DeferredItem<Item> EYE_OF_MOCKER = ITEMS.registerSimpleItem("eye_of_mocker");
    public static final DeferredItem<SpawnEggItem> MOCKERMAN_SPAWN_EGG = ITEMS.registerItem("mockerman_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(MOCKERMAN.get()));

    public TheMock(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        GameTests.register(modBus);
        modBus.addListener(this::addAttributes);
        modBus.addListener(this::addToCreativeTabs);
    }

    private void addAttributes(EntityAttributeCreationEvent event) {
        event.put(MOCKERMAN.get(), Mockerman.createAttributes().build());
    }

    private void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(MOCKERMAN_SPAWN_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(MOCKER_PEARL);
            event.accept(EYE_OF_MOCKER);
        }
    }
}
