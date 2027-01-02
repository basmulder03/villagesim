package io.github.basmulder03.villagesim.gametest;

import io.github.basmulder03.villagesim.VillageSim;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.bus.api.IEventBus;
//? if >=26.1 {
/*import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
*///?} else {
import net.minecraft.gametest.framework.GameTest;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
//?}

//? if <26.1 {
@GameTestHolder(VillageSim.MOD_ID)
@PrefixGameTestTemplate(false)
//?}
public final class GameTests {
    private GameTests() {
    }

    //? if >=26.1 {
    /*private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, VillageSim.MOD_ID);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> VILLAGE_STORED =
            FUNCTIONS.register("village_stored", () -> VillageTests::villageIsStoredAndRemoved);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> VILLAGE_LAYER =
            FUNCTIONS.register("village_layer", () -> VillageTests::villageLayerLabelsNearbyVillages);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REPLACED =
            FUNCTIONS.register("villager_replaced", () -> VillageTests::vanillaVillagerIsReplaced);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> ACTIONS =
            FUNCTIONS.register("villager_actions", () -> VillageTests::actionsEndAndSync);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TOWN_HALL =
            FUNCTIONS.register("town_hall_rules", () -> VillageTests::townHallRules);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TOKENS =
            FUNCTIONS.register("structure_tokens", () -> VillageTests::structureTokens);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FARMER =
            FUNCTIONS.register("farmer_works", () -> WorkTests::farmer);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LUMBERJACK =
            FUNCTIONS.register("lumberjack_works", () -> WorkTests::lumberjack);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> COOK =
            FUNCTIONS.register("cook_works", () -> WorkTests::cook);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> COURIER =
            FUNCTIONS.register("courier_works", () -> WorkTests::courier);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> GUARD =
            FUNCTIONS.register("guard_works", () -> WorkTests::guard);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MEALS =
            FUNCTIONS.register("meals", () -> WorkTests::meals);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TRADE =
            FUNCTIONS.register("trade", () -> WorkTests::trade);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> ROUTE =
            FUNCTIONS.register("route", () -> WorkTests::route);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> WEAR =
            FUNCTIONS.register("wear", () -> WorkTests::wear);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BUILD =
            FUNCTIONS.register("builder_works", () -> WorkTests::builder);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MINE =
            FUNCTIONS.register("miner_works", () -> WorkTests::miner);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SMITH =
            FUNCTIONS.register("smith_works", () -> WorkTests::smith);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> UNWATCHED =
            FUNCTIONS.register("raid_unwatched", () -> WorkTests::raidUnwatched);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CHILDREN =
            FUNCTIONS.register("children", () -> WorkTests::children);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DEATH =
            FUNCTIONS.register("death", () -> WorkTests::death);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SCHOOL =
            FUNCTIONS.register("school", () -> WorkTests::school);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MILESTONES =
            FUNCTIONS.register("milestones", () -> WorkTests::milestones);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CARTOGRAPHER =
            FUNCTIONS.register("cartographer", () -> WorkTests::cartographer);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> COMMUNITY =
            FUNCTIONS.register("community", () -> WorkTests::community);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> ENCHANTER =
            FUNCTIONS.register("enchanter", () -> WorkTests::enchanter);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> RAID =
            FUNCTIONS.register("raid", () -> WorkTests::raid);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OFFLINE =
            FUNCTIONS.register("offline_catch_up", () -> WorkTests::offline);

    public static void register(IEventBus modBus) {
        FUNCTIONS.register(modBus);
        modBus.addListener(GameTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment =
                event.registerEnvironment(Identifier.fromNamespaceAndPath(VillageSim.MOD_ID, "default"));
        add(event, environment, VILLAGE_STORED);
        add(event, environment, VILLAGE_LAYER);
        add(event, environment, REPLACED);
        add(event, environment, ACTIONS);
        add(event, environment, TOWN_HALL);
        add(event, environment, TOKENS);
        add(event, environment, FARMER);
        add(event, environment, LUMBERJACK);
        add(event, environment, COOK);
        add(event, environment, COURIER);
        add(event, environment, GUARD);
        add(event, environment, MEALS);
        add(event, environment, TRADE);
        add(event, environment, ROUTE);
        add(event, environment, WEAR);
        add(event, environment, BUILD);
        add(event, environment, MINE);
        add(event, environment, OFFLINE);
        add(event, environment, RAID);
        add(event, environment, ENCHANTER);
        add(event, environment, COMMUNITY);
        add(event, environment, CARTOGRAPHER);
        add(event, environment, MILESTONES);
        add(event, environment, SCHOOL);
        add(event, environment, DEATH);
        add(event, environment, CHILDREN);
        add(event, environment, UNWATCHED);
        add(event, environment, SMITH);
    }

    private static void add(RegisterGameTestsEvent event, Holder<TestEnvironmentDefinition<?>> environment,
            DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> function) {
        event.registerTest(function.getId(), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, function.getId()),
                new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 100, 0, true)));
    }
    *///?} else {
    /** The 1.21.1 tests register themselves through the annotations. */
    public static void register(IEventBus modBus) {
    }

