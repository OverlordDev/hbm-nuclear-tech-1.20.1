package com.hbm.port.machine.fel;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.silex.SilexBlock;
import com.hbm.port.machine.silex.SilexEntity;
import com.hbm.port.machine.silex.SilexRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the FEL: registration, the original 7 x 3 x 3 volume and its one energy port,
 * the 20,000,000 HE buffer and the 1,250 * 3^ordinal power table, the crystal-driven mode, the
 * 24 block beam (including the {@code i >= 5} SILEX rule, the obstacle stop and the transparent
 * pass-through), the on/off packet, the menu slots and the NBT keys.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FelGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);
    private static final Direction FACING = Direction.SOUTH;

    @GameTest(template = "empty")
    public static void registersOriginalBlocksItemsAndEntities(GameTestHelper helper) {
        if (SilexRegistration.MACHINE_FEL.get() == null || SilexRegistration.MACHINE_FEL_PART.get() == null
                || SilexRegistration.MACHINE_FEL_ENTITY.get() == null || SilexRegistration.MACHINE_FEL_PART_ENTITY.get() == null
                || SilexRegistration.MACHINE_FEL_MENU.get() == null || SilexRegistration.MACHINE_FEL_ITEM.get() == null) {
            helper.fail("A FEL registry object is missing"); return;
        }
        if (SilexRegistration.MACHINE_FEL.get().defaultBlockState().getValue(FelBlock.FACING) != Direction.NORTH) {
            helper.fail("The FEL has no horizontal facing state"); return;
        }
        if (SilexRegistration.MACHINE_FEL_PART.get().getLootTable() != net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY) {
            helper.fail("The FEL dummy should not have a loot table"); return;
        }
        List<String> ids = ItemFelCrystal.ids();
        List<FelWavelength> wavelengths = ItemFelCrystal.wavelengths();
        if (ids.size() != 5 || wavelengths.size() != 5) { helper.fail("Expected the five original crystals"); return; }
        for (int i = 0; i < ids.size(); i++) {
            net.minecraft.world.item.Item item = switch (i) {
                case 0 -> SilexRegistration.LASER_CRYSTAL_CO2.get();
                case 1 -> SilexRegistration.LASER_CRYSTAL_BISMUTH.get();
                case 2 -> SilexRegistration.LASER_CRYSTAL_CMB.get();
                case 3 -> SilexRegistration.LASER_CRYSTAL_DNT.get();
                default -> SilexRegistration.LASER_CRYSTAL_DIGAMMA.get();
            };
            if (!(item instanceof ItemFelCrystal crystal) || crystal.wavelength() != wavelengths.get(i)) {
                helper.fail("Crystal " + ids.get(i) + " does not carry " + wavelengths.get(i)); return;
            }
            if (new ItemStack(item).getMaxStackSize() != 1) { helper.fail("Crystal " + ids.get(i) + " is not stack size 1"); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void buildsTheOriginalVolumeAndSingleEnergyPort(GameTestHelper helper) {
        FelEntity fel = buildFel(helper, helper.absolutePos(CORE), FACING);
        if (fel == null) { helper.fail("FEL core was not created"); return; }

        if (!java.util.Arrays.equals(FelLayout.dimensions(), new int[]{2, 0, 4, 2, 1, 1}) || FelLayout.offset() != 2) {
            helper.fail("Dimensions/offset do not match the original {2,0,4,2,1,1}/2"); return;
        }
        if (FelLayout.VOLUME != 63) { helper.fail("The volume is not the original 63 cells"); return; }
        List<BlockPos> cells = FelLayout.occupiedPositions(CORE, FACING);
        if (cells.size() != 63) { helper.fail("occupiedPositions returned " + cells.size() + " cells"); return; }

        for (BlockPos pos : cells) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(SilexRegistration.MACHINE_FEL.get())) { helper.fail("Core missing"); return; }
                continue;
            }
            if (!state.is(SilexRegistration.MACHINE_FEL_PART.get())) { helper.fail("Part missing at " + pos + " (found " + state + ")"); return; }
            if (FelPartBlock.core(helper.absolutePos(pos), state).equals(helper.absolutePos(CORE))) {
                // expected
            } else {
                helper.fail("Part at " + pos + " does not resolve to the core"); return;
            }
        }

        if (FelLayout.occupiedPositions(CORE, FACING).stream().filter(pos -> pos.getY() > CORE.getY()).count() != 42) {
            helper.fail("The FEL is not three blocks tall"); return;
        }

        FelLayout.Port port = FelLayout.energyPort(CORE, FACING);
        if (!port.pos().equals(CORE.relative(FACING.getOpposite(), 4).above(1))) {
            helper.fail("The energy port is not four blocks behind the core at y+1"); return;
        }
        if (port.side() != FACING.getOpposite()) { helper.fail("The port does not point backwards"); return; }
        if (FelLayout.isPort(CORE, FACING, CORE) || FelLayout.highlightPorts(CORE, FACING).size() != 1) {
            helper.fail("The FEL must have exactly one port cell"); return;
        }
        if (!fel.canConnect(FACING.getOpposite()) || fel.canConnect(FACING) || fel.canConnect(Direction.UP)) {
            helper.fail("Energy may only connect at the back port"); return;
        }

        BlockPos portPos = helper.absolutePos(port.pos());
        if (!(helper.getLevel().getBlockEntity(portPos) instanceof FelPartEntity part) || part.getEnergyHandler() != fel) {
            helper.fail("The port dummy does not proxy to the FEL core"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : cells) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powerTableAndBufferMatchTheOriginal(GameTestHelper helper) {
        if (FelEntity.MAX_POWER != 20_000_000L || FelEntity.POWER_REQUIREMENT != 1_250) {
            helper.fail("The original 20,000,000 HE buffer / 1,250 base draw changed"); return;
        }
        int[] expected = {0, 3_750, 11_250, 33_750, 101_250, 303_750};
        FelWavelength[] values = FelWavelength.values();
        if (values.length != 6) { helper.fail("Expected six wavelengths"); return; }
        for (int i = 0; i < values.length; i++) {
            if (values[i].ordinal() != i) { helper.fail("Wavelength order changed at " + i); return; }
            if (values[i].powerRequirement() != expected[i]) {
                helper.fail(values[i] + " costs " + values[i].powerRequirement() + " instead of " + expected[i]); return;
            }
        }
        if (FelWavelength.NULL.powerRequirement() != 0 || FelWavelength.DRX.powerRequirement() != 1_250 * 243) {
            helper.fail("The 3^ordinal scaling is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crystalDrivesTheModeAndTheBufferIsVoidedWhenTooLow(GameTestHelper helper) {
        FelEntity fel = buildFel(helper, helper.absolutePos(CORE), FACING);
        if (fel == null) { helper.fail("FEL core was not created"); return; }

        fel.tick();
        if (fel.mode != FelWavelength.NULL || fel.isOn) { helper.fail("An off FEL must stay on NULL"); return; }

        fel.setItem(FelEntity.SLOT_CRYSTAL, new ItemStack(SilexRegistration.LASER_CRYSTAL_BISMUTH.get()));
        fel.tick();
        if (fel.mode != FelWavelength.NULL) { helper.fail("A crystal produced a mode while the FEL was off"); return; }

        fel.toggle();
        if (!fel.isOn) { helper.fail("toggle() did not switch the machine on"); return; }
        fel.power = FelEntity.MAX_POWER;
        fel.tick();
        if (fel.mode != FelWavelength.VISIBLE) { helper.fail("The bismuth crystal did not select VISIBLE"); return; }
        if (fel.power != FelEntity.MAX_POWER - 11_250L) {
            helper.fail("The VISIBLE draw is not 11,250 HE: " + fel.power); return;
        }

        // The original voids the buffer when it cannot pay the mode's draw.
        fel.power = 11_000L;
        fel.tick();
        if (fel.power != 0L) { helper.fail("An unpayable draw did not void the buffer: " + fel.power); return; }

        fel.setItem(FelEntity.SLOT_CRYSTAL, new ItemStack(Items.DIRT));
        fel.power = 100_000L;
        fel.tick();
        if (fel.mode != FelWavelength.NULL || fel.power != 100_000L) {
            helper.fail("A non-crystal item must keep the FEL on NULL without drawing power"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beamSetsSilexModeAtTheOriginalDistance(GameTestHelper helper) {
        BlockPos base = sandbox(helper);
        FelEntity fel = buildFel(helper, base, Direction.EAST);
        if (fel == null) { helper.fail("FEL core was not created"); return; }
        fel.setItem(FelEntity.SLOT_CRYSTAL, new ItemStack(SilexRegistration.LASER_CRYSTAL_CMB.get()));
        fel.toggle();
        fel.power = FelEntity.MAX_POWER;

        // A SILEX whose front face is at beam distance 5 (the smallest allowed) and whose core is
        // one block further, facing the same direction as the FEL.
        SilexEntity silex = buildSilex(helper, base.east(6), Direction.EAST);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }
        if (silex.mode != FelWavelength.NULL) {
            helper.fail("The SILEX did not start on NULL"); return;
        }

        fel.tick();
        if (silex.mode != FelWavelength.UV) {
            helper.fail("The beam did not set the SILEX mode at distance 5: " + silex.mode); return;
        }
        if (fel.missingValidSilex) { helper.fail("missingValidSilex was not cleared"); return; }
        if (fel.power != FelEntity.MAX_POWER - FelWavelength.UV.powerRequirement()) {
            helper.fail("The UV draw is wrong: " + fel.power); return;
        }
        if (fel.distance != FelLayout.BEAM_RANGE) {
            helper.fail("An unobstructed beam should report distance 24, got " + fel.distance); return;
        }

        // A SILEX facing the other way is equally valid (rotationIsValid allows opposite).
        SilexEntity opposite = buildSilex(helper, base.east(10), Direction.WEST);
        if (opposite == null) { helper.fail("Second SILEX core was not created"); return; }
        fel.tick();
        if (opposite.mode != FelWavelength.UV) { helper.fail("Opposite rotation was not accepted"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beamIsBlockedByObstaclesAndPassesTransparentOnes(GameTestHelper helper) {
        BlockPos base = sandbox(helper);
        FelEntity fel = buildFel(helper, base, Direction.EAST);
        if (fel == null) { helper.fail("FEL core was not created"); return; }
        fel.setItem(FelEntity.SLOT_CRYSTAL, new ItemStack(SilexRegistration.LASER_CRYSTAL_CO2.get()));
        fel.toggle();
        fel.power = FelEntity.MAX_POWER;

        BlockPos obstacle = base.east(12).above(1);
        BlockPos glass = base.east(8).above(1);
        helper.getLevel().setBlockAndUpdate(obstacle, Blocks.STONE.defaultBlockState());
        SilexEntity behind = buildSilex(helper, base.east(16), Direction.EAST);
        if (behind == null) { helper.fail("SILEX behind the obstacle was not created"); return; }

        fel.tick();
        if (fel.distance != 12) { helper.fail("The stone did not stop the beam at 12: " + fel.distance); return; }
        if (behind.mode != FelWavelength.NULL) { helper.fail("The beam passed through an opaque obstacle"); return; }

        helper.getLevel().removeBlock(obstacle, false);
        helper.getLevel().setBlockAndUpdate(glass, Blocks.GLASS.defaultBlockState());
        fel.tick();
        if (fel.distance != FelLayout.BEAM_RANGE) { helper.fail("Glass should not stop the beam: " + fel.distance); return; }
        if (behind.mode != FelWavelength.IR) { helper.fail("The beam did not reach the SILEX through glass"); return; }

        helper.getLevel().removeBlock(glass, false);
        helper.getLevel().removeBlock(behind.getBlockPos(), false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void closeSilexIsDestroyedLikeTheOriginal(GameTestHelper helper) {
        BlockPos base = sandbox(helper);
        FelEntity fel = buildFel(helper, base, Direction.EAST);
        if (fel == null) { helper.fail("FEL core was not created"); return; }
        fel.setItem(FelEntity.SLOT_CRYSTAL, new ItemStack(SilexRegistration.LASER_CRYSTAL_BISMUTH.get()));
        fel.toggle();
        fel.power = FelEntity.MAX_POWER;

        SilexEntity silex = buildSilex(helper, base.east(5), Direction.EAST);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }
        fel.tick();
        if (!helper.getLevel().getBlockState(silex.getBlockPos()).isAir()) {
            helper.fail("A SILEX closer than five blocks was not destroyed"); return;
        }
        if (silex.mode != FelWavelength.NULL) { helper.fail("A destroyed SILEX still received the mode"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndButton(GameTestHelper helper) {
        FelEntity fel = buildFel(helper, helper.absolutePos(CORE), FACING);
        if (fel == null) { helper.fail("FEL core was not created"); return; }
        var player = helper.makeMockPlayer();
        FelMenu menu = new FelMenu(0, player.getInventory(), fel, fel.data());
        if (menu.slots.size() != 2 + 36) { helper.fail("Expected the two machine slots and 36 player slots"); return; }
        if (menu.getSlot(0).getContainerSlot() != FelEntity.SLOT_BATTERY || menu.getSlot(1).getContainerSlot() != FelEntity.SLOT_CRYSTAL) {
            helper.fail("The battery/crystal slot order changed"); return;
        }
        if (menu.getSlot(0).x != 182 || menu.getSlot(0).y != 144 || menu.getSlot(1).x != 141 || menu.getSlot(1).y != 23) {
            helper.fail("The original slot coordinates changed"); return;
        }
        if (!menu.clickMenuButton(player, 2) || !fel.isOn) { helper.fail("The GUI button did not switch the FEL on"); return; }
        if (menu.clickMenuButton(player, 1)) { helper.fail("An unknown button id was accepted"); return; }
        if (!menu.quickMoveStack(player, 0).isEmpty()) { helper.fail("An empty slot quick-moved something"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nbtRoundTripKeepsPowerModeAndDistance(GameTestHelper helper) {
        FelEntity fel = buildFel(helper, helper.absolutePos(CORE), FACING);
        if (fel == null) { helper.fail("FEL core was not created"); return; }
        fel.power = 12_345_678L;
        fel.mode = FelWavelength.GAMMA;
        fel.isOn = true;
        fel.missingValidSilex = false;
        fel.distance = 17;
        fel.setItem(FelEntity.SLOT_CRYSTAL, new ItemStack(SilexRegistration.LASER_CRYSTAL_DNT.get()));

        CompoundTag tag = fel.saveWithoutMetadata();
        if (!"GAMMA".equals(tag.getString("mode")) || tag.getLong("power") != 12_345_678L
                || !tag.getBoolean("isOn") || tag.getBoolean("valid") || tag.getInt("distance") != 17) {
            helper.fail("The original NBT keys were not written"); return;
        }

        FelEntity loaded = new FelEntity(helper.absolutePos(CORE).offset(30, 0, 0), fel.getBlockState());
        loaded.load(tag);
        if (loaded.power != 12_345_678L || loaded.mode != FelWavelength.GAMMA || !loaded.isOn
                || loaded.missingValidSilex || loaded.distance != 17) {
            helper.fail("NBT did not restore the FEL state"); return;
        }
        if (!loaded.getItem(FelEntity.SLOT_CRYSTAL).is(SilexRegistration.LASER_CRYSTAL_DNT.get())) {
            helper.fail("NBT did not restore the crystal slot"); return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    /** A cleared sandbox ten blocks above the test structure so the 24 block beam cannot leak. */
    public static BlockPos sandbox(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(BlockPos.ZERO).above(10);
        for (int dx = -3; dx <= 27; dx++) {
            for (int dy = 0; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    BlockPos pos = base.offset(dx, dy, dz);
                    if (!helper.getLevel().getBlockState(pos).isAir()) helper.getLevel().removeBlock(pos, false);
                }
            }
        }
        return base;
    }

    public static FelEntity buildFel(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockState state = SilexRegistration.MACHINE_FEL.get().defaultBlockState().setValue(FelBlock.FACING, facing);
        BlockPos anchor = core.relative(facing, FelLayout.OFFSET);
        helper.getLevel().setBlockAndUpdate(anchor, state);
        ((FelBlock) state.getBlock()).setPlacedBy(helper.getLevel(), anchor, state, null, ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(core) instanceof FelEntity fel ? fel : null;
    }

    public static SilexEntity buildSilex(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockState state = SilexRegistration.MACHINE_SILEX.get().defaultBlockState().setValue(SilexBlock.FACING, facing);
        BlockPos anchor = core.relative(facing, 1);
        helper.getLevel().setBlockAndUpdate(anchor, state);
        ((SilexBlock) state.getBlock()).setPlacedBy(helper.getLevel(), anchor, state, null, ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(core) instanceof SilexEntity silex ? silex : null;
    }
}
