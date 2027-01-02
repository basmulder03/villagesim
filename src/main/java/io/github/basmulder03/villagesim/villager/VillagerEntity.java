package io.github.basmulder03.villagesim.villager;

import io.github.basmulder03.villagesim.command.VillageSimCommand;
import io.github.basmulder03.villagesim.config.ServerConfig;
import io.github.basmulder03.villagesim.life.Deaths;
import io.github.basmulder03.villagesim.life.Names;
import io.github.basmulder03.villagesim.village.History;
import io.github.basmulder03.villagesim.item.ProfessionTokenItem;
import io.github.basmulder03.villagesim.job.Profession;
import io.github.basmulder03.villagesim.job.JobService;
import io.github.basmulder03.villagesim.job.JobType;
import io.github.basmulder03.villagesim.job.Skill;
import io.github.basmulder03.villagesim.village.Economy;
import io.github.basmulder03.villagesim.registry.Made;
import io.github.basmulder03.villagesim.village.Reputation;
import io.github.basmulder03.villagesim.wardrobe.Outfit;
import io.github.basmulder03.villagesim.wardrobe.Slot;
import io.github.basmulder03.villagesim.wardrobe.Wardrobes;
import io.github.basmulder03.villagesim.wear.Wear;
import io.github.basmulder03.villagesim.work.Task;
import io.github.basmulder03.villagesim.work.Tasks;
import io.github.basmulder03.villagesim.work.Tools;
import io.github.basmulder03.villagesim.work.WorkGoal;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.InventoryCarrier;
//? if >=26.1 {
/*import net.minecraft.server.level.ServerLevel;
*///?}
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.Block;
//? if >=26.1 {
/*import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?} else {
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.MobSpawnType;
//?}

/** The mod's villager, replacing the vanilla one. */
public final class VillagerEntity extends PathfinderMob implements InventoryCarrier {
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(VillagerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FEMALE =
            SynchedEntityData.defineId(VillagerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHILD =
            SynchedEntityData.defineId(VillagerEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<String> OUTFIT =
            SynchedEntityData.defineId(VillagerEntity.class, EntityDataSerializers.STRING);

    private Outfit outfit = Outfit.NONE;
    /** What a worker is carrying to the storage. */
    private final SimpleContainer inventory = new SimpleContainer(8);
    /** The real tool of the job; the hand shows it while at work. */
    private ItemStack tool = ItemStack.EMPTY;
    /** Arrows in the quiver. */
    private ItemStack ammo = ItemStack.EMPTY;
    // No initializer: goals are registered from the superclass constructor.
    private WorkGoal work;
    // Server side only; clients see the job through the clothes.
    private JobType job;
    private int experience;
    /** Ticks a villager goes on one meal: half a day. */
    public static final int HUNGRY_AFTER = 12000;
    private int sinceMeal;
    /** One day of work between salaries. */
    public static final int PAY_EVERY = 24000;
    private static final int HEAL_EVERY = 600;
    private static final int PAY_RETRY = 600;
    private int sincePay;
    private int coins;
    /** Salary the treasury could not pay yet. */
    private int owed;
    /** The token of the home this villager lives in. */
    private BlockPos home;
    private static final int SCHOOLED = 6000;
    private static final int GRADUATED = 18000;
    private static final int APPRENTICE_RANGE = 8;
    private static final int MASTER_LEAD = 2;
    /** Ticks lived since first seen, which is what ageing counts. */
    private int lived;
    private java.util.UUID mother;
    private java.util.UUID father;
    /** Ticks left of mourning; the work goes slower meanwhile. */
    private int grief;
    /** Ticks of lessons had. */
    private int study;
    /** Above zero for a travelling merchant: the ticks until it moves on. */
    private int leavesIn;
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
        // The tool in hand is for show and never drops.
        setDropChance(EquipmentSlot.MAINHAND, 0);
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
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.ATTACK_DAMAGE, 5);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 0.75) {
            @Override
            public boolean canUse() {
                return (job == null || !job.is(JobType.GUARD)) && super.canUse();
            }
        });
        goalSelector.addGoal(2, new StayPutGoal(this));
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        goalSelector.addGoal(4, new ChatGoal(this));
        work = new WorkGoal(this);
        goalSelector.addGoal(5, work);
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.5));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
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
        Wear.step(this);
        // Wounds close slowly, as for a fed player; not for the dying.
        if (!level().isClientSide() && tickCount % HEAL_EVERY == 0 && isAlive()) {
            heal(1);
        }
        // Villagers from eggs, commands or older saves have no clothes yet.
        if (!level().isClientSide() && entityData.get(OUTFIT).isEmpty() && tickCount % 20 == 1) {
            dress(Wardrobes.DEFAULT);
            wearWorkClothes();
        }
        if (!level().isClientSide() && tickCount % 20 == 1 && !hasCustomName() && !isMerchant()) {
            setCustomName(Component.literal(Names.pick(getRandom(), isFemale())));
        }
        if (!level().isClientSide() && actionTicksLeft > 0 && --actionTicksLeft == 0) {
            if (action() == VillagerAction.EAT) {
                setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            perform(VillagerAction.IDLE, 0);
        }
        if (!level().isClientSide() && leavesIn > 0 && --leavesIn == 0) {
            discard();
        }
        if (!level().isClientSide() && !isMerchant() && isAlive()) {
            live(1);
        }
        if (!level().isClientSide() && !isMerchant() && sinceMeal < HUNGRY_AFTER) {
            sinceMeal++;
        }
        if (!level().isClientSide() && job != null && ++sincePay >= PAY_EVERY) {
            // Outside any village, payday is tried again soon.
            sincePay = Economy.paySalary(this) ? 0 : PAY_EVERY - PAY_RETRY;
        } else if (!level().isClientSide() && owed > 0 && tickCount % PAY_RETRY == 0) {
            Economy.settle(this);
        }
    }

    /** Days lived, as ageing counts them. */
    public int age() {
        return lived / History.DAY;
    }

    public void setLived(int ticks) {
        lived = ticks;
    }

    public boolean isSchooled() {
        return study >= SCHOOLED;
    }

    public boolean isGraduated() {
        return study >= GRADUATED;
    }

    public void study(int ticks) {
        study += ticks;
    }

    public boolean isGrieving() {
        return grief > 0;
    }

    /** A death in the family. */
    public void mourn(int ticks) {
        grief = Math.max(grief, ticks);
        perform(VillagerAction.MOURN, 100);
    }

    /** A priest's words end the mourning. */
    public void console() {
        grief = 0;
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        if (!dead && level() instanceof net.minecraft.server.level.ServerLevel server && !isMerchant()) {
            Deaths.on(server, this);
        }
        super.die(source);
    }

    /** Time passing: a child grows up, and in the end old age takes an adult. */
    public void live(int ticks) {
        lived = (int) Math.min(Integer.MAX_VALUE, (long) lived + ticks);
        grief = Math.max(0, grief - ticks);
        if (isBaby() && age() >= ServerConfig.CHILD_DAYS.get()) {
            setChild(false);
        }
        int span = ServerConfig.LIFESPAN_DAYS.get();
        // Not all on the same day: each has up to a fifth more, by its id.
        if (!isBaby() && span > 0 && age() >= span + Math.floorMod(getUUID().hashCode(), span / 5 + 1)) {
            //? if >=26.1 {
            /*kill((net.minecraft.server.level.ServerLevel) level());
            *///?} else {
            kill();
            //?}
        }
    }

    public void setParents(java.util.UUID of, java.util.UUID and) {
        mother = of;
        father = and;
    }

    public boolean isChildOf(VillagerEntity other) {
        return other.getUUID().equals(mother) || other.getUUID().equals(father);
    }

    public Optional<BlockPos> home() {
        return Optional.ofNullable(home);
    }

    public void setHome(BlockPos token) {
        home = token;
    }

    public boolean isMerchant() {
        return leavesIn > 0;
    }

    /** Server side. Makes this a travelling merchant who leaves after {@code ticks}. */
    public void makeMerchant(int ticks) {
        leavesIn = ticks;
        dress("merchant");
    }

    public int coins() {
        return coins;
    }

    public void addCoins(int amount) {
        coins += amount;
    }

    public int owed() {
        return owed;
    }

    public void setOwed(int amount) {
        owed = amount;
    }

    public boolean isHungry() {
        return sinceMeal >= HUNGRY_AFTER;
    }

    public void setSinceMeal(int ticks) {
        sinceMeal = ticks;
    }

    /** Server side. Eats one of {@code meal}, showing it in hand; the caller takes it from where it was. */
    public void eat(ItemStack meal) {
        sinceMeal = 0;
        setItemSlot(EquipmentSlot.MAINHAND, meal.copyWithCount(1));
        perform(VillagerAction.EAT, 60);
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

    public ItemStack tool() {
        return tool;
    }

    public void setTool(ItemStack stack) {
        tool = stack;
    }

    public ItemStack ammo() {
        return ammo;
    }

    public void setAmmo(ItemStack stack) {
        ammo = stack;
    }

    public Optional<JobType> job() {
        return Optional.ofNullable(job);
    }

    @Override
    public SimpleContainer getInventory() {
        return inventory;
    }

    public java.util.List<BlockPos> route() {
        return work == null ? java.util.List.of() : work.route();
    }

    public Optional<Task> task() {
        return work == null ? Optional.empty() : work.task();
    }

    //? if >=26.1 {
    /*@Override
    protected void dropEquipment(ServerLevel level) {
        super.dropEquipment(level);
        if (!tool.isEmpty()) {
            spawnAtLocation(level, tool);
        }
        if (!ammo.isEmpty()) {
            spawnAtLocation(level, ammo);
        }
        inventory.removeAllItems().forEach(stack -> spawnAtLocation(level, stack));
    }
    *///?} else {
    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (!tool.isEmpty()) {
            spawnAtLocation(tool);
        }
        if (!ammo.isEmpty()) {
            spawnAtLocation(ammo);
        }
        inventory.removeAllItems().forEach(this::spawnAtLocation);
    }
    //?}

    public int skillLevel() {
        return Skill.level(experience);
    }

    public void addExperience(int amount) {
        // An apprentice working beside a master of the same branch learns twice as fast.
        boolean master = job != null && !level().getEntitiesOfClass(VillagerEntity.class,
                getBoundingBox().inflate(APPRENTICE_RANGE), other -> other != this && other.isAlive()
                        && other.job != null && other.job.root() == job.root()
                        && other.skillLevel() >= skillLevel() + MASTER_LEAD).isEmpty();
        experience += master ? amount * 2 : amount;
    }

    /**
     * Server side. Experience belongs to a branch of the job tree: specialising keeps it, another branch starts over.
     * Takes on the job's strength and work clothes.
     */
    public void setJob(JobType given) {
        if (job == null || job.root() != given.root()) {
            experience = 0;
        }
        job = given;
        Profession.of(given).ifPresent(profession -> {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(profession.health());
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(profession.damage());
            getAttribute(Attributes.ARMOR).setBaseValue(profession.armor());
            setHealth(Math.min(getHealth(), getMaxHealth()));
            // A tool of the old trade goes in the pocket, to be brought to storage.
            if (!tool.isEmpty() && !Tools.wanted(profession).map(tool::is).orElse(false)) {
                ItemStack left = inventory.addItem(tool);
                if (!left.isEmpty()) {
                    Block.popResource(level(), blockPosition(), left);
                }
                tool = ItemStack.EMPTY;
            }
            if (!ammo.isEmpty() && profession.ammo().isEmpty()) {
                ItemStack left = inventory.addItem(ammo);
                if (!left.isEmpty()) {
                    Block.popResource(level(), blockPosition(), left);
                }
                ammo = ItemStack.EMPTY;
            }
        });
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        wearWorkClothes();
    }

    private void wearWorkClothes() {
        if (job != null) {
            Profession.of(job).ifPresent(profession -> {
                Outfit worn = outfit.wearing(Wardrobes.get(profession.wardrobe())
                        .pick(isFemale(), new java.util.Random(random.nextLong())));
                setOutfit(profession.gear().map(gear -> worn.with(Slot.GEAR, gear)).orElse(worn));
            });
        }
    }

    private static java.util.UUID id(String saved) {
        return saved.isEmpty() ? null : java.util.UUID.fromString(saved);
    }

    private void readJob(String id, int saved) {
        job = JobType.byId(id).orElse(null);
        experience = saved;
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
        if (isMerchant()) {
            if (player instanceof ServerPlayer server && hand == InteractionHand.MAIN_HAND) {
                server.sendSystemMessage(Component.translatable("message.villagesim.merchant"));
            }
            return InteractionResult.SUCCESS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server && hand == InteractionHand.MAIN_HAND) {
            getLookControl().setLookAt(player);
            perform(VillagerAction.TALK, 60);
            if (isHungry() && held.is(Tasks.MEALS)) {
                eat(held);
                // Food bought from a village feeds and pleases; any other only feeds.
                if (Made.is(held)) {
                    Reputation.change(this, server, Reputation.FED);
                }
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
            } else if (held.getItem() instanceof ProfessionTokenItem token) {
                JobService.Result result = JobService.assign(this, token.job(), player.getUUID(),
                        VillageSimCommand.allowed(server.createCommandSourceStack()));
                if (result.assigned() && !player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                server.sendSystemMessage(result.message());
            } else {
                server.sendSystemMessage(JobService.describe(this));
            }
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
        output.putString("job", job().map(JobType::id).orElse(""));
        output.putInt("job_experience", experience);
        output.putInt("since_meal", sinceMeal);
        output.putInt("since_pay", sincePay);
        output.putInt("coins", coins);
        output.putInt("owed", owed);
        output.putInt("leaves_in", leavesIn);
        output.putInt("lived", lived);
        output.putInt("grief", grief);
        output.putInt("study", study);
        output.putString("mother", mother == null ? "" : mother.toString());
        output.putString("father", father == null ? "" : father.toString());
        home().ifPresent(pos -> output.putLong("home", pos.asLong()));
        writeInventoryToTag(output);
        if (!tool.isEmpty()) {
            output.store("tool", ItemStack.CODEC, tool);
        }
        if (!ammo.isEmpty()) {
            output.store("ammo", ItemStack.CODEC, ammo);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setFemale(input.getBooleanOr("female", false));
        setChild(input.getBooleanOr("child", false));
        setOutfit(Outfit.decode(input.getStringOr("outfit", "")));
        readJob(input.getStringOr("job", ""), input.getIntOr("job_experience", 0));
        readInventoryFromTag(input);
        tool = input.read("tool", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        ammo = input.read("ammo", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        sinceMeal = input.getIntOr("since_meal", 0);
        sincePay = input.getIntOr("since_pay", 0);
        coins = input.getIntOr("coins", 0);
        owed = input.getIntOr("owed", 0);
        leavesIn = input.getIntOr("leaves_in", 0);
        lived = input.getIntOr("lived", 0);
        grief = input.getIntOr("grief", 0);
        study = input.getIntOr("study", 0);
        mother = id(input.getStringOr("mother", ""));
        father = id(input.getStringOr("father", ""));
        home = input.getLong("home").map(BlockPos::of).orElse(null);
    }
    *///?} else {
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("female", isFemale());
        tag.putBoolean("child", isBaby());
        tag.putString("outfit", outfit.encode());
        tag.putString("job", job().map(JobType::id).orElse(""));
        tag.putInt("job_experience", experience);
        tag.putInt("since_meal", sinceMeal);
        tag.putInt("since_pay", sincePay);
        tag.putInt("coins", coins);
        tag.putInt("owed", owed);
        tag.putInt("leaves_in", leavesIn);
        tag.putInt("lived", lived);
        tag.putInt("grief", grief);
        tag.putInt("study", study);
        tag.putString("mother", mother == null ? "" : mother.toString());
        tag.putString("father", father == null ? "" : father.toString());
        home().ifPresent(pos -> tag.putLong("home", pos.asLong()));
        writeInventoryToTag(tag, registryAccess());
        if (!tool.isEmpty()) {
            tag.put("tool", tool.save(registryAccess()));
        }
        if (!ammo.isEmpty()) {
            tag.put("ammo", ammo.save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFemale(tag.getBoolean("female"));
        setChild(tag.getBoolean("child"));
        setOutfit(Outfit.decode(tag.getString("outfit")));
        readJob(tag.getString("job"), tag.getInt("job_experience"));
        readInventoryFromTag(tag, registryAccess());
        tool = ItemStack.parseOptional(registryAccess(), tag.getCompound("tool"));
        ammo = ItemStack.parseOptional(registryAccess(), tag.getCompound("ammo"));
        sinceMeal = tag.getInt("since_meal");
        sincePay = tag.getInt("since_pay");
        coins = tag.getInt("coins");
        owed = tag.getInt("owed");
        leavesIn = tag.getInt("leaves_in");
        lived = tag.getInt("lived");
        grief = tag.getInt("grief");
        study = tag.getInt("study");
        mother = id(tag.getString("mother"));
        father = id(tag.getString("father"));
        home = tag.contains("home") ? BlockPos.of(tag.getLong("home")) : null;
    }
    //?}
}
