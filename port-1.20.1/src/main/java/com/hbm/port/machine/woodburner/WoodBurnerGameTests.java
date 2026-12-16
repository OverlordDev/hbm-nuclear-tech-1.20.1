package com.hbm.port.machine.woodburner;

import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.energy.PowerNet;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class WoodBurnerGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);
    /** ForgeHooks burn time of an oak log (300) times ModuleBurnTime.setLogTimeMod(4). */
    private static final int LOG_BURN = 1200;

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void placesCoreAndEightPartsForEveryFacing(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(ANCHOR);

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            if (!((WoodBurnerItem) WoodBurnerRegistration.WOOD_BURNER_ITEM.get()).place(placementContext(player, core)).consumesAction()) {
                helper.fail("Placement failed for facing " + facing);
                return;
            }

            BlockState state = helper.getLevel().getBlockState(core);
            if (!state.is(WoodBurnerRegistration.WOOD_BURNER.get()) || state.getValue(WoodBurnerBlock.FACING) != facing) {
                helper.fail("Core missing or rotated wrong for facing " + facing);
                return;
            }
            if (!(helper.getLevel().getBlockEntity(core) instanceof WoodBurnerEntity)) {
                helper.fail("Core has no wood burner block entity for facing " + facing);
                return;
            }

            List<BlockPos> ports = WoodBurnerLayout.portPositions(core, facing);
            List<BlockPos> expectedPorts = expectedPorts(core, facing);
            if (!new HashSet<>(ports).equals(new HashSet<>(expectedPorts))) {
                helper.fail("Port positions do not match the original getAllPorts for facing " + facing);
                return;
            }
            int parts = 0;
            int portParts = 0;
            for (BlockPos pos : WoodBurnerLayout.occupiedPositions(core)) {
                if (pos.equals(core)) continue;
                BlockState part = helper.getLevel().getBlockState(pos);
                if (!part.is(WoodBurnerRegistration.WOOD_BURNER_PART.get()) || !WoodBurnerPartBlock.core(pos, part).equals(core)) {
                    helper.fail("Part missing or pointing at another core for facing " + facing);
                    return;
                }
                boolean port = part.getValue(WoodBurnerPartBlock.PORT);
                if (port != ports.contains(pos)) {
                    helper.fail("Part at " + pos + " has the wrong port flag for facing " + facing);
                    return;
                }
                if (port) {
                    portParts++;
                    BlockEntity partEntity = helper.getLevel().getBlockEntity(pos);
                    if (!(partEntity instanceof WoodBurnerPartEntity)
                            || !partEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).isPresent()) {
                        helper.fail("Port at " + pos + " does not proxy the core inventory");
                        return;
                    }
                }
                parts++;
            }
            if (parts != 8) { helper.fail("Expected 8 parts for facing " + facing + " but found " + parts); return; }
            if (portParts != 2) { helper.fail("Expected 2 port parts for facing " + facing + " but found " + portParts); return; }

            helper.getLevel().destroyBlock(ports.get(0), false);
            for (BlockPos pos : WoodBurnerLayout.occupiedPositions(core)) {
                if (!helper.getLevel().getBlockState(pos).isAir()) { helper.fail("Breaking a part left the structure for facing " + facing); return; }
            }
            for (BlockPos pos : WoodBurnerLayout.occupiedPositions(core)) helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        BlockPos blocked = core.relative(Direction.WEST);
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.STONE.defaultBlockState());
        player.setYRot(yawFor(Direction.SOUTH));
        player.setYHeadRot(yawFor(Direction.SOUTH));
        if (((WoodBurnerItem) WoodBurnerRegistration.WOOD_BURNER_ITEM.get()).updatePlacementContext(placementContext(player, core)) != null) {
            helper.fail("Placement accepted an obstructed volume");
            return;
        }
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void breakingAnyPartDismantlesAndDropsOneMachine(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        player.setYRot(yawFor(Direction.SOUTH));
        player.setYHeadRot(yawFor(Direction.SOUTH));
        BlockPos core = helper.absolutePos(ANCHOR);
        ((WoodBurnerItem) WoodBurnerRegistration.WOOD_BURNER_ITEM.get()).place(placementContext(player, core));
        if (!(helper.getLevel().getBlockEntity(core) instanceof WoodBurnerEntity burner)) {
            helper.fail("Setup failed to place the wood burner");
            return;
        }
        burner.setItem(WoodBurnerEntity.SLOT_ASH, new ItemStack(Items.DIAMOND));

        BlockPos part = WoodBurnerLayout.portPositions(core, Direction.SOUTH).get(0);
        helper.getLevel().destroyBlock(part, false);

        for (BlockPos pos : WoodBurnerLayout.occupiedPositions(core)) {
            if (!helper.getLevel().getBlockState(pos).isAir()) { helper.fail("Structure survived the removal of a part"); return; }
        }
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4));
        long machines = drops.stream().filter(entity -> entity.getItem().is(WoodBurnerRegistration.WOOD_BURNER_ITEM.get())).count();
        boolean diamond = drops.stream().anyMatch(entity -> entity.getItem().is(Items.DIAMOND));
        if (machines != 1 || !diamond) {
            helper.fail("Break dropped " + machines + " machines, diamond=" + diamond);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void providerInterfaceAndLoadedState(GameTestHelper helper) {
        WoodBurnerEntity burner = place(helper);
        if (burner == null) { helper.fail("Missing wood burner block entity"); return; }
        IEnergyProvider provider = burner;
        if (provider.getMaxPower() != 100_000L || provider.getProviderSpeed() != 100_000L) {
            helper.fail("Provider capacity or speed differs from maxPower");
            return;
        }
        provider.setPower(1_234L);
        if (provider.getPower() != 1_234L) { helper.fail("setPower/getPower are not wired"); return; }
        provider.usePower(34L);
        if (provider.getPower() != 1_200L) { helper.fail("usePower did not subtract 34"); return; }

        if (!provider.isLoaded()) { helper.fail("Placed burner is not loaded"); return; }
        burner.setRemoved();
        if (provider.isLoaded()) { helper.fail("Removed burner still reports loaded"); return; }
        burner.clearRemoved();
        if (!provider.isLoaded()) { helper.fail("clearRemoved did not restore the loaded state"); return; }
        burner.onChunkUnloaded();
        if (provider.isLoaded()) { helper.fail("Unloaded chunk still reports a loaded burner"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void loadTickConsumesFuelWithoutPower(GameTestHelper helper) {
        WoodBurnerEntity burner = place(helper);
        if (burner == null) { helper.fail("Missing wood burner block entity"); return; }
        burner.setItem(WoodBurnerEntity.SLOT_FUEL, new ItemStack(Items.OAK_LOG, 2));
        burner.isOn = false;

        burner.tick();
        if (burner.burnTime != LOG_BURN || burner.maxBurnTime != LOG_BURN) {
            helper.fail("Load tick did not store the module burn time: " + burner.burnTime);
            return;
        }
        if (burner.power != 0L || burner.powerGen != 0) { helper.fail("Load tick produced power"); return; }
        if (burner.getItem(WoodBurnerEntity.SLOT_FUEL).getCount() != 1) { helper.fail("Load tick did not consume one fuel item"); return; }

        burner.tick();
        if (burner.burnTime != LOG_BURN || burner.power != 0L) { helper.fail("An off burner consumed burn time"); return; }

        burner.isOn = true;
        burner.tick();
        if (burner.burnTime != LOG_BURN - 1 || burner.power != 100L || burner.powerGen != 100) {
            helper.fail("On burner did not generate 100 HE and burn one tick");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void generationIsHundredPerTickWhenOn(GameTestHelper helper) {
        WoodBurnerEntity burner = place(helper);
        if (burner == null) { helper.fail("Missing wood burner block entity"); return; }
        burner.isOn = true;
        burner.setItem(WoodBurnerEntity.SLOT_FUEL, new ItemStack(Items.OAK_LOG));

        burner.tick();
        for (int i = 0; i < 10; i++) burner.tick();
        if (burner.power != 1_000L || burner.burnTime != LOG_BURN - 10 || burner.powerGen != 100) {
            helper.fail("Ten on ticks produced " + burner.power + " HE and burn time " + burner.burnTime);
            return;
        }

        burner.power = 99_950L;
        burner.burnTime = 50;
        burner.tick();
        if (burner.power != 100_000L || burner.burnTime != 49) {
            helper.fail("Power did not clamp to maxPower");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullPowerPausesBurning(GameTestHelper helper) {
        WoodBurnerEntity burner = place(helper);
        if (burner == null) { helper.fail("Missing wood burner block entity"); return; }
        burner.power = 100_000L;
        burner.burnTime = 100;
        burner.isOn = true;

        burner.tick();
        if (burner.burnTime != 100 || burner.power != 100_000L || burner.powerGen != 0) {
            helper.fail("Burner burned at full power");
            return;
        }

        burner.power = 99_999L;
        burner.tick();
        if (burner.burnTime != 99 || burner.power != 100_000L || burner.powerGen != 100) {
            helper.fail("Burner did not resume one tick below full power");
            return;
        }

        burner.tick();
        if (burner.burnTime != 99) { helper.fail("Burner kept burning again at full power"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ashThresholdAndTypes(GameTestHelper helper) {
        WoodBurnerEntity burner = place(helper);
        if (burner == null) { helper.fail("Missing wood burner block entity"); return; }

        burner.ashLevelWood = 1_999;
        burner.setItem(WoodBurnerEntity.SLOT_FUEL, new ItemStack(Items.OAK_LOG));
        burner.tick();
        if (!burner.getItem(WoodBurnerEntity.SLOT_ASH).is(HbmPort.ASH_WOOD.get()) || burner.getItem(WoodBurnerEntity.SLOT_ASH).getCount() != 1) {
            helper.fail("1999 + 1200 wood ash did not produce one wood ash item");
            return;
        }
        if (burner.ashLevelWood != 1_199) { helper.fail("Wood ash counter is " + burner.ashLevelWood + " instead of 1199"); return; }

        burner.burnTime = 0;
        burner.ashLevelWood = 1_199;
        burner.setItem(WoodBurnerEntity.SLOT_FUEL, new ItemStack(Items.OAK_LOG));
        burner.tick();
        if (burner.getItem(WoodBurnerEntity.SLOT_ASH).getCount() != 2 || burner.ashLevelWood != 399) {
            helper.fail("Second wood threshold did not grow the ash stack to 2 / 399");
            return;
        }

        burner.burnTime = 0;
        burner.setItem(WoodBurnerEntity.SLOT_ASH, ItemStack.EMPTY);
        burner.ashLevelCoal = 500;
        burner.setItem(WoodBurnerEntity.SLOT_FUEL, new ItemStack(Items.COAL));
        burner.tick();
        if (!burner.getItem(WoodBurnerEntity.SLOT_ASH).is(HbmPort.ASH_COAL.get()) || burner.ashLevelCoal != 100) {
            helper.fail("Coal did not produce coal ash with the original threshold");
            return;
        }

        burner.burnTime = 0;
        burner.ashLevelWood = 2_000;
        burner.setItem(WoodBurnerEntity.SLOT_ASH, new ItemStack(HbmPort.ASH_WOOD.get(), 64));
        burner.setItem(WoodBurnerEntity.SLOT_FUEL, new ItemStack(Items.OAK_LOG));
        burner.tick();
        if (burner.ashLevelWood != 3_200) { helper.fail("Full ash slot still consumed the ash counter"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        WoodBurnerEntity burner = place(helper);
        if (burner == null) { helper.fail("Missing wood burner block entity"); return; }
        burner.power = 54_321L;
        burner.burnTime = 600;
        burner.maxBurnTime = LOG_BURN;
        burner.isOn = true;
        burner.setItem(WoodBurnerEntity.SLOT_FUEL, new ItemStack(Items.OAK_LOG, 3));
        burner.setItem(WoodBurnerEntity.SLOT_ASH, new ItemStack(HbmPort.ASH_WOOD.get(), 2));
        burner.setItem(WoodBurnerEntity.SLOT_BATTERY, new ItemStack(Items.DIAMOND));

        CompoundTag tag = burner.saveWithFullMetadata();
        if (tag.getLong("power") != 54_321L || tag.getInt("burnTime") != 600 || tag.getInt("maxBurnTime") != LOG_BURN || !tag.getBoolean("isOn")) {
            helper.fail("NBT does not use the original keys/values");
            return;
        }

        WoodBurnerEntity restored = new WoodBurnerEntity(helper.absolutePos(ANCHOR), helper.getLevel().getBlockState(helper.absolutePos(ANCHOR)));
        restored.load(tag);
        if (restored.power != 54_321L || restored.burnTime != 600 || restored.maxBurnTime != LOG_BURN || !restored.isOn) {
            helper.fail("Power or burn state did not survive save and load");
            return;
        }
        if (restored.getItem(WoodBurnerEntity.SLOT_FUEL).getCount() != 3
                || !restored.getItem(WoodBurnerEntity.SLOT_ASH).is(HbmPort.ASH_WOOD.get())
                || restored.getItem(WoodBurnerEntity.SLOT_ASH).getCount() != 2
                || !restored.getItem(WoodBurnerEntity.SLOT_BATTERY).is(Items.DIAMOND)) {
            helper.fail("Inventory did not survive save and load");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuLayoutSlotsAndData(GameTestHelper helper) {
        WoodBurnerEntity burner = place(helper);
        if (burner == null) { helper.fail("Missing wood burner block entity"); return; }
        Player player = helper.makeMockPlayer();
        WoodBurnerMenu menu = new WoodBurnerMenu(0, player.getInventory(), burner, burner.data());
        if (menu.slots.size() != 42) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 42"); return; }

        int[][] machine = {{26, 18}, {26, 54}, {98, 54}, {98, 18}, {98, 36}, {143, 54}};
        for (int i = 0; i < machine.length; i++) {
            if (menu.getSlot(i).x != machine[i][0] || menu.getSlot(i).y != machine[i][1]) {
                helper.fail("Machine slot " + i + " is at the wrong position");
                return;
            }
        }
        if (menu.getSlot(6).x != 8 || menu.getSlot(6).y != 104 || menu.getSlot(33).x != 8 || menu.getSlot(33).y != 162
                || menu.getSlot(41).x != 152 || menu.getSlot(41).y != 162) {
            helper.fail("Player inventory or hotbar is at the wrong position");
            return;
        }
        if (!menu.getSlot(0).mayPlace(new ItemStack(Items.OAK_LOG)) || !menu.getSlot(0).mayPlace(new ItemStack(Items.COAL))
                || menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Fuel slot does not follow the burn module");
            return;
        }
        for (int i = 1; i < 6; i++) {
            if (menu.getSlot(i).mayPlace(new ItemStack(Items.OAK_LOG)) || menu.getSlot(i).mayPlace(new ItemStack(Items.DIAMOND))) {
                helper.fail("Slot " + i + " accepted an item but must be inert or take-only");
                return;
            }
        }
        if (!menu.getSlot(5).mayPlace(new ItemStack(BatteryRegistration.BATTERY_POTATO.get()))) {
            helper.fail("The battery slot rejects a battery item");
            return;
        }

        burner.power = 100_000L;
        burner.burnTime = 750;
        burner.maxBurnTime = 1_500;
        burner.isOn = true;
        if (menu.power() != 100_000 || menu.burnTime() != 750 || menu.maxBurnTime() != 1_500 || !menu.isOn()) {
            helper.fail("Menu data did not reconstruct the burner state");
            return;
        }
        if (!menu.clickMenuButton(player, WoodBurnerMenu.BUTTON_TOGGLE) || menu.isOn()) {
            helper.fail("ON/OFF menu button did not toggle the burner off");
            return;
        }
        if (!menu.clickMenuButton(player, WoodBurnerMenu.BUTTON_TOGGLE) || !menu.isOn()) {
            helper.fail("ON/OFF menu button did not toggle the burner on");
            return;
        }

        burner.isOn = false;
        menu.getSlot(6).set(new ItemStack(Items.OAK_LOG));
        menu.quickMoveStack(player, 6);
        if (menu.getSlot(6).hasItem() || burner.getItem(WoodBurnerEntity.SLOT_FUEL).getCount() != 1) {
            helper.fail("Shift-click did not move fuel into slot 0");
            return;
        }
        menu.quickMoveStack(player, 0);
        if (!burner.getItem(WoodBurnerEntity.SLOT_FUEL).isEmpty()) { helper.fail("Shift-click did not move the fuel back"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powerNetTransfersToReceiver(GameTestHelper helper) {
        WoodBurnerEntity burner = place(helper);
        if (burner == null) { helper.fail("Missing wood burner block entity"); return; }
        burner.setPower(1_000L);
        FakeReceiver receiver = new FakeReceiver(500);
        PowerNet net = new PowerNet();
        net.addProvider(burner);
        net.addReceiver(receiver);
        net.update();
        if (receiver.power != 500L || burner.getPower() != 500L || net.energyTracker != 500L) {
            helper.fail("PowerNet transfer failed: receiver=" + receiver.power + " provider=" + burner.getPower());
            return;
        }

        burner.setRemoved();
        receiver.power = 0L;
        net.update();
        if (receiver.power != 0L || net.providerCount() != 0) {
            helper.fail("PowerNet did not prune the removed burner");
            return;
        }
        burner.clearRemoved();
        helper.succeed();
    }

    private static WoodBurnerEntity place(GameTestHelper helper) {
        helper.setBlock(ANCHOR, WoodBurnerRegistration.WOOD_BURNER.get());
        return helper.getBlockEntity(ANCHOR) instanceof WoodBurnerEntity burner ? burner : null;
    }

    /** MachineWoodBurner.getAllPorts, written out per facing instead of reusing WoodBurnerLayout. */
    private static List<BlockPos> expectedPorts(BlockPos core, Direction facing) {
        return switch (facing) {
            case NORTH -> List.of(core.offset(0, 0, 1), core.offset(1, 0, 1));
            case SOUTH -> List.of(core.offset(0, 0, -1), core.offset(-1, 0, -1));
            case EAST -> List.of(core.offset(-1, 0, 0), core.offset(-1, 0, 1));
            case WEST -> List.of(core.offset(1, 0, 0), core.offset(1, 0, -1));
            default -> List.of();
        };
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos) {        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(WoodBurnerRegistration.WOOD_BURNER_ITEM.get()),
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

    private static final class FakeReceiver implements IEnergyReceiver {
        long power;
        final long max;
        FakeReceiver(long max) { this.max = max; }
        @Override public long getPower() { return power; }
        @Override public void setPower(long power) { this.power = power; }
        @Override public long getMaxPower() { return max; }
        @Override public boolean isLoaded() { return true; }
    }
}
