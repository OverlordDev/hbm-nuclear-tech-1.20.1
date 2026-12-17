package com.hbm.port.machine.epresschamber;

import com.hbm.port.HbmPort;
import com.hbm.port.item.HbmStamps;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.press.PressRecipes;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.RadiationData;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class EPressChamberGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);

    private static Item item(String path) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, path));
        return item == null ? Items.AIR : item;
    }

    /// REGISTRATION ///

    @GameTest(template = "empty")
    public static void epressChamberRegistrations(GameTestHelper helper) {
        Block press = EPressChamberRegistration.EPRESS.get();
        Block pressPart = EPressChamberRegistration.EPRESS_PART.get();
        Block chamber = EPressChamberRegistration.EXPOSURE_CHAMBER.get();
        Block chamberPart = EPressChamberRegistration.EXPOSURE_CHAMBER_PART.get();
        String[][] ids = {
                {"machine_epress", "machine_epress_part"},
                {"machine_exposure_chamber", "machine_exposure_chamber_part"}
        };
        Block[] blocks = {press, pressPart, chamber, chamberPart};
        for (int i = 0; i < ids.length; i++) {
            for (int j = 0; j < 2; j++) {
                Block block = blocks[i * 2 + j];
                if (!ForgeRegistries.BLOCKS.getKey(block).equals(new ResourceLocation(HbmPort.MOD_ID, ids[i][j]))
                        || block.getExplosionResistance() != 10.0F
                        || block.defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 5.0F) {
                    helper.fail("Block id, hardness or resistance is wrong for " + ids[i][j]);
                    return;
                }
            }
        }
        if (!EPressChamberRegistration.EPRESS_ITEM.get().equals(press.asItem())
                || !EPressChamberRegistration.EXPOSURE_CHAMBER_ITEM.get().equals(chamber.asItem())) {
            helper.fail("The machine block items are not registered");
            return;
        }
        helper.getLevel().setBlock(helper.absolutePos(CORE), press.defaultBlockState(), 3);
        if (!(helper.getBlockEntity(CORE) instanceof EPressEntity)) {
            helper.fail("machine_epress does not create an EPressEntity");
            return;
        }
        BlockPos chamberCore = CORE.offset(6, 0, 0);
        helper.getLevel().setBlock(helper.absolutePos(chamberCore), chamber.defaultBlockState(), 3);
        if (!(helper.getBlockEntity(chamberCore) instanceof ExposureChamberEntity)) {
            helper.fail("machine_exposure_chamber does not create an ExposureChamberEntity");
            return;
        }
        if (EPressChamberLayout.EPRESS.cellCount() != 3 || EPressChamberLayout.EPRESS.partCount() != 2
                || EPressChamberLayout.CHAMBER.cellCount() != EPressChamberLayout.CHAMBER_CELL_COUNT
                || EPressChamberLayout.CHAMBER.cellCount() != 173
                || EPressChamberLayout.CHAMBER.partCount() != 172) {
            helper.fail("Footprint cell counts differ from the original dummyable geometry");
            return;
        }
        if (!EPressChamberRegistration.EPRESS_MENU.isPresent()
                || !EPressChamberRegistration.EXPOSURE_CHAMBER_MENU.isPresent()) {
            helper.fail("A machine menu type is not registered");
            return;
        }
        helper.succeed();
    }

    /// ELECTRIC PRESS ///

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void epressPlacementAndBreakDropsOnce(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        Player player = helper.makeMockPlayer();
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(EPressChamberRegistration.EPRESS_ITEM.get()),
                new BlockHitResult(Vec3.atCenterOf(core), Direction.UP, core, false));
        if (!((BlockItem) EPressChamberRegistration.EPRESS_ITEM.get()).place(context).consumesAction()) {
            helper.fail("Electric press item did not place");
            return;
        }
        if (!helper.getLevel().getBlockState(core).is(EPressChamberRegistration.EPRESS.get())
                || !helper.getLevel().getBlockState(core.above()).is(EPressChamberRegistration.EPRESS_PART.get())
                || !helper.getLevel().getBlockState(core.above(2)).is(EPressChamberRegistration.EPRESS_PART.get())) {
            helper.fail("Electric press placement did not create the core and two shells");
            return;
        }
        BlockEntity partEntity = helper.getLevel().getBlockEntity(core.above());
        if (partEntity == null || !partEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH).isPresent()) {
            helper.fail("Electric press shell does not proxy the core inventory");
            return;
        }
        if (!(helper.getBlockEntity(CORE) instanceof EPressEntity press)) {
            helper.fail("Electric press core has no block entity");
            return;
        }
        press.setItem(EPressEntity.SLOT_UPGRADE, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        helper.getLevel().destroyBlock(core.above(2), true);
        if (helper.getLevel().getBlockState(core).is(EPressChamberRegistration.EPRESS.get())
                || helper.getLevel().getBlockState(core.above()).is(EPressChamberRegistration.EPRESS_PART.get())
                || helper.getLevel().getBlockState(core.above(2)).is(EPressChamberRegistration.EPRESS_PART.get())) {
            helper.fail("Breaking one press shell left the structure behind");
            return;
        }
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4));
        long machines = drops.stream().filter(entity -> entity.getItem().is(EPressChamberRegistration.EPRESS_ITEM.get())).count();
        boolean upgrade = drops.stream().anyMatch(entity -> entity.getItem().is(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        if (machines != 1 || !upgrade) {
            helper.fail("Press break dropped " + machines + " machines, upgrade=" + upgrade);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void epressMenuLayoutAndSlotRules(GameTestHelper helper) {
        SimpleContainer container = new SimpleContainer(EPressEntity.INVENTORY_SIZE);
        container.setItem(EPressEntity.SLOT_STAMP, new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()));
        EPressMenu menu = new EPressMenu(0, helper.makeMockPlayer().getInventory(), container,
                new SimpleContainerData(EPressEntity.DATA_COUNT));
        if (menu.slots.size() != 41) {
            helper.fail("Electric press menu has " + menu.slots.size() + " slots instead of 41");
            return;
        }
        int[][] machine = {{152, 54}, {19, 15}, {19, 51}, {79, 33}, {111, 32}};
        for (int i = 0; i < machine.length; i++) {
            if (menu.slots.get(i).x != machine[i][0] || menu.slots.get(i).y != machine[i][1]) {
                helper.fail("Electric press machine slot " + i + " is at the wrong position");
                return;
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                int index = EPressEntity.INVENTORY_SIZE + column + row * 9;
                if (menu.slots.get(index).x != 8 + column * 18 || menu.slots.get(index).y != 104 + row * 18) {
                    helper.fail("Electric press player slot " + index + " is at the wrong position");
                    return;
                }
            }
        }
        for (int column = 0; column < 9; column++) {
            if (menu.slots.get(32 + column).y != 162) {
                helper.fail("Electric press hotbar slot " + column + " is at the wrong position");
                return;
            }
        }
        if (!menu.slots.get(EPressEntity.SLOT_STAMP).mayPlace(new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()))
                || menu.slots.get(EPressEntity.SLOT_STAMP).mayPlace(new ItemStack(Items.STONE))
                || !menu.slots.get(EPressEntity.SLOT_INPUT).mayPlace(new ItemStack(HbmPort.INGOT_COPPER.get()))
                || menu.slots.get(EPressEntity.SLOT_OUTPUT).mayPlace(new ItemStack(HbmPort.PLATE_COPPER.get()))
                || !menu.slots.get(EPressEntity.SLOT_UPGRADE).mayPlace(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()))
                || menu.slots.get(EPressEntity.SLOT_UPGRADE).mayPlace(new ItemStack(Items.STONE))) {
            helper.fail("Electric press menu slot placement rules are incorrect");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void epressExactRecipeAndPowerDraw(GameTestHelper helper) {
        helper.setBlock(CORE, EPressChamberRegistration.EPRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof EPressEntity press)) {
            helper.fail("Missing electric press block entity");
            return;
        }
        press.setItem(EPressEntity.SLOT_STAMP, new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()));
        press.setItem(EPressEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        press.setPower(EPressEntity.MAX_POWER);

        press.serverTick();
        if (press.press != 56 || press.power != 49_900L) {
            helper.fail("First press tick is " + press.press + " press / " + press.power + " HE instead of 56 / 49900");
            return;
        }
        for (int tick = 0; tick < 3; tick++) press.serverTick();
        if (!press.getItem(EPressEntity.SLOT_OUTPUT).is(HbmPort.PLATE_COPPER.get())
                || press.getItem(EPressEntity.SLOT_OUTPUT).getCount() != 1
                || !press.getItem(EPressEntity.SLOT_INPUT).isEmpty()
                || press.press != 224 || !press.isRetracting
                || press.power != 49_600L) {
            helper.fail("The exact copper plate operation did not match the original values");
            return;
        }
        ItemStack guard = PressRecipes.getOutput(new ItemStack(HbmPort.INGOT_COPPER.get()),
                new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()));
        if (guard.isEmpty() || !guard.is(HbmPort.PLATE_COPPER.get()) || guard.getCount() != 1) {
            helper.fail("The plate press recipe used by the test is not the original one");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void epressNeedsPowerAndUpgradeSpeed(GameTestHelper helper) {
        helper.setBlock(CORE, EPressChamberRegistration.EPRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof EPressEntity press)) {
            helper.fail("Missing electric press block entity");
            return;
        }
        press.setItem(EPressEntity.SLOT_STAMP, new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()));
        press.setItem(EPressEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_COPPER.get()));
        for (int tick = 0; tick < 40; tick++) press.serverTick();
        if (press.press != 0 || press.power != 0L || !press.getItem(EPressEntity.SLOT_OUTPUT).isEmpty()
                || press.getItem(EPressEntity.SLOT_INPUT).getCount() != 1) {
            helper.fail("The electric press worked without power");
            return;
        }
        press.setItem(EPressEntity.SLOT_UPGRADE, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        press.setPower(EPressEntity.MAX_POWER);
        press.serverTick();
        if (press.press != 90) {
            helper.fail("Speed 3 upgrade stroke is " + press.press + " instead of the original 90");
            return;
        }
        press.serverTick();
        press.serverTick();
        if (!press.getItem(EPressEntity.SLOT_OUTPUT).is(HbmPort.PLATE_COPPER.get())
                || press.getItem(EPressEntity.SLOT_STAMP).getDamageValue() != 1) {
            helper.fail("Speed 3 upgrade did not finish in three strokes or did not wear the stamp");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void epressSavesAndLoadsState(GameTestHelper helper) {
        helper.setBlock(CORE, EPressChamberRegistration.EPRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof EPressEntity press)) {
            helper.fail("Missing electric press block entity");
            return;
        }
        press.setItem(EPressEntity.SLOT_STAMP, new ItemStack(HbmStamps.STAMP_STEEL_PLATE.get()));
        press.setItem(EPressEntity.SLOT_INPUT, new ItemStack(HbmPort.INGOT_TITANIUM.get(), 3));
        press.press = 123;
        press.power = 4567L;
        press.isRetracting = true;
        var saved = press.saveWithFullMetadata();
        EPressEntity restored = new EPressEntity(helper.absolutePos(CORE), helper.getLevel().getBlockState(helper.absolutePos(CORE)));
        restored.load(saved);
        if (restored.press != 123 || restored.power != 4567L || !restored.isRetracting
                || !restored.getItem(EPressEntity.SLOT_STAMP).is(HbmStamps.STAMP_STEEL_PLATE.get())
                || restored.getItem(EPressEntity.SLOT_INPUT).getCount() != 3) {
            helper.fail("Electric press state did not survive save and load");
            return;
        }
        helper.succeed();
    }

    /// EXPOSURE CHAMBER ///

    /** Places the core and the 172 shells the way {@code setPlacedBy} does, and returns the core. */
    private static BlockPos placeChamber(GameTestHelper helper, BlockPos relativeCore, Direction facing) {
        BlockPos core = helper.absolutePos(relativeCore);
        Block chamber = EPressChamberRegistration.EXPOSURE_CHAMBER.get();
        helper.getLevel().setBlock(core, chamber.defaultBlockState().setValue(ExposureChamberBlock.FACING, facing), 3);
        ExposureChamberBlock.createParts(helper.getLevel(), core, facing);
        return core;
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void exposureChamberHullAndBreak(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE.offset(2, 0, 2));
        Direction facing = Direction.NORTH;
        Block chamber = EPressChamberRegistration.EXPOSURE_CHAMBER.get();
        // The 172 block footprint reaches past the empty template, so what it overlaps depends on where the GameTest
        // grid happens to put this structure; clear the whole area first.
        for (BlockPos clear : BlockPos.betweenClosed(core.offset(-8, -2, -8), core.offset(8, 8, 8))) {
            helper.getLevel().setBlock(clear, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
        }
        if (!EPressChamberLayout.CHAMBER.canPlace(helper.getLevel(), core, facing, core.relative(facing.getOpposite(), 2))) {
            helper.fail("A clear footprint was rejected");
            return;
        }
        helper.getLevel().setBlock(core, chamber.defaultBlockState().setValue(ExposureChamberBlock.FACING, facing), 3);
        ExposureChamberBlock.createParts(helper.getLevel(), core, facing);
        int found = 0;
        for (BlockPos cell : EPressChamberLayout.CHAMBER.cells(facing)) {
            BlockPos pos = core.offset(cell);
            BlockState state = helper.getLevel().getBlockState(pos);
            if (pos.equals(core)) {
                if (!state.is(chamber)) {
                    helper.fail("The chamber core is missing");
                    return;
                }
            } else if (!state.is(EPressChamberRegistration.EXPOSURE_CHAMBER_PART.get())
                    || !ExposureChamberPartBlock.coreOf(pos, state).equals(core)) {
                helper.fail("Chamber shell at " + cell + " is missing or points to another core");
                return;
            }
            found++;
        }
        if (found != 173) {
            helper.fail("The chamber hull has " + found + " cells instead of 173");
            return;
        }
        BlockPos shell = core.offset(EPressChamberShape.rotate(new BlockPos(0, 4, 0), facing));
        if (!(helper.getLevel().getBlockEntity(core) instanceof ExposureChamberEntity entity)) {
            helper.fail("Chamber core has no block entity");
            return;
        }
        entity.setItem(ExposureChamberEntity.SLOT_INGREDIENT, new ItemStack(item("ingot_u238")));
        helper.getLevel().destroyBlock(shell, true);
        for (BlockPos cell : EPressChamberLayout.CHAMBER.cells(facing)) {
            BlockPos pos = core.offset(cell);
            if (helper.getLevel().getBlockState(pos).is(chamber)
                    || helper.getLevel().getBlockState(pos).is(EPressChamberRegistration.EXPOSURE_CHAMBER_PART.get())) {
                helper.fail("Breaking one shell left the chamber behind at " + cell);
                return;
            }
        }
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(12));
        long machines = drops.stream().filter(drop -> drop.getItem().is(chamber.asItem())).count();
        boolean uranium = drops.stream().anyMatch(drop -> drop.getItem().is(item("ingot_u238")));
        if (machines != 1 || !uranium) {
            helper.fail("Chamber break dropped " + machines + " machines, contents=" + uranium);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void exposureChamberBaseRecipeAndTimer(GameTestHelper helper) {
        BlockPos core = placeChamber(helper, CORE, Direction.NORTH);
        if (!(helper.getLevel().getBlockEntity(core) instanceof ExposureChamberEntity chamber)) {
            helper.fail("Missing exposure chamber block entity");
            return;
        }
        chamber.setItem(ExposureChamberEntity.SLOT_PARTICLE, new ItemStack(item("particle_higgs")));
        chamber.setItem(ExposureChamberEntity.SLOT_INGREDIENT, new ItemStack(item("ingot_u238")));
        chamber.setPower(ExposureChamberEntity.MAX_POWER);

        ExposureChamberEntity.serverTick(helper.getLevel(), core, helper.getLevel().getBlockState(core), chamber);
        if (chamber.progress != 1 || chamber.power != 990_000L || chamber.savedParticles != 8
                || !chamber.isOn || chamber.processTime != 200 || chamber.consumption != 10_000) {
            helper.fail("First chamber tick is not progress 1 / 990000 HE / 8 particles / 200 ticks / 10000 HE");
            return;
        }
        if (!chamber.getItem(ExposureChamberEntity.SLOT_CONTAINER).is(item("particle_empty"))) {
            helper.fail("The consumed capsule did not leave its empty container");
            return;
        }
        for (int tick = 0; tick < 200; tick++) {
            chamber.setPower(ExposureChamberEntity.MAX_POWER);
            ExposureChamberEntity.serverTick(helper.getLevel(), core, helper.getLevel().getBlockState(core), chamber);
        }
        if (!chamber.getItem(ExposureChamberEntity.SLOT_OUTPUT).is(item("ingot_schrabidium"))
                || chamber.getItem(ExposureChamberEntity.SLOT_OUTPUT).getCount() != 1
                || !chamber.getItem(ExposureChamberEntity.SLOT_INGREDIENT).isEmpty()
                || chamber.savedParticles != 7) {
            helper.fail("The higgs + U238 recipe did not produce one schrabidium ingot after 200 ticks");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void exposureChamberSpeedUpgrade(GameTestHelper helper) {
        BlockPos core = placeChamber(helper, CORE, Direction.EAST);
        if (!(helper.getLevel().getBlockEntity(core) instanceof ExposureChamberEntity chamber)) {
            helper.fail("Missing exposure chamber block entity");
            return;
        }
        chamber.setItem(ExposureChamberEntity.SLOT_UPGRADE_A, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        chamber.setItem(ExposureChamberEntity.SLOT_PARTICLE, new ItemStack(item("particle_sparkticle")));
        chamber.setItem(ExposureChamberEntity.SLOT_INGREDIENT, new ItemStack(item("ingot_schrabidate")));
        chamber.setPower(ExposureChamberEntity.MAX_POWER);

        ExposureChamberEntity.serverTick(helper.getLevel(), core, helper.getLevel().getBlockState(core), chamber);
        if (chamber.processTime != 50 || chamber.consumption != 20_000) {
            helper.fail("Speed 3 gives " + chamber.processTime + " ticks / " + chamber.consumption
                    + " HE instead of the original 50 / 20000");
            return;
        }
        for (int tick = 0; tick < 49; tick++) {
            ExposureChamberEntity.serverTick(helper.getLevel(), core, helper.getLevel().getBlockState(core), chamber);
        }
        if (!chamber.getItem(ExposureChamberEntity.SLOT_OUTPUT).is(item("ingot_dineutronium"))
                || chamber.power != 0L || chamber.savedParticles != 7) {
            helper.fail("The sparkticle + schrabidate recipe did not consume the exact 1,000,000 HE buffer");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void exposureChamberNeedsPowerAndEmitsNoRadiation(GameTestHelper helper) {
        BlockPos core = placeChamber(helper, CORE, Direction.SOUTH);
        if (!(helper.getLevel().getBlockEntity(core) instanceof ExposureChamberEntity chamber)) {
            helper.fail("Missing exposure chamber block entity");
            return;
        }
        Player player = helper.makeMockPlayer();
        chamber.setItem(ExposureChamberEntity.SLOT_PARTICLE, new ItemStack(item("particle_higgs")));
        chamber.setItem(ExposureChamberEntity.SLOT_INGREDIENT, new ItemStack(item("ingot_u238")));
        float chunkBefore = RadiationData.get(helper.getLevel(), core.getX(), core.getY(), core.getZ());
        float playerBefore = EntityRadiation.getRadiation(player);

        for (int tick = 0; tick < 60; tick++) {
            ExposureChamberEntity.serverTick(helper.getLevel(), core, helper.getLevel().getBlockState(core), chamber);
        }
        if (chamber.progress != 0 || chamber.isOn || !chamber.getItem(ExposureChamberEntity.SLOT_OUTPUT).isEmpty()
                || chamber.savedParticles != 8) {
            helper.fail("The chamber processed without power");
            return;
        }
        if (RadiationData.get(helper.getLevel(), core.getX(), core.getY(), core.getZ()) != chunkBefore
                || EntityRadiation.getRadiation(player) != playerBefore) {
            helper.fail("The chamber changed chunk or entity radiation, which the original never does");
            return;
        }
        chamber.setPower(20_000L);
        ExposureChamberEntity.serverTick(helper.getLevel(), core, helper.getLevel().getBlockState(core), chamber);
        if (chamber.progress != 1 || chamber.power != 10_000L || !chamber.isOn) {
            helper.fail("The chamber did not run on exactly one operation worth of power");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void exposureChamberSavesAndLoadsState(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, EPressChamberRegistration.EXPOSURE_CHAMBER.get());
        if (!(helper.getBlockEntity(CORE) instanceof ExposureChamberEntity chamber)) {
            helper.fail("Missing exposure chamber block entity");
            return;
        }
        chamber.setItem(ExposureChamberEntity.SLOT_PARTICLE, new ItemStack(item("particle_higgs")));
        chamber.setItem(ExposureChamberEntity.SLOT_INGREDIENT, new ItemStack(item("ingot_u238")));
        chamber.setPower(123_456L);
        chamber.tick();
        chamber.progress = 77;
        chamber.savedParticles = 5;
        chamber.power = 123_456L;
        var saved = chamber.saveWithFullMetadata();
        ExposureChamberEntity restored = new ExposureChamberEntity(core, helper.getLevel().getBlockState(core));
        restored.load(saved);
        if (restored.progress != 77 || restored.power != 123_456L || restored.savedParticles != 5
                || !restored.particleType().is(item("particle_higgs"))
                || restored.getItem(ExposureChamberEntity.SLOT_INGREDIENT).getCount() != 1) {
            helper.fail("Exposure chamber state did not survive save and load");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void exposureChamberMenuLayoutAndSlotRules(GameTestHelper helper) {
        helper.setBlock(CORE, EPressChamberRegistration.EXPOSURE_CHAMBER.get());
        if (!(helper.getBlockEntity(CORE) instanceof ExposureChamberEntity chamber)) {
            helper.fail("Missing exposure chamber block entity");
            return;
        }
        ExposureChamberMenu menu = new ExposureChamberMenu(0, helper.makeMockPlayer().getInventory(), chamber, chamber.data());
        if (menu.slots.size() != 43) {
            helper.fail("Exposure chamber menu has " + menu.slots.size() + " slots instead of 43");
            return;
        }
        int[][] machine = {{8, 18}, {8, 54}, {80, 36}, {116, 36}, {152, 54}, {44, 54}, {62, 54}};
        for (int i = 0; i < machine.length; i++) {
            if (menu.slots.get(i).x != machine[i][0] || menu.slots.get(i).y != machine[i][1]) {
                helper.fail("Exposure chamber machine slot " + i + " is at the wrong position");
                return;
            }
        }
        for (int column = 0; column < 9; column++) {
            if (menu.slots.get(7 + column).x != 8 + column * 18 || menu.slots.get(7 + column).y != 104) {
                helper.fail("Exposure chamber player slot " + column + " is at the wrong position");
                return;
            }
            if (menu.slots.get(34 + column).y != 162) {
                helper.fail("Exposure chamber hotbar slot " + column + " is at the wrong position");
                return;
            }
        }
        if (menu.slots.get(1).mayPlace(new ItemStack(item("particle_empty")))
                || menu.slots.get(3).mayPlace(new ItemStack(item("ingot_schrabidium")))
                || menu.slots.get(4).mayPlace(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()))
                || !menu.slots.get(5).mayPlace(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()))
                || menu.slots.get(5).mayPlace(new ItemStack(Items.STONE))
                || !menu.slots.get(2).mayPlace(new ItemStack(item("ingot_u238")))
                || menu.slots.get(2).mayPlace(new ItemStack(Items.STONE))) {
            helper.fail("Exposure chamber menu slot placement rules are incorrect");
            return;
        }
        helper.succeed();
    }
}
