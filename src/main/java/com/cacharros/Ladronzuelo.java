package com.cacharros;

import java.util.EnumSet;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Te roba lo que llevas en la mano y huye. Un golpe le hace soltarlo. */
public class Ladronzuelo extends PathfinderMob {
    private int cooldown;

    public Ladronzuelo(EntityType<? extends Ladronzuelo> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    public boolean hasLoot() {
        return !getMainHandItem().isEmpty();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 16, 1.0, 1.25) {
            @Override
            public boolean canUse() {
                return hasLoot() && super.canUse();
            }
        });
        goalSelector.addGoal(2, new StealGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (cooldown > 0) cooldown--;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Se suelta antes de aplicar el daño para que un golpe mortal no lo duplique.
        if (!level().isClientSide && hasLoot() && source.getEntity() instanceof Player) {
            spawnAtLocation(getMainHandItem().copy());
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            cooldown = 100;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VINDICATOR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.7f + random.nextFloat() * 0.2f;
    }

    private void steal(Player player) {
        ItemStack loot = player.getMainHandItem().copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        setItemSlot(EquipmentSlot.MAINHAND, loot);
        setGuaranteedDrop(EquipmentSlot.MAINHAND); // si muere, lo devuelve siempre
        setPersistenceRequired(); // no desaparece con tu objeto
        playSound(SoundEvents.ITEM_PICKUP, 1f, 0.6f);
        playSound(SoundEvents.WITCH_CELEBRATE, 1f, 1.8f);
        player.displayClientMessage(Component.translatable("message.cacharros.robado", loot.getHoverName())
                .withStyle(ChatFormatting.GOLD), true);
    }

    private final class StealGoal extends Goal {
        private Player victim;

        StealGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean valid(Player player) {
            return player != null && player.isAlive() && !player.isCreative() && !player.isSpectator()
                    && !player.getMainHandItem().isEmpty() && distanceToSqr(player) < 256;
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0 || hasLoot()) return false;
            victim = level().getNearestPlayer(Ladronzuelo.this, 16);
            return valid(victim) && hasLineOfSight(victim);
        }

        @Override
        public boolean canContinueToUse() {
            return cooldown == 0 && !hasLoot() && valid(victim);
        }

        @Override
        public void start() {
            setAggressive(true); // el cliente lo ve y anima el acecho
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(victim, 30, 30);
            getNavigation().moveTo(victim, 1.1);
            if (distanceToSqr(victim) < 2.6) steal(victim);
        }

        @Override
        public void stop() {
            getNavigation().stop();
            setAggressive(false);
        }
    }
}
