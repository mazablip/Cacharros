package com.voley;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * Pegaso: un caballo con alas. Se doma con zanahorias doradas, se ensilla, se monta y vuela.
 * Lleva genes (cuatro colores y cuatro estadísticas de 0 a 15) que heredan sus crías.
 */
public class Pegasus extends Horse implements TiltedMount {
    private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MANE = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WINGS = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MARKINGS = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> S_SPEED = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> S_JUMP = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> S_FLIGHT = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> S_STAMINA = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SPRINT = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    /** Forma de las alas (0 plumas; el resto solo se consigue con el editor de genes del creativo). */
    private static final EntityDataAccessor<Integer> WING_TYPE = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    /** Estamina actual en tics, copiada de flightLeft para que el cliente pueda dibujar la barra. */
    private static final EntityDataAccessor<Integer> STAMINA_NOW = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);

    /** Probabilidad de que un caballo salvaje al cargarse sea sustituido por un pegaso. */
    public static final double REPLACE_CHANCE = 0.002;
    /** Carga mínima del salto (0-100): la barra llena (parte naranja) despega; menos da un salto normal. */
    public static final int TAKEOFF_POWER = 88;
    /** Apertura de las alas en reposo en el suelo: un poco sacadas, no pegadas al cuerpo. */
    public static final float REST_SPREAD = 0.5f;

    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BREATHING = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.BOOLEAN);
    private static final double BREATH_RANGE = 13;
    private int breathTicks;

    private boolean genesRolled;
    private boolean forced;
    /** Estamina de vuelo en tics: baja al volar (cuatro veces más rápido al correr) y se recupera en el suelo. */
    private int flightLeft = -1;
    private int flyTicks;
    private float smoothPitch;
    private float flightYaw;
    private boolean boosting;
    private boolean flightYawSet;
    private float bank;
    private float bankO;
    private float tilt;
    private float tiltO;
    private float boost;
    private float boostO;
    private float wing = REST_SPREAD;

    public Pegasus(EntityType<? extends Horse> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return AbstractHorse.createBaseHorseAttributes();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COAT, 0).define(MANE, 0).define(WINGS, 0).define(MARKINGS, 0)
                .define(S_SPEED, 7).define(S_JUMP, 7).define(S_FLIGHT, 7).define(S_STAMINA, 7).define(FLYING, false).define(SPRINT, 0).define(STAMINA_NOW, -1)
                .define(WING_TYPE, 0).define(SKIN, 0).define(BREATHING, false);
    }

    // ---- genes ----

    public int wingType() {
        return entityData.get(WING_TYPE);
    }

    public void setWingType(int type) {
        genesRolled = true;
        entityData.set(WING_TYPE, Mth.clamp(type, 0, WingStyle.ALL.length - 1));
    }

    public int skin() {
        return entityData.get(SKIN);
    }

    public void setSkin(int skin) {
        genesRolled = true;
        entityData.set(SKIN, Mth.clamp(skin, 0, PegasusGenes.SKIN_COUNT - 1));
    }

    // ---- aliento de los aspectos especiales ----

    /** El jinete pide fuego (lo repite mientras mantiene la tecla). */
    public void breathe(Player rider) {
        if (skin() == PegasusGenes.SKIN_NONE || getControllingPassenger() != rider) return;
        if (breathTicks == 0) playSound(skin() == PegasusGenes.SKIN_FIRE ? SoundEvents.BLAZE_SHOOT : SoundEvents.SOUL_ESCAPE.value(), 2f, 0.7f);
        breathTicks = 5;
        entityData.set(BREATHING, true);
    }

    public boolean breathing() {
        return entityData.get(BREATHING);
    }

    /** Boca y dirección del chorro, hacia donde apunta la mira del jinete (sin girar el cuello hacia atrás). */
    private Vec3[] breath() {
        if (!(getControllingPassenger() instanceof Player rider)) return null;
        float yaw = yBodyRot + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - yBodyRot), -70, 70);
        Vec3 mouth = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.6)).add(0, 1.9, 0);
        Vec3 aim = rider.getEyePosition().add(Vec3.directionFromRotation(Mth.clamp(rider.getXRot(), -60, 60), yaw).scale(14));
        return new Vec3[] {mouth, aim.subtract(mouth).normalize()};
    }

    private void breathTick() {
        if (breathTicks <= 0) return;
        breathTicks--;
        Vec3[] jet = breath();
        if (jet == null || skin() == PegasusGenes.SKIN_NONE || breathTicks == 0) {
            breathTicks = 0;
            entityData.set(BREATHING, false);
            return;
        }
        LivingEntity rider = getControllingPassenger();
        boolean fire = skin() == PegasusGenes.SKIN_FIRE;
        PhoenixFire.blast(this, rider, jet[0], jet[1], BREATH_RANGE, 3f, fire, target -> {
            if (fire) {
                target.igniteForSeconds(6);
            } else {
                // El aliento de alma no quema: marchita y frena.
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 80, 1));
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            }
        });
        if (tickCount % 8 == 0) {
            playSound(fire ? SoundEvents.FIRECHARGE_USE : SoundEvents.SOUL_ESCAPE.value(), 1.2f, 0.6f + random.nextFloat() * 0.2f);
        }
    }

    /** En el cliente: el chorro y las ascuas que desprende el cuerpo. */
    private void skinParticles() {
        int skin = skin();
        if (skin == PegasusGenes.SKIN_NONE || isInvisible()) return;
        Vec3 own = new Vec3(getX() - xo, getY() - yo, getZ() - zo);
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
        Vec3 side = new Vec3(ahead.z, 0, -ahead.x);
        if (random.nextInt(2) == 0) {
            // Crin, lomo y cascos.
            double along = random.nextDouble() * 2 - 1;
            boolean hoof = random.nextBoolean();
            Vec3 at = position().add(ahead.scale(along * 0.8)).add(side.scale(random.nextGaussian() * 0.2))
                    .add(0, hoof ? 0.1 : 1.45 + Math.max(0, along) * 0.6, 0);
            PhoenixControls.jet.spawn(skin, at, own.add(0, 0.02, 0), 0.7f);
        }
        Vec3[] jet = breathing() ? breath() : null;
        if (jet == null) return;
        for (int i = 0; i < 12; i++) {
            Vec3 way = jet[1].scale(0.5 + random.nextDouble() * 0.6)
                    .add(random.nextGaussian() * 0.06, random.nextGaussian() * 0.06, random.nextGaussian() * 0.06);
            PhoenixControls.jet.spawn(skin, jet[0].add(jet[1].scale(random.nextDouble() * 0.6)), way.add(own),
                    1.5f + random.nextFloat() * 2f);
        }
    }

    public int color(int part) {
        return switch (part) {
            case PegasusGenes.COAT -> entityData.get(COAT);
            case PegasusGenes.MANE -> entityData.get(MANE);
            case PegasusGenes.WINGS -> entityData.get(WINGS);
            default -> entityData.get(MARKINGS);
        };
    }

    public void setColor(int part, int index) {
        genesRolled = true;
        int value = Math.floorMod(index, PegasusGenes.range(part));
        switch (part) {
            case PegasusGenes.COAT -> entityData.set(COAT, value);
            case PegasusGenes.MANE -> entityData.set(MANE, value);
            case PegasusGenes.WINGS -> entityData.set(WINGS, value);
            default -> entityData.set(MARKINGS, value);
        }
    }

    public int stat(int which) {
        return switch (which) {
            case PegasusGenes.SPEED -> entityData.get(S_SPEED);
            case PegasusGenes.JUMP -> entityData.get(S_JUMP);
            case PegasusGenes.FLIGHT -> entityData.get(S_FLIGHT);
            default -> entityData.get(S_STAMINA);
        };
    }

    public void setStat(int which, int value) {
        genesRolled = true;
        int v = PegasusGenes.clampStat(value);
        switch (which) {
            case PegasusGenes.SPEED -> entityData.set(S_SPEED, v);
            case PegasusGenes.JUMP -> entityData.set(S_JUMP, v);
            case PegasusGenes.FLIGHT -> entityData.set(S_FLIGHT, v);
            default -> entityData.set(S_STAMINA, v);
        }
        applyStats();
    }

    /** Pasa velocidad y salto a los atributos que usa el caballo. */
    public void applyStats() {
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(PegasusGenes.moveSpeed(stat(PegasusGenes.SPEED)));
        var jump = getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) jump.setBaseValue(PegasusGenes.jumpStrength(stat(PegasusGenes.JUMP)));
    }

    /** Toma los colores y las marcas del caballo; las alas, del color del cuerpo o de uno al azar. */
    public void takeColorsOf(net.minecraft.world.entity.animal.horse.Horse horse) {
        int variant = horse.getVariant().getId();
        setColor(PegasusGenes.COAT, PegasusGenes.horseCoat(variant));
        setColor(PegasusGenes.MANE, PegasusGenes.horseMane(variant));
        setColor(PegasusGenes.MARKINGS, horse.getMarkings().getId());
        setColor(PegasusGenes.WINGS, PegasusGenes.ritualWings(random, PegasusGenes.horseCoat(variant)));
    }

    /** Sortea los genes de un pegaso salvaje (una sola vez). */
    public void rollGenes() {
        if (genesRolled) return;
        genesRolled = true;
        int[] colors = PegasusGenes.rollColors(random);
        for (int i = 0; i < 4; i++) setColor(i, colors[i]);
        for (int i = 0; i < 4; i++) entityData.set(statAccessor(i), PegasusGenes.rollStat(random));
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(18 + random.nextInt(13));
        setHealth(getMaxHealth());
        applyStats();
    }

    private static EntityDataAccessor<Integer> statAccessor(int which) {
        return switch (which) {
            case PegasusGenes.SPEED -> S_SPEED;
            case PegasusGenes.JUMP -> S_JUMP;
            case PegasusGenes.FLIGHT -> S_FLIGHT;
            default -> S_STAMINA;
        };
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        rollGenes();
        return result;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("GenesRolled", genesRolled);
        tag.putInt("Coat", color(PegasusGenes.COAT));
        tag.putInt("Mane", color(PegasusGenes.MANE));
        tag.putInt("Wings", color(PegasusGenes.WINGS));
        tag.putInt("Markings", color(PegasusGenes.MARKINGS));
        tag.putInt("StatSpeed", stat(PegasusGenes.SPEED));
        tag.putInt("StatJump", stat(PegasusGenes.JUMP));
        tag.putInt("StatFlight", stat(PegasusGenes.FLIGHT));
        tag.putInt("StatStamina", stat(PegasusGenes.STAMINA));
        tag.putInt("WingType", wingType());
        tag.putInt("Skin", skin());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        genesRolled = tag.getBoolean("GenesRolled");
        if (!genesRolled) return;
        setColor(PegasusGenes.COAT, tag.getInt("Coat"));
        setColor(PegasusGenes.MANE, tag.getInt("Mane"));
        setColor(PegasusGenes.WINGS, tag.getInt("Wings"));
        setColor(PegasusGenes.MARKINGS, tag.getInt("Markings"));
        entityData.set(S_SPEED, PegasusGenes.clampStat(tag.getInt("StatSpeed")));
        entityData.set(S_JUMP, PegasusGenes.clampStat(tag.getInt("StatJump")));
        entityData.set(S_FLIGHT, PegasusGenes.clampStat(tag.getInt("StatFlight")));
        entityData.set(S_STAMINA, PegasusGenes.clampStat(tag.getInt("StatStamina")));
        entityData.set(WING_TYPE, Mth.clamp(tag.getInt("WingType"), 0, WingStyle.ALL.length - 1));
        entityData.set(SKIN, Mth.clamp(tag.getInt("Skin"), 0, PegasusGenes.SKIN_COUNT - 1));
        applyStats();
    }

    // ---- crianza y doma ----

    @Override
    public boolean canMate(Animal other) {
        return other != this && other instanceof Pegasus pegasus && canParent() && pegasus.canParent();
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        Pegasus baby = Voley.PEGASUS.create(level);
        if (baby == null) return null;
        Pegasus other = partner instanceof Pegasus p ? p : this;
        baby.genesRolled = true;
        for (int i = 0; i < 4; i++) {
            baby.setColor(i, PegasusGenes.inheritColor(random, i, color(i), other.color(i)));
            baby.entityData.set(statAccessor(i), PegasusGenes.inheritStat(random, stat(i), other.stat(i)));
        }
        var health = baby.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(Mth.clamp((getMaxHealth() + other.getMaxHealth()) / 2f + random.nextInt(5) - 2, 15, 30));
        baby.setHealth(baby.getMaxHealth());
        baby.applyStats();
        return baby;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // La Caja de Pandora abre su ficha: ni se monta ni se enfada el caballo.
        if (stack.is(Voley.PANDORA_BOX)) return InteractionResult.PASS;
        if (stack.is(Items.GOLDEN_CARROT) && !isBaby()) {
            if (isTamed()) {
                if (getHealth() >= getMaxHealth()) return InteractionResult.PASS;
                if (!level().isClientSide) {
                    heal(6);
                    stack.consume(1, player);
                    gameEvent(net.minecraft.world.level.gameevent.GameEvent.EAT);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (!level().isClientSide) {
                setTamed(true);
                setOwnerUUID(player.getUUID());
                stack.consume(1, player);
                level().broadcastEntityEvent(this, (byte) 7);
                if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                    net.minecraft.advancements.CriteriaTriggers.TAME_ANIMAL.trigger(sp, this);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    // ---- vuelo ----

    public boolean isFlying() {
        return entityData.get(FLYING);
    }

    public int flightLeft() {
        return flightLeft;
    }

    /** Estamina actual para el cliente (o el máximo mientras el servidor aún no la ha fijado). */
    public int staminaNow() {
        int now = entityData.get(STAMINA_NOW);
        return now < 0 ? maxFlight() : Math.min(now, maxFlight());
    }

    public int sprintLeft() {
        return entityData.get(SPRINT);
    }

    public int maxFlight() {
        return PegasusGenes.flightTicks(stat(PegasusGenes.STAMINA));
    }

    /** ¿Hay suelo a menos de la distancia dada bajo el pegaso? */
    private boolean groundWithin(double distance) {
        return onGround() || !level().noCollision(this, getBoundingBox().move(0, -distance, 0));
    }

    /** Despega si está en el suelo, ensillado, con jinete y con estamina suficiente. */
    public boolean startFlight() {
        if (isFlying() || !isTamed() || !isSaddled() || !(getControllingPassenger() instanceof Player)) return false;
        if (!groundWithin(1.2)) return false;
        if (flightLeft < 0) flightLeft = maxFlight();
        if (flightLeft < maxFlight() / 5) return false;
        entityData.set(FLYING, true);
        entityData.set(SPRINT, 0);
        flyTicks = 0;
        smoothPitch = 0;
        setNoGravity(true);
        playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.6f, 1.4f);
        return true;
    }

    /** Vuelo sin jinete (para pruebas y capturas): mantiene las alas abiertas y el pegaso en el aire. */
    public void forceFlight(boolean on) {
        forced = on;
        entityData.set(FLYING, on);
    }

    public void endFlight() {
        forced = false;
        entityData.set(FLYING, false);
        entityData.set(SPRINT, 0);
        setNoGravity(false);
        flyTicks = 0;
    }

    /**
     * El servidor recibe esto al soltar la barra de salto del jinete (con la carga de 0 a 100).
     * En el suelo y con la barra llena despega; en el aire carga una carrera que gasta estamina.
     */
    @Override
    public void handleStartJump(int power) {
        if (isFlying()) {
            if (power >= 20 && flightLeft > 0 && sprintLeft() == 0) {
                entityData.set(SPRINT, 10 + power * 30 / 100);
                playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.2f, 0.9f);
                playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.0f, 1.7f);
            }
            return;
        }
        if (power >= TAKEOFF_POWER && startFlight()) return;
        // Salta sin encabritarse: encabritado, los cuartos traseros se hundían en el escalón y el jinete se adelantaba.
        playJumpSound();
    }

    /** Lo llama el cliente del jinete al soltar el salto: en vuelo no hace el salto normal del caballo. */
    @Override
    public void onPlayerJump(int power) {
        if (isFlying()) return;
        super.onPlayerJump(power);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    /** Las marcas (calcetines, manchas...) las dan los genes y las dibuja la capa de marcas del caballo. */
    @Override
    public net.minecraft.world.entity.animal.horse.Markings getMarkings() {
        return skin() != PegasusGenes.SKIN_NONE ? net.minecraft.world.entity.animal.horse.Markings.NONE
                : net.minecraft.world.entity.animal.horse.Markings.byId(color(PegasusGenes.MARKINGS));
    }

    /** Multiplicador de velocidad durante el acelerón y bajada (bloques/tic) al planear sin jinete. */
    public static final double BOOST_SPEED = 2.6;
    private static final double DESCENT = 0.12;

    /** Parte horizontal del vuelo: velocidad deseada según mirada y teclas, suavizada hacia la actual. */
    public static Vec3 flightVelocity(Vec3 current, Vec3 look, float forward, float strafe, double speed, int flyAge) {
        Vec3 target = look.scale(forward * speed);
        if (strafe != 0) {
            Vec3 side = new Vec3(look.z, 0, -look.x).normalize().scale(strafe * speed * 0.6);
            target = target.add(side);
        }
        if (flyAge < 15) target = new Vec3(target.x, Math.max(target.y, 0.35 * (1 - flyAge / 15.0)), target.z);
        if (forward == 0 && strafe == 0 && flyAge >= 15) target = new Vec3(0, Math.sin(flyAge * 0.1) * 0.01, 0);
        // Se acelera con suavidad y se frena más despacio todavía.
        return current.lerp(target, target.lengthSqr() > current.lengthSqr() ? 0.07 : 0.05);
    }

    /** Giro máximo del cuerpo por tic en vuelo y cambio máximo de cabeceo: el pegaso sigue la mirada con retardo. */
    private static final float YAW_RATE = 7f;
    private static final float PITCH_RATE = 4f;

    @Override
    public void travel(Vec3 input) {
        if (isFlying()) {
            if (getControllingPassenger() instanceof Player rider && isControlledByLocalInstance()) {
                // El caballo ya vino orientado como el jinete (lo hace el propio juego al montar), así que el rumbo
                // suave se lleva aparte y se impone aquí.
                if (!flightYawSet) {
                    flightYaw = getYRot();
                    smoothPitch = 0;
                    flightYawSet = true;
                }
                flightYaw += Mth.clamp(Mth.wrapDegrees(rider.getYRot() - flightYaw), -YAW_RATE, YAW_RATE);
                setYRot(flightYaw);
                smoothPitch += Mth.clamp(rider.getXRot() - smoothPitch, -PITCH_RATE, PITCH_RATE);
                setXRot(Mth.clamp(smoothPitch * 0.5f, -30, 30));
                yBodyRot = getYRot();
                yHeadRot = yBodyRot;
                // Rumbo del propio pegaso (no el de la cámara), así las curvas son suaves.
                Vec3 heading = Vec3.directionFromRotation(smoothPitch, getYRot());
                double speed = PegasusGenes.flightSpeed(stat(PegasusGenes.FLIGHT));
                Vec3 velocity;
                if (sprintLeft() > 0) {
                    // Acelerón: empujón de golpe hacia delante (aunque no se pulse nada) y velocidad sostenida.
                    Vec3 rush = heading.scale(speed * BOOST_SPEED);
                    velocity = boosting ? getDeltaMovement().lerp(rush, 0.3) : rush;
                    boosting = true;
                } else {
                    boosting = false;
                    velocity = flightVelocity(getDeltaMovement(), heading, rider.zza, rider.xxa, speed, flyTicks);
                }
                setDeltaMovement(velocity);
                move(net.minecraft.world.entity.MoverType.SELF, velocity);
                flyTicks++;
            } else if (!forced && !level().isClientSide && !(getControllingPassenger() instanceof Player)) {
                // Sin jinete: aletea y baja despacio hasta el suelo.
                Vec3 v = getDeltaMovement();
                setDeltaMovement(v.x * 0.92, Mth.lerp(0.2, v.y, -DESCENT), v.z * 0.92);
                move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            }
            // En el aire las patas no andan: la animación de paso se apaga en todos los clientes.
            walkAnimation.update(0f, 0.4f);
            return;
        }
        super.travel(input);
    }

    /** Inclinación (grados, positiva = hacia la derecha) para dibujar el giro. */
    public float bank(float partialTick) {
        return Mth.lerp(partialTick, bankO, bank);
    }

    @Override
    public float pivot() {
        return PegasusSeat.PIVOT;
    }

    /** Cabeceo del cuerpo en grados (positivo = morro arriba). */
    public float tilt(float partialTick) {
        return Mth.lerp(partialTick, tiltO, tilt);
    }

    /** Intensidad del acelerón (0 a 1), suavizada. */
    public float boost(float partialTick) {
        return Mth.lerp(partialTick, boostO, boost);
    }

    /** Apertura de las alas (0 plegadas, 1 abiertas), para el modelo. */
    public float wingSpread() {
        return wing;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) skinParticles();
        else breathTick();
        if (!isFlying()) {
            flyTicks = 0;
            flightYawSet = false;
        }
        float target = isFlying() ? 1f : (!onGround() && getDeltaMovement().y < -0.3 ? 0.6f : REST_SPREAD);
        wing += (target - wing) * 0.2f;
        if (level().isClientSide) {
            // Alabeo al girar en vuelo: el cuerpo se inclina hacia la curva.
            bankO = bank;
            float turn = Mth.wrapDegrees(getYRot() - yRotO);
            bank += ((isFlying() ? Mth.clamp(turn * 3f, -26f, 26f) : 0f) - bank) * 0.15f;
            tiltO = tilt;
            // Pegado al suelo casi no cabecea: inclinado, los cuartos traseros se meterían en la tierra.
            float room = isFlying() && groundWithin(1.2) ? 0.25f : 1f;
            tilt += ((isFlying() ? Mth.clamp(-getXRot(), -25f, 25f) * room : 0f) - tilt) * 0.2f;
            boostO = boost;
            boolean rushing = isFlying() && sprintLeft() > 0;
            boost += ((rushing ? 1f : 0f) - boost) * 0.35f;
            if (rushing) {
                // Estela: chispas y nubes a los lados y detrás.
                Vec3 back = Vec3.directionFromRotation(0, yBodyRot).scale(-1);
                Vec3 side = new Vec3(back.z, 0, -back.x);
                for (int i = -1; i <= 1; i += 2) {
                    Vec3 at = position().add(side.scale(i * 1.4)).add(back.scale(0.6)).add(0, 1.3, 0);
                    level().addParticle(ParticleTypes.FIREWORK, at.x, at.y, at.z, back.x * 0.15, 0, back.z * 0.15);
                    level().addParticle(ParticleTypes.CLOUD, at.x, at.y - 0.3, at.z, back.x * 0.3, 0, back.z * 0.3);
                }
            }
            if (isFlying() && tickCount % 6 == 0) {
                level().addParticle(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 0, -0.02, 0);
            }
            return;
        }
        if (!genesRolled) rollGenes();
        if (flightLeft < 0) flightLeft = maxFlight();
        if (!isFlying()) {
            flyTicks = 0;
            if (flightLeft < maxFlight() && onGround()) flightLeft = Math.min(maxFlight(), flightLeft + 3);
            if (entityData.get(STAMINA_NOW) != flightLeft) entityData.set(STAMINA_NOW, flightLeft);
            return;
        }
        if (forced) return;
        Entity rider = getControllingPassenger();
        if (!(rider instanceof Player)) {
            // Planeando sin jinete: no gasta estamina y deja de volar al tocar suelo o agua.
            fallDistance = 0;
            if (entityData.get(SPRINT) != 0) entityData.set(SPRINT, 0);
            if (groundWithin(0.2) || isInWater()) endFlight();
            return;
        }
        flyTicks++;
        int sprint = sprintLeft();
        flightLeft -= sprint > 0 ? 4 : 1;
        if (sprint > 0) entityData.set(SPRINT, sprint - 1);
        if (entityData.get(STAMINA_NOW) != flightLeft) entityData.set(STAMINA_NOW, Math.max(flightLeft, 0));
        boolean landed = flyTicks > 15 && groundWithin(0.2);
        if (flightLeft <= 0 || landed) endFlight();
    }

    @Override
    public boolean isNoGravity() {
        return super.isNoGravity() || isFlying();
    }
}
