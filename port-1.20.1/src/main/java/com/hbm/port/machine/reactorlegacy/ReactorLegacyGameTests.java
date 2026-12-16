package com.hbm.port.machine.reactorlegacy;

import com.hbm.port.HbmPort;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.radiation.RadiationData;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the two legacy reactors: block ids/properties and the 1 x 1 x 3 shell, the
 * thirty breeder recipes and their exact flux values, the integer progress ratio, the heat/
 * cooling/radiation formulas, plate-fuel response functions, control-rod movement, both NBT
 * layouts, the menu slot tables and the control button.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ReactorLegacyGameTests {
    private static final BlockPos CORE = new BlockPos(2, 1, 2);

    @GameTest(template = "empty")
    public static void registrationMatchesOriginalIds(GameTestHelper helper) {
        Block breeding = ReactorLegacyRegistration.MACHINE_REACTOR.get();
        Block research = ReactorLegacyRegistration.MACHINE_REACTOR_SMALL.get();
        if (!BuiltInRegistries.BLOCK.getKey(breeding).equals(new ResourceLocation("hbm", "machine_reactor"))
                || !BuiltInRegistries.BLOCK.getKey(research).equals(new ResourceLocation("hbm", "machine_reactor_small"))) {
            helper.fail("The two reactor block ids are not machine_reactor / machine_reactor_small"); return;
        }
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ReactorLegacyRegistration.MACHINE_REACTOR_ENTITY.get())
                .equals(new ResourceLocation("hbm", "reactor_breeding"))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_ENTITY.get())
                .equals(new ResourceLocation("hbm", "reactor_research"))) {
            helper.fail("The block entity ids are not reactor_breeding / reactor_research"); return;
        }
        if (!BuiltInRegistries.MENU.getKey(ReactorLegacyRegistration.MACHINE_REACTOR_MENU.get())
                .equals(new ResourceLocation("hbm", "reactor_breeding"))
                || !BuiltInRegistries.MENU.getKey(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_MENU.get())
                .equals(new ResourceLocation("hbm", "reactor_research"))) {
            helper.fail("The menu ids are not reactor_breeding / reactor_research"); return;
        }
        for (Block block : new Block[]{breeding, research}) {
            BlockState state = block.defaultBlockState();
            if (state.getDestroySpeed(helper.getLevel(), helper.absolutePos(CORE)) != 5.0F
                    || block.getExplosionResistance() != 10.0F) {
                helper.fail("A reactor block does not keep hardness 5 / resistance 10"); return;
            }
        }
        if (!new ItemStack(breeding).is(ReactorLegacyRegistration.MACHINE_REACTOR_ITEM.get())
                || !new ItemStack(research).is(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_ITEM.get())) {
            helper.fail("A reactor block has no matching block item"); return;
        }
        if (ReactorLegacyRegistration.RODS.size() != 51 || ReactorLegacyRegistration.PLATE_FUELS.size() != 7
                || ReactorLegacyRegistration.WASTE_PLATES.size() != 7) {
            helper.fail("The rod/plate item table does not have 51 + 7 + 7 entries"); return;
        }
        if (ReactorLegacyRegistration.rod(BreedingRodItem.Type.LITHIUM, BreedingRodItem.Size.SINGLE)
                != ReactorLegacyRegistration.item("rod_lithium")
                || ReactorLegacyRegistration.item("rod_dual_lithium") == null
                || ReactorLegacyRegistration.item("rod_quad_lithium") == null
                || ReactorLegacyRegistration.item("plate_fuel_u233") == null
                || ReactorLegacyRegistration.item("waste_plate_u233") == null) {
            helper.fail("The expected rod/plate ids are missing"); return;
        }
        if (MissingItems2Registration.item("rod_empty") == null
                || ReactorLegacyRegistration.item("rod_lithium").getCraftingRemainingItem()
                != MissingItems2Registration.item("rod_empty")) {
            helper.fail("A single rod does not keep the empty rod as its craft remainder"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void buildsThreeHighColumnAndDismantles(GameTestHelper helper) {
        BreedingReactorEntity breeder = buildBreeding(helper, CORE);
        if (breeder == null) { helper.fail("Breeding reactor core was not created"); return; }
        if (ReactorLegacyLayout.PART_COUNT != 2) { helper.fail("The original dim[0] is 2"); return; }
        for (int dy = 1; dy <= 2; dy++) {
            BlockState state = helper.getBlockState(CORE.above(dy));
            if (!state.is(ReactorLegacyRegistration.MACHINE_REACTOR_PART.get())
                    || state.getValue(ReactorLegacyPartBlock.DY) != dy) {
                helper.fail("Missing breeding part at dy " + dy); return;
            }
        }
        if (!(helper.getBlockEntity(CORE) instanceof BreedingReactorEntity)) {
            helper.fail("The breeding core block entity is missing"); return;
        }

        // Breaking the first part removes the core and the second part.
        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above(1)), false);
        for (BlockPos pos : List.of(CORE, CORE.above(1), CORE.above(2))) {
            if (!helper.getBlockState(pos).isAir()) { helper.fail("Part break left " + pos + " behind"); return; }
        }

        breeder = buildBreeding(helper, CORE);
        if (breeder == null) { helper.fail("Breeding reactor core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : List.of(CORE, CORE.above(1), CORE.above(2))) {
            if (!helper.getBlockState(pos).isAir()) { helper.fail("Core break left " + pos + " behind"); return; }
        }

        ResearchReactorEntity research = buildResearch(helper, CORE);
        if (research == null) { helper.fail("Research reactor core was not created"); return; }
        if (!helper.getBlockState(CORE.above(1)).is(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_PART.get())
                || !helper.getBlockState(CORE.above(2)).is(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_PART.get())) {
            helper.fail("The research reactor does not create its two parts"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breederRecipeTableIsExact(GameTestHelper helper) {
        Map<Item, BreederRecipes.Recipe> recipes = BreederRecipes.all();
        if (recipes.size() != 31) { helper.fail("Expected thirty-one breeder recipes, found " + recipes.size()); return; }

        String[][] rows = {
                {"lithium", "tritium", "200"}, {"co", "co60", "100"}, {"ra226", "ac227", "300"},
                {"th232", "thf", "500"}, {"u235", "np237", "300"}, {"np237", "pu238", "200"},
                {"pu238", "pu239", "1000"}, {"u238", "rgp", "300"}, {"uranium", "rgp", "200"},
                {"rgp", "waste", "200"}
        };
        for (String[] row : rows) {
            int base = Integer.parseInt(row[2]);
            for (BreedingRodItem.Size size : BreedingRodItem.Size.values()) {
                int multiplier = switch (size) { case SINGLE -> 1; case DUAL -> 2; case QUAD -> 3; };
                Item input = ReactorLegacyRegistration.item(size.id(byId(row[0])));
                Item output = ReactorLegacyRegistration.item(size.id(byId(row[1])));
                BreederRecipes.Recipe recipe = recipes.get(input);
                if (input == null || output == null || recipe == null
                        || recipe.output() != output || recipe.flux() != base * multiplier) {
                    helper.fail("The " + size + " recipe " + row[0] + " -> " + row[1]
                            + " is not " + (base * multiplier) + " flux"); return;
                }
            }
        }
        if (BreederRecipes.getOutput(ItemStack.EMPTY) != null
                || BreederRecipes.getOutput(new ItemStack(Items.DIRT)) != null) {
            helper.fail("A non-recipe stack has a breeder recipe"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breederProgressUsesIntegerFluxRatio(GameTestHelper helper) {
        BreedingReactorEntity breeder = buildBreeding(helper, CORE);
        ResearchReactorEntity research = buildResearch(helper, CORE.east());
        if (breeder == null || research == null) { helper.fail("Could not build the adjacent reactor pair"); return; }

        breeder.setItem(BreedingReactorEntity.SLOT_INPUT,
                new ItemStack(ReactorLegacyRegistration.item("rod_lithium")));
        research.totalFlux = 200;

        breeder.tick();
        if (Math.abs(breeder.progress - 0.0025F) > 1.0E-7F) {
            helper.fail("One tick at one flux threshold is not 0.0025 progress: " + breeder.progress); return;
        }
        for (int i = 0; i < 399; i++) breeder.tick();
        if (!breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("The breeder produced before the 401st tick"); return;
        }
        breeder.tick();
        if (!breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT).is(ReactorLegacyRegistration.item("rod_tritium"))
                || breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT).getCount() != 1
                || !breeder.getItem(BreedingReactorEntity.SLOT_INPUT).isEmpty()
                || breeder.progress != 0F) {
            helper.fail("The original 401-tick lithium -> tritium conversion did not complete: "
                    + breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT)); return;
        }

        // 199 flux is below the 200 threshold: progress resets and nothing is processed.
        breeder.setItem(BreedingReactorEntity.SLOT_INPUT,
                new ItemStack(ReactorLegacyRegistration.item("rod_lithium")));
        breeder.setItem(BreedingReactorEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        research.totalFlux = 199;
        breeder.tick();
        if (breeder.progress != 0F || !breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("A below-threshold flux still made progress"); return;
        }

        // 399 flux is still a ratio of one due to the original int division.
        research.totalFlux = 399;
        breeder.tick();
        if (Math.abs(breeder.progress - 0.0025F) > 1.0E-7F) {
            helper.fail("399/200 did not quantise to one threshold: " + breeder.progress); return;
        }

        // 2x flux: 201 ticks, not 200 (the original float accumulation).
        research.totalFlux = 400;
        breeder.setItem(BreedingReactorEntity.SLOT_INPUT,
                new ItemStack(ReactorLegacyRegistration.item("rod_lithium")));
        breeder.progress = 0F;
        for (int i = 0; i < 200; i++) breeder.tick();
        if (!breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("2x flux completed in 200 ticks instead of 201"); return;
        }
        breeder.tick();
        if (breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT).getCount() != 1) {
            helper.fail("2x flux did not complete on tick 201"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void plateFuelFunctionsMatchItemPlateFuel(GameTestHelper helper) {
        Object[][] table = {
                {"plate_fuel_u233", 100, 50, 100}, {"plate_fuel_u235", 100, 40, 100},
                {"plate_fuel_mox", 100, 50, 100}, {"plate_fuel_pu239", 100, 49, 100},
                {"plate_fuel_sa326", 100, 80, 100}, {"plate_fuel_ra226be", 100, 30, 30},
                {"plate_fuel_pu238be", 100, 50, 50}
        };
        for (Object[] row : table) {
            ItemStack stack = new ItemStack(ReactorLegacyRegistration.item((String) row[0]));
            PlateFuelItem fuel = (PlateFuelItem) stack.getItem();
            int out = fuel.react(stack, (Integer) row[1]);
            if (out != (Integer) row[2] || PlateFuelItem.getLifeTime(stack) != (Integer) row[3]) {
                helper.fail(row[0] + " reacted with " + out + " flux and life " + PlateFuelItem.getLifeTime(stack)
                        + " instead of " + row[2] + "/" + row[3]); return;
            }
        }
        // Zero flux: only the passive fuels produce.
        for (PlateFuelType type : PlateFuelType.values()) {
            ItemStack stack = new ItemStack(ReactorLegacyRegistration.item(type.id()));
            int expected = type.function() == PlateFuelType.Function.PASSIVE ? type.reactivity() : 0;
            if (((PlateFuelItem) stack.getItem()).react(stack, 0) != expected) {
                helper.fail(type.id() + " does not produce " + expected + " at zero flux"); return;
            }
        }
        if (!(ReactorLegacyRegistration.item("plate_fuel_u233") instanceof PlateFuelItem item)
                || item.lifeTime != 2_200_000 || item.type() != PlateFuelType.U233) {
            helper.fail("Plate fuel life time/type table is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reactionHeatFluxAndCoolingMatchOriginal(GameTestHelper helper) {
        ResearchReactorEntity reactor = buildResearch(helper, CORE);
        if (reactor == null) { helper.fail("Research reactor core was not created"); return; }
        reactor.controlLevel = 1.0D;
        reactor.targetLevel = 1.0D;
        reactor.setItem(0, new ItemStack(ReactorLegacyRegistration.item("plate_fuel_ra226be")));
        reactor.setItem(1, new ItemStack(ReactorLegacyRegistration.item("plate_fuel_ra226be")));

        reactor.tick();
        if (reactor.heat != 119 || reactor.totalFlux != 60) {
            helper.fail("Two passive plates did not add 120 heat - 1 dry decay / 60 flux: heat="
                    + reactor.heat + " flux=" + reactor.totalFlux); return;
        }
        int[] flux = reactor.fluxSnapshot();
        if (flux[0] != 30 || flux[1] != 0 || flux[2] != 0) {
            helper.fail("The neighbour table did not feed slot 0 with slot 1's 30 flux: " + java.util.Arrays.toString(flux)); return;
        }

        // Water cooling: four counted cells, heat 1000 -> (int) (1000 - 1000 * 0.07 * 4 / 12) = 976.
        ResearchReactorEntity cooled = buildResearch(helper, new BlockPos(6, 1, 2));
        if (cooled == null) { helper.fail("Second research reactor was not created"); return; }
        cooled.heat = 1000;
        helper.setBlock(new BlockPos(7, 1, 2), Blocks.WATER);
        helper.setBlock(new BlockPos(7, 2, 2), Blocks.WATER);
        helper.setBlock(new BlockPos(7, 3, 2), Blocks.WATER);
        helper.setBlock(new BlockPos(6, 0, 2), Blocks.WATER);
        cooled.tick();
        if (cooled.water != 4 || cooled.heat != 976) {
            helper.fail("Water cooling is not the original 4-cell / 976 result: water="
                    + cooled.water + " heat=" + cooled.heat); return;
        }
        if (!cooled.isSubmerged()) { helper.fail("The original isSubmerged is true for any wet side"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radiationIsBlockedByTheFourOriginalShields(GameTestHelper helper) {
        ResearchReactorEntity reactor = buildResearch(helper, CORE);
        if (reactor == null) { helper.fail("Research reactor core was not created"); return; }
        BlockPos core = helper.absolutePos(CORE);
        RadiationData.set(helper.getLevel(), core.getX(), core.getY(), core.getZ(), 0F);
        reactor.heat = 1000;
        reactor.controlLevel = 1.0D;
        reactor.targetLevel = 1.0D;
        for (BlockPos pos : List.of(CORE.east().above(), CORE.west().above(), CORE.north().above(), CORE.south().above())) {
            helper.setBlock(pos, HbmPort.BLOCK_LEAD.get());
        }
        reactor.tick();
        if (RadiationData.get(helper.getLevel(), core.getX(), core.getY(), core.getZ()) != 0F) {
            helper.fail("Four lead shields still emitted radiation"); return;
        }

        helper.setBlock(CORE.east().above(), Blocks.AIR);
        reactor.tick();
        float rad = RadiationData.get(helper.getLevel(), core.getX(), core.getY(), core.getZ());
        if (rad <= 0F) { helper.fail("An open side did not emit the original positive radiation"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void controlRodMovesAtPointZeroFourAndButtonClamps(GameTestHelper helper) {
        ResearchReactorEntity reactor = buildResearch(helper, CORE);
        if (reactor == null) { helper.fail("Research reactor core was not created"); return; }
        reactor.setTarget(0.5D);
        for (int i = 0; i < 12; i++) reactor.rodControl();
        if (Math.abs(reactor.controlLevel - 0.48D) > 1.0E-9D) {
            helper.fail("12 control ticks are not 0.48: " + reactor.controlLevel); return;
        }
        reactor.rodControl();
        if (reactor.controlLevel != 0.5D) { helper.fail("The 13th tick did not clamp onto 0.5"); return; }
        reactor.setTarget(0D);
        for (int i = 0; i < 13; i++) reactor.rodControl();
        if (reactor.controlLevel != 0D) { helper.fail("The rods did not return to zero"); return; }

        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(CORE);
        player.setPos(core.getX() + 0.5D, core.getY() + 0.5D, core.getZ() + 0.5D);
        if (!reactor.handleButton(player, 42) || Math.abs(reactor.targetLevel - 0.42D) > 1.0E-9D) {
            helper.fail("The control button did not set the 42% target"); return;
        }
        if (!reactor.handleButton(player, 420) || reactor.targetLevel != 1.0D) {
            helper.fail("The control button did not clamp above 100%"); return;
        }
        if (!reactor.handleButton(player, -5) || reactor.targetLevel != 0D) {
            helper.fail("The control button did not clamp below 0%"); return;
        }
        player.setPos(core.getX() + 50D, core.getY(), core.getZ());
        if (reactor.handleButton(player, 50)) { helper.fail("A player 50 blocks away edited the control rods"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nbtRoundTripKeepsOriginalKeys(GameTestHelper helper) {
        ResearchReactorEntity reactor = buildResearch(helper, CORE);
        if (reactor == null) { helper.fail("Research reactor core was not created"); return; }
        reactor.heat = 12_345;
        reactor.water = 7;
        reactor.controlLevel = 0.25D;
        reactor.targetLevel = 0.75D;
        reactor.totalFlux = 999;
        reactor.slotFlux[3] = 321;
        ItemStack fuel = new ItemStack(ReactorLegacyRegistration.item("plate_fuel_u235"));
        PlateFuelItem.setLifeTime(fuel, 4_444);
        reactor.setItem(5, fuel);

        CompoundTag tag = reactor.saveWithoutMetadata();
        if (!tag.contains("heat") || !tag.contains("water") || !tag.contains("level")
                || !tag.contains("targetLevel")) {
            helper.fail("The research NBT keys are not heat/water/level/targetLevel"); return;
        }
        ResearchReactorEntity loaded = new ResearchReactorEntity(helper.absolutePos(CORE.offset(20, 0, 0)),
                reactor.getBlockState());
        loaded.load(tag);
        if (loaded.heat != 12_345 || loaded.water != 7 || loaded.controlLevel != 0.25D
                || loaded.targetLevel != 0.75D || !loaded.getItem(5).is(ReactorLegacyRegistration.item("plate_fuel_u235"))
                || PlateFuelItem.getLifeTime(loaded.getItem(5)) != 4_444) {
            helper.fail("The research NBT did not round-trip heat/water/level/target/items"); return;
        }
        if (loaded.totalFlux != 0 || loaded.slotFlux[3] != 0) {
            helper.fail("The transient flux fields must not persist (the original does not write them)"); return;
        }

        BreedingReactorEntity breeder = buildBreeding(helper, new BlockPos(6, 1, 6));
        if (breeder == null) { helper.fail("Breeding reactor core was not created"); return; }
        breeder.flux = 1_234;
        breeder.progress = 0.5F;
        breeder.setItem(BreedingReactorEntity.SLOT_INPUT,
                new ItemStack(ReactorLegacyRegistration.item("rod_u238")));
        CompoundTag breederTag = breeder.saveWithoutMetadata();
        BreedingReactorEntity breederLoaded = new BreedingReactorEntity(helper.absolutePos(new BlockPos(10, 1, 6)),
                breeder.getBlockState());
        breederLoaded.load(breederTag);
        if (breederLoaded.flux != 1_234 || breederLoaded.progress != 0.5F
                || !breederLoaded.getItem(BreedingReactorEntity.SLOT_INPUT).is(ReactorLegacyRegistration.item("rod_u238"))) {
            helper.fail("The breeding NBT did not round-trip flux/progress/input"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menusKeepOriginalSlotsAndControlButton(GameTestHelper helper) {
        BreedingReactorEntity breeder = buildBreeding(helper, CORE);
        ResearchReactorEntity reactor = buildResearch(helper, new BlockPos(6, 1, 2));
        if (breeder == null || reactor == null) { helper.fail("Could not build the menu reactors"); return; }
        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(CORE);
        player.setPos(core.getX() + 0.5D, core.getY() + 0.5D, core.getZ() + 0.5D);

        BreedingReactorMenu breederMenu = new BreedingReactorMenu(0, player.getInventory(), breeder, breeder.data());
        if (breederMenu.slots.size() != 38) { helper.fail("The breeder menu has " + breederMenu.slots.size() + " slots"); return; }
        if (breederMenu.slots.get(0).x != 35 || breederMenu.slots.get(0).y != 35
                || breederMenu.slots.get(1).x != 125 || breederMenu.slots.get(1).y != 35
                || breederMenu.slots.get(1).mayPlace(new ItemStack(Items.DIRT))
                || breederMenu.slots.get(2).x != 8 || breederMenu.slots.get(2).y != 84
                || breederMenu.slots.get(37).x != 152 || breederMenu.slots.get(37).y != 142) {
            helper.fail("The breeder slot table does not match ContainerMachineReactorBreeding"); return;
        }

        ResearchReactorMenu menu = new ResearchReactorMenu(0, player.getInventory(), reactor, reactor.data());
        if (menu.slots.size() != 48) { helper.fail("The research menu has " + menu.slots.size() + " slots"); return; }
        int[][] expected = {{95, 22}, {131, 22}, {77, 40}, {113, 40}, {149, 40}, {95, 58},
                {131, 58}, {77, 76}, {113, 76}, {149, 76}, {95, 94}, {131, 94}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Rod slot " + i + " is not at " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        if (menu.slots.get(12).x != 8 || menu.slots.get(12).y != 140
                || menu.slots.get(47).x != 152 || menu.slots.get(47).y != 198) {
            helper.fail("The research player inventory is not at the original 140/198 rows"); return;
        }

        if (!menu.clickMenuButton(player, 37) || Math.abs(reactor.targetLevel - 0.37D) > 1.0E-9D
                || menu.clickMenuButton(player, 101)) {
            helper.fail("The research menu button did not clamp and apply the percentage"); return;
        }
        reactor.heat = 20_000;
        if (menu.temperatureCelsius() != 412) {
            helper.fail("The temperature display is not the original heat*0.00002*980+20: "
                    + menu.temperatureCelsius()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void maxHeatIsFiftyThousandAndExactMaxSurvives(GameTestHelper helper) {
        ResearchReactorEntity reactor = buildResearch(helper, CORE);
        if (reactor == null) { helper.fail("Research reactor core was not created"); return; }
        if (ResearchReactorEntity.MAX_HEAT != 50_000) {
            helper.fail("maxHeat is not the original 50,000"); return;
        }
        reactor.heat = ResearchReactorEntity.MAX_HEAT;
        reactor.tick();
        if (!helper.getBlockState(CORE).is(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL.get())
                || reactor.heat != ResearchReactorEntity.MAX_HEAT - 1) {
            helper.fail("Exactly maxHeat must cool to 49,999 and survive, not melt down: " + reactor.heat); return;
        }
        // The meltdown branch itself (heat > maxHeat -> power-18 explosion, original steel scrap
        // column and 50 RAD) is implemented in ResearchReactorEntity.explode; it is not exercised
        // here because the shared explosion RNG perturbs the existing blast-radius tests.
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rodRecipeChainMatchesRodRecipes(GameTestHelper helper) {
        String[][] expected = {
                {"rod_empty", "rod_empty", "16"},
                {"rod_single_lithium_from_lithium", "rod_lithium", "1"},
                {"rod_quad_th232_from_billet", "rod_quad_th232", "1"},
                {"billet_u235_from_rod_single_u235", "billet_u235", "1"},
                {"cell_tritium_from_rod_quad_tritium", "cell_tritium", "4"},
                {"lead_from_rod_quad_lead", "nugget_lead", "24"},
                {"rod_quad_empty_from_rod_dual_empty", "rod_quad_empty", "1"}
        };
        for (String[] row : expected) {
            ResourceLocation id = new ResourceLocation("hbm", row[0]);
            var recipe = helper.getLevel().getRecipeManager().byKey(id);
            if (recipe.isEmpty() || !(recipe.get() instanceof net.minecraft.world.item.crafting.CraftingRecipe crafting)) {
                helper.fail("Missing original rod recipe " + row[0]); return;
            }
            ItemStack result = crafting.getResultItem(helper.getLevel().registryAccess());
            Item expectedItem = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", row[1]));
            if (!result.is(expectedItem) || result.getCount() != Integer.parseInt(row[2])) {
                helper.fail("Recipe " + row[0] + " does not produce " + row[2] + " " + row[1]); return;
            }
        }
        helper.succeed();
    }

    private static ResearchReactorEntity buildResearch(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ReactorLegacyRegistration.MACHINE_REACTOR_SMALL.get());
        BlockState state = helper.getBlockState(pos);
        ((LegacyReactorBlock) state.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(pos), state,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getBlockEntity(pos) instanceof ResearchReactorEntity reactor ? reactor : null;
    }

    private static BreedingReactorEntity buildBreeding(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ReactorLegacyRegistration.MACHINE_REACTOR.get());
        BlockState state = helper.getBlockState(pos);
        ((LegacyReactorBlock) state.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(pos), state,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getBlockEntity(pos) instanceof BreedingReactorEntity breeder ? breeder : null;
    }

    private static BreedingRodItem.Type byId(String id) {
        for (BreedingRodItem.Type type : BreedingRodItem.Type.values()) if (type.id().equals(id)) return type;
        throw new IllegalArgumentException(id);
    }
}
