package io.github.jes5199.themock;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.level.Level;

/**
 * "Mockermen are like Endermen, but they're blue, they don't teleport, and move twice as fast as
 * an Enderman."
 *
 * <p>So a Mockerman is an Enderman with three changes. Everything not written here, like getting
 * angry when looked at and carrying blocks about, is the Enderman's own.
 */
public class Mockerman extends Enderman {
    private static final Identifier EXTRA_CHASE_SPEED_ID = Identifier.fromNamespaceAndPath(TheMock.MODID, "chasing");
    private static final AttributeModifier EXTRA_CHASE_SPEED =
            new AttributeModifier(EXTRA_CHASE_SPEED_ID, MockermanRules.extraChaseBonus(), AttributeModifier.Operation.ADD_VALUE);

    public Mockerman(EntityType<? extends Mockerman> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Enderman.createAttributes().add(Attributes.MOVEMENT_SPEED, MockermanRules.calmSpeed());
    }

    /** An Enderman speeds up while it has a target. A Mockerman speeds up by twice as much. */
    @Override
    public void setTarget(LivingEntity target) {
        super.setTarget(target);
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        if (target == null) {
            speed.removeModifier(EXTRA_CHASE_SPEED_ID);
        } else if (!speed.hasModifier(EXTRA_CHASE_SPEED_ID)) {
            speed.addTransientModifier(EXTRA_CHASE_SPEED);
        }
    }

    // Every teleport an Enderman makes, for daylight, water, pain or a stare, ends in one of these two.

    @Override
    protected boolean teleport() {
        return false;
    }

    @Override
    public boolean teleport(double x, double y, double z) {
        return false;
    }

    /**
     * Arrows never hurt an Enderman: it teleports out of the way, and takes no damage even when it
     * finds nowhere to go. A Mockerman can't dodge, so an arrow lands like any other hit.
     */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        // Splash potions are projectiles too. The Enderman's own code makes water bottles hurt.
        if (source.is(DamageTypeTags.IS_PROJECTILE) && !(source.getDirectEntity() instanceof AbstractThrownPotion)) {
            return super.hurtServer(level, sameHitByHand(level, source), damage);
        }
        return super.hurtServer(level, source, damage);
    }

    /** The same attacker doing the same damage, but not with a projectile. */
    private static DamageSource sameHitByHand(ServerLevel level, DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker instanceof Player player) {
            return level.damageSources().playerAttack(player);
        }
        if (attacker instanceof LivingEntity living) {
            return level.damageSources().mobAttack(living);
        }
        return level.damageSources().generic();
    }
}
