package com.hbm.port.machine.assembly;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.energy.PowerNet;
import com.hbm.port.machine.ShortSync;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AssemblyGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);
    private static final String RECIPE_COPPER = "hbm:assembly/plate_copper";

    private static final class FakeProvider implements IEnergyProvider {
        long power;
        final long max;
        FakeProvider(long power, long max) { this.power = power; this.max = max; }
        @Override public long getPower() { return power; }
        @Override public void setPower(long power) { this.power = power; }
        @Override public long getMaxPower() { return max; }
        @Override public boolean isLoaded() { return true; }
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void blockPlacesWithFacingAndDropsItself(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos pos = helper.absolutePos(ANCHOR);

        // The original is a 3 x 3 x 3 dummyable with offset 1 (dummyable3): the core lands one
        // cell behind the clicked anchor and the other 26 cells become invisible shells.
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            if (!placeBlock(player, pos).consumesAction()) { helper.fail("Placement failed for facing " + facing); return; }
            BlockPos core = AssemblyBlock.SHAPE.coreFromAnchor(pos, facing);
            BlockState state = helper.getLevel().getBlockState(core);
            if (!state.is(AssemblyRegistration.ASSEMBLY_MACHINE.get())) { helper.fail("Core block missing for facing " + facing + " at " + core); return; }
            if (state.getValue(AssemblyBlock.FACING) != facing) { helper.fail("Facing is wrong for " + facing); return; }
            for (BlockPos cell : AssemblyBlock.SHAPE.occupiedPositions(core, facing)) {
                if (!cell.equals(core) && !helper.getLevel().getBlockState(cell).is(AssemblyRegistration.ASSEMBLY_MACHINE_PART.get())) {
                    helper.fail("Shell missing for facing " + facing + " at " + cell); return;
                }
            }
            // Remove the core cell first: its onRemove dismantles the shells without a loot
            // drop; removing a shell first would dismantle with the core drop.
            helper.getLevel().setBlockAndUpdate(core, Blocks.AIR.defaultBlockState());
            for (BlockPos cell : AssemblyBlock.SHAPE.occupiedPositions(core, facing)) {
                helper.getLevel().setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
            }
        }

        player.setYRot(yawFor(Direction.NORTH));
        player.setYHeadRot(yawFor(Direction.NORTH));
        placeBlock(player, pos);
        helper.getLevel().destroyBlock(pos, true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4),
                entity -> entity.getItem().is(AssemblyRegistration.ASSEMBLY_MACHINE_ITEM.get()));
        int count = drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        if (drops.size() != 1 || count != 1) { helper.fail("Expected one assembly machine drop, got " + drops.size() + " stacks / " + count + " items"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndShortSyncData(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        entity.setPower(54_321L);
        entity.setRecipe(RECIPE_COPPER);
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        for (int i = 0; i < 20; i++) tick(helper, entity);
        if (entity.progress() < 0.3D) { helper.fail("Setup did not advance the recipe"); return; }

        Player player = helper.makeMockPlayer();
        AssemblyMenu menu = new AssemblyMenu(0, player.getInventory(), entity, entity.data());
        if (menu.slots.size() != 53) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 53"); return; }

        int[][] expected = {{152, 81}, {35, 126}, {152, 108}, {152, 126}, {8, 18}, {26, 18}, {44, 18}, {8, 36}, {44, 72}, {98, 45}, {8, 174}, {8, 192}, {8, 210}, {8, 232}};
        int[] indexes = {0, 1, 2, 3, 4, 5, 6, 7, 15, 16, 17, 26, 35, 44};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("Slot " + indexes[i] + " is at the wrong position");
                return;
            }
        }

        if (!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT))) { helper.fail("Battery slot stopped accepting the original plain-slot items"); return; }
        if (!menu.getSlot(1).mayPlace(BlueprintItem.make(AssemblyRecipes.POOL_PLATES)) || menu.getSlot(1).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Blueprint slot validation is wrong");
            return;
        }
        if (!menu.getSlot(2).mayPlace(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get())) || menu.getSlot(2).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Upgrade slot validation is wrong");
            return;
        }
        if (!menu.getSlot(4).mayPlace(new ItemStack(HbmPort.INGOT_COPPER.get())) || menu.getSlot(4).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Input slot validation does not use the selected recipe");
            return;
        }
        if (menu.getSlot(16).mayPlace(new ItemStack(HbmPort.PLATE_COPPER.get()))) { helper.fail("Output slot accepted an item"); return; }

        long power = entity.power();
        if (menu.power() != power || menu.maxPower() != entity.maxPower()) { helper.fail("Menu power values are wrong"); return; }
        if (menu.rawData(0) != ShortSync.low((int) power) || menu.rawData(1) != ShortSync.high((int) power)) { helper.fail("ShortSync words are wrong"); return; }
        if (ShortSync.join(menu.rawData(0), menu.rawData(1)) != power) { helper.fail("ShortSync join did not restore power"); return; }
        if (menu.progressPermille() != (int) Math.round(entity.progress() * 1000D)) { helper.fail("Progress sync is wrong"); return; }
        if (!menu.didProcess()) { helper.fail("didProcess was not synced"); return; }
        if (menu.recipeIndex() != 480 || menu.availableCount() != 561) { helper.fail("Recipe index/count is wrong: " + menu.recipeIndex() + "/" + menu.availableCount()); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesMatchPositionallyWithCounts(GameTestHelper helper) {
        // The excavator slice adds its machine recipe and the ten drill bits to the original sixteen.
        if (AssemblyRecipes.all(helper.getLevel()).size() != 564) { helper.fail("Expected 564 ported assembly recipes"); return; }

        AssemblyRecipe copper = (AssemblyRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(RECIPE_COPPER)).orElseThrow(() -> new IllegalStateException("Missing plate_copper recipe"));
        if (copper.duration() != 60 || copper.power() != 100L || !AssemblyRecipes.POOL_PLATES.equals(copper.pool())
                || !AssemblyRecipes.GROUP_PLATES.equals(copper.group()) || copper.inputCount() != 1 || copper.count(0) != 1) {
            helper.fail("plate_copper does not carry the original duration/power/pool/group values");
            return;
        }

        SimpleContainer container = new SimpleContainer(12);
        container.setItem(0, new ItemStack(HbmPort.INGOT_COPPER.get()));
        if (!copper.matchesInputs(container)) { helper.fail("Copper ingot did not match the copper plate recipe"); return; }
        container.setItem(0, new ItemStack(HbmPort.INGOT_STEEL.get()));
        if (copper.matchesInputs(container)) { helper.fail("Steel ingot matched the copper plate recipe"); return; }
        container.setItem(0, ItemStack.EMPTY);
        if (copper.matchesInputs(container)) { helper.fail("An empty slot matched the copper plate recipe"); return; }

        NonNullList<Ingredient> inputs = NonNullList.withSize(2, Ingredient.EMPTY);
        inputs.set(0, Ingredient.of(HbmPort.INGOT_COPPER.get()));
        inputs.set(1, Ingredient.of(Items.IRON_INGOT));
        AssemblyRecipe counted = new AssemblyRecipe(new ResourceLocation("hbm", "test_counted"), inputs, new int[]{2, 1},
                new ItemStack(HbmPort.PLATE_COPPER.get()), 20, 10L, null, null);
        SimpleContainer countedContainer = new SimpleContainer(12);
        countedContainer.setItem(0, new ItemStack(HbmPort.INGOT_COPPER.get(), 1));
        countedContainer.setItem(1, new ItemStack(Items.IRON_INGOT, 1));
        if (counted.matchesInputs(countedContainer)) { helper.fail("A one-item stack matched a two-item input count"); return; }
        countedContainer.setItem(0, new ItemStack(HbmPort.INGOT_COPPER.get(), 2));
        if (!counted.matchesInputs(countedContainer)) { helper.fail("A two-item stack did not match a two-item input count"); return; }
        countedContainer.setItem(0, new ItemStack(HbmPort.INGOT_COPPER.get(), 2));
        countedContainer.setItem(1, new ItemStack(Items.IRON_INGOT));
        countedContainer.setItem(3, new ItemStack(Items.DIRT));
        if (!counted.matchesInputs(countedContainer)) { helper.fail("Extra inputs outside the recipe length should be ignored"); return; }

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        AssemblyRecipe.Serializer serializer = (AssemblyRecipe.Serializer) AssemblyRegistration.ASSEMBLY_SERIALIZER.get();
        serializer.toNetwork(buffer, counted);
        AssemblyRecipe copy = serializer.fromNetwork(counted.getId(), buffer);
        if (buffer.readableBytes() != 0 || copy.inputCount() != 2 || copy.count(0) != 2 || copy.duration() != 20
                || copy.power() != 10L || !copy.input(1).test(new ItemStack(Items.IRON_INGOT))
                || !copy.output().is(HbmPort.PLATE_COPPER.get())) {
            helper.fail("The assembly recipe serializer did not round-trip");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void insufficientPowerStallsWithoutDraining(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setPower(99L);
        if (entity.maxPower() != 100_000L) { helper.fail("Base maxPower is not 100,000 HE"); return; }

        for (int i = 0; i < 10; i++) tick(helper, entity);
        if (entity.progress() != 0D || entity.power() != 99L || entity.didProcess()) { helper.fail("The machine processed below 100 HE"); return; }

        entity.setPower(100L);
        tick(helper, entity);
        if (Math.abs(entity.progress() - 1D / 60D) > 1E-9 || entity.power() != 0L || !entity.didProcess()) {
            helper.fail("The machine did not start at exactly 100 HE");
            return;
        }
        tick(helper, entity);
        if (entity.progress() != 0D || entity.power() != 0L) { helper.fail("Progress did not reset after the power ran out"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void completesAfterSixtyTicksAndConsumesInputsOnlyOnCompletion(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get(), 2));
        entity.setPower(100_000L);

        tick(helper, entity);
        if (entity.getItem(AssemblyEntity.SLOT_INPUT).getCount() != 2) { helper.fail("An input was consumed before completion"); return; }
        if (Math.abs(entity.progress() - 1D / 60D) > 1E-9 || entity.power() != 99_900L) { helper.fail("The first tick is wrong"); return; }

        for (int i = 1; i < 59; i++) tick(helper, entity);
        if (!entity.getItem(AssemblyEntity.SLOT_OUTPUT).isEmpty() || entity.getItem(AssemblyEntity.SLOT_INPUT).getCount() != 2) {
            helper.fail("Output or consumption happened before sixty ticks");
            return;
        }

        tick(helper, entity);
        ItemStack output = entity.getItem(AssemblyEntity.SLOT_OUTPUT);
        if (!output.is(HbmPort.PLATE_COPPER.get()) || output.getCount() != 1) { helper.fail("Sixty ticks did not produce one copper plate"); return; }
        if (entity.getItem(AssemblyEntity.SLOT_INPUT).getCount() != 1) { helper.fail("Exactly one input was not consumed"); return; }
        if (entity.progress() > 1E-9 || entity.power() != 94_000L || !entity.didProcess()) { helper.fail("Completion state is wrong"); return; }

        for (int i = 0; i < 60; i++) tick(helper, entity);
        output = entity.getItem(AssemblyEntity.SLOT_OUTPUT);
        if (output.getCount() != 2 || !entity.getItem(AssemblyEntity.SLOT_INPUT).isEmpty() || entity.power() != 88_000L) {
            helper.fail("The second completion did not consume the second input exactly once");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void outputBlockingStopsProcessing(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get(), 2));
        entity.setItem(AssemblyEntity.SLOT_OUTPUT, new ItemStack(Items.DIRT));
        entity.setPower(100_000L);

        for (int i = 0; i < 10; i++) tick(helper, entity);
        if (entity.progress() != 0D || entity.power() != 100_000L || !entity.getItem(AssemblyEntity.SLOT_OUTPUT).is(Items.DIRT)) {
            helper.fail("An incompatible output item did not block the machine");
            return;
        }

        entity.setItem(AssemblyEntity.SLOT_OUTPUT, new ItemStack(HbmPort.PLATE_COPPER.get(), 63));
        tick(helper, entity);
        if (entity.progress() <= 0D) { helper.fail("A 63/64 output did not accept one more plate"); return; }

        entity.setItem(AssemblyEntity.SLOT_OUTPUT, new ItemStack(HbmPort.PLATE_COPPER.get(), 64));
        tick(helper, entity);
        if (entity.progress() != 0D || entity.power() != 99_900L) { helper.fail("A full output stack did not block processing"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void upgradeEffectsMatchTheOriginalMath(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setItem(AssemblyEntity.SLOT_UPGRADE, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        entity.setPower(100_000L);

        for (int i = 0; i < 30; i++) tick(helper, entity);
        if (!entity.getItem(AssemblyEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("Speed III finished before the original double-precision completion tick"); return; }
        tick(helper, entity);
        if (!entity.getItem(AssemblyEntity.SLOT_OUTPUT).is(HbmPort.PLATE_COPPER.get()) || entity.power() != 87_600L) {
            helper.fail("Speed III did not use the original x2 speed and x4 power");
            return;
        }

        entity.clearContent();
        entity.setItem(AssemblyEntity.SLOT_BLUEPRINT, BlueprintItem.make(AssemblyRecipes.POOL_PLATES));
        entity.setRecipe(RECIPE_COPPER);
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setItem(AssemblyEntity.SLOT_UPGRADE, new ItemStack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        entity.setPower(100_000L);
        for (int i = 0; i < 60; i++) tick(helper, entity);
        if (!entity.getItem(AssemblyEntity.SLOT_OUTPUT).is(HbmPort.PLATE_COPPER.get()) || entity.power() != 98_500L) {
            helper.fail("Power III did not use the original x0.25 power");
            return;
        }

        entity.clearContent();
        entity.setItem(AssemblyEntity.SLOT_BLUEPRINT, BlueprintItem.make(AssemblyRecipes.POOL_PLATES));
        entity.setRecipe(RECIPE_COPPER);
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setItem(AssemblyEntity.SLOT_UPGRADE, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()));
        entity.setPower(100_000L);
        for (int i = 0; i < 30; i++) tick(helper, entity);
        if (!entity.getItem(AssemblyEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("Overdrive I finished before the original double-precision completion tick"); return; }
        tick(helper, entity);
        if (!entity.getItem(AssemblyEntity.SLOT_OUTPUT).is(HbmPort.PLATE_COPPER.get()) || entity.power() != 86_577L) {
            helper.fail("Overdrive I did not use the original speed/power values");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blueprintPoolGatesTheStoredRecipe(GameTestHelper helper) {
        helper.setBlock(ANCHOR, AssemblyRegistration.ASSEMBLY_MACHINE.get());
        AssemblyEntity entity = (AssemblyEntity) helper.getBlockEntity(ANCHOR);
        if (entity == null) { helper.fail("Missing assembly machine block entity"); return; }
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setRecipe(RECIPE_COPPER);
        entity.setPower(100_000L);

        tick(helper, entity);
        if (!"null".equals(entity.getRecipeId()) || entity.progress() != 0D) { helper.fail("A pooled recipe ran without a blueprint"); return; }

        entity.setItem(AssemblyEntity.SLOT_BLUEPRINT, BlueprintItem.make("alt.other"));
        entity.setRecipe(RECIPE_COPPER);
        tick(helper, entity);
        if (!"null".equals(entity.getRecipeId())) { helper.fail("A recipe from another blueprint pool was accepted"); return; }

        entity.setItem(AssemblyEntity.SLOT_BLUEPRINT, BlueprintItem.make(AssemblyRecipes.POOL_PLATES));
        if (!entity.getRecipeId().endsWith("assembly/ammo_arty_chlorine")) { helper.fail("A matching blueprint did not select the first available recipe"); return; }
        tick(helper, entity);
        entity.setRecipe(RECIPE_COPPER);
        tick(helper, entity);
        if (entity.progress() <= 0D || !entity.didProcess()) { helper.fail("The matching blueprint pool did not unlock the recipe"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sidedAutomationFollowsTheOriginalRules(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        int[] expected = {4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16};
        for (Direction side : Direction.values()) {
            if (!Arrays.equals(entity.getSlotsForFace(side), expected)) { helper.fail("Accessible slots are wrong on side " + side); return; }
        }

        if (!entity.canPlaceItemThroughFace(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()), Direction.NORTH)) {
            helper.fail("A recipe input was rejected by the sided insert rule");
            return;
        }
        if (entity.canPlaceItemThroughFace(AssemblyEntity.SLOT_INPUT, new ItemStack(Items.DIRT), Direction.NORTH)) { helper.fail("Dirt was accepted as a recipe input"); return; }
        if (!entity.canTakeItemThroughFace(AssemblyEntity.SLOT_OUTPUT, new ItemStack(HbmPort.PLATE_COPPER.get()), Direction.NORTH)) { helper.fail("The output slot cannot be extracted"); return; }
        if (entity.canTakeItemThroughFace(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()), Direction.NORTH)) { helper.fail("A valid input is extractable"); return; }

        entity.setItem(5, new ItemStack(Items.DIRT));
        if (!entity.isSlotClogged(5) || !entity.canTakeItemThroughFace(5, new ItemStack(Items.DIRT), Direction.NORTH)) {
            helper.fail("A clogged input slot is not extractable");
            return;
        }
        if (!entity.canPlaceItem(AssemblyEntity.SLOT_BATTERY, new ItemStack(Items.DIRT))) { helper.fail("The original plain battery slot rejected an item"); return; }
        if (entity.canPlaceItem(AssemblyEntity.SLOT_OUTPUT, new ItemStack(HbmPort.PLATE_COPPER.get()))) { helper.fail("The output slot accepted an item"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saveAndLoadKeepsPowerProgressRecipeAndItems(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get(), 3));
        entity.setPower(54_321L);
        for (int i = 0; i < 7; i++) tick(helper, entity);

        BlockPos pos = helper.absolutePos(ANCHOR);
        CompoundTag tag = entity.saveWithFullMetadata();
        AssemblyEntity restored = new AssemblyEntity(pos, entity.getBlockState());
        restored.load(tag);
        if (restored.power() != 53_621L || Math.abs(restored.progress() - 7D / 60D) > 1E-9) { helper.fail("Power or progress did not survive save and reload"); return; }
        if (!RECIPE_COPPER.equals(restored.getRecipeId())) { helper.fail("The selected recipe did not survive save and reload"); return; }
        if (restored.getItem(AssemblyEntity.SLOT_INPUT).getCount() != 3) { helper.fail("Input items did not survive save and reload"); return; }
        if (!AssemblyRecipes.POOL_PLATES.equals(BlueprintItem.pool(restored.getItem(AssemblyEntity.SLOT_BLUEPRINT)))) { helper.fail("The blueprint did not survive save and reload"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powerNetChargesTheMachineFromAProvider(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setPower(0L);

        FakeProvider provider = new FakeProvider(10_000L, 100_000L);
        PowerNet net = new PowerNet();
        net.addProvider(provider);
        net.addReceiver(entity);
        net.update();
        if (entity.power() != 10_000L || provider.power != 0L) { helper.fail("PowerNet did not fill the assembly machine"); return; }
        if (entity.getReceiverSpeed() != entity.getMaxPower()) { helper.fail("Receiver speed is not maxPower"); return; }

        tick(helper, entity);
        if (entity.power() != 9_900L || Math.abs(entity.progress() - 1D / 60D) > 1E-9) { helper.fail("The charged machine did not process at 100 HE/t"); return; }

        entity.setRemoved();
        if (entity.isLoaded()) { helper.fail("A removed machine still reports itself loaded"); return; }
        net.update();
        if (net.receiverCount() != 0) { helper.fail("PowerNet did not prune the removed machine"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipeCyclingIsDeterministicAndResetsProgress(GameTestHelper helper) {
        AssemblyEntity entity = setup(helper);
        entity.setRecipe(null);
        entity.cycleRecipe(1);
        // The excavator slice adds ten unpooled drill-bit recipes, so they sort ahead of hazcloth.
        if (!entity.getRecipeId().endsWith("assembly/ammo_arty_chlorine")) { helper.fail("First cycled recipe is " + entity.getRecipeId()); return; }
        entity.cycleRecipe(1);
        if (!entity.getRecipeId().endsWith("assembly/ammo_arty_mustard_gas")) { helper.fail("Second cycled recipe is " + entity.getRecipeId()); return; }
        entity.setRecipe(RECIPE_COPPER);
        entity.setItem(AssemblyEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        entity.setPower(100_000L);
        tick(helper, entity);
        if (entity.progress() <= 0D) { helper.fail("The cycled recipe did not start"); return; }
        entity.cycleRecipe(-1);
        if (!entity.getRecipeId().endsWith("plate_combine_steel") || entity.progress() != 0D) { helper.fail("Cycling backwards did not reset progress"); return; }

        Player player = helper.makeMockPlayer();
        AssemblyMenu menu = new AssemblyMenu(0, player.getInventory(), entity, entity.data());
        if (!menu.clickMenuButton(player, 0)) { helper.fail("The menu selector button was rejected"); return; }
        if (menu.recipeIndex() != 480) { helper.fail("The menu selector button did not cycle to copper"); return; }
        helper.succeed();
    }

    private static AssemblyEntity setup(GameTestHelper helper) {
        helper.setBlock(ANCHOR, AssemblyRegistration.ASSEMBLY_MACHINE.get());
        AssemblyEntity entity = (AssemblyEntity) helper.getBlockEntity(ANCHOR);
        if (entity == null) throw new IllegalStateException("Missing assembly machine block entity");
        entity.setItem(AssemblyEntity.SLOT_BLUEPRINT, BlueprintItem.make(AssemblyRecipes.POOL_PLATES));
        entity.setRecipe(RECIPE_COPPER);
        return entity;
    }

    private static void tick(GameTestHelper helper, AssemblyEntity entity) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        AssemblyEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), entity);
    }

    private static InteractionResult placeBlock(Player player, BlockPos pos) {
        BlockItem item = (BlockItem) AssemblyRegistration.ASSEMBLY_MACHINE_ITEM.get();
        return item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    private static float yawFor(Direction facing) {
        return switch (facing) {
            case NORTH -> 0F;
            case EAST -> 90F;
            case SOUTH -> 180F;
            case WEST -> 270F;
            default -> 0F;
        };
    }
}

