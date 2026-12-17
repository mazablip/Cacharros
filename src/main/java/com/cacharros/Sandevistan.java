package com.cacharros;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import org.joml.Vector3f;

/**
 * Pechera Sandevistan: con la tecla V el servidor se congela (como /tick freeze) durante 30 segundos.
 * Solo se mueve el portador; los golpes que da se acumulan y caen todos juntos al reanudarse el tiempo.
 */
public final class Sandevistan {
    public static final int DURATION = 600;
    public static final int COOLDOWN = 20 * 120;

    public static final Holder<ArmorMaterial> MATERIAL = material();
    public static final Item CHEST = Registry.register(BuiltInRegistries.ITEM, Cacharros.id("sandevistan"),
            new SandevistanItem(new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(40))
                    .rarity(Rarity.EPIC).fireResistant()));

    private static UUID active;
    private static int remaining;
    private static boolean wasFrozen;
    private static final Map<UUID, Float> PENDING = new HashMap<>();
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.1f, 0.95f, 1f), 1.1f);
    private static final DustParticleOptions MAGENTA = new DustParticleOptions(new Vector3f(1f, 0.15f, 0.6f), 1.1f);

    private static Holder<ArmorMaterial> material() {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.HELMET, 0);
        defense.put(ArmorItem.Type.CHESTPLATE, 9);
        defense.put(ArmorItem.Type.LEGGINGS, 0);
        defense.put(ArmorItem.Type.BOOTS, 0);
        defense.put(ArmorItem.Type.BODY, 9);
        return Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, Cacharros.id("sandevistan"),
                new ArmorMaterial(defense, 20, SoundEvents.ARMOR_EQUIP_NETHERITE,
                        () -> Ingredient.of(Items.NETHERITE_INGOT),
                        List.of(new ArmorMaterial.Layer(Cacharros.id("sandevistan"))), 3f, 0.1f));
    }

    private static final class SandevistanItem extends ArmorItem {
        SandevistanItem(Properties properties) {
            super(MATERIAL, Type.CHESTPLATE, properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                    net.minecraft.world.item.TooltipFlag flag) {
            for (int i = 0; i < 3; i++) {
                lines.add(Component.translatable("set.cacharros.sandevistan." + i).withStyle(ChatFormatting.AQUA));
            }
        }
    }

    public static boolean isActive() {
        return active != null;
    }

    /** Solo para pruebas: acorta lo que queda. */
    public static void setRemaining(int ticks) {
        remaining = ticks;
    }

    static void init() {
        PayloadTypeRegistry.playC2S().register(ActivatePayload.TYPE, ActivatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SandevistanStatePayload.TYPE, SandevistanStatePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActivatePayload.TYPE, (payload, context) ->
                context.server().execute(() -> activate(context.player())));
        ServerTickEvents.END_SERVER_TICK.register(Sandevistan::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (active != null) end(server, server.getPlayerList().getPlayer(active));
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (active != null && !(entity instanceof ServerPlayer) && source.getEntity() instanceof ServerPlayer attacker
                    && attacker.getUUID().equals(active)) {
                float total = PENDING.merge(entity.getUUID(), amount, Float::sum);
                ServerLevel level = attacker.serverLevel();
                level.sendParticles(MAGENTA, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                        6, 0.3, 0.4, 0.3, 0.02);
                level.sendParticles(ParticleTypes.CRIT, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5,
                        entity.getZ(), 6, 0.3, 0.4, 0.3, 0.3);
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.AMETHYST_BLOCK_HIT,
                        SoundSource.PLAYERS, 1f, 0.7f + Math.min(1f, total / 40f));
                attacker.displayClientMessage(Component.translatable("message.cacharros.sandevistan.dano",
                        String.format("%.1f", total)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                return false;
            }
            return true;
        });
    }

    public static void activate(ServerPlayer player) {
        if (active != null) return;
        if (!player.getItemBySlot(EquipmentSlot.CHEST).is(CHEST)) return;
        if (player.getCooldowns().isOnCooldown(CHEST)) {
            player.displayClientMessage(Component.translatable("message.cacharros.sandevistan.enfriando")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        MinecraftServer server = player.getServer();
        active = player.getUUID();
        remaining = DURATION;
        PENDING.clear();
        wasFrozen = server.tickRateManager().isFrozen();
        server.tickRateManager().setFrozen(true);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, DURATION, 2, true, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, DURATION, 2, true, false, true));
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE,
                SoundSource.PLAYERS, 2f, 0.5f);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
                SoundSource.PLAYERS, 2f, 0.6f);
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1, player.getZ(), 1, 0, 0, 0, 0);
        ServerPlayNetworking.send(player, new SandevistanStatePayload(DURATION, DURATION));
    }

    private static boolean valid(ServerPlayer player) {
        return player != null && player.isAlive() && player.getItemBySlot(EquipmentSlot.CHEST).is(CHEST);
    }

    private static void tick(MinecraftServer server) {
        if (active == null) return;
        ServerPlayer player = server.getPlayerList().getPlayer(active);
        if (!valid(player) || --remaining <= 0) {
            end(server, player);
            return;
        }
        ServerLevel level = player.serverLevel();
        // Estela cian y magenta desde la columna del Sandevistan.
        double speed = player.getDeltaMovement().horizontalDistanceSqr();
        if (speed > 0.003 || remaining % 4 == 0) {
            for (int i = 0; i < 6; i++) {
                level.sendParticles(i % 2 == 0 ? CYAN : MAGENTA, player.getX(), player.getY() + 0.25 + i * 0.28,
                        player.getZ(), 1, 0.15, 0.03, 0.15, 0);
            }
            if (speed > 0.003) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.1, player.getZ(),
                        2, 0.25, 0.4, 0.25, 0.05);
            }
        }
        if (remaining <= 100 && remaining % 20 == 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_HAT.value(),
                    SoundSource.PLAYERS, 1.5f, 0.6f + (100 - remaining) / 100f);
        }
    }

    private static void end(MinecraftServer server, ServerPlayer player) {
        UUID id = active;
        active = null;
        remaining = 0;
        if (!wasFrozen) server.tickRateManager().setFrozen(false);
        Map<UUID, Float> hits = new HashMap<>(PENDING);
        PENDING.clear();
        // Todos los golpes guardados caen de golpe.
        for (Map.Entry<UUID, Float> hit : hits.entrySet()) {
            for (ServerLevel level : server.getAllLevels()) {
                Entity entity = level.getEntity(hit.getKey());
                if (entity instanceof LivingEntity target && target.isAlive()) {
                    target.invulnerableTime = 0;
                    target.hurt(player != null ? level.damageSources().playerAttack(player)
                            : level.damageSources().magic(), hit.getValue());
                    level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + target.getBbHeight() * 0.5,
                            target.getZ(), 1, 0, 0, 0, 0);
                    level.sendParticles(MAGENTA, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                            20, 0.4, 0.5, 0.4, 0.08);
                    level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_STRONG,
                            SoundSource.PLAYERS, 1f, 0.8f);
                }
                if (entity != null) break;
            }
        }
        if (player != null) {
            player.removeEffect(MobEffects.MOVEMENT_SPEED);
            player.removeEffect(MobEffects.DIG_SPEED);
            player.getCooldowns().addCooldown(CHEST, COOLDOWN);
            ServerLevel level = player.serverLevel();
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE,
                    SoundSource.PLAYERS, 2f, 0.6f);
            player.displayClientMessage(Component.translatable("message.cacharros.sandevistan.fin")
                    .withStyle(ChatFormatting.AQUA), true);
            ServerPlayNetworking.send(player, new SandevistanStatePayload(0, DURATION));
        }
    }
}
