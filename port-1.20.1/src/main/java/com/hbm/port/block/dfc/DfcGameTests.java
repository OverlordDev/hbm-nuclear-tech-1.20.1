package com.hbm.port.block.dfc;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.dfc.DfcRegistration.Role;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class DfcGameTests {
    private static final String PLOT = "fusion_layout";

    private static DfcEntity place(GameTestHelper h, Role role, int x) {
        BlockState state = role.block.get().defaultBlockState();
        if (role != Role.CORE) state = state.setValue(BlockStateProperties.FACING, role == Role.RECEIVER ? Direction.WEST : Direction.EAST);
        BlockPos pos = h.absolutePos(new BlockPos(x, 3, 10));
        h.getLevel().setBlockAndUpdate(pos, state);
        return (DfcEntity) h.getLevel().getBlockEntity(pos);
    }

    private static ItemStack part(String name) { return new ItemStack(DfcRegistration.PARTS.get(name).get()); }

    private static DfcCore fueled(GameTestHelper h) {
        DfcCore core = (DfcCore) place(h, Role.CORE, 10);
        core.inventory.setItem(0, part("ams_catalyst_copper"));
        core.inventory.setItem(1, part("ams_core_sing"));
        core.inventory.setItem(2, part("ams_catalyst_iron"));
        for (var tank : core.tanks) tank.setFill(128000);
        core.tick();
        core.valid = true; // Isolate reaction arithmetic from the test server's chunk ticket radius.
        return core;
    }

    @GameTest(template = PLOT)
    public static void dfcRegistration(GameTestHelper h) {
        for (Role role : Role.values()) {
            Block block = role.block.get();
            h.assertTrue(block.asItem() != Items.AIR && block.defaultDestroyTime() == 5 && block.getExplosionResistance() == 10,
                    "Wrong block or item properties for " + role);
            h.assertTrue(block.defaultBlockState().getSoundType() == SoundType.STONE && !block.defaultBlockState().canOcclude(), "Legacy defaults");
            h.assertTrue(block.getStateDefinition().getPossibleStates().size() == (role == Role.CORE ? 1 : 6), "Facing states");
            DfcEntity entity = place(h, role, 2 + role.ordinal());
            h.assertTrue(entity.getType() == role.type.get() && entity.role == role, "Wrong entity for " + role);
        }
        h.succeed();
    }

    @GameTest(template = PLOT)
    public static void dfcFuelTable(GameTestHelper h) {
        HbmFluid[] types = {HbmFluids.HYDROGEN, HbmFluids.DEUTERIUM, HbmFluids.TRITIUM, HbmFluids.OXYGEN,
                HbmFluids.PEROXIDE, HbmFluids.XENON, HbmFluids.SAS3, HbmFluids.BALEFIRE, HbmFluids.AMAT, HbmFluids.ASCHRAB, HbmFluids.WATER};
        float[] factors = {1F, 1.5F, 1.7F, 1.2F, 1.4F, 1.5F, 2F, 2.5F, 2.2F, 2.7F, 0F};
        for (int i = 0; i < types.length; i++) h.assertTrue(DfcCore.efficiency(types[i]) == factors[i], types[i].getName());
        h.succeed();
    }

    @GameTest(template = PLOT)
    public static void dfcCoreMultipliers(GameTestHelper h) {
        DfcCore core = fueled(h);
        h.assertTrue(core.color == 0xD4AE25, "Per-channel catalyst average");
        String[] names = {"sing", "wormhole", "eyeofharmony", "thingy"};
        long[] outputs = {12750000, 16575000, 20400000, 63750000};
        for (int i = 0; i < 4; i++) {
            core.inventory.setItem(1, part("ams_core_" + names[i]));
            h.assertTrue(core.burn(10000) == outputs[i], names[i]);
        }
        h.assertTrue(core.heat == 4 && core.consumption == 40 && core.tanks[1].getFill() == 127960, "Fuel and heat");
        core.heat = 0;
        h.succeed();
    }

    @GameTest(template = PLOT)
    public static void dfcBurnGatesAndRounding(GameTestHelper h) {
        DfcCore core = fueled(h);
        core.valid = false;
        h.assertTrue(core.burn(10001) == 10001, "Unloaded chunks");
        core.valid = true;
        core.tanks[1].setFill(10);
        h.assertTrue(core.burn(10001) == 10001 && core.heat == 0 && core.tanks[0].getFill() == 128000, "Starved reaction");
        core.tanks[1].setFill(11);
        h.assertTrue(core.burn(10001) > 10001 && core.heat == 2 && core.tanks[1].getFill() == 0, "Ceiling division");
        core.heat = 0;
        h.succeed();
    }

    @GameTest(template = PLOT)
    public static void dfcInjectorRangeAndType(GameTestHelper h) {
        DfcEntity.Injector injector = (DfcEntity.Injector) place(h, Role.INJECTOR, 2);
        DfcCore core = (DfcCore) place(h, Role.CORE, 17);
        injector.transferFluid(HbmFluids.DEUTERIUM, 0, 900);
        injector.inventory.setItem(0, ItemFluidIdentifier.create(HbmFluids.XENON, HbmFluids.NONE));
        injector.tick();
        h.assertTrue(injector.beam == 15 && injector.tanks[0].getFill() == 0 && core.tanks[0].getTankType() == HbmFluids.XENON
                && !injector.inventory.getItem(1).isEmpty(), "Identifier change and empty core adoption");
        core.tanks[0].setFill(127990);
        injector.transferFluid(HbmFluids.XENON, 0, 20);
        injector.tick();
        h.assertTrue(core.tanks[0].getFill() == 128000 && injector.tanks[0].getFill() == 10, "Capacity");
        h.getLevel().setBlockAndUpdate(injector.getBlockPos().east(), Blocks.STONE.defaultBlockState());
        injector.tick();
        h.assertTrue(injector.beam == 0, "Obstruction");
        h.succeed();
    }

    @GameTest(template = PLOT)
    public static void dfcStabilizerWear(GameTestHelper h) {
        DfcEntity.Stabilizer s = (DfcEntity.Stabilizer) place(h, Role.STABILIZER, 2);
        DfcCore core = (DfcCore) place(h, Role.CORE, 10);
        h.assertTrue(s.transferPower(2500000001L) == 1, "HE capacity");
        s.watts = 101;
        ItemStack lens = part("ams_lens");
        lens.getOrCreateTag().putLong("damage", 431999890L);
        s.inventory.setItem(0, lens);
        s.tick();
        h.assertTrue(core.field == 100 && s.power == 2400000000L && lens.getTag().getLong("damage") == 431999990L, "Quartic demand");
        s.watts = 10;
        s.tick();
        h.assertTrue(core.field == 100 && s.inventory.getItem(0).isEmpty() && s.power == 2399990000L, "Max field and lens break");
        h.succeed();
    }

    @GameTest(template = PLOT)
    public static void dfcBeamChain(GameTestHelper h) {
        DfcCore core = fueled(h);
        DfcLaser.Emitter e = (DfcLaser.Emitter) place(h, Role.EMITTER, 2);
        DfcLaser.Receiver r = (DfcLaser.Receiver) place(h, Role.RECEIVER, 18);
        e.isOn = true;
        e.watts = 100;
        e.transferPower(50000000);
        r.transferFluid(HbmFluids.CRYOGEL, 0, 20);
        e.tick();
        h.assertTrue(e.beam == 16 && e.power == 0 && e.prev == 10000 && r.joules == 12112500, "95% through core");
        r.tick();
        h.assertTrue(r.getMaxPower() == 60562500000L && r.tanks[0].getFill() == 0 && core.heat == 1, "Receiver HE");
        r.usePower(5000);
        h.assertTrue(r.power == 60562495000L, "Provider withdrawal");
        r.tick();
        h.assertTrue(r.power == 0, "No carryover");
        core.heat = 0;
        e.prev = 0;
        h.succeed();
    }

    @GameTest(template = PLOT)
    public static void dfcEmitterRelayAndCooling(GameTestHelper h) {
        DfcLaser.Emitter e = (DfcLaser.Emitter) place(h, Role.EMITTER, 2);
        DfcLaser.Receiver r = (DfcLaser.Receiver) place(h, Role.RECEIVER, 5);
        h.assertTrue(e.getMaxPower() == 1000000000L && e.getDemand(HbmFluids.CRYOGEL, 0) == 64000, "Emitter buffers");
        e.addEnergy(h.getLevel(), e.getBlockPos(), 300, Direction.WEST);
        e.addEnergy(h.getLevel(), e.getBlockPos(), 200, Direction.NORTH);
        e.tanks[0].setFill(20);
        e.isOn = true;
        e.tick();
        h.assertTrue(e.watts == 1 && e.prev == 200 && r.joules == 190 && e.tanks[0].getFill() == 0, "Relay and front exclusion");
        e.isOn = false;
        e.tick();
        r.tick();
        h.assertTrue(h.getLevel().getBlockState(e.getBlockPos()).is(Blocks.LAVA) && h.getLevel().getBlockState(r.getBlockPos()).is(Blocks.LAVA), "Cooling failures");
        h.succeed();
    }

    @GameTest(template = PLOT)
    public static void dfcPersistence(GameTestHelper h) {
        DfcCore core = fueled(h);
        core.field = 85;
        core.heat = 20;
        CompoundTag tag = core.saveWithoutMetadata();
        core.heat = 0;
        DfcCore copy = (DfcCore) core.getType().create(core.getBlockPos(), core.getBlockState());
        copy.load(tag);
        h.assertTrue(copy.field == 85 && copy.heat == 0 && copy.color == 0 && copy.tanks[0].getFill() == 128000
                && copy.inventory.getItem(1).is(part("ams_core_sing").getItem()), "Core persistence");
        DfcEntity e = place(h, Role.EMITTER, 3);
        e.watts = 80;
        e.power = 123456789;
        e.isOn = true;
        e.prev = 300;
        e.joules = 900;
        e.tanks[0].setFill(55000);
        DfcEntity other = place(h, Role.EMITTER, 4);
        other.load(e.saveWithoutMetadata());
        h.assertTrue(other.watts == 80 && other.power == 123456789 && other.isOn && other.prev == 300 && other.joules == 900
                && other.tanks[0].getFill() == 55000, "Emitter persistence");
        e.isOn = other.isOn = false;
        h.succeed();
    }

    @GameTest(template = PLOT)
    public static void dfcMeltdownScaling(GameTestHelper h) {
        DfcCore core = fueled(h);
        core.heat = 1;
        h.assertTrue(core.radius() == 50, "Lower bound");
        core.heat = 150;
        h.assertTrue(core.radius() == 1000, "Upper bound");
        core.tanks[1].setFill(0);
        h.assertTrue(core.radius() == 750, "Fill scaling");
        core.heat = 0;
        h.succeed();
    }
}