    @GameTest(template = "empty")
    public static void villageStored(GameTestHelper helper) {
        VillageTests.villageIsStoredAndRemoved(helper);
    }

    @GameTest(template = "empty")
    public static void villageLayer(GameTestHelper helper) {
        VillageTests.villageLayerLabelsNearbyVillages(helper);
    }

    @GameTest(template = "empty")
    public static void villagerReplaced(GameTestHelper helper) {
        VillageTests.vanillaVillagerIsReplaced(helper);
    }

    @GameTest(template = "empty")
    public static void villagerActions(GameTestHelper helper) {
        VillageTests.actionsEndAndSync(helper);
    }

    @GameTest(template = "empty")
    public static void townHallRules(GameTestHelper helper) {
        VillageTests.townHallRules(helper);
    }

    @GameTest(template = "empty")
    public static void structureTokens(GameTestHelper helper) {
        VillageTests.structureTokens(helper);
    }

    @GameTest(template = "empty")
    public static void farmerWorks(GameTestHelper helper) {
        WorkTests.farmer(helper);
    }

    @GameTest(template = "empty")
    public static void lumberjackWorks(GameTestHelper helper) {
        WorkTests.lumberjack(helper);
    }

    @GameTest(template = "empty")
    public static void cookWorks(GameTestHelper helper) {
        WorkTests.cook(helper);
    }

    @GameTest(template = "empty")
    public static void courierWorks(GameTestHelper helper) {
        WorkTests.courier(helper);
    }

    @GameTest(template = "empty")
    public static void guardWorks(GameTestHelper helper) {
        WorkTests.guard(helper);
    }

    @GameTest(template = "empty")
    public static void meals(GameTestHelper helper) {
        WorkTests.meals(helper);
    }

    @GameTest(template = "empty")
    public static void trade(GameTestHelper helper) {
        WorkTests.trade(helper);
    }

    @GameTest(template = "empty")
    public static void route(GameTestHelper helper) {
        WorkTests.route(helper);
    }

    @GameTest(template = "empty")
    public static void wear(GameTestHelper helper) {
        WorkTests.wear(helper);
    }

    @GameTest(template = "empty")
    public static void builderWorks(GameTestHelper helper) {
        WorkTests.builder(helper);
    }

    @GameTest(template = "empty")
    public static void minerWorks(GameTestHelper helper) {
        WorkTests.miner(helper);
    }

    @GameTest(template = "empty")
    public static void smithWorks(GameTestHelper helper) {
        WorkTests.smith(helper);
    }

    @GameTest(template = "empty")
    public static void raidUnwatched(GameTestHelper helper) {
        WorkTests.raidUnwatched(helper);
    }

    @GameTest(template = "empty")
    public static void children(GameTestHelper helper) {
        WorkTests.children(helper);
    }

    @GameTest(template = "empty")
    public static void death(GameTestHelper helper) {
        WorkTests.death(helper);
    }

    @GameTest(template = "empty")
    public static void school(GameTestHelper helper) {
        WorkTests.school(helper);
    }

    @GameTest(template = "empty")
    public static void milestones(GameTestHelper helper) {
        WorkTests.milestones(helper);
    }

    @GameTest(template = "empty")
    public static void cartographer(GameTestHelper helper) {
        WorkTests.cartographer(helper);
    }

    @GameTest(template = "empty")
    public static void community(GameTestHelper helper) {
        WorkTests.community(helper);
    }

    @GameTest(template = "empty")
    public static void enchanter(GameTestHelper helper) {
        WorkTests.enchanter(helper);
    }

    @GameTest(template = "empty")
    public static void raid(GameTestHelper helper) {
        WorkTests.raid(helper);
    }

    @GameTest(template = "empty")
    public static void offlineCatchUp(GameTestHelper helper) {
        WorkTests.offline(helper);
    }
    //?}
}
