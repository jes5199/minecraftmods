package io.github.jes5199.themock;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;

/**
 * The Mocker Dragon: an Ender Dragon in every way but its colours and what it leaves behind.
 * It flies, fights and dies as the Ender Dragon does. When it has finished dying it drops
 * Mocker pearls.
 */
public class MockerDragon extends EnderDragon {
    private boolean paid;

    public MockerDragon(EntityType<? extends MockerDragon> type, Level level) {
        super(type, level);
    }

    /** The Ender Dragon takes 200 ticks to die and then vanishes. The pearls drop at that moment. */
    @Override
    protected void tickDeath() {
        super.tickDeath();
        if (isRemoved() && !paid && level() instanceof ServerLevel level) {
            paid = true;
            MockerDragonFight.beaten(level, this);
        }
    }

    /** The /kill command removes a dragon at once. That ends the fight but is not beating it: no pearls. */
    @Override
    public void kill(ServerLevel level) {
        super.kill(level);
        MockerDragonFight.gone(level, this);
    }
}
