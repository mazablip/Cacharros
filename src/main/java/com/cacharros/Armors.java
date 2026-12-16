package com.cacharros;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.ChatFormatting;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;

/** Dos conjuntos de armadura con bonificación al llevar las cuatro piezas. */
public final class Armors {
    public static final Item CHISPA = item("chispa", new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final Item ESENCIA = item("esencia", new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final Holder<ArmorMaterial> TORMENTA = material("tormenta", 3, 8, 6, 3, 18, 1.0f, 0.05f,
            SoundEvents.ARMOR_EQUIP_IRON, CHISPA);
    public static final Holder<ArmorMaterial> ESPECTRAL = material("espectral", 2, 6, 5, 2, 25, 0f, 0f,
            SoundEvents.ARMOR_EQUIP_ELYTRA, ESENCIA);

    public static final Item[] STORM = set("tormenta", TORMENTA, 33, Rarity.RARE);
    public static final Item[] GHOST = set("espectral", ESPECTRAL, 26, Rarity.EPIC);

    private static final Map<UUID, Integer> LAST_ZAP = new HashMap<>();
    private static final Set<UUID> GLIDING = new HashSet<>();

    private static Item item(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, Cacharros.id(name), item);
    }

    private static Holder<ArmorMaterial> material(String name, int helmet, int chest, int legs, int boots,
                                                  int enchant, float toughness, float knockback,
                                                  Holder<SoundEvent> sound, Item repair) {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.HELMET, helmet);
        defense.put(ArmorItem.Type.CHESTPLATE, chest);
        defense.put(ArmorItem.Type.LEGGINGS, legs);
        defense.put(ArmorItem.Type.BOOTS, boots);
        defense.put(ArmorItem.Type.BODY, chest);
        return Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, Cacharros.id(name),
                new ArmorMaterial(defense, enchant, sound, () -> Ingredient.of(repair),
                        List.of(new ArmorMaterial.Layer(Cacharros.id(name))), toughness, knockback));
    }

    private static Item[] set(String name, Holder<ArmorMaterial> material, int durability, Rarity rarity) {
        ArmorItem.Type[] types = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
        String[] parts = {"casco", "peto", "pantalones", "botas"};
        Item[] items = new Item[4];
        for (int i = 0; i < 4; i++) {
            items[i] = item(name + "_" + parts[i], new SetPiece(material, types[i], name,
                    new Item.Properties().durability(types[i].getDurability(durability)).rarity(rarity)));
        }
        return items;
    }

    /** Pieza con descripción del bonus de conjunto. */
    private static final class SetPiece extends ArmorItem {
        private final String set;

        SetPiece(Holder<ArmorMaterial> material, Type type, String set, Properties properties) {
            super(material, type, properties);
            this.set = set;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                    net.minecraft.world.item.TooltipFlag flag) {
            lines.add(Component.translatable("set.cacharros.titulo").withStyle(ChatFormatting.GOLD));
            for (int i = 0; i < 3; i++) {
                lines.add(Component.translatable("set.cacharros." + set + "." + i).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    public static int worn(LivingEntity entity, Holder<ArmorMaterial> material) {
        int count = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (entity.getItemBySlot(slot).getItem() instanceof ArmorItem armor && armor.getMaterial().equals(material)) {
                count++;
            }
        }
        return count;
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Armors::tick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player && worn(player, ESPECTRAL) == 4) {
                if (source.is(DamageTypeTags.IS_FALL)) return false;
                if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && player.getRandom().nextFloat() < 0.2f) {
                    phase(player);
                    return false;
                }
            }
            return true;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof ServerPlayer player && worn(player, TORMENTA) == 4
                    && source.getEntity() instanceof LivingEntity attacker && attacker != player) {
                discharge(player, attacker);
            }
        });
    }

    static void clear() {
        LAST_ZAP.clear();
        GLIDING.clear();
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator()) continue;
            if (worn(player, TORMENTA) == 4) storm(player);
            if (worn(player, ESPECTRAL) == 4) ghost(player);
            else GLIDING.remove(player.getUUID());
        }
    }

    private static void storm(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int t = player.tickCount;
        if (t % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, true, false, true));
            if (level.isThundering()) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0, true, false, true));
            }
        }
        if (player.isSprinting()) {
            if (t % 2 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 0.2, player.getZ(),
                        2, 0.25, 0.1, 0.25, 0.15);
            }
            if (t % 10 == 0) {
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(2.5), e -> e != player && e.isAlive()
                                && !(e instanceof Player) && !(e instanceof Chispin)
                                && !(e instanceof TamableAnimal pet && pet.isOwnedBy(player)))) {
                    zap(level, target, 3, player);
                }
            }
        }
    }

    static void zap(ServerLevel level, LivingEntity target, float damage, ServerPlayer owner) {
        target.hurt(owner == null ? level.damageSources().magic() : level.damageSources().playerAttack(owner), damage);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.5,
                target.getZ(), 12, 0.3, 0.4, 0.3, 0.3);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.PLAYERS, 0.15f, 2f);
    }

    private static void discharge(ServerPlayer player, LivingEntity attacker) {
        int last = LAST_ZAP.getOrDefault(player.getUUID(), -100);
        if (player.tickCount - last < 20) return;
        LAST_ZAP.put(player.getUUID(), player.tickCount);
        ServerLevel level = player.serverLevel();
        attacker.hurt(level.damageSources().indirectMagic(player, player), 5);
        attacker.knockback(0.9, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, attacker.getX(), attacker.getY() + 1, attacker.getZ(),
                24, 0.4, 0.6, 0.4, 0.4);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THUNDER.value(),
                SoundSource.PLAYERS, 0.4f, 1.6f);
        if (player.getRandom().nextFloat() < 0.25f) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(attacker.getX(), attacker.getY(), attacker.getZ());
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
    }

    private static void ghost(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int t = player.tickCount;
        if (t % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
        }
        UUID id = player.getUUID();
        boolean airborne = !player.onGround() && !player.isInWater() && !player.getAbilities().flying;
        if (airborne && player.isShiftKeyDown()
                && (GLIDING.contains(id) || player.getDeltaMovement().y < -0.35)) {
            GLIDING.add(id);
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, true, false, false));
            if (t % 2 == 0) {
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1, player.getZ(),
                        2, 0.3, 0.05, 0.3, 0.01);
            }
        } else {
            GLIDING.remove(id);
        }
        if (t % 8 == 0 && player.getDeltaMovement().horizontalDistanceSqr() > 0.002) {
            level.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 0.9, player.getZ(),
                    1, 0.3, 0.4, 0.3, 0.01);
        }
    }

    private static void phase(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1, player.getZ(),
                18, 0.4, 0.6, 0.4, 0.05);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(),
                8, 0.4, 0.6, 0.4, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1f, 1.5f);
        player.displayClientMessage(Component.translatable("message.cacharros.fase").withStyle(ChatFormatting.AQUA), true);
    }
}
