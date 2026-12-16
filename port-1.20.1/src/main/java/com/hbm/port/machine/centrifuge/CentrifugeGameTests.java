package com.hbm.port.machine.centrifuge;

import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.energy.PowerNet;
import com.hbm.port.material.MiscMaterials;
import com.hbm.port.material.NetherOres;
import com.hbm.port.material.NuclearMaterials;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class CentrifugeGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);

    private static final class FakeProvider implements IEnergyProvider {
        long power;
        long max;
        FakeProvider(long power, long max) { this.power = power; this.max = max; }
        @Override public long getPower() { return power; }
        @Override public void setPower(long power) { this.power = power; }
        @Override public long getMaxPower() { return max; }
        @Override public boolean isLoaded() { return true; }
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void placesCoreAndThreePartsForEveryFacing(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(ANCHOR);

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            if (!((BlockItem) CentrifugeRegistration.CENTRIFUGE_ITEM.get()).place(placementContext(player, core)).consumesAction()) {
                helper.fail("Placement failed for facing " + facing);
                return;
            }

            BlockState state = helper.getLevel().getBlockState(core);
            if (!state.is(CentrifugeRegistration.CENTRIFUGE.get()) || state.getValue(CentrifugeBlock.FACING) != facing) {
                helper.fail("Core missing or rotated wrong for facing " + facing);
                return;
            }

            for (int dy = 1; dy <= 3; dy++) {
                BlockPos partPos = core.above(dy);
                BlockState part = helper.getLevel().getBlockState(partPos);
                if (!part.is(CentrifugeRegistration.CENTRIFUGE_PART.get()) || part.getValue(CentrifugePartBlock.DY) != dy
                        || !CentrifugePartBlock.core(partPos, part).equals(core)) {
                    helper.fail("Part " + dy + " missing or pointing at another core for facing " + facing);
                    return;
                }
            }

            CentrifugeBlock.dismantle(helper.getLevel(), core, false);
            for (BlockPos pos : CentrifugeLayout.occupiedPositions(core)) helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        BlockPos blocked = core.above(2);
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.STONE.defaultBlockState());
        player.setYRot(yawFor(Direction.SOUTH));
        player.setYHeadRot(yawFor(Direction.SOUTH));
        if (((BlockItem) CentrifugeRegistration.CENTRIFUGE_ITEM.get()).place(placementContext(player, core)).consumesAction()) {
            helper.fail("Placement accepted an obstructed column");
            return;
        }
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void breakingOnePartDropsOneCore(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        player.setYRot(yawFor(Direction.SOUTH));
        player.setYHeadRot(yawFor(Direction.SOUTH));
        BlockPos core = helper.absolutePos(ANCHOR);
        ((BlockItem) CentrifugeRegistration.CENTRIFUGE_ITEM.get()).place(placementContext(player, core));
        if (!helper.getLevel().getBlockState(core).is(CentrifugeRegistration.CENTRIFUGE.get())) {
            helper.fail("Setup failed to place the centrifuge");
            return;
        }

        helper.getLevel().destroyBlock(core.above(2), false);
        for (BlockPos pos : CentrifugeLayout.occupiedPositions(core)) {
            if (!helper.getLevel().getBlockState(pos).isAir()) { helper.fail("Structure survived the removal of a part"); return; }
        }
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4),
                entity -> entity.getItem().is(CentrifugeRegistration.CENTRIFUGE_ITEM.get()));
        int count = drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        if (drops.size() != 1 || count != 1) { helper.fail("Expected exactly one centrifuge drop, got " + drops.size() + " stacks / " + count + " items"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlots(GameTestHelper helper) {
        CentrifugeEntity centrifuge = setup(helper);
        Player player = helper.makeMockPlayer();
        CentrifugeMenu menu = new CentrifugeMenu(0, player.getInventory(), centrifuge, centrifuge.data());
        if (menu.slots.size() != 44) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 44"); return; }

        int[][] expected = {{44, 57}, {8, 57}, {70, 57}, {90, 57}, {110, 57}, {130, 57}, {156, 31}, {156, 49}, {11, 107}, {11, 143}, {11, 165}};
        int[] indexes = {0, 1, 2, 3, 4, 5, 6, 7, 8, 26, 35};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("Slot " + indexes[i] + " is at the wrong position");
                return;
            }
        }
        if (!menu.getSlot(0).mayPlace(new ItemStack(NuclearMaterials.block("ore_uranium"))) || menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Input slot validation does not use the centrifuge recipes");
            return;
        }
        if (menu.getSlot(1).mayPlace(new ItemStack(Items.REDSTONE)) || menu.getSlot(2).mayPlace(new ItemStack(Items.REDSTONE))
                || menu.getSlot(6).mayPlace(new ItemStack(Items.REDSTONE)) || menu.getSlot(7).mayPlace(new ItemStack(Items.REDSTONE))) {
            helper.fail("A battery, output or upgrade slot accepted a non-battery item");
            return;
        }
        if (!menu.getSlot(1).mayPlace(new ItemStack(BatteryRegistration.BATTERY_POTATO.get()))) {
            helper.fail("The battery slot rejects a battery item");
            return;
        }

        centrifuge.power = 54_321L;
        centrifuge.progress = 150;
        if (menu.power() != 54_321L || menu.progress() != 150 || menu.maxPower() != 100_000L || menu.maxProgress() != 200) {
            helper.fail("Menu data did not reconstruct power/progress above the short range");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesMatchThePortedOriginals(GameTestHelper helper) {
        Item powderCoal = HbmPort.POWDER_COAL.get();
        Item powderLignite = HbmPort.POWDER_LIGNITE.get();
        Item powderUranium = NuclearMaterials.item("powder_uranium");
        Item powderThorium = NuclearMaterials.item("powder_thorium");
        Item powderPlutonium = NuclearMaterials.item("powder_plutonium");
        Item nuggetRa226 = NuclearMaterials.item("nugget_ra226");
        Item nuggetPolonium = NuclearMaterials.item("nugget_polonium");
        Item oreUranium = NuclearMaterials.block("ore_uranium").asItem();
        Item oreThorium = NuclearMaterials.block("ore_thorium").asItem();

        requireOutput(helper, new ItemStack(Items.COAL_ORE), new Object[]{powderCoal, 2, powderCoal, 2, powderCoal, 2, Items.GRAVEL, 1});
        requireOutput(helper, new ItemStack(Items.DEEPSLATE_COAL_ORE), new Object[]{powderCoal, 2, powderCoal, 2, powderCoal, 2, Items.GRAVEL, 1});
        requireOutput(helper, new ItemStack(HbmPort.ORE_LIGNITE.get()), new Object[]{powderLignite, 2, powderLignite, 2, powderLignite, 2, Items.GRAVEL, 1});
        requireOutput(helper, new ItemStack(oreUranium), new Object[]{powderUranium, 1, powderUranium, 1, nuggetRa226, 1, Items.GRAVEL, 1});
        requireOutput(helper, new ItemStack(NetherOres.block("uranium")), new Object[]{powderUranium, 1, powderUranium, 1, nuggetRa226, 1, Items.GRAVEL, 1});
        requireOutput(helper, new ItemStack(oreThorium), new Object[]{powderThorium, 1, powderThorium, 1, powderUranium, 1, Items.GRAVEL, 1});
        requireOutput(helper, new ItemStack(NetherOres.block("plutonium")), new Object[]{powderPlutonium, 1, powderPlutonium, 1, nuggetPolonium, 3, Items.GRAVEL, 1});
        requireOutput(helper, new ItemStack(Items.REDSTONE_ORE), new Object[]{Items.REDSTONE, 3, Items.REDSTONE, 3, MiscMaterials.item("ingot_mercury"), 1, Items.GRAVEL, 1});
        requireOutput(helper, new ItemStack(Items.DEEPSLATE_REDSTONE_ORE), new Object[]{Items.REDSTONE, 3, Items.REDSTONE, 3, MiscMaterials.item("ingot_mercury"), 1, Items.GRAVEL, 1});

        if (CentrifugeRecipes.getOutput(helper.getLevel(), new ItemStack(Items.DIRT)) != null) {
            helper.fail("A dirt stack matched a centrifuge recipe");
            return;
        }

        Recipe<?> raw = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "centrifuge_coal_ore"))
                .orElseThrow(() -> new IllegalStateException("Missing centrifuge_coal_ore recipe"));
        CentrifugeRecipe coal = (CentrifugeRecipe) raw;
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        CentrifugeRecipe.Serializer serializer = (CentrifugeRecipe.Serializer) CentrifugeRegistration.CENTRIFUGE_SERIALIZER.get();
        serializer.toNetwork(buffer, coal);
        CentrifugeRecipe copy = serializer.fromNetwork(coal.getId(), buffer);
        ItemStack[] outputs = copy.copyOutputs();
        if (buffer.readableBytes() != 0 || !copy.getIngredients().get(0).test(new ItemStack(Items.COAL_ORE))
                || !outputs[0].is(powderCoal) || outputs[0].getCount() != 2
                || !outputs[1].is(powderCoal) || outputs[1].getCount() != 2
                || !outputs[2].is(powderCoal) || outputs[2].getCount() != 2
                || !outputs[3].is(Items.GRAVEL) || outputs[3].getCount() != 1) {
            helper.fail("The centrifuge recipe serializer did not round-trip");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void consumesPowerAndProcessesAtTheOriginalRate(GameTestHelper helper) {
        CentrifugeEntity centrifuge = setup(helper);
        centrifuge.setItem(CentrifugeEntity.SLOT_INPUT, new ItemStack(Items.COAL_ORE));
        centrifuge.power = 100_000L;

        tick(centrifuge);
        if (centrifuge.progress != 1 || centrifuge.power != 100_000L) {
            helper.fail("The first tick consumed power before a process existed: progress=" + centrifuge.progress + " power=" + centrifuge.power);
            return;
        }

        for (int i = 1; i < 199; i++) tick(centrifuge);
        if (centrifuge.progress != 199 || centrifuge.power != 60_400L) {
            helper.fail("Progress after 199 ticks is " + centrifuge.progress + " with " + centrifuge.power + " HE");
            return;
        }

        tick(centrifuge);
        if (centrifuge.power != 60_200L || centrifuge.progress != 0 || !centrifuge.getItem(0).isEmpty()) {
            helper.fail("The process did not complete after 200 ticks at 200 HE/t: power=" + centrifuge.power);
            return;
        }
        for (int i = 0; i < 3; i++) {
            ItemStack output = centrifuge.getItem(CentrifugeEntity.SLOT_OUTPUT + i);
            if (!output.is(HbmPort.POWDER_COAL.get()) || output.getCount() != 2) {
                helper.fail("Output slot " + i + " does not hold two coal powder");
                return;
            }
        }
        if (!centrifuge.getItem(5).is(Items.GRAVEL) || centrifuge.getItem(5).getCount() != 1) {
            helper.fail("Gravel byproduct missing");
            return;
        }

        tick(centrifuge);
        if (centrifuge.progress != 0 || centrifuge.power != 60_200L || centrifuge.isProgressing) {
            helper.fail("The machine kept consuming power with an empty input");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powerBelowConsumptionDoesNotProcess(GameTestHelper helper) {
        CentrifugeEntity centrifuge = setup(helper);
        centrifuge.setItem(CentrifugeEntity.SLOT_INPUT, new ItemStack(Items.COAL_ORE));
        centrifuge.power = 1L;

        tick(centrifuge);
        if (centrifuge.progress != 1 || centrifuge.power != 1L) { helper.fail("A one-power machine did not start"); return; }

        tick(centrifuge);
        if (centrifuge.progress != 0 || centrifuge.power != 0L || centrifuge.isProgressing) {
            helper.fail("A one-power machine did not drain to zero and reset progress");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blocksWhenAnyOutputIsFull(GameTestHelper helper) {
        CentrifugeEntity centrifuge = setup(helper);
        centrifuge.setItem(CentrifugeEntity.SLOT_INPUT, new ItemStack(Items.COAL_ORE));
        centrifuge.power = 1_000L;
        for (int i = 0; i < 3; i++) centrifuge.setItem(CentrifugeEntity.SLOT_OUTPUT + i, new ItemStack(HbmPort.POWDER_COAL.get(), 63));
        centrifuge.setItem(5, new ItemStack(Items.GRAVEL, 63));
        if (centrifuge.canProcess()) { helper.fail("Three output slots with 63/64 ignored the two-item recipe output"); return; }

        tick(centrifuge);
        if (centrifuge.progress != 0 || centrifuge.power != 1_000L) { helper.fail("A blocked machine consumed power"); return; }

        for (int i = 0; i < 3; i++) centrifuge.setItem(CentrifugeEntity.SLOT_OUTPUT + i, new ItemStack(HbmPort.POWDER_COAL.get(), 62));
        if (!centrifuge.canProcess()) { helper.fail("62+2 coal powder did not fit into a 64 stack"); return; }
        tick(centrifuge);
        if (centrifuge.progress != 1 || centrifuge.power != 1_000L) { helper.fail("A fitting output did not process"); return; }

        centrifuge.setItem(5, new ItemStack(Items.GRAVEL, 64));
        tick(centrifuge);
        if (centrifuge.progress != 0 || centrifuge.power != 800L || centrifuge.isProgressing) {
            helper.fail("A full gravel byproduct slot did not stop the process");
            return;
        }

        for (int i = 2; i <= 5; i++) centrifuge.setItem(i, new ItemStack(i == 5 ? Items.GRAVEL : HbmPort.POWDER_COAL.get(), 64));
        if (centrifuge.canProcess()) { helper.fail("Fully filled outputs were accepted"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saveAndLoadRestoresPowerProgressAndItems(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        CentrifugeEntity centrifuge = setup(helper);
        centrifuge.setItem(CentrifugeEntity.SLOT_INPUT, new ItemStack(NuclearMaterials.block("ore_uranium")));
        centrifuge.setItem(CentrifugeEntity.SLOT_OUTPUT, new ItemStack(NuclearMaterials.item("powder_uranium"), 5));
        centrifuge.power = 54_321L;
        centrifuge.progress = 123;

        CompoundTag tag = centrifuge.saveWithFullMetadata();
        CentrifugeEntity restored = new CentrifugeEntity(core, centrifuge.getBlockState());
        restored.load(tag);
        if (restored.power != 54_321L || restored.progress != 123
                || !restored.getItem(0).is(NuclearMaterials.block("ore_uranium").asItem())
                || !restored.getItem(2).is(NuclearMaterials.item("powder_uranium")) || restored.getItem(2).getCount() != 5) {
            helper.fail("Power, progress or inventory did not survive save and reload");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sidedAutomationFollowsTheOriginalRules(GameTestHelper helper) {
        CentrifugeEntity centrifuge = setup(helper);
        int[] expected = {0, 2, 3, 4, 5};
        for (Direction side : Direction.values()) {
            if (!Arrays.equals(centrifuge.getSlotsForFace(side), expected)) {
                helper.fail("Accessible slots are not {0,2,3,4,5} on side " + side);
                return;
            }
        }
        if (!centrifuge.canPlaceItemThroughFace(0, new ItemStack(Items.COAL_ORE), Direction.UP)) { helper.fail("Input rejected a valid recipe item"); return; }
        if (centrifuge.canPlaceItemThroughFace(0, new ItemStack(Items.DIRT), Direction.UP)) { helper.fail("Input accepted an item without a recipe"); return; }
        if (centrifuge.canPlaceItemThroughFace(2, new ItemStack(HbmPort.POWDER_COAL.get()), Direction.UP)) { helper.fail("Output slot can be filled"); return; }
        if (centrifuge.canPlaceItemThroughFace(1, new ItemStack(Items.REDSTONE), Direction.UP)) { helper.fail("Battery slot can be filled"); return; }
        if (!centrifuge.canTakeItemThroughFace(2, new ItemStack(HbmPort.POWDER_COAL.get()), Direction.DOWN)) { helper.fail("Output cannot be extracted"); return; }
        if (centrifuge.canTakeItemThroughFace(0, new ItemStack(Items.COAL_ORE), Direction.DOWN)) { helper.fail("Input can be extracted"); return; }
        if (centrifuge.canTakeItemThroughFace(1, new ItemStack(Items.REDSTONE), Direction.DOWN)) { helper.fail("canExtractItem(i > 1) rule changed"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powerNetTransfersIntoTheReceiver(GameTestHelper helper) {
        CentrifugeEntity centrifuge = setup(helper);
        FakeProvider provider = new FakeProvider(100_000L, 100_000L);
        PowerNet net = new PowerNet();
        net.addProvider(provider);
        net.addReceiver(centrifuge);
        net.update();
        if (centrifuge.power != 100_000L || provider.power != 0L) {
            helper.fail("PowerNet did not fill the centrifuge: stored=" + centrifuge.power + " provider=" + provider.power);
            return;
        }
        if (centrifuge.getReceiverSpeed() != 100_000L || centrifuge.getMaxPower() != 100_000L) {
            helper.fail("Receiver speed or capacity differs from maxPower");
            return;
        }

        provider.power = 5_000L;
        centrifuge.setPower(0L);
        net.update();
        if (centrifuge.power != 5_000L || provider.power != 0L) { helper.fail("PowerNet did not transfer a partial amount"); return; }

        centrifuge.setRemoved();
        if (centrifuge.isLoaded()) { helper.fail("A removed receiver is still loaded"); return; }
        net.update();
        if (net.receiverCount() != 0) { helper.fail("PowerNet did not prune the removed centrifuge"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void recipeChangeResetsProgress(GameTestHelper helper) {
        CentrifugeEntity centrifuge = setup(helper);
        centrifuge.setItem(CentrifugeEntity.SLOT_INPUT, new ItemStack(Items.COAL_ORE));
        centrifuge.power = 100_000L;
        centrifuge.progress = 150;
        tick(centrifuge);
        if (centrifuge.progress != 151 || centrifuge.power != 99_800L) { helper.fail("The initial process did not advance"); return; }

        centrifuge.setItem(CentrifugeEntity.SLOT_INPUT, new ItemStack(NuclearMaterials.block("ore_uranium")));
        tick(centrifuge);
        if (centrifuge.progress != 1 || centrifuge.power != 99_800L) {
            helper.fail("Changing the recipe did not reset progress: " + centrifuge.progress);
            return;
        }

        for (int i = 1; i < 199; i++) tick(centrifuge);
        tick(centrifuge);
        if (!centrifuge.getItem(0).isEmpty() || !centrifuge.getItem(2).is(NuclearMaterials.item("powder_uranium"))
                || centrifuge.getItem(2).getCount() != 1
                || !centrifuge.getItem(4).is(NuclearMaterials.item("nugget_ra226"))
                || !centrifuge.getItem(5).is(Items.GRAVEL)) {
            helper.fail("The replacement recipe did not produce uranium powder, radium and gravel");
            return;
        }
        helper.succeed();
    }

    private static CentrifugeEntity setup(GameTestHelper helper) {
        helper.setBlock(ANCHOR, CentrifugeRegistration.CENTRIFUGE.get());
        CentrifugeEntity centrifuge = (CentrifugeEntity) helper.getBlockEntity(ANCHOR);
        if (centrifuge == null) throw new IllegalStateException("Missing centrifuge block entity");
        return centrifuge;
    }

    private static void tick(CentrifugeEntity centrifuge) { centrifuge.serverTick(); }

    private static void requireOutput(GameTestHelper helper, ItemStack input, Object[] expected) {
        ItemStack[] outputs = CentrifugeRecipes.getOutput(helper.getLevel(), input);
        if (outputs == null) { helper.fail("No centrifuge recipe for " + input); return; }
        for (int i = 0; i < 4; i++) {
            Item item = (Item) expected[i * 2];
            int count = (Integer) expected[i * 2 + 1];
            if (!outputs[i].is(item) || outputs[i].getCount() != count) {
                helper.fail("Wrong output " + i + " for " + input + ": " + outputs[i]);
                return;
            }
        }
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(CentrifugeRegistration.CENTRIFUGE_ITEM.get()),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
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
