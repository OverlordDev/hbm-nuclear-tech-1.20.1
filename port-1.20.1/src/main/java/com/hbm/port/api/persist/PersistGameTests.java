package com.hbm.port.api.persist;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.block.fluidvalves.FluidValvesRegistration;
import com.hbm.port.block.machines5.Machines5Registration;
import com.hbm.port.block.tanks.TanksRegistration;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.battery.BatteryFormat;
import com.hbm.port.machine.battery.BatteryReddEntity;
import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.machine.battery.BatteryTankEntity;
import com.hbm.port.machine.deuterium.BigAssTankEntity;
import com.hbm.port.machine.deuterium.DeuteriumRegistration;
import com.hbm.port.machine.industrial.HydrotreaterEntity;
import com.hbm.port.machine.industrial.IndustrialRegistration;
import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.machine.oil.PumpjackEntity;
import com.hbm.port.machine.oil.RefineryEntity;
import com.hbm.port.machine.oil.RefineryRegistration;
import com.hbm.port.machine.orbusprecass.OrbusEntity;
import com.hbm.port.machine.orbusprecass.OrbusPrecassRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.MachineFluidTankEntity;
import com.hbm.port.machine.storage.TankRegistration;
import com.hbm.port.machine.turbinereformer.ReformerEntity;
import com.hbm.port.machine.turbinereformer.TurbineReformerRegistration;
import com.hbm.port.machine.utilmachines.FrackingTowerEntity;
import com.hbm.port.machine.utilmachines.UtilMachinesRegistration;
import com.mojang.authlib.GameProfile;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the persistent machine-item NBT port (batch {@code persist1}).
 *
 * <p>Every expectation is the 1.7.10 {@code IPersistentNBT}/{@code IPersistentInfoProvider}
 * behaviour: the {@code persistent} sub-compound (or flat oil-drill keys) on the dropped
 * item, the exact fields each original {@code writeNBT}/{@code readNBT} pair carries, the
 * barrel mode read from the never-written {@code "nbt"} key, placement restore through
 * {@code setPlacedBy}, creative breaks dropping nothing, and tooltip lines gated on the
 * {@code persistent} key (which the flat oil-drill tags never satisfy).</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PersistGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final BlockPos POS_B = new BlockPos(4, 1, 1);
    private static final BlockPos POS_C = new BlockPos(7, 1, 1);

    private static BlockEntity placeCore(GameTestHelper h, BlockPos pos, Block block) {
        h.setBlock(pos, block);
        return h.getBlockEntity(pos);
    }

    private static ItemStack dropOf(GameTestHelper h, BlockPos pos, BlockEntity be) {
        BlockState state = h.getLevel().getBlockState(h.absolutePos(pos));
        List<ItemStack> drops = Block.getDrops(state, h.getLevel(), h.absolutePos(pos), be);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(state.getBlock().asItem()), "single block-item drop at " + pos);
        return drops.get(0);
    }

    private static CompoundTag persistent(GameTestHelper h, ItemStack drop) {
        CompoundTag tag = drop.getTagElement(IPersistentNBT.NBT_PERSISTENT_KEY);
        h.assertTrue(tag != null, "drop carries the persistent tag");
        return tag;
    }

    private static void assertTank(GameTestHelper h, CompoundTag data, String prefix, int fill, int max, HbmFluid fluid) {
        h.assertTrue(data.getInt(prefix) == fill && data.getInt(prefix + "_max") == max
                && data.getInt(prefix + "_type") == fluid.getId(),
                "tank keys for prefix " + prefix);
    }

    private static Component tankLine(int fill, int max, HbmFluid fluid) {
        return Component.literal(fill + "/" + max + "mB ")
                .append(Component.translatable(fluid.getUnlocalizedName())).withStyle(ChatFormatting.YELLOW);
    }

    private static List<Component> tooltipOf(ItemStack stack) {
        List<Component> list = new ArrayList<>();
        stack.getItem().appendHoverText(stack, null, list, TooltipFlag.NORMAL);
        return list;
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void batteryPersistentDropRestoresExactState(GameTestHelper h) {
        BatteryEntity battery = (BatteryEntity) placeCore(h, POS, BatteryRegistration.MACHINE_BATTERY.get());
        battery.power = 123456L;
        battery.prevPowerState = 122999L;
        battery.redLow = 1;
        battery.redHigh = 3;
        battery.setPriority(com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority.NORMAL);
        ItemStack drop = dropOf(h, POS, battery);
        CompoundTag data = persistent(h, drop);
        h.assertTrue(drop.getTag().getAllKeys().equals(Set.of("persistent")), "only the persistent sub-compound is carried");
        h.assertTrue(data.getAllKeys().equals(Set.of("power", "prevPowerState", "redLow", "redHigh", "priority")),
                "battery persistent keys are exactly the original five");
        h.assertTrue(data.getLong("power") == 123456L && data.getLong("prevPowerState") == 122999L
                && data.getShort("redLow") == 1 && data.getShort("redHigh") == 3 && data.getInt("priority") == 2,
                "battery persistent values");
        h.setBlock(POS, Blocks.AIR);
        BatteryEntity fresh = (BatteryEntity) placeCore(h, POS, BatteryRegistration.MACHINE_BATTERY.get());
        fresh.getBlockState().getBlock().setPlacedBy(h.getLevel(), h.absolutePos(POS), fresh.getBlockState(), h.makeMockPlayer(), drop);
        h.assertTrue(fresh.power == 123456L && fresh.prevPowerState == 122999L && fresh.redLow == 1 && fresh.redHigh == 3
                && fresh.priority.ordinal() == 2, "placement restores the exact battery state");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void batteryTooltipLinesExactAndGated(GameTestHelper h) {
        ItemStack tagged = new ItemStack(BatteryRegistration.MACHINE_BATTERY.get());
        CompoundTag data = new CompoundTag();
        data.putLong("power", 500000L);
        tagged.getOrCreateTag().put(IPersistentNBT.NBT_PERSISTENT_KEY, data);
        List<Component> tooltip = tooltipOf(tagged);
        long capacity = 1_000_000L;
        List<Component> expected = List.of(
                Component.literal("Stores up to " + BatteryFormat.shortNumber(capacity) + "HE").withStyle(ChatFormatting.GOLD),
                Component.literal("Charge speed: " + BatteryFormat.shortNumber(capacity / 200L) + "HE").withStyle(ChatFormatting.GOLD),
                Component.literal("Discharge speed: " + BatteryFormat.shortNumber(capacity / 600L) + "HE").withStyle(ChatFormatting.GOLD),
                Component.literal(BatteryFormat.shortNumber(500000L) + "/" + BatteryFormat.shortNumber(capacity) + "HE").withStyle(ChatFormatting.YELLOW));
        h.assertTrue(tooltip.equals(expected), "battery persistent tooltip is the original four lines");
        h.assertTrue(tooltipOf(new ItemStack(BatteryRegistration.MACHINE_BATTERY.get())).isEmpty(),
                "untagged battery item shows no persistent lines");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void fensuPersistentDropAndTooltip(GameTestHelper h) {
        BatteryReddEntity redd = (BatteryReddEntity) placeCore(h, POS, BatteryRegistration.MACHINE_BATTERY_REDD.get());
        BigInteger charge = new BigInteger("123456789012345678901234567890");
        redd.power = charge;
        redd.redLow = 3;
        ItemStack drop = dropOf(h, POS, redd);
        CompoundTag data = persistent(h, drop);
        h.assertTrue(data.getAllKeys().equals(Set.of("power", "muffled")), "FEnSU carries only power and muffled");
        h.assertTrue(new BigInteger(data.getByteArray("power")).equals(charge) && !data.getBoolean("muffled"),
                "FEnSU persistent values");
        BatteryReddEntity fresh = (BatteryReddEntity) placeCore(h, POS_B, BatteryRegistration.MACHINE_BATTERY_REDD.get());
        IPersistentNBT.restoreData(h.getLevel(), h.absolutePos(POS_B), drop);
        h.assertTrue(fresh.power.equals(charge) && fresh.redLow == 0, "FEnSU restore keeps power, redstone config is not carried");
        List<Component> tooltip = tooltipOf(drop);
        h.assertTrue(tooltip.equals(List.of(Component.literal("123,456,789,012,345,678,901,234,567,890 HE").withStyle(ChatFormatting.YELLOW))),
                "FEnSU tooltip line");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void barrelFamilyDropsAndModeReadBug(GameTestHelper h) {
        BarrelEntity barrel = (BarrelEntity) placeCore(h, POS, BarrelRegistration.BARREL_STEEL.get());
        barrel.setTankType(HbmFluids.WATER);
        barrel.tank.withPressure(2);
        barrel.tank.setFill(12_000);
        barrel.setMode((short) 2);
        ItemStack drop = dropOf(h, POS, barrel);
        assertTank(h, persistent(h, drop), "tank", 12_000, 16_000, HbmFluids.WATER);
        h.assertTrue(persistent(h, drop).getShort("tank_p") == 2 && persistent(h, drop).getShort("mode") == 2,
                "steel barrel persistent pressure and mode");
        h.setBlock(POS, Blocks.AIR);
        BarrelEntity fresh = (BarrelEntity) placeCore(h, POS, BarrelRegistration.BARREL_STEEL.get());
        fresh.getBlockState().getBlock().setPlacedBy(h.getLevel(), h.absolutePos(POS), fresh.getBlockState(), h.makeMockPlayer(), drop);
        h.assertTrue(fresh.tank.getFill() == 12_000 && fresh.tank.getTankType() == HbmFluids.WATER && fresh.tank.getPressure() == 2
                && fresh.getMode() == 0, "barrel restore loses the mode through the original nbt-key bug");
        BarrelEntity empty = (BarrelEntity) placeCore(h, POS_B, BarrelRegistration.BARREL_STEEL.get());
        h.assertTrue(dropOf(h, POS_B, empty).getTag() == null, "empty barrel carries no tag");
        // BAT9000 inherits the same barrel write/read pair.
        BatteryTankEntity tank9000 = (BatteryTankEntity) placeCore(h, POS_C, BatteryRegistration.MACHINE_BAT9000.get());
        tank9000.setTankType(HbmFluids.WATER);
        tank9000.tank.setFill(100_000);
        tank9000.setMode((short) 1);
        ItemStack drop9000 = dropOf(h, POS_C, tank9000);
        assertTank(h, persistent(h, drop9000), "tank", 100_000, 2_048_000, HbmFluids.WATER);
        h.assertTrue(persistent(h, drop9000).getShort("mode") == 1, "BAT9000 persistent mode");
        // The tanks-slice barrels (FluidBarrelBlock) share the steel barrel's behaviour.
        BarrelEntity plastic = (BarrelEntity) placeCore(h, POS_B, TanksRegistration.PLASTIC.get());
        plastic.setTankType(HbmFluids.WATER);
        plastic.tank.setFill(500);
        plastic.setMode((short) 3);
        ItemStack plasticDrop = dropOf(h, POS_B, plastic);
        h.assertTrue(persistent(h, plasticDrop).getShort("mode") == 3, "plastic barrel inherits the persistent drop");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void fluidTankPersistentDropRestoresModeAndExploded(GameTestHelper h) {
        MachineFluidTankEntity tank = (MachineFluidTankEntity) placeCore(h, POS, TankRegistration.MACHINE_FLUIDTANK.get());
        tank.setTankType(HbmFluids.WATER);
        tank.tank().setFill(200_000);
        tank.setMode((short) 1);
        tank.setExploded(true);
        ItemStack drop = dropOf(h, POS, tank);
        CompoundTag data = persistent(h, drop);
        assertTank(h, data, "tank", 200_000, 256_000, HbmFluids.WATER);
        h.assertTrue(data.getShort("mode") == 1 && data.getBoolean("hasExploded") && !data.getBoolean("onFire"),
                "fluid tank persistent flags");
        MachineFluidTankEntity fresh = (MachineFluidTankEntity) placeCore(h, POS_B, TankRegistration.MACHINE_FLUIDTANK.get());
        IPersistentNBT.restoreData(h.getLevel(), h.absolutePos(POS_B), drop);
        h.assertTrue(fresh.tank().getFill() == 200_000 && fresh.getMode() == 1 && fresh.hasExploded(),
                "fluid tank restore reads the mode correctly");
        MachineFluidTankEntity empty = (MachineFluidTankEntity) placeCore(h, POS_C, TankRegistration.MACHINE_FLUIDTANK.get());
        h.assertTrue(dropOf(h, POS_C, empty).getTag() == null, "empty unexploded fluid tank carries no tag");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void bigAssAndOrbusDrops(GameTestHelper h) {
        BigAssTankEntity big = (BigAssTankEntity) placeCore(h, POS, DeuteriumRegistration.MACHINE_BIGASSTANK.get());
        big.setTankType(HbmFluids.WATER);
        big.tank.setFill(5_000_000);
        big.setMode((short) 2);
        ItemStack bigDrop = dropOf(h, POS, big);
        assertTank(h, persistent(h, bigDrop), "tank", 5_000_000, 16_000_000, HbmFluids.WATER);
        BigAssTankEntity bigFresh = (BigAssTankEntity) placeCore(h, POS_B, DeuteriumRegistration.MACHINE_BIGASSTANK.get());
        IPersistentNBT.restoreData(h.getLevel(), h.absolutePos(POS_B), bigDrop);
        h.assertTrue(bigFresh.tank.getFill() == 5_000_000 && bigFresh.getMode() == 0,
                "big tank restore (barrel mode bug applies)");
        // Orbus through its real placement path (anchor one block in front of the core).
        OrbusEntity orbus = (OrbusEntity) placeCore(h, POS, OrbusPrecassRegistration.MACHINE_ORBUS.get());
        orbus.setTankType(HbmFluids.WATER);
        orbus.tank.setFill(123_456);
        orbus.setMode((short) 2);
        ItemStack orbusDrop = dropOf(h, POS, orbus);
        h.assertTrue(orbusDrop.getTag().getAllKeys().equals(Set.of("persistent")),
                "orbus drop no longer copies block-entity keys to the item root");
        assertTank(h, persistent(h, orbusDrop), "tank", 123_456, 512_000, HbmFluids.WATER);
        h.assertTrue(persistent(h, orbusDrop).getShort("mode") == 2, "orbus persistent mode");
        BlockPos core = new BlockPos(2, 1, 2);
        BlockPos anchor = core.relative(Direction.NORTH);
        BlockState state = OrbusPrecassRegistration.MACHINE_ORBUS.get().defaultBlockState()
                .setValue(com.hbm.port.machine.orbusprecass.OrbusBlock.FACING, Direction.NORTH);
        h.getLevel().setBlockAndUpdate(h.absolutePos(anchor), state);
        BlockState placed = h.getLevel().getBlockState(h.absolutePos(anchor));
        placed.getBlock().setPlacedBy(h.getLevel(), h.absolutePos(anchor), placed, h.makeMockPlayer(), orbusDrop);
        OrbusEntity restored = (OrbusEntity) h.getLevel().getBlockEntity(h.absolutePos(core));
        h.assertTrue(restored != null && restored.tank.getFill() == 123_456 && restored.getMode() == 0,
                "orbus placement restores the tank through setPlacedBy");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void numberedTankMachinesMatrix(GameTestHelper h) {
        // Hydrotreater: tanks 0..3.
        HydrotreaterEntity hydro = (HydrotreaterEntity) placeCore(h, POS, IndustrialRegistration.MACHINE_HYDROTREATER);
        int[] fills = {1000, 2000, 3000, 4000};
        for (int i = 0; i < 4; i++) hydro.tanks[i].setFill(fills[i]);
        ItemStack hydroDrop = dropOf(h, POS, hydro);
        for (int i = 0; i < 4; i++) {
            assertTank(h, persistent(h, hydroDrop), Integer.toString(i), fills[i], hydro.tanks[i].getMaxFill(), hydro.tanks[i].getTankType());
        }
        HydrotreaterEntity hydroFresh = (HydrotreaterEntity) placeCore(h, POS_B, IndustrialRegistration.MACHINE_HYDROTREATER);
        IPersistentNBT.restoreData(h.getLevel(), h.absolutePos(POS_B), hydroDrop);
        h.assertTrue(hydroFresh.tanks[0].getFill() == 1000 && hydroFresh.tanks[3].getFill() == 4000,
                "hydrotreater restore");
        // Catalytic reformer: tanks 0..3.
        Block reformerBlock = TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER.get();
        ReformerEntity reformer = (ReformerEntity) placeCore(h, POS_B, reformerBlock);
        for (int i = 0; i < 4; i++) reformer.tanks[i].setFill(100 * (i + 1));
        ItemStack reformerDrop = dropOf(h, POS_B, reformer);
        for (int i = 0; i < 4; i++) {
            assertTank(h, persistent(h, reformerDrop), Integer.toString(i), 100 * (i + 1), reformer.tanks[i].getMaxFill(), reformer.tanks[i].getTankType());
        }
        // Refinery: tanks 0..4 plus the (never set in the port) explosion flags.
        RefineryEntity refinery = (RefineryEntity) placeCore(h, POS_C, RefineryRegistration.MACHINE_REFINERY.get());
        for (int i = 0; i < 5; i++) refinery.tanks[i].setFill(1000 * (i + 1));
        ItemStack refineryDrop = dropOf(h, POS_C, refinery);
        CompoundTag refData = persistent(h, refineryDrop);
        for (int i = 0; i < 5; i++) {
            assertTank(h, refData, Integer.toString(i), 1000 * (i + 1), refinery.tanks[i].getMaxFill(), refinery.tanks[i].getTankType());
        }
        h.assertTrue(!refData.getBoolean("hasExploded") && !refData.getBoolean("onFire"), "refinery persistent flags");
        RefineryEntity refineryFresh = (RefineryEntity) placeCore(h, POS, RefineryRegistration.MACHINE_REFINERY.get());
        IPersistentNBT.restoreData(h.getLevel(), h.absolutePos(POS), refineryDrop);
        h.assertTrue(refineryFresh.tanks[4].getFill() == 5000, "refinery restore");
        // Vacuum distill (machines5): tanks 0..4 under persistent, no legacy "tanks" root key.
        BlockEntity vacuum = placeCore(h, POS_B, Machines5Registration.VACUUM.get());
        IFluidStandardTransceiver vacuumTanks = (IFluidStandardTransceiver) vacuum;
        for (int i = 0; i < 5; i++) vacuumTanks.getAllTanks()[i].setFill(500 * (i + 1));
        ItemStack vacuumDrop = dropOf(h, POS_B, vacuum);
        h.assertTrue(vacuumDrop.getTag().getAllKeys().equals(Set.of("persistent")), "vacuum drop uses the persistent key");
        for (int i = 0; i < 5; i++) {
            assertTank(h, persistent(h, vacuumDrop), Integer.toString(i), 500 * (i + 1),
                    vacuumTanks.getAllTanks()[i].getMaxFill(), vacuumTanks.getAllTanks()[i].getTankType());
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void oilDrillsFlatDropsAndDeadTooltip(GameTestHelper h) {
        // Pumpjack: flat power/t0/t1 at the tag root, no persistent sub-compound.
        PumpjackEntity pumpjack = (PumpjackEntity) placeCore(h, POS, OilRegistration.MACHINE_PUMPJACK.get());
        pumpjack.setPower(12345L);
        pumpjack.tanks[0].setFill(1111);
        pumpjack.tanks[1].setFill(2222);
        ItemStack pumpDrop = dropOf(h, POS, pumpjack);
        CompoundTag pumpTag = pumpDrop.getTag();
        h.assertTrue(pumpTag != null && !pumpTag.contains("persistent") && pumpTag.getLong("power") == 12345L
                && pumpTag.getInt("t0") == 1111 && pumpTag.getInt("t1") == 2222
                && pumpTag.getInt("t0_type") == HbmFluids.OIL.getId() && pumpTag.getInt("t1_type") == HbmFluids.GAS.getId(),
                "pumpjack flat persistent keys");
        PumpjackEntity pumpFresh = (PumpjackEntity) placeCore(h, POS_B, OilRegistration.MACHINE_PUMPJACK.get());
        IPersistentNBT.restoreData(h.getLevel(), h.absolutePos(POS_B), pumpDrop);
        h.assertTrue(pumpFresh.getPower() == 12345L && pumpFresh.tanks[0].getFill() == 1111 && pumpFresh.tanks[1].getFill() == 2222,
                "pumpjack restore");
        h.assertTrue(tooltipOf(pumpDrop).isEmpty(), "oil-drill tooltip stays gated off without a persistent key");
        PumpjackEntity pumpEmpty = (PumpjackEntity) placeCore(h, POS_C, OilRegistration.MACHINE_PUMPJACK.get());
        h.assertTrue(dropOf(h, POS_C, pumpEmpty).getTag() == null, "empty pumpjack carries no tag");
        // Fracking tower: three flat tanks.
        FrackingTowerEntity fracking = (FrackingTowerEntity) placeCore(h, POS, UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get());
        fracking.setPower(999L);
        fracking.tanks[0].setFill(100);
        fracking.tanks[1].setFill(200);
        fracking.tanks[2].setFill(300);
        ItemStack frackDrop = dropOf(h, POS, fracking);
        h.assertTrue(frackDrop.getTag() != null && frackDrop.getTag().getInt("t2") == 300
                && frackDrop.getTag().getInt("t2_type") == HbmFluids.FRACKSOL.getId(), "fracking flat t2 key");
        // Derrick (machine_well): same flat contract through the transceiver interface.
        Block well = BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "machine_well"));
        BlockEntity derrick = placeCore(h, POS_B, well);
        IFluidStandardTransceiver derrickTanks = (IFluidStandardTransceiver) derrick;
        derrickTanks.getAllTanks()[0].setFill(500);
        derrickTanks.getAllTanks()[1].setFill(64_000);
        ((IEnergyReceiver) derrick).setPower(99900L);
        ItemStack wellDrop = dropOf(h, POS_B, derrick);
        h.assertTrue(wellDrop.getTag() != null && wellDrop.getTag().getLong("power") == 99900L
                && wellDrop.getTag().getInt("t0") == 500 && wellDrop.getTag().getInt("t1") == 64_000
                && !wellDrop.getTag().contains("persistent"), "derrick flat persistent keys");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void tankTooltipLinesExact(GameTestHelper h) {
        BarrelEntity barrel = (BarrelEntity) placeCore(h, POS, BarrelRegistration.BARREL_STEEL.get());
        barrel.setTankType(HbmFluids.NITRIC_ACID);
        barrel.tank.setFill(12_000);
        ItemStack barrelDrop = dropOf(h, POS, barrel);
        h.assertTrue(tooltipOf(barrelDrop).equals(List.of(tankLine(12_000, 16_000, HbmFluids.NITRIC_ACID))),
                "barrel tank tooltip line");
        HydrotreaterEntity hydro = (HydrotreaterEntity) placeCore(h, POS_B, IndustrialRegistration.MACHINE_HYDROTREATER);
        int[] fills = {1000, 2000, 3000, 4000};
        List<Component> expected = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            hydro.tanks[i].setFill(fills[i]);
            expected.add(tankLine(fills[i], hydro.tanks[i].getMaxFill(), hydro.tanks[i].getTankType()));
        }
        h.assertTrue(tooltipOf(dropOf(h, POS_B, hydro)).equals(expected), "hydrotreater four tooltip lines");
        RefineryEntity refinery = (RefineryEntity) placeCore(h, POS_C, RefineryRegistration.MACHINE_REFINERY.get());
        List<Component> refExpected = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            refinery.tanks[i].setFill(1000 * (i + 1));
            refExpected.add(tankLine(1000 * (i + 1), refinery.tanks[i].getMaxFill(), refinery.tanks[i].getTankType()));
        }
        h.assertTrue(tooltipOf(dropOf(h, POS_C, refinery)).equals(refExpected), "refinery five tooltip lines");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void creativeBreakDropsNothingSurvivalDropsTag(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(POS);
        BatteryEntity battery = (BatteryEntity) placeCore(h, POS, BatteryRegistration.MACHINE_BATTERY.get());
        battery.power = 500L;
        Player creative = new Player(level, abs, 0F, new GameProfile(UUID.randomUUID(), "persist")) {
            @Override public boolean isCreative() { return true; }
            @Override public boolean isSpectator() { return false; }
        };
        BlockState state = level.getBlockState(abs);
        state.getBlock().playerWillDestroy(level, abs, state, creative);
        level.removeBlock(abs, false);
        h.assertTrue(level.isEmptyBlock(abs), "creative break removes the battery");
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.5),
                e -> e.getItem().is(BatteryRegistration.MACHINE_BATTERY_ITEM.get())).isEmpty(),
                "creative break drops no battery item");
        BatteryEntity again = (BatteryEntity) placeCore(h, POS, BatteryRegistration.MACHINE_BATTERY.get());
        again.power = 500L;
        level.destroyBlock(abs, true);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.5),
                e -> e.getItem().is(BatteryRegistration.MACHINE_BATTERY_ITEM.get()));
        h.assertTrue(drops.size() == 1 && drops.get(0).getItem().getTagElement("persistent") != null
                && drops.get(0).getItem().getTagElement("persistent").getLong("power") == 500L,
                "survival break drops the tagged battery item");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "persist1")
    public static void nonPersistentMachinesHaveNoPersistentTag(GameTestHelper h) {
        // Originals that never implemented IPersistentNBT keep plain drops.
        assertPlainDrop(h, DeuteriumRegistration.MACHINE_DEUTERIUM_EXTRACTOR.get());
        assertPlainDrop(h, DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get());
        assertPlainDrop(h, FluidValvesRegistration.FLUID_VALVE.get());
        assertPlainDrop(h, IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER);
        assertPlainDrop(h, OrbusPrecassRegistration.MACHINE_PRECASS.get());
        assertPlainDrop(h, BatteryRegistration.MACHINE_BATTERY_SOCKET.get());
        assertPlainDrop(h, BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "machine_storage_drum")));
        h.succeed();
    }

    private static void assertPlainDrop(GameTestHelper h, Block block) {
        BlockEntity be = placeCore(h, POS, block);
        h.assertTrue(be != null, "core created for " + block);
        if (be instanceof IFluidStandardTransceiver transceiver && transceiver.getAllTanks().length > 0) {
            for (HbmFluidTank tank : transceiver.getAllTanks()) tank.setFill(Math.min(1234, tank.getMaxFill()));
        }
        if (be instanceof IEnergyReceiver receiver) receiver.setPower(4321L);
        ItemStack drop = dropOf(h, POS, be);
        h.assertTrue(drop.getTag() == null || !drop.getTag().contains(IPersistentNBT.NBT_PERSISTENT_KEY),
                block + " must not gain a persistent tag");
        h.setBlock(POS, Blocks.AIR);
    }
}
