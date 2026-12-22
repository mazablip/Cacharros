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
public class Pegasus extends Horse {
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
    /** Estamina actual en tics, copiada de flightLeft para que el cliente pueda dibujar la barra. */
    /** Forma de las alas (0 plumas; el resto solo se consigue con el editor de genes del creativo). */
    private static final EntityDataAccessor<Integer> WING_TYPE = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    /** Truco en curso (0 ninguno) y tics que le quedan; los usa el cliente para animar y empujar. */
    private static final EntityDataAccessor<Integer> TRICK = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRICK_LEFT = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STAMINA_NOW = SynchedEntityData.defineId(Pegasus.class, EntityDataSerializers.INT);

    /** Probabilidad de que un caballo salvaje al cargarse sea sustituido por un pegaso. */
    public static final double REPLACE_CHANCE = 0.002;
    /** Carga mínima del salto (0-100): la barra llena (parte naranja) despega; menos da un salto normal. */
    public static final int TAKEOFF_POWER = 88;

    private boolean genesRolled;
    private boolean forced;
    /** Estamina de vuelo en tics: baja al volar (cuatro veces más rápido al correr) y se recupera en el suelo. */
    private int flightLeft = -1;
    private int flyTicks;
    private int trickCooldown;
    private float wing;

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
                .define(WING_TYPE, 0).define(TRICK, 0).define(TRICK_LEFT, 0);
    }

    // ---- genes ----

    public int wingType() {
        return entityData.get(WING_TYPE);
    }

    public void setWingType(int type) {
        genesRolled = true;
        entityData.set(WING_TYPE, Mth.clamp(type, 0, WingStyle.ALL.length - 1));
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

    public int trickKind() {
        return entityData.get(TRICK);
    }

    public int trickLeft() {
        return entityData.get(TRICK_LEFT);
    }

    /** Estamina que cuesta un truco. */
    public int trickCost() {
        return Math.max(30, maxFlight() / 10);
    }

    /**
     * Empieza un truco en vuelo (kind: ver {@link PegasusTricks}). Hace falta jinete (salvo en vuelos forzados de prueba),
     * que no haya otro truco ni espera, y estamina para pagarlo.
     */
    public boolean startTrick(int kind) {
        if (level().isClientSide || !isFlying() || kind < PegasusTricks.ROLL_LEFT || kind > PegasusTricks.SPIN) return false;
        if (trickKind() != 0 || trickCooldown > 0) return false;
        if (!forced) {
            if (!(getControllingPassenger() instanceof Player) || flightLeft <= trickCost()) return false;
            flightLeft -= trickCost();
            entityData.set(STAMINA_NOW, Math.max(flightLeft, 0));
        }
        entityData.set(TRICK, kind);
        entityData.set(TRICK_LEFT, PegasusTricks.LENGTH);
        playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.9f, 1.8f);
        playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.5f, 1.3f);
        return true;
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
        entityData.set(TRICK, 0);
        entityData.set(TRICK_LEFT, 0);
        trickCooldown = 0;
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
            if (power >= 20 && flightLeft > 0 && sprintLeft() == 0) entityData.set(SPRINT, 10 + power * 30 / 100);
            return;
        }
        if (power >= TAKEOFF_POWER && startFlight()) return;
        super.handleStartJump(power);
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
        return net.minecraft.world.entity.animal.horse.Markings.byId(color(PegasusGenes.MARKINGS));
    }

    /** Parte horizontal del vuelo: velocidad deseada según mirada y teclas, suavizada hacia la actual. */
    public static Vec3 flightVelocity(Vec3 current, Vec3 look, float forward, float strafe, double speed, int flyAge) {
        Vec3 target = look.scale(forward * speed);
        if (strafe != 0) {
            Vec3 side = new Vec3(look.z, 0, -look.x).normalize().scale(strafe * speed * 0.6);
            target = target.add(side);
        }
        if (flyAge < 15) target = new Vec3(target.x, Math.max(target.y, 0.35 * (1 - flyAge / 15.0)), target.z);
        if (forward == 0 && strafe == 0 && flyAge >= 15) target = new Vec3(0, Math.sin(flyAge * 0.1) * 0.01, 0);
        return current.lerp(target, 0.12);
    }

    @Override
    public void travel(Vec3 input) {
        if (isFlying() && getControllingPassenger() instanceof Player rider) {
            if (isControlledByLocalInstance()) {
                setYRot(rider.getYRot());
                yRotO = getYRot();
                setXRot(Mth.clamp(rider.getXRot() * 0.5f, -30, 30));
                yBodyRot = getYRot();
                yHeadRot = yBodyRot;
                Vec3 velocity = flightVelocity(getDeltaMovement(), rider.getLookAngle(), rider.zza,
                        rider.xxa, PegasusGenes.flightSpeed(stat(PegasusGenes.FLIGHT)) * (sprintLeft() > 0 ? 1.8 : 1.0), flyTicks);
                setDeltaMovement(velocity);
                // El empujón del truco se suma al movimiento de este tic sin quedarse en la velocidad.
                Vec3 dash = PegasusTricks.dash(trickKind(), trickLeft(), rider.getLookAngle());
                move(net.minecraft.world.entity.MoverType.SELF, velocity.add(dash));
                flyTicks++;
                calculateEntityAnimation(false);
            }
            return;
        }
        super.travel(input);
    }

    /** Apertura de las alas (0 plegadas, 1 abiertas), para el modelo. */
    public float wingSpread() {
        return wing;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!isFlying()) flyTicks = 0;
        float target = isFlying() ? 1f : (!onGround() && getDeltaMovement().y < -0.3 ? 0.6f : 0f);
        wing += (target - wing) * 0.2f;
        if (level().isClientSide) {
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
        if (trickCooldown > 0) trickCooldown--;
        int trick = trickLeft();
        if (trickKind() != 0) {
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.9, getZ(), 3, 0.45, 0.3, 0.45, 0.04);
                server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.9, getZ(), 2, 0.4, 0.2, 0.4, 0.02);
            }
            entityData.set(TRICK_LEFT, trick - 1);
            if (trick <= 1) {
                entityData.set(TRICK, 0);
                trickCooldown = PegasusTricks.COOLDOWN;
            }
        }
        if (forced) return;
        flyTicks++;
        int sprint = sprintLeft();
        flightLeft -= sprint > 0 ? 4 : 1;
        if (sprint > 0) entityData.set(SPRINT, sprint - 1);
        Entity rider = getControllingPassenger();
        if (entityData.get(STAMINA_NOW) != flightLeft) entityData.set(STAMINA_NOW, Math.max(flightLeft, 0));
        boolean landed = flyTicks > 15 && groundWithin(0.2);
        if (!(rider instanceof Player) || flightLeft <= 0 || landed) endFlight();
    }

    @Override
    public boolean isNoGravity() {
        return super.isNoGravity() || isFlying();
    }
}
