package io.github.basmulder03.villagesim.villager;

import io.github.basmulder03.villagesim.wardrobe.Outfit;
import io.github.basmulder03.villagesim.wardrobe.Wardrobes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
//? if >=26.1 {
/*import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?} else {
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.MobSpawnType;
//?}

/** The mod's villager, replacing the vanilla one. */
public final class VillagerEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(VillagerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FEMALE =
            SynchedEntityData.defineId(VillagerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHILD =
            SynchedEntityData.defineId(VillagerEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<String> OUTFIT =
            SynchedEntityData.defineId(VillagerEntity.class, EntityDataSerializers.STRING);

    private Outfit outfit = Outfit.NONE;
    private int actionTicksLeft;
    private VillagerAction previousAction = VillagerAction.IDLE;
    // No initializer: the data callback can run from the superclass constructor.
    private VillagerAction lastSeen;
    private int actionChangedAt;

    public VillagerEntity(EntityType<? extends VillagerEntity> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation ground) {
            ground.setCanOpenDoors(true);
        }
        setPersistenceRequired();
    }

    @Override
    @SuppressWarnings("deprecation") // deprecated for callers; overriding and calling super is the intended use
    //? if >=26.1 {
    /*public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            EntitySpawnReason reason, SpawnGroupData group) {
    *///?} else {
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            MobSpawnType reason, SpawnGroupData group) {
    //?}
        setFemale(random.nextBoolean());
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 0.75));
        goalSelector.addGoal(2, new StayPutGoal(this));
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        goalSelector.addGoal(4, new ChatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, VillagerAction.IDLE.ordinal());
        builder.define(FEMALE, false);
        builder.define(CHILD, false);
        builder.define(OUTFIT, "");
    }

    public VillagerAction action() {
        return VillagerAction.byId(entityData.get(ACTION));
    }

    public VillagerAction previousAction() {
        return previousAction;
    }

    /** Ticks since the action last changed, as seen on this side. */
    public float ticksInAction(float partialTick) {
        return tickCount - actionChangedAt + partialTick;
    }

    /** Server side. The action ends after {@code ticks} and the villager goes back to idling. */
    public void perform(VillagerAction action, int ticks) {
        actionTicksLeft = action == VillagerAction.IDLE ? 0 : ticks;
        entityData.set(ACTION, action.ordinal());
        setPose(action == VillagerAction.SLEEP ? Pose.SLEEPING : Pose.STANDING);
        if (action == VillagerAction.SLEEP || action == VillagerAction.MOURN) {
            getNavigation().stop();
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        if (OUTFIT.equals(accessor)) {
            outfit = Outfit.decode(entityData.get(OUTFIT));
        }
        if (ACTION.equals(accessor)) {
            previousAction = lastSeen == null ? VillagerAction.IDLE : lastSeen;
            lastSeen = action();
            actionChangedAt = tickCount;
        }
        super.onSyncedDataUpdated(accessor);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Villagers from eggs, commands or older saves have no clothes yet.
        if (!level().isClientSide() && entityData.get(OUTFIT).isEmpty() && tickCount % 20 == 1) {
            dress(Wardrobes.DEFAULT);
        }
        if (!level().isClientSide() && actionTicksLeft > 0 && --actionTicksLeft == 0) {
            perform(VillagerAction.IDLE, 0);
        }
    }

    public Outfit outfit() {
        return outfit;
    }

    public void setOutfit(Outfit worn) {
        entityData.set(OUTFIT, worn.encode());
        outfit = worn;
    }

    /** Server side: picks new clothes from a theme's wardrobe. */
    public void dress(String theme) {
        setOutfit(Wardrobes.get(theme).pick(isFemale(), new java.util.Random(random.nextLong())));
    }

    public boolean isFemale() {
        return entityData.get(FEMALE);
    }

    public void setFemale(boolean female) {
        entityData.set(FEMALE, female);
    }

    @Override
    public boolean isBaby() {
        return entityData.get(CHILD);
    }

    public void setChild(boolean child) {
        entityData.set(CHILD, child);
        refreshDimensions();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (action() == VillagerAction.SLEEP) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide()) {
            getLookControl().setLookAt(player);
            perform(VillagerAction.TALK, 60);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    /** Talking to a villager: turns both to each other for a while. */
    void chatWith(LivingEntity other, int ticks) {
        getNavigation().stop();
        getLookControl().setLookAt(other);
        perform(VillagerAction.TALK, ticks);
    }

    //? if >=26.1 {
    /*@Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("female", isFemale());
        output.putBoolean("child", isBaby());
        output.putString("outfit", outfit.encode());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setFemale(input.getBooleanOr("female", false));
        setChild(input.getBooleanOr("child", false));
        setOutfit(Outfit.decode(input.getStringOr("outfit", "")));
    }
    *///?} else {
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("female", isFemale());
        tag.putBoolean("child", isBaby());
        tag.putString("outfit", outfit.encode());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFemale(tag.getBoolean("female"));
        setChild(tag.getBoolean("child"));
        setOutfit(Outfit.decode(tag.getString("outfit")));
    }
    //?}
}
