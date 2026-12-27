package com.voley;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Huevo de ave en el aire. Al romperse, con las mismas probabilidades que el de gallina: una de cada ocho veces sale
 * una cría y, de esas, una de cada treinta y dos salen cuatro. La especie la da el objeto.
 */
public class BirdEgg extends ThrowableItemProjectile {
    public BirdEgg(EntityType<? extends BirdEgg> type, Level level) {
        super(type, level);
    }

    public BirdEgg(Level level, LivingEntity owner) {
        super(Voley.BIRD_EGG, owner, level);
    }

    public BirdEgg(Level level, double x, double y, double z) {
        super(Voley.BIRD_EGG, x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Voley.SPARROW_LAID_EGG;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id != 3) {
            super.handleEntityEvent(id);
            return;
        }
        for (int i = 0; i < 8; i++) {
            level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(),
                    (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        result.getEntity().hurt(damageSources().thrown(this, getOwner()), 0f);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide) return;
        if (random.nextInt(8) == 0) hatch(random.nextInt(32) == 0 ? 4 : 1);
        level().broadcastEntityEvent(this, (byte) 3);
        discard();
    }

    /** Saca crías donde está el huevo. */
    public void hatch(int count) {
        if (!(getItem().getItem() instanceof BirdEggItem egg)) return;
        for (int i = 0; i < count; i++) {
            FlyingBird chick = egg.bird().create(level());
            if (chick == null) return;
            chick.moveTo(getX(), getY(), getZ(), getYRot(), 0);
            chick.hatch((ServerLevel) level());
            level().addFreshEntity(chick);
        }
    }
}
