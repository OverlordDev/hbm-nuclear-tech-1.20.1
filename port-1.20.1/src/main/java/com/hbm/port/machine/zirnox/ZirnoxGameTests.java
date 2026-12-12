package com.hbm.port.machine.zirnox;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.material.zirnox.ZirnoxFuel;
import com.hbm.port.material.zirnox.ZirnoxFuels;
import com.hbm.port.material.zirnox.ZirnoxRodItem;
import com.hbm.port.material.zirnox.ZirnoxRodRegistration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the ZIRNOX reactor: multiblock placement and dismantling, the original
 * 83-cell volume and five port cells, natural-uranium burn time and heat, the steam/water rates
 * and the pressure formula, the CO2 vent and control switch, redstone behaviour, depletion and
 * breeding products, NBT round-trip, fluid port subscription and the GUI menu slots/buttons.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ZirnoxGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos CORE = new BlockPos(8, 1, 6);

    @GameTest(template = "zirnox_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        ZirnoxEntity zirnox = buildReactor(helper, CORE, FACING);
        if (zirnox == null) { helper.fail("ZIRNOX core was not created"); return; }
        if (!helper.getLevel().getBlockState(helper.absolutePos(CORE)).is(ZirnoxRegistration.MACHINE_ZIRNOX.get())) {
            helper.fail("The clicked anchor was not moved to the core position"); return;
        }
        if (!Arrays.equals(ZirnoxLayout.dimensions(), new int[]{1, 0, 2, 2, 2, 2}) || ZirnoxLayout.offset() != 2) {
            helper.fail("ZIRNOX dimensions/offset do not match the original {1,0,2,2,2,2}/2"); return;
        }
        if (ZirnoxLayout.allDimensions().length != 4
                || !Arrays.equals(ZirnoxLayout.allDimensions()[1], new int[]{4, -2, 1, 1, 1, 1})
                || !Arrays.equals(ZirnoxLayout.allDimensions()[2], new int[]{4, -2, 0, 0, 2, -2})
                || !Arrays.equals(ZirnoxLayout.allDimensions()[3], new int[]{4, -2, 0, 0, -2, 2})) {
            helper.fail("The three getAllDimensions extras do not match the original table"); return;
        }

        List<BlockPos> occupied = ZirnoxLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != ZirnoxLayout.VOLUME || occupied.size() != 83) {
            helper.fail("ZIRNOX volume is not the original 83 cells: " + occupied.size()); return;
        }
        int portEntities = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(ZirnoxRegistration.MACHINE_ZIRNOX.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(ZirnoxRegistration.MACHINE_ZIRNOX_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!ZirnoxPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = ZirnoxLayout.isPort(CORE, FACING, pos);
            if (state.getValue(ZirnoxPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ZirnoxPortEntity port)
                        || port.getFluidCore() != zirnox) {
                    helper.fail("Port part at " + pos + " does not resolve to the reactor core"); return;
                }
                portEntities++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 5) { helper.fail("Expected five port entities, found " + portEntities); return; }

        BlockPos core = helper.absolutePos(CORE);
        Direction lateral = ZirnoxLayout.lateral(FACING);
        List<ZirnoxLayout.Port> ports = List.of(
                new ZirnoxLayout.Port(core.relative(lateral, 2).above(1), lateral),
                new ZirnoxLayout.Port(core.relative(lateral, 2).above(3), lateral),
                new ZirnoxLayout.Port(core.relative(lateral, -2).above(1), lateral.getOpposite()),
                new ZirnoxLayout.Port(core.relative(lateral, -2).above(3), lateral.getOpposite()),
                new ZirnoxLayout.Port(core.above(4), Direction.UP)
        );
        if (!zirnox.getPorts().equals(ports)) { helper.fail("Port positions or directions do not match the original table"); return; }
        if (!zirnox.canConnect(HbmFluids.WATER, lateral) || !zirnox.canConnect(HbmFluids.CARBONDIOXIDE, lateral)
                || !zirnox.canConnect(HbmFluids.SUPERHOTSTEAM, lateral.getOpposite())
                || zirnox.canConnect(HbmFluids.WATER, Direction.UP) || zirnox.canConnect(HbmFluids.STEAM, lateral)) {
            helper.fail("Fluid connection filtering does not match the original port set"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.east(1)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        if (zirnox.isLoaded()) { helper.fail("The removed core still reports itself as loaded"); return; }

        zirnox = buildReactor(helper, CORE, FACING);
        if (zirnox == null) { helper.fail("ZIRNOX core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void naturalUraniumBurnsForOriginalLifeAndAddsThirtyHeat(GameTestHelper helper) {
        ZirnoxEntity zirnox = buildReactor(helper, CORE, FACING);
        if (zirnox == null) { helper.fail("ZIRNOX core was not created"); return; }
        ZirnoxFuel fuel = ZirnoxFuels.forItem("rod_zirnox_natural_uranium_fuel");
        if (fuel == null || fuel.maxLife() != 250_000 || fuel.heat() != 30) {
            helper.fail("The natural uranium burn time/heat is not the original 250,000/30"); return;
        }
        ItemStack rod = new ItemStack(ZirnoxRodRegistration.item("rod_zirnox_natural_uranium_fuel"));
        zirnox.setItem(0, rod);
        zirnox.isOn = true;
        fillCoolant(zirnox);

        zirnox.tick();
        if (ZirnoxRodItem.getLifeTime(rod) != 1 || zirnox.heat != 30) {
            helper.fail("One tick did not add life 1 and heat 30: life=" + ZirnoxRodItem.getLifeTime(rod) + " heat=" + zirnox.heat); return;
        }
        zirnox.tick();
        if (ZirnoxRodItem.getLifeTime(rod) != 2 || zirnox.heat != 59) {
            // The second tick adds 30 heat, then the original pressure cooling removes
            // (int) (60 * 32,060 / 1,000,000) = 1.
            helper.fail("The second tick did not add another life 1 and heat 30 minus 1 cooling: life="
                    + ZirnoxRodItem.getLifeTime(rod) + " heat=" + zirnox.heat); return;
        }
        for (int i = 0; i < 998; i++) zirnox.tick();
        if (ZirnoxRodItem.getLifeTime(rod) != 1000) {
            helper.fail("A natural uranium rod did not burn for 1,000 direct ticks: life=" + ZirnoxRodItem.getLifeTime(rod)); return;
        }

        // Combined burn + steam check: the rod adds its original 30 heat before the original
        // pressure cooling and steam formula run.
        fillCoolant(zirnox);
        zirnox.heat = 20_000;
        zirnox.tick();
        if (ZirnoxRodItem.getLifeTime(rod) != 1001 || zirnox.steam.getFill() != 18
                || zirnox.water.getFill() != 31_982 || zirnox.heat != 18_988) {
            helper.fail("A burning rod did not combine the original 30 heat with the 18 mB steam rate: life="
                    + ZirnoxRodItem.getLifeTime(rod) + " steam=" + zirnox.steam.getFill()
                    + " water=" + zirnox.water.getFill() + " heat=" + zirnox.heat); return;
        }

        ZirnoxRodItem.setLifeTime(rod, fuel.maxLife() - 1);
        zirnox.tick();
        if (!zirnox.getItem(0).is(ZirnoxRodRegistration.item("rod_zirnox_natural_uranium_fuel"))
                || ZirnoxRodItem.getLifeTime(zirnox.getItem(0)) != fuel.maxLife()) {
            helper.fail("The rod depleted before life exceeded maxLife: " + zirnox.getItem(0)); return;
        }
        zirnox.tick();
        if (!zirnox.getItem(0).is(ZirnoxRodRegistration.item("rod_zirnox_natural_uranium_fuel_depleted"))) {
            helper.fail("The depleted natural uranium rod is not the original depletion product: " + zirnox.getItem(0)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void steamAndCoolingMatchTheOriginalFormulas(GameTestHelper helper) {
        ZirnoxEntity zirnox = buildReactor(helper, CORE, FACING);
        if (zirnox == null) { helper.fail("ZIRNOX core was not created"); return; }
        fillCoolant(zirnox);
        zirnox.heat = 20_000;

        zirnox.tick();
        if (zirnox.pressure != 52_000) { helper.fail("Pressure is not CO2*2 + heat = 52,000: " + zirnox.pressure); return; }
        if (zirnox.steam.getFill() != 18 || zirnox.water.getFill() != 31_982 || zirnox.carbonDioxide.getFill() != 16_000) {
            helper.fail("The original steam formula did not produce 18 mB from 18 mB water without consuming CO2: steam="
                    + zirnox.steam.getFill() + " water=" + zirnox.water.getFill() + " co2=" + zirnox.carbonDioxide.getFill()); return;
        }
        if (zirnox.heat != 18_960 || zirnox.output != 18) {
            helper.fail("The original cooling term did not leave heat 18,960 / output 18: heat="
                    + zirnox.heat + " output=" + zirnox.output); return;
        }

        // CO2 is the heat-transfer medium: half a tank halves the steam produced but is not used up.
        zirnox.heat = 20_000;
        zirnox.carbonDioxide.setFill(8_000);
        zirnox.steam.setFill(0);
        zirnox.water.setFill(32_000);
        zirnox.tick();
        if (zirnox.pressure != 26_000 || zirnox.steam.getFill() != 10 || zirnox.water.getFill() != 31_990
                || zirnox.heat != 19_480 || zirnox.carbonDioxide.getFill() != 8_000) {
            helper.fail("The CO2 fill factor is not the original min(co2/14,000, 1): pressure=" + zirnox.pressure
                    + " steam=" + zirnox.steam.getFill() + " water=" + zirnox.water.getFill()
                    + " heat=" + zirnox.heat + " co2=" + zirnox.carbonDioxide.getFill()); return;
        }
        zirnox.carbonDioxide.setFill(16_000);

        // Exactly 10,256 heat is the documented threshold: the steam formula is skipped but the
        // pressure cooling term still runs.
        zirnox.heat = 10_256;
        zirnox.steam.setFill(0);
        zirnox.water.setFill(32_000);
        zirnox.tick();
        if (zirnox.steam.getFill() != 0 || zirnox.water.getFill() != 32_000 || zirnox.heat != 9_823) {
            helper.fail("At 10,256 heat the reactor must not make steam but must cool by 433: steam="
                    + zirnox.steam.getFill() + " water=" + zirnox.water.getFill() + " heat=" + zirnox.heat); return;
        }

        // A full steam tank blocks steam generation and falls back to the original -10 heat decay.
        zirnox.heat = 20_000;
        zirnox.steam.setFill(ZirnoxEntity.STEAM_CAPACITY);
        zirnox.water.setFill(32_000);
        zirnox.tick();
        if (zirnox.steam.getFill() != ZirnoxEntity.STEAM_CAPACITY || zirnox.water.getFill() != 32_000 || zirnox.heat != 19_990) {
            helper.fail("A full steam tank must not consume water and must decay heat by 10: steam="
                    + zirnox.steam.getFill() + " water=" + zirnox.water.getFill() + " heat=" + zirnox.heat); return;
        }
        helper.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void co2VentControlSwitchAndRedstoneMatchTheOriginal(GameTestHelper helper) {
        ZirnoxEntity zirnox = buildReactor(helper, CORE, FACING);
        if (zirnox == null) { helper.fail("ZIRNOX core was not created"); return; }
        zirnox.carbonDioxide.setFill(16_000);

        if (!zirnox.handleButton(ZirnoxMenu.BUTTON_VENT) || zirnox.carbonDioxide.getFill() != 15_000) {
            helper.fail("Venting did not remove the original 1,000 mB CO2: " + zirnox.carbonDioxide.getFill()); return;
        }
        zirnox.handleButton(ZirnoxMenu.BUTTON_VENT);
        if (zirnox.carbonDioxide.getFill() != 14_000) { helper.fail("The second vent did not remove 1,000 mB"); return; }

        if (zirnox.isOn) { helper.fail("The reactor starts switched on"); return; }
        zirnox.handleButton(ZirnoxMenu.BUTTON_CONTROL);
        if (!zirnox.isOn) { helper.fail("The control button did not switch the reactor on"); return; }
        zirnox.handleButton(ZirnoxMenu.BUTTON_CONTROL);
        if (zirnox.isOn) { helper.fail("The control button did not switch the reactor off"); return; }

        zirnox.setRedstonePowered(true);
        zirnox.tick();
        if (!zirnox.isOn) { helper.fail("A redstone signal did not force the reactor on"); return; }
        zirnox.handleButton(ZirnoxMenu.BUTTON_CONTROL);
        if (!zirnox.isOn) { helper.fail("The control button switched a redstone-controlled reactor off"); return; }
        zirnox.setRedstonePowered(false);
        if (zirnox.isOn) { helper.fail("The falling redstone edge did not switch the reactor off"); return; }

        // No control rods exist in this revision: switching the reactor off is what stops the
        // fuel from reacting.
        ItemStack rod = new ItemStack(ZirnoxRodRegistration.item("rod_zirnox_natural_uranium_fuel"));
        zirnox.setItem(0, rod);
        zirnox.tick();
        if (ZirnoxRodItem.getLifeTime(rod) != 0 || zirnox.heat != 0) {
            helper.fail("A switched-off reactor still burned fuel: life=" + ZirnoxRodItem.getLifeTime(rod) + " heat=" + zirnox.heat); return;
        }
        helper.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void breedingProducesThoriumFuelAndTritium(GameTestHelper helper) {
        ZirnoxEntity zirnox = buildReactor(helper, CORE, FACING);
        if (zirnox == null) { helper.fail("ZIRNOX core was not created"); return; }
        zirnox.isOn = true;
        zirnox.setItem(0, new ItemStack(ZirnoxRodRegistration.item("rod_zirnox_natural_uranium_fuel")));
        ItemStack th232 = new ItemStack(ZirnoxRodRegistration.item("rod_zirnox_th232"));
        zirnox.setItem(1, th232);
        zirnox.tick();
        if (ZirnoxRodItem.getLifeTime(th232) != 1) {
            helper.fail("TH232 next to one fuel rod did not breed one life point: " + ZirnoxRodItem.getLifeTime(th232)); return;
        }
        ZirnoxRodItem.setLifeTime(th232, 20_000);
        zirnox.tick();
        ItemStack thorium = zirnox.getItem(1);
        if (!thorium.is(ZirnoxRodRegistration.item("rod_zirnox_thorium_fuel"))
                || !(thorium.getItem() instanceof ZirnoxRodItem thoriumRod)
                || !thoriumRod.fuel().id().equals("THORIUM_FUEL") || ZirnoxRodItem.getLifeTime(thorium) != 0) {
            helper.fail("TH232 did not breed into a fresh thorium fuel rod: " + thorium); return;
        }

        ItemStack lithium = new ItemStack(ZirnoxRodRegistration.item("rod_zirnox_lithium"));
        ZirnoxRodItem.setLifeTime(lithium, 20_000);
        zirnox.setItem(1, lithium);
        zirnox.tick();
        if (!zirnox.getItem(1).is(ZirnoxRodRegistration.ROD_ZIRNOX_TRITIUM.get())) {
            helper.fail("Lithium did not breed into the tritium rod: " + zirnox.getItem(1)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void nbtRoundTripKeepsTanksHeatAndRodLife(GameTestHelper helper) {
        ZirnoxEntity zirnox = buildReactor(helper, CORE, FACING);
        if (zirnox == null) { helper.fail("ZIRNOX core was not created"); return; }
        zirnox.heat = 12_345;
        zirnox.pressure = 23_456;
        zirnox.isOn = true;
        zirnox.redstonePowered = true;
        zirnox.water.setFill(1_111);
        zirnox.carbonDioxide.setFill(2_222);
        zirnox.steam.setFill(3_333);
        ItemStack rod = new ItemStack(ZirnoxRodRegistration.item("rod_zirnox_mox_fuel"));
        ZirnoxRodItem.setLifeTime(rod, 4_444);
        zirnox.setItem(5, rod);

        CompoundTag tag = zirnox.saveWithoutMetadata();
        ZirnoxEntity loaded = new ZirnoxEntity(helper.absolutePos(CORE).offset(20, 0, 0), zirnox.getBlockState());
        loaded.load(tag);

        if (loaded.heat != 12_345 || loaded.pressure != 23_456 || !loaded.isOn || !loaded.redstonePowered
                || loaded.water.getFill() != 1_111 || loaded.carbonDioxide.getFill() != 2_222
                || loaded.steam.getFill() != 3_333) {
            helper.fail("NBT did not restore heat/pressure/state/tanks"); return;
        }
        if (loaded.water.getTankType() != HbmFluids.WATER || loaded.carbonDioxide.getTankType() != HbmFluids.CARBONDIOXIDE
                || loaded.steam.getTankType() != HbmFluids.SUPERHOTSTEAM) {
            helper.fail("NBT did not restore the three original tank types"); return;
        }
        if (!loaded.getItem(5).is(ZirnoxRodRegistration.item("rod_zirnox_mox_fuel"))
                || ZirnoxRodItem.getLifeTime(loaded.getItem(5)) != 4_444) {
            helper.fail("NBT did not restore the rod life counter"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void sidePortsSubscribeOnceAndTopExtraDoesNotConnect(GameTestHelper helper) {
        FluidNodespace.clearAll();
        ZirnoxEntity zirnox = buildReactor(helper, CORE, FACING);
        if (zirnox == null) { helper.fail("ZIRNOX core was not created"); return; }
        zirnox.water.setFill(0);

        List<FluidDuctEntity> ducts = new ArrayList<>();
        for (int y = 2; y <= 4; y++) {
            FluidDuctEntity duct = placeDuct(helper, new BlockPos(5, y, 6));
            if (duct == null) { helper.fail("Missing side port duct at y=" + y); return; }
            ducts.add(duct);
        }
        for (FluidDuctEntity duct : ducts) duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        FluidDuctEntity first = ducts.get(0);
        if (first.getNode() == null || !first.getNode().hasValidNet()) { helper.fail("The side port duct net was not established"); return; }
        if (first.getNode().net.getType() != HbmFluids.WATER) { helper.fail("The side port net is not a WATER net"); return; }
        if (first.getNode().net.receiverCount() != 1 || first.getNode().net.providerCount() != 1) {
            helper.fail("Two side ports of the same reactor were subscribed as "
                    + first.getNode().net.receiverCount() + " receivers and " + first.getNode().net.providerCount() + " providers"); return;
        }

        // A WATER provider next to the bottom duct must actually fill the reactor through the
        // lateral ports. Handler subscriptions are refreshed every 20 nodespace ticks, so the
        // provider is picked up on that pass.
        helper.setBlock(new BlockPos(5, 1, 6), FluidRegistration.FLUID_TEST_PROVIDER.get());
        if (!(helper.getBlockEntity(new BlockPos(5, 1, 6)) instanceof FluidTestContent.ProviderEntity provider)) {
            helper.fail("Missing WATER test provider below the duct net"); return;
        }
        provider.tank.setTankType(HbmFluids.WATER);
        provider.tank.setFill(FluidTestContent.TANK_CAPACITY);
        for (int i = 0; i < FluidNodespace.HANDLER_REFRESH_INTERVAL; i++) FluidNodespace.tick(helper.getLevel());
        if (zirnox.water.getFill() != FluidTestContent.TANK_CAPACITY || provider.tank.getFill() != 0) {
            helper.fail("The lateral ports did not move the provider's WATER into the reactor: reactor="
                    + zirnox.water.getFill() + " provider=" + provider.tank.getFill()); return;
        }

        FluidDuctEntity topDuct = placeDuct(helper, new BlockPos(8, 6, 6));
        if (topDuct == null) { helper.fail("Missing top port duct"); return; }
        topDuct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (topDuct.getNode() == null || !topDuct.getNode().hasValidNet()) { helper.fail("The top duct net was not established"); return; }
        if (topDuct.getNode().net.receiverCount() != 0 || topDuct.getNode().net.providerCount() != 0) {
            helper.fail("The top getAllPorts extra subscribed the core although the original getPorts omits it"); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void menuKeepsOriginalSlotsAndButtons(GameTestHelper helper) {
        ZirnoxEntity zirnox = buildReactor(helper, CORE, FACING);
        if (zirnox == null) { helper.fail("ZIRNOX core was not created"); return; }
        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(CORE);
        player.setPos(core.getX() + 0.5D, core.getY() + 0.5D, core.getZ() + 0.5D);

        ZirnoxMenu menu = new ZirnoxMenu(0, player.getInventory(), zirnox, zirnox.data());
        if (menu.slots.size() != 62) { helper.fail("Expected 62 menu slots, found " + menu.slots.size()); return; }
        if (menu.slots.get(0).x != 28 || menu.slots.get(0).y != 10
                || menu.slots.get(23).x != 100 || menu.slots.get(23).y != 118) {
            helper.fail("The rod slot coordinates do not match ContainerReactorZirnox"); return;
        }
        if (menu.slots.get(24).x != 154 || menu.slots.get(24).y != 122
                || menu.slots.get(25).x != 172 || menu.slots.get(25).y != 122 || menu.slots.get(25).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("The fluid IO slots do not match the original (154/172, 122), or slot 25 accepts items"); return;
        }
        if (menu.slots.get(26).x != 35 || menu.slots.get(26).y != 169) {
            helper.fail("The player inventory does not start at the original (35, 169)"); return;
        }
        if (menu.slots.get(0).mayPlace(new ItemStack(Items.DIRT))
                || !menu.slots.get(0).mayPlace(new ItemStack(ZirnoxRodRegistration.item("rod_zirnox_natural_uranium_fuel")))
                || !menu.slots.get(24).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("The rod slot filtering or the plain fluid input slot does not match the container"); return;
        }

        if (menu.isOn()) { helper.fail("The menu reports an initially switched-on reactor"); return; }
        if (!menu.clickMenuButton(player, ZirnoxMenu.BUTTON_CONTROL) || !menu.isOn()) {
            helper.fail("The menu control button did not toggle isOn"); return;
        }
        zirnox.carbonDioxide.setFill(16_000);
        if (!menu.clickMenuButton(player, ZirnoxMenu.BUTTON_VENT) || zirnox.carbonDioxide.getFill() != 15_000) {
            helper.fail("The menu vent button did not remove 1,000 mB CO2"); return;
        }
        if (menu.carbonDioxideFill() != 15_000 || menu.waterCapacity() != 32_000 || menu.steamCapacity() != 8_000) {
            helper.fail("The menu ContainerData does not expose the original tank values"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void co2ContainerSlotFillsTheTank(GameTestHelper helper) {
        ZirnoxEntity zirnox = buildReactor(helper, CORE, FACING);
        if (zirnox == null) { helper.fail("ZIRNOX core was not created"); return; }
        zirnox.carbonDioxide.setFill(0);
        zirnox.setItem(ZirnoxEntity.SLOT_FLUID_IN, FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.CARBONDIOXIDE));

        zirnox.tick();
        if (zirnox.carbonDioxide.getFill() != 1_000) {
            helper.fail("A full 1,000 mB CO2 tank did not fill the carbon dioxide tank: " + zirnox.carbonDioxide.getFill()); return;
        }
        if (!zirnox.getItem(ZirnoxEntity.SLOT_FLUID_IN).isEmpty()
                || !zirnox.getItem(ZirnoxEntity.SLOT_FLUID_OUT).is(ContainerRegistration.FLUID_TANK_EMPTY)) {
            helper.fail("The CO2 container handler did not leave the emptied tank in slot 25"); return;
        }
        helper.succeed();
    }

    private static ZirnoxEntity buildReactor(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, ZirnoxLayout.OFFSET);
        BlockState state = ZirnoxRegistration.MACHINE_ZIRNOX.get().defaultBlockState().setValue(ZirnoxBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((ZirnoxBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof ZirnoxEntity zirnox ? zirnox : null;
    }

    private static void fillCoolant(ZirnoxEntity zirnox) {
        zirnox.water.setTankType(HbmFluids.WATER);
        zirnox.carbonDioxide.setTankType(HbmFluids.CARBONDIOXIDE);
        zirnox.steam.setTankType(HbmFluids.SUPERHOTSTEAM);
        zirnox.water.setFill(ZirnoxEntity.WATER_CAPACITY);
        zirnox.carbonDioxide.setFill(ZirnoxEntity.CARBON_DIOXIDE_CAPACITY);
        zirnox.steam.setFill(0);
    }

    private static FluidDuctEntity placeDuct(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, FluidRegistration.FLUID_DUCT.get());
        if (!(helper.getBlockEntity(pos) instanceof FluidDuctEntity duct)) return null;
        duct.setFluidType(HbmFluids.WATER);
        return duct;
    }
}
