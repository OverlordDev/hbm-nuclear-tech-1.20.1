package com.hbm.port.machine.orbusprecass;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the heavy magnetic storage (Orbus) and the precision assembly machine: the
 * registrations, the exact Orbus tank values, one exact PrecAss recipe with its recycling pair, the
 * power/no-input behaviour, the two menu layouts, the 4 x 5 x 4 multiblock and the original NBT keys.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class OrbusPrecassGameTests {
    private static final Direction FACING = Direction.NORTH;

    @GameTest(template = "empty", batch = "orbusprecass")
    public static void registrationsExist(GameTestHelper helper) {
        if (OrbusPrecassRegistration.MACHINE_ORBUS.get() == null || OrbusPrecassRegistration.MACHINE_PRECASS.get() == null) {
            helper.fail("Machine blocks are missing"); return;
        }
        if (OrbusPrecassRegistration.MACHINE_ORBUS_ITEM.get() == null || OrbusPrecassRegistration.MACHINE_PRECASS_ITEM.get() == null) {
            helper.fail("Machine items are missing"); return;
        }
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(new ResourceLocation("hbm", "machine_orbus"))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(new ResourceLocation("hbm", "machine_precass"))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(new ResourceLocation("hbm", "machine_orbus_part"))
                || !BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(new ResourceLocation("hbm", "machine_precass_part"))) {
            helper.fail("Block entity types are missing"); return;
        }
        if (OrbusPrecassRegistration.ORBUS_MENU.get() == null || OrbusPrecassRegistration.PRECASS_MENU.get() == null) {
            helper.fail("Menu types are missing"); return;
        }
        if (OrbusPrecassRegistration.BROKEN_ITEM.get() == null
                || !BuiltInRegistries.ITEM.containsKey(new ResourceLocation("hbm", "broken_item"))) {
            helper.fail("broken_item is missing"); return;
        }
        if (OrbusPrecassRegistration.MACHINE_ORBUS.get().defaultBlockState().getBlock() != OrbusPrecassRegistration.MACHINE_ORBUS.get()) {
            helper.fail("Orbus block state is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "orbusprecass")
    public static void orbusTankValuesMatchOriginal(GameTestHelper helper) {
        OrbusEntity orbus = new OrbusEntity(BlockPos.ZERO, OrbusPrecassRegistration.MACHINE_ORBUS.get().defaultBlockState());
        if (orbus.tank.getMaxFill() != 512_000 || orbus.getMode() != OrbusEntity.MODE_RECEIVE) {
            helper.fail("Orbus capacity or default mode is wrong"); return;
        }
        orbus.setTankType(HbmFluids.FLUE);

        if (orbus.getDemand(HbmFluids.FLUE, 0) != 512_000 || orbus.getFluidAvailable(HbmFluids.FLUE, 0) != 0
                || orbus.getReceiverSpeed(HbmFluids.FLUE, 0) != 5_120 || orbus.getProviderSpeed(HbmFluids.FLUE, 0) != 0
                || orbus.getFluidPriority() != ConnectionPriority.NORMAL) {
            helper.fail("Mode 0 is not the original receive-only mode"); return;
        }
        if (orbus.getDemand(HbmFluids.AIRBLAST, 0) != 0 || orbus.getDemand(HbmFluids.FLUE, 1) != 0) {
            helper.fail("Orbus demand ignores fluid type or pressure"); return;
        }

        orbus.tank.setFill(512_000);
        orbus.setMode(OrbusEntity.MODE_BOTH);
        if (orbus.getReceiverSpeed(HbmFluids.FLUE, 0) != 1_000 || orbus.getProviderSpeed(HbmFluids.FLUE, 0) != 5_120
                || orbus.getFluidPriority() != ConnectionPriority.LOW) {
            helper.fail("Mode 1 speeds or LOW priority are wrong"); return;
        }

        orbus.setMode(OrbusEntity.MODE_SEND);
        if (orbus.getDemand(HbmFluids.FLUE, 0) != 0 || orbus.getFluidAvailable(HbmFluids.FLUE, 0) != 512_000
                || orbus.getReceiverSpeed(HbmFluids.FLUE, 0) != 0 || orbus.getProviderSpeed(HbmFluids.FLUE, 0) != 5_120) {
            helper.fail("Mode 2 is not send-only"); return;
        }

        orbus.setMode(OrbusEntity.MODE_DISABLED);
        if (orbus.getDemand(HbmFluids.FLUE, 0) != 0 || orbus.getFluidAvailable(HbmFluids.FLUE, 0) != 0
                || orbus.getProviderSpeed(HbmFluids.FLUE, 0) != 0 || orbus.getReceiverSpeed(HbmFluids.FLUE, 0) != 0) {
            helper.fail("Mode 3 is not disabled"); return;
        }

        orbus.tank.setFill(0);
        if (orbus.getComparatorPower() != 0) { helper.fail("Empty Orbus emits comparator power"); return; }
        orbus.tank.setFill(256_000);
        if (orbus.getComparatorPower() != 8) { helper.fail("Half full Orbus emits " + orbus.getComparatorPower()); return; }
        orbus.tank.setFill(512_000);
        if (orbus.getComparatorPower() != 15) { helper.fail("Full Orbus does not emit 15"); return; }

        for (Direction side : Direction.values()) {
            if (!orbus.canConnect(HbmFluids.FLUE, side)) { helper.fail("Orbus refuses side " + side); return; }
        }
        if (orbus.isLoaded()) { helper.fail("A detached Orbus claims to be loaded"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "orbusprecass")
    public static void orbusSavesOriginalBarrelKeys(GameTestHelper helper) {
        OrbusEntity orbus = new OrbusEntity(BlockPos.ZERO, OrbusPrecassRegistration.MACHINE_ORBUS.get().defaultBlockState());
        orbus.setTankType(HbmFluids.AIRBLAST);
        orbus.tank.setFill(123_456);
        orbus.setMode(OrbusEntity.MODE_SEND);

        CompoundTag saved = orbus.saveWithFullMetadata();
        if (saved.getShort("mode") != 2 || saved.getInt("tank") != 123_456 || saved.getInt("tank_max") != 512_000
                || saved.getInt("tank_type") != HbmFluids.AIRBLAST.getId() || saved.getShort("tank_p") != 0) {
            helper.fail("Orbus NBT does not use tank/tank_max/tank_type/tank_p/mode"); return;
        }

        OrbusEntity loaded = new OrbusEntity(BlockPos.ZERO, OrbusPrecassRegistration.MACHINE_ORBUS.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.getMode() != OrbusEntity.MODE_SEND || loaded.tank.getTankType() != HbmFluids.AIRBLAST
                || loaded.tank.getFill() != 123_456 || loaded.tank.getMaxFill() != 512_000) {
            helper.fail("Orbus data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "orbusprecass")
    public static void brokenItemKeepsItsSource(GameTestHelper helper) {
        ItemStack source = new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get(), 2);
        ItemStack broken = BrokenItem.make(source);
        if (!broken.is(OrbusPrecassRegistration.BROKEN_ITEM.get()) || broken.getCount() != 2) {
            helper.fail("BrokenItem.make lost the item or the count"); return;
        }
        if (!BrokenItem.isBrokenOf(broken, source) || BrokenItem.isBrokenOf(broken, new ItemStack(Items.DIRT))) {
            helper.fail("BrokenItem NBT matching is wrong"); return;
        }
        if (BrokenItem.target(broken) == null || BrokenItem.target(broken).getItem() != source.getItem()) {
            helper.fail("BrokenItem did not store its source item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout", batch = "orbusprecass")
    public static void orbusBuildsAndDismantlesTheFourByFiveByFour(GameTestHelper helper) {
        BlockPos core = new BlockPos(1, 1, 1);
        OrbusEntity orbus = buildOrbus(helper, core);
        if (orbus == null) { helper.fail("Orbus core was not created"); return; }
        if (!helper.getLevel().getBlockState(helper.absolutePos(core)).is(OrbusPrecassRegistration.MACHINE_ORBUS.get())) {
            helper.fail("The clicked anchor was not moved to the core position"); return;
        }

        List<BlockPos> occupied = OrbusLayout.occupiedPositions(core, FACING);
        if (occupied.size() != OrbusLayout.VOLUME || OrbusLayout.VOLUME != 80) {
            helper.fail("Orbus volume is not 80 blocks: " + occupied.size()); return;
        }
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(core)) {
                if (!state.is(OrbusPrecassRegistration.MACHINE_ORBUS.get())) { helper.fail("Orbus core missing at " + pos); return; }
            } else if (!state.is(OrbusPrecassRegistration.ORBUS_PART.get()) || !OrbusPartBlock.core(pos, state).equals(core)) {
                helper.fail("Orbus shell missing or misdirected at " + pos); return;
            }
        }

        BlockPos part = core.offset(0, 4, 0);
        helper.getLevel().destroyBlock(helper.absolutePos(part), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking an Orbus part left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "orbusprecass")
    public static void orbusMenuKeepsOriginalSlotsAndSplitsTheFill(GameTestHelper helper) {
        OrbusEntity orbus = new OrbusEntity(BlockPos.ZERO, OrbusPrecassRegistration.MACHINE_ORBUS.get().defaultBlockState());
        orbus.setTankType(HbmFluids.FLUE);
        orbus.tank.setFill(300_000);
        orbus.setMode(OrbusEntity.MODE_BOTH);

        Player player = helper.makeMockPlayer();
        OrbusMenu menu = new OrbusMenu(0, player.getInventory(), orbus, orbus.data());
        if (menu.slots.size() != 42) { helper.fail("Orbus menu has " + menu.slots.size() + " slots instead of 42"); return; }
        if (menu.getSlot(0).x != 8 || menu.getSlot(0).y != 17 || menu.getSlot(1).y != 53
                || menu.getSlot(4).x != 125 || menu.getSlot(5).y != 53 || menu.getSlot(6).y != 84 || menu.getSlot(42 - 1).y != 142) {
            helper.fail("Orbus slot coordinates changed"); return;
        }
        if (menu.fill() != 300_000 || menu.capacity() != 512_000 || menu.mode() != OrbusEntity.MODE_BOTH) {
            helper.fail("Orbus menu data lost the 512,000 mB range: " + menu.fill()); return;
        }
        if (!menu.clickMenuButton(player, 0) || orbus.getMode() != OrbusEntity.MODE_SEND) {
            helper.fail("Orbus mode button did not reach the entity"); return;
        }
        if (!menu.getSlot(0).mayPlace(ItemFluidIdentifier.create(HbmFluids.FLUE, HbmFluids.AIRBLAST))
                || menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Orbus identifier slot validation is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout", batch = "orbusprecass")
    public static void orbusIdentifierThroughShellAndGuiClick(GameTestHelper helper) {
        BlockPos core = new BlockPos(1, 1, 1);
        OrbusEntity orbus = buildOrbus(helper, core);
        if (orbus == null) { helper.fail("Orbus core was not created"); return; }

        BlockPos part = core.offset(1, 0, 1);
        BlockState partState = helper.getLevel().getBlockState(helper.absolutePos(part));
        Player player = helper.makeMockPlayer();
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.AIRBLAST, HbmFluids.FLUE));
        InteractionResult result = partState.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(part)), Direction.UP, helper.absolutePos(part), false));
        if (!result.consumesAction() || orbus.tank.getTankType() != HbmFluids.AIRBLAST) {
            helper.fail("The identifier did not set the Orbus type through a shell part"); return;
        }

        orbus.setItem(0, ItemFluidIdentifier.create(HbmFluids.FLUE, HbmFluids.AIRBLAST));
        OrbusEntity.serverTick(helper.getLevel(), core, orbus.getBlockState(), orbus);
        if (orbus.tank.getTankType() != HbmFluids.FLUE || !orbus.getItem(0).isEmpty()
                || !(orbus.getItem(1).getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("The identifier slot did not set the type and move to the take-only slot"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "orbusprecass")
    public static void precAssExactRecipeAndRecycle(GameTestHelper helper) {
        PrecAssRecipe recipe = PrecAssRecipes.byName("precass.upgrade_overdive_iii");
        if (recipe == null) { helper.fail("precass.upgrade_overdive_iii is missing"); return; }
        if (recipe.duration() != 1_200 || recipe.power() != 100_000L || recipe.itemInputCount() != 6 || recipe.pool() != null) {
            helper.fail("The Orbus slice recipe does not carry the original duration/power/inputs"); return;
        }
        int[] counts = {1, 1, 1, 16, 16, 16};
        for (int i = 0; i < counts.length; i++) {
            if (recipe.itemInput(i).count() != counts[i]) { helper.fail("Input " + i + " has the wrong count"); return; }
        }
        if (!recipe.itemInput(0).test(new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_2.get()), false)
                || !recipe.itemInput(1).test(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()), false)
                || !recipe.itemInput(2).test(new ItemStack(AssemblyRegistration.UPGRADE_EFFECT_3.get()), false)) {
            helper.fail("The first three upgrade inputs do not match"); return;
        }
        if (recipe.outputCount() != 1 || !recipe.output(0).multi()) {
            helper.fail("The precision assembler output is not a weighted pair"); return;
        }
        List<PrecAssRecipe.Candidate> candidates = recipe.output(0).candidates();
        if (candidates.size() != 2 || candidates.get(0).weight() != 25 || candidates.get(1).weight() != 75) {
            helper.fail("The 25/75 faulty-product weights are wrong"); return;
        }
        if (!candidates.get(0).stack().is(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get())
                || !BrokenItem.isBrokenOf(BrokenItem.make(candidates.get(1).brokenOf()), candidates.get(1).brokenOf())) {
            helper.fail("The real and broken outputs are wrong"); return;
        }

        PrecAssRecipe recycle = PrecAssRecipes.byName("precass.upgrade_overdive_iii.recycle");
        if (recycle == null) { helper.fail("The recycling recipe is missing"); return; }
        if (recycle.duration() != 1_200 || recycle.power() != 100_000L || recycle.outputCount() != 6) {
            helper.fail("The recycling recipe does not keep duration/power/output count"); return;
        }
        if (!recycle.itemInput(0).test(BrokenItem.make(candidates.get(0).stack()), false)) {
            helper.fail("The recycling recipe does not accept its broken output"); return;
        }
        if (recycle.output(0).candidates().get(0).chance() != 0.75F) {
            helper.fail("The 75% reclaim chance is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout", batch = "orbusprecass")
    public static void precAssNeedsPowerAndInputsAndProducesOneOutput(GameTestHelper helper) {
        BlockPos core = new BlockPos(1, 1, 1);
        PrecAssEntity entity = buildPrecAss(helper, core);
        if (entity == null) { helper.fail("PrecAss core was not created"); return; }
        entity.setRecipe("precass.upgrade_overdive_i", false);
        PrecAssRecipe recipe = entity.getRecipe();
        if (recipe == null) { helper.fail("Recipe lookup by name failed"); return; }

        // No input: nothing happens and the machine does not drain power.
        entity.power = 100_000L;
        for (int i = 0; i < 20; i++) tick(helper, core, entity);
        if (entity.progress != 0D || entity.didProcess || entity.power != 100_000L
                || !entity.getItem(PrecAssEntity.SLOT_ITEM_OUTPUT).isEmpty()) {
            helper.fail("An inputless precision assembler ran or drained power"); return;
        }

        // Without power the inputs are not consumed either.
        for (int i = 0; i < recipe.itemInputCount(); i++) {
            PrecAssRecipe.ItemInput input = recipe.itemInput(i);
            ItemStack stack = input.accepted().get(0).copy();
            stack.setCount(input.count());
            entity.setItem(PrecAssEntity.SLOT_ITEM_INPUT + i, stack);
        }
        entity.power = 0L;
        for (int i = 0; i < 20; i++) tick(helper, core, entity);
        if (entity.progress != 0D || entity.didProcess) { helper.fail("The machine ran without power"); return; }

        entity.power = 10_000L;
        tick(helper, core, entity);
        if (entity.progress <= 0D || !entity.didProcess || entity.power != 9_000L) {
            helper.fail("The machine did not take one 1,000 HE tick: " + entity.power); return;
        }

        // A full 200 tick cycle consumes the inputs and yields exactly one output: the upgrade
        // itself or its broken counterpart, which is the original weighted pair.
        entity.power = 1_000_000L;
        for (int i = 0; i < recipe.duration(); i++) tick(helper, core, entity);
        ItemStack output = entity.getItem(PrecAssEntity.SLOT_ITEM_OUTPUT);
        ItemStack real = new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_1.get());
        if (output.getCount() != 1 || (!output.is(real.getItem()) && !BrokenItem.isBrokenOf(output, real))) {
            helper.fail("The finished cycle did not yield one upgrade or its broken counterpart"); return;
        }
        for (int i = 0; i < recipe.itemInputCount(); i++) {
            if (!entity.getItem(PrecAssEntity.SLOT_ITEM_INPUT + i).isEmpty()) {
                helper.fail("Input " + i + " was not consumed"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "orbusprecass")
    public static void precAssMenuKeepsOriginalSlotsAndData(GameTestHelper helper) {
        PrecAssEntity entity = new PrecAssEntity(BlockPos.ZERO, OrbusPrecassRegistration.MACHINE_PRECASS.get().defaultBlockState());
        entity.power = 54_321L;
        entity.maxPower = 250_000L;
        entity.setRecipe("precass.upgrade_overdive_ii", false);
        entity.progress = 0.25D;
        entity.didProcess = true;

        Player player = helper.makeMockPlayer();
        PrecAssMenu menu = new PrecAssMenu(0, player.getInventory(), entity, entity.data());
        if (menu.slots.size() != 58) { helper.fail("PrecAss menu has " + menu.slots.size() + " slots instead of 58"); return; }
        int[][] expected = {{152, 81}, {35, 126}, {152, 108}, {152, 126}, {8, 27}, {26, 27}, {44, 27},
                {8, 45}, {26, 45}, {44, 45}, {8, 63}, {26, 63}, {44, 63},
                {80, 27}, {98, 27}, {116, 63}, {8, 174}, {152, 232}};
        int[] indexes = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 21, 22, 57};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("PrecAss slot " + indexes[i] + " is at the wrong position"); return;
            }
        }
        if (menu.power() != 54_321L || menu.maxPower() != 250_000L || menu.progressPermille() != 250
                || !menu.didProcess() || menu.recipeIndex() < 0) {
            helper.fail("PrecAss menu data is wrong"); return;
        }
        if (menu.getSlot(13).mayPlace(new ItemStack(Items.DIRT))) { helper.fail("PrecAss output slot accepted an item"); return; }
        if (!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT))) { helper.fail("PrecAss battery slot refused a plain item"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "orbusprecass")
    public static void precAssSavesOriginalKeys(GameTestHelper helper) {
        PrecAssEntity entity = new PrecAssEntity(BlockPos.ZERO, OrbusPrecassRegistration.MACHINE_PRECASS.get().defaultBlockState());
        entity.setRecipe("precass.upgrade_overdive_i", true);
        entity.power = 12_345L;
        entity.maxPower = 678_900L;
        entity.progress = 0.5D;
        entity.inputTank.setTankType(HbmFluids.FLUE);
        entity.inputTank.setFill(1_234);
        entity.setItem(PrecAssEntity.SLOT_ITEM_INPUT, new ItemStack(Items.PAPER, 7));

        CompoundTag saved = entity.saveWithFullMetadata();
        if (saved.getLong("power") != 12_345L || saved.getLong("maxPower") != 678_900L
                || saved.getDouble("progress0") != 0.5D || !"precass.upgrade_overdive_i".equals(saved.getString("recipe0"))
                || !saved.getBoolean("restrictedMode") || saved.getInt("i") != 1_234
                || saved.getInt("i_type") != HbmFluids.FLUE.getId() || saved.getInt("o_max") != PrecAssEntity.TANK_CAPACITY) {
            helper.fail("PrecAss NBT does not use the original power/maxPower/progress0/recipe0/i/o keys"); return;
        }

        PrecAssEntity loaded = new PrecAssEntity(BlockPos.ZERO, OrbusPrecassRegistration.MACHINE_PRECASS.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 12_345L || loaded.maxPower != 678_900L || loaded.progress != 0.5D
                || !"precass.upgrade_overdive_i".equals(loaded.getRecipeId()) || !loaded.inputTank.getTankType().equals(HbmFluids.FLUE)
                || !loaded.getItem(PrecAssEntity.SLOT_ITEM_INPUT).is(Items.PAPER)) {
            helper.fail("PrecAss data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "orbusprecass")
    public static void precAssRecipeListHonoursPoolsAnd528(GameTestHelper helper) {
        List<PrecAssRecipe> all = PrecAssRecipes.all();
        if (all.isEmpty()) { helper.fail("No precision assembly recipes are registered"); return; }
        boolean built528 = false;
        for (PrecAssRecipe recipe : all) if (recipe.enable528()) built528 = true;
        if (!built528) { helper.fail("The 528 recipes are not built at all"); return; }

        for (PrecAssRecipe recipe : PrecAssRecipes.available(null)) {
            if (recipe.pool() != null || recipe.enable528()) { helper.fail("available(null) handed out a gated recipe"); return; }
        }

        boolean previous = PrecAssRecipes.ENABLE_528;
        try {
            PrecAssRecipes.ENABLE_528 = true;
            boolean gated = false;
            for (PrecAssRecipe recipe : PrecAssRecipes.available("528.chip")) {
                if (recipe.name().equals("precass.chip")) gated = true;
            }
            if (!gated) { helper.fail("Enabling 528 does not expose precass.chip with its blueprint pool"); return; }
            boolean leaked = false;
            for (PrecAssRecipe recipe : PrecAssRecipes.available(null)) {
                if (recipe.pool() != null) leaked = true;
            }
            if (leaked) { helper.fail("A pooled 528 recipe is available without a blueprint"); return; }
        } finally {
            PrecAssRecipes.ENABLE_528 = previous;
        }

        for (String skipped : PrecAssRecipes.SKIPPED) {
            if (PrecAssRecipes.byName(skipped) != null) { helper.fail("Skipped recipe " + skipped + " is registered"); return; }
        }
        helper.succeed();
    }

    private static OrbusEntity buildOrbus(GameTestHelper helper, BlockPos core) {
        BlockPos anchor = core.relative(FACING);
        BlockState state = OrbusPrecassRegistration.MACHINE_ORBUS.get().defaultBlockState().setValue(OrbusBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((OrbusBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof OrbusEntity orbus ? orbus : null;
    }

    private static PrecAssEntity buildPrecAss(GameTestHelper helper, BlockPos core) {
        BlockPos anchor = core.relative(FACING);
        BlockState state = OrbusPrecassRegistration.MACHINE_PRECASS.get().defaultBlockState().setValue(PrecAssBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((PrecAssBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof PrecAssEntity precAss ? precAss : null;
    }

    private static void tick(GameTestHelper helper, BlockPos core, PrecAssEntity entity) {
        BlockPos absolute = helper.absolutePos(core);
        PrecAssEntity.serverTick(helper.getLevel(), absolute, helper.getLevel().getBlockState(absolute), entity);
    }
}
