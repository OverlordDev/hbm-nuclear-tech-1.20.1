package com.hbm.port.missile.assembly;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.bomb.nuke.NukeBalefireExplosion;
import com.hbm.port.missile.Missile3Registration;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.WarheadType;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the custom missile launch table and the custom missile flight: the original
 * ids, the 9 x 9 / 80 cell footprint and its four rotations, the pad size gate, the fuel and launch
 * costs, the original target scattering, the flight and the warhead dispatch radii, the menu layout
 * and the NBT envelope.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class LaunchTableGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    /** The test templates sit at y = 1..5; every table and blast goes into open sky. */
    private static final int SKY_Y = 250;
    private static final float EPSILON = 1.0E-4F;

    @GameTest(template = "empty")
    public static void launchTableContentIsRegistered(GameTestHelper helper) {
        ResourceLocation tableId = new ResourceLocation(HbmPort.MOD_ID, "launch_table");
        ResourceLocation partId = new ResourceLocation(HbmPort.MOD_ID, "launch_table_part");
        ResourceLocation entityId = new ResourceLocation(HbmPort.MOD_ID, "entity_custom_missile");
        if (BuiltInRegistries.BLOCK.get(tableId) != LaunchTableRegistration.LAUNCH_TABLE.get()) {
            helper.fail("The launch table is not registered as hbm:launch_table"); return;
        }
        if (BuiltInRegistries.BLOCK.get(partId) != LaunchTableRegistration.LAUNCH_TABLE_PART.get()) {
            helper.fail("The deck cell block is not registered as hbm:launch_table_part"); return;
        }
        if (BuiltInRegistries.ITEM.get(tableId) != LaunchTableRegistration.LAUNCH_TABLE_ITEM.get()) {
            helper.fail("The launch table block item is missing"); return;
        }
        if (BuiltInRegistries.ITEM.containsKey(partId)) {
            helper.fail("The deck cells must not have an item, like the original dummies"); return;
        }
        if (!tableId.equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(LaunchTableRegistration.LAUNCH_TABLE_ENTITY.get()))) {
            helper.fail("The launch table block entity id changed"); return;
        }
        if (LaunchTableRegistration.LAUNCH_TABLE_MENU.get() == null) {
            helper.fail("The launch table menu is not registered"); return;
        }
        if (!entityId.equals(BuiltInRegistries.ENTITY_TYPE.getKey(LaunchTableRegistration.MISSILE_CUSTOM_ENTITY.get()))) {
            helper.fail("The custom missile entity id is not hbm:entity_custom_missile"); return;
        }
        if (LaunchTableRegistration.rocketFuel() == null) {
            helper.fail("The rocket_fuel item of the solid fuel slot is missing"); return;
        }
        if (LaunchTableEntity.MAX_POWER != 100_000L || LaunchTableEntity.LAUNCH_POWER != 75_000L
                || LaunchTableEntity.MAX_SOLID != 100_000 || LaunchTableEntity.TANK_CAPACITY != 100_000
                || LaunchTableEntity.SOLID_PER_ROCKET_FUEL != 250 || LaunchTableEntity.SLOT_COUNT != 8) {
            helper.fail("The launch table constants changed"); return;
        }
        if (LaunchTableBlock.RANGE != 4 || LaunchTableBlock.PART_COUNT != 80 || LaunchTableBlock.CLEAR_HEIGHT != 11) {
            helper.fail("The 9 x 9 footprint constants changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void footprintMatchesTheOriginalNineByNineDeck(GameTestHelper helper) {
        BlockPos core = skyCore(helper);
        helper.getLevel().getChunk(core.getX() >> 4, core.getZ() >> 4);
        Player player = helper.makeMockPlayer();

        int[][] rotations = {{0, 0}, {90, 1}, {180, 2}, {270, 3}};
        for (int[] rotation : rotations) {
            int d = rotation[1];
            player.setYRot(rotation[0]);
            player.setYHeadRot(rotation[0]);
            helper.getLevel().setBlockAndUpdate(core, Blocks.AIR.defaultBlockState());
            if (!placeTable(player, core).consumesAction()) { helper.fail("Placement failed for d = " + d); return; }

            BlockState state = helper.getLevel().getBlockState(core);
            if (!state.is(LaunchTableRegistration.LAUNCH_TABLE.get())
                    || state.getValue(LaunchTableBlock.FACING) != LaunchTableBlock.facingFor(d)) {
                helper.fail("Rotation d = " + d + " did not map to " + LaunchTableBlock.facingFor(d)); return;
            }

            int parts = 0;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockPos pos = core.offset(dx, 0, dz);
                    BlockState part = helper.getLevel().getBlockState(pos);
                    if (!part.is(LaunchTableRegistration.LAUNCH_TABLE_PART.get())) {
                        helper.fail("The deck cell " + dx + "/" + dz + " is missing for d = " + d); return;
                    }
                    if (part.getValue(LaunchTablePartBlock.PART) != LaunchTableBlock.partIndex(dx, dz)
                            || !LaunchTablePartBlock.core(pos, part).equals(core)) {
                        helper.fail("The deck cell " + dx + "/" + dz + " does not point back at its core"); return;
                    }
                    parts++;
                }
            }
            if (parts != LaunchTableBlock.PART_COUNT) { helper.fail("Expected 80 deck cells, got " + parts); return; }

            BlockPos rail = switch (d) {
                case 0 -> core.offset(3, 0, 0);
                case 1 -> core.offset(0, 0, 3);
                case 2 -> core.offset(-3, 0, 0);
                default -> core.offset(0, 0, -3);
            };
            for (int i = 1; i <= LaunchTableBlock.CLEAR_HEIGHT; i++) {
                if (!helper.getLevel().getBlockState(rail.above(i)).isAir()) {
                    helper.fail("The cleared launch rail column is blocked for d = " + d); return;
                }
            }
            if (helper.getLevel().getBlockEntity(core) == null) { helper.fail("No block entity after placement"); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tableAcceptsOnlyTheSelectedMissileSize(GameTestHelper helper) {
        LaunchTableEntity table = table(helper);
        if (table == null) { helper.fail("The launch table has no block entity"); return; }
        if (table.padSize != PartSize.SIZE_10) { helper.fail("The default pad size is not SIZE_10"); return; }

        table.setItem(LaunchTableEntity.SLOT_MISSILE, missile("mp_c_5", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_stability_10_flat", "mp_thruster_10_kerosene"));
        if (!table.isMissileValid()) { helper.fail("A size 10 fuselage was rejected on a SIZE_10 pad"); return; }
        table.setPadSize(PartSize.SIZE_15);
        if (table.isMissileValid()) { helper.fail("A size 10 fuselage was accepted on a SIZE_15 pad"); return; }
        table.setPadSize(PartSize.SIZE_20);
        if (table.isMissileValid()) { helper.fail("A size 10 fuselage was accepted on a SIZE_20 pad"); return; }

        table.setItem(LaunchTableEntity.SLOT_MISSILE, missile("mp_c_5", "mp_warhead_15_he", "mp_fuselage_15_kerosene", "mp_stability_15_flat", "mp_thruster_15_kerosene"));
        if (table.isMissileValid()) { helper.fail("A size 15 fuselage was accepted on a SIZE_20 pad"); return; }
        table.setPadSize(PartSize.SIZE_15);
        if (!table.isMissileValid()) { helper.fail("A size 15 fuselage was rejected on a SIZE_15 pad"); return; }

        table.setItem(LaunchTableEntity.SLOT_MISSILE, new ItemStack(Items.DIRT));
        if (table.isMissileValid()) { helper.fail("A plain item was accepted as a custom missile"); return; }
        table.setItem(LaunchTableEntity.SLOT_MISSILE, ItemStack.EMPTY);
        if (table.isMissileValid()) { helper.fail("An empty slot was accepted as a custom missile"); return; }
        if (table.padSize == PartSize.SIZE_10) { helper.fail("The pad size was lost"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuelAndLaunchConsumeTheOriginalValues(GameTestHelper helper) {
        LaunchTableEntity table = table(helper);
        if (table == null) { helper.fail("The launch table has no block entity"); return; }
        loadKeroseneMissile(table, "mp_c_5", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_thruster_10_kerosene");

        if (table.solidState() != -1 || table.liquidState() != 0 || table.oxidizerState() != 0) {
            helper.fail("The empty kerosene tanks do not report the original short states"); return;
        }
        table.power = LaunchTableEntity.LAUNCH_POWER - 1L;
        if (table.hasFuel()) { helper.fail("The empty tanks are fuelled"); return; }
        table.fuelTank().setFill(10_000);
        table.oxidizerTank().setFill(10_000);
        if (!table.hasFuel()) { helper.fail("The filled tanks are not fuelled"); return; }
        if (table.canLaunch()) { helper.fail("A table below 75,000 HE could launch"); return; }
        table.power = LaunchTableEntity.LAUNCH_POWER;
        if (!table.canLaunch()) { helper.fail("75,000 HE and a full tank set could not launch"); return; }

        table.setItem(LaunchTableEntity.SLOT_DESIGNATOR, designator(120, -40));
        table.power = LaunchTableEntity.MAX_POWER;
        if (!table.launchFromDesignator()) { helper.fail("launchFromDesignator did not launch"); return; }
        List<MissileCustomEntity> spawned = helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class,
                new AABB(table.getBlockPos()).inflate(32D));
        if (spawned.size() != 1) { helper.fail("The designator launch spawned " + spawned.size() + " missiles"); return; }
        MissileCustomEntity missile = spawned.get(0);

        if (table.power != 25_000L) { helper.fail("The launch did not subtract the original 75,000 HE, power = " + table.power); return; }
        if (table.fuelTank().getFill() != 7_500 || table.oxidizerTank().getFill() != 7_500) {
            helper.fail("The launch did not subtract the 2,500 mB fuselage fuel"); return;
        }
        if (!table.getItem(LaunchTableEntity.SLOT_MISSILE).isEmpty()) { helper.fail("The launched missile stayed in the slot"); return; }
        if (missile.fuel != 2_500F || missile.consumption != 1F) {
            helper.fail("The missile fuel/consumption are not 2,500/1, got " + missile.fuel + "/" + missile.consumption); return;
        }
        if (missile.targetX != 120 || missile.targetZ != -40) {
            helper.fail("A zero-inaccuracy chip did not keep the target: " + missile.targetX + "/" + missile.targetZ); return;
        }
        if (table.fuelTank().getTankType() != HbmFluids.KEROSENE || table.oxidizerTank().getTankType() != HbmFluids.PEROXIDE) {
            helper.fail("The kerosene/peroxide tank types were lost"); return;
        }
        missile.discard();

        /* Solid fuel: 250 mB per rocket_fuel item and the 15,000 mB fuselage tank. */
        LaunchTableEntity solid = table;
        solid.clearContent();
        solid.solid = 1_000;
        solid.setItem(LaunchTableEntity.SLOT_SOLID, new ItemStack(LaunchTableRegistration.rocketFuel(), 3));
        solid.tick();
        ItemStack fuelStack = solid.getItem(LaunchTableEntity.SLOT_SOLID);
        if (solid.solid != 1_250) {
            helper.fail("solid fuel addition: solid=" + solid.solid + " slot=" + fuelStack
                    + " isRocketFuel=" + fuelStack.is(LaunchTableRegistration.rocketFuel())
                    + " level=" + (solid.getLevel() != null) + " removed=" + solid.isRemoved()); return;
        }
        if (fuelStack.getCount() != 2) {
            helper.fail("solid fuel item count: " + fuelStack.getCount() + " solid=" + solid.solid); return;
        }
        solid.setItem(LaunchTableEntity.SLOT_MISSILE, missile("mp_c_5", "mp_warhead_15_he", "mp_fuselage_15_solid", "mp_stability_15_flat", "mp_thruster_15_solid"));
        if (solid.solidState() != 0) { helper.fail("1,250 mB of solid fuel is not short for the 15,000 mB tank"); return; }

        solid.solid = 30_000;
        solid.power = LaunchTableEntity.MAX_POWER;
        if (solid.liquidState() != -1 || solid.oxidizerState() != -1) {
            helper.fail("A solid missile must have no liquid or oxidizer state"); return;
        }
        solid.setPadSize(PartSize.SIZE_15);
        solid.setItem(LaunchTableEntity.SLOT_DESIGNATOR, designator(400, 400));
        if (solid.solidState() != 1 || !solid.canLaunch()) { helper.fail("A fuelled solid missile was not launchable"); return; }
        solid.launchFromDesignator();
        if (solid.solid != 15_000) { helper.fail("The solid launch did not subtract the 15,000 mB tank, solid = " + solid.solid); return; }

        /* Solid refill is capped at the 100,000 mB buffer, like the original condition. */
        solid.solid = LaunchTableEntity.MAX_SOLID - 100;
        solid.setItem(LaunchTableEntity.SLOT_SOLID, new ItemStack(LaunchTableRegistration.rocketFuel()));
        solid.tick();
        if (solid.solid != LaunchTableEntity.MAX_SOLID - 100) { helper.fail("The solid buffer overflowed"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void targetScatteringUsesChipAndFinInaccuracy(GameTestHelper helper) {
        int[] exact = LaunchTableEntity.scatterTarget(0, 0, 100, 0, 0F, 1F, 137.5F);
        if (exact[0] != 100 || exact[1] != 0) { helper.fail("A 0% chip must not scatter the target"); return; }

        /* 0.1 chip * 0.5 fin mod = 5% of the 100 block offset, exactly like the original. */
        int[] east = LaunchTableEntity.scatterTarget(0, 0, 100, 0, 0.1F, 0.5F, 0F);
        int[] south = LaunchTableEntity.scatterTarget(0, 0, 100, 0, 0.1F, 0.5F, 90F);
        int[] west = LaunchTableEntity.scatterTarget(0, 0, 100, 0, 0.1F, 0.5F, 180F);
        int[] north = LaunchTableEntity.scatterTarget(0, 0, 100, 0, 0.1F, 0.5F, 270F);
        if (east[0] != 95 || east[1] != 0) { helper.fail("The 0 degree scatter is wrong: " + east[0] + "/" + east[1]); return; }
        if (south[0] != 100 || south[1] != 5) { helper.fail("The 90 degree scatter is wrong: " + south[0] + "/" + south[1]); return; }
        if (west[0] != 105 || west[1] != 0) { helper.fail("The 180 degree scatter is wrong: " + west[0] + "/" + west[1]); return; }
        if (north[0] != 100 || north[1] != -5) { helper.fail("The 270 degree scatter is wrong: " + north[0] + "/" + north[1]); return; }

        /* Without fins the original passes 1.0 as the modifier. */
        int[] finless = LaunchTableEntity.scatterTarget(0, 0, 100, 0, 0.1F, 1F, 0F);
        if (finless[0] != 90 || finless[1] != 0) { helper.fail("The finless scatter is not chip * 100%"); return; }

        /* A 1,000 block shot with the worst chip and no fins scatters by up to 100 blocks. */
        int[] far = LaunchTableEntity.scatterTarget(0, 0, 1_000, 0, 0.1F, 1F, 0F);
        if (far[0] != 900) { helper.fail("The long range scatter is not chip * distance"); return; }

        /* Every launched missile must land inside the chip * fin disc of the requested target. */
        LaunchTableEntity table = table(helper);
        if (table == null) { helper.fail("The launch table has no block entity"); return; }
        loadKeroseneMissile(table, "mp_c_1", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_thruster_10_kerosene");
        int tX = table.getBlockPos().getX() + 100;
        int tZ = table.getBlockPos().getZ();
        table.setItem(LaunchTableEntity.SLOT_DESIGNATOR, designator(tX, tZ));
        for (int i = 0; i < 12; i++) {
            table.setItem(LaunchTableEntity.SLOT_MISSILE, missile("mp_c_1", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_stability_10_flat", "mp_thruster_10_kerosene"));
            table.power = LaunchTableEntity.MAX_POWER;
            table.fuelTank().setFill(10_000);
            table.oxidizerTank().setFill(10_000);
            MissileCustomEntity launched = table.launchTo(tX, tZ);
            if (launched == null) { helper.fail("launchTo returned no missile"); return; }
            int dx = Math.abs(launched.targetX - tX);
            int dz = Math.abs(launched.targetZ - tZ);
            /* 0.1 chip * 0.5 fin mod on a 100 block shot: at most 5 blocks, plus the int truncation. */
            if (dx > 5 || dz > 5) {
                helper.fail("The launched target is outside the 5% disc: " + dx + "/" + dz); return;
            }
            launched.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void customMissileFliesAndDetonatesWithTheWarhead(GameTestHelper helper) {
        BlockPos core = skyCore(helper);
        MissileStruct he = ItemCustomMissile.getStruct(missile("mp_c_1", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_stability_10_flat", "mp_thruster_10_kerosene"));
        if (he == null || he.warhead == null) { helper.fail("The assembled HE missile has no struct"); return; }

        MissileCustomEntity flying = new MissileCustomEntity(helper.getLevel(),
                core.getX() + 0.5D, 280D, core.getZ() + 0.5D, core.getX() + 20, core.getZ(), he);
        helper.getLevel().addFreshEntity(flying);
        double startY = flying.getY();
        for (int i = 0; i < 30; i++) flying.tick();

        if (flying.isRemoved()) { helper.fail("The missile died during 30 ticks of flight"); return; }
        if (flying.getY() <= startY) { helper.fail("The missile did not climb"); return; }
        if (Math.abs(flying.fuel - (2_500F - 30F)) > EPSILON) {
            helper.fail("The missile burned " + (2_500F - flying.fuel) + " fuel instead of 30"); return;
        }
        if (flying.velocity <= 0D || flying.velocity > MissileCustomEntity.MAX_VELOCITY) {
            helper.fail("The missile velocity is out of the original 0..4 range: " + flying.velocity); return;
        }
        if (flying.getDeltaMovement().y >= 2D) { helper.fail("The missile did not decelerate vertically"); return; }
        if (flying.age != 30) { helper.fail("The missile age is not 30"); return; }
        if (flying.warhead() == null || (Float) flying.warhead().attributes[1] != 15F) {
            helper.fail("The flying missile lost the 15 strength HE warhead"); return;
        }
        flying.discard();

        /* HE 15: everything inside an 8 block platform must go, the 30 block marker must stay. */
        BlockPos base = skyCore(helper).offset(64, 0, 0);
        int floorY = 248;
        helper.getLevel().getChunk((base.getX() - 8) >> 4, (base.getZ() - 8) >> 4);
        helper.getLevel().getChunk((base.getX() + 8) >> 4, (base.getZ() + 8) >> 4);
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                helper.getLevel().setBlockAndUpdate(new BlockPos(base.getX() + dx, floorY, base.getZ() + dz), Blocks.STONE.defaultBlockState());
            }
        }
        BlockPos marker = base.offset(30, 0, 0);
        helper.getLevel().setBlockAndUpdate(marker, Blocks.STONE.defaultBlockState());

        MissileCustomEntity bomb = new MissileCustomEntity(helper.getLevel(),
                base.getX() + 0.5D, floorY + 1.5D, base.getZ() + 0.5D, base.getX(), base.getZ(), he);
        helper.getLevel().addFreshEntity(bomb);
        bomb.onMissileImpact();

        if (!bomb.isRemoved()) { helper.fail("The missile was not removed after its impact"); return; }
        /* Vanilla craters are ragged because the 16^3 ray grid leaves gaps, so the assertion is a
           floor on the destroyed area plus the 30 block reach limit, not a perfect sphere. */
        int destroyed = 0;
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                if (helper.getLevel().getBlockState(new BlockPos(base.getX() + dx, floorY, base.getZ() + dz)).isAir()) destroyed++;
            }
        }
        if (destroyed < 100) { helper.fail("The 15 strength HE blast only cleared " + destroyed + " of the 289 platform blocks"); return; }
        if (!helper.getLevel().getBlockState(marker).is(Blocks.STONE)) {
            helper.fail("The 15 strength HE blast reached 30 blocks"); return;
        }
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(32D)).forEach(ItemEntity::discard);

        /* Nuclear 125 -> MK5 strength 250; N2 100 -> dry MK5; balefire 100 -> 100 block crater. */
        // Dedicated far region: offsets near the GameTest grid can overlap neighbouring test structures.
        BlockPos farBase = new BlockPos(500_000, 250, 500_000);
        ServerLevel server = helper.getLevel();
        for (int dz : new int[]{0, 32, -32}) {
            int cx = farBase.getX() >> 4;
            int cz = (farBase.getZ() + dz) >> 4;
            server.setChunkForced(cx, cz, true);
            server.getChunk(cx, cz);
        }
        // A freshly loaded chunk only exposes freshly added entities to entity getters after it becomes ticking, and how
        // long that takes depends on the machine load: probe with a marker item on independent per-tick checks
        // (a self-rescheduling poll is dropped by the GameTest runner) and dispatch as soon as it is visible.
        java.util.concurrent.atomic.AtomicBoolean dispatched = new java.util.concurrent.atomic.AtomicBoolean();
        for (int delay = 5; delay <= 280; delay += 5) {
            helper.runAfterDelay(delay, () -> {
                if (dispatched.get() || !farChunkVisible(server, farBase)) return;
                dispatched.set(true);
                if (!nukeDispatch(helper, farBase, WarheadType.NUCLEAR, 125F, 250, true)) {
                    helper.fail("The NUCLEAR warhead did not spawn a strength 250 MK5 with fallout (" + lastDispatch + ")"); return;
                }
                if (!nukeDispatch(helper, farBase.offset(0, 0, 32), WarheadType.N2, 100F, 200, false)) {
                    helper.fail("The N2 warhead did not spawn the original dry MK5"); return;
                }
                if (!nukeDispatch(helper, farBase.offset(0, 0, -32), WarheadType.BALEFIRE, 100F, 0, false)) {
                    helper.fail("The BALEFIRE warhead did not spawn the original 100 block crater"); return;
                }
                helper.succeed();
            });
        }
    }

    @GameTest(template = "empty")
    public static void menuLayoutAndNbtRoundTripKeepTheOriginalValues(GameTestHelper helper) {
        LaunchTableEntity table = table(helper);
        if (table == null) { helper.fail("The launch table has no block entity"); return; }
        table.setItem(LaunchTableEntity.SLOT_MISSILE, missile("mp_c_2", "mp_warhead_15_he", "mp_fuselage_15_kerosene", "mp_stability_15_flat", "mp_thruster_15_kerosene"));
        table.setPadSize(PartSize.SIZE_15);
        table.updateTypes();
        table.setItem(LaunchTableEntity.SLOT_DESIGNATOR, designator(7, -7));
        table.power = 88_000L;
        table.solid = 64_000;
        table.fuelTank().setTankType(HbmFluids.KEROSENE);
        table.fuelTank().setFill(12_345);
        table.oxidizerTank().setTankType(HbmFluids.PEROXIDE);
        table.oxidizerTank().setFill(6_789);
        table.setCustomName("Launch Test");

        Player player = helper.makeMockPlayer();
        LaunchTableMenu menu = new LaunchTableMenu(0, player.getInventory(), table, table.data());
        if (menu.slots.size() != 44) { helper.fail("The menu has " + menu.slots.size() + " slots instead of 44"); return; }
        int[][] expected = {{26, 36}, {26, 72}, {116, 72}, {134, 72}, {152, 90}, {116, 108}, {116, 90}, {134, 90},
                {8, 140}, {8, 198}};
        int[] indexes = {0, 1, 2, 3, 4, 5, 6, 7, 8, 35};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("Slot " + indexes[i] + " is at the wrong position"); return;
            }
        }
        if (menu.data().getCount() != LaunchTableEntity.DATA_COUNT) { helper.fail("The menu data count changed"); return; }
        if (menu.padSize() != PartSize.SIZE_15 || menu.power() != 88_000L || menu.solid() != 64_000) {
            helper.fail("The menu does not mirror the table state"); return;
        }
        if (menu.fuelFill() != 12_345 || menu.oxidizerFill() != 6_789
                || menu.fuelColor() != HbmFluids.KEROSENE.getColor()
                || menu.oxidizerColor() != HbmFluids.PEROXIDE.getColor()) {
            helper.fail("The menu tank mirror changed"); return;
        }
        if (!menu.missileValid() || !menu.designatorReady()) { helper.fail("The menu state markers are wrong"); return; }
        menu.clickMenuButton(player, PartSize.SIZE_20.ordinal());
        if (table.padSize != PartSize.SIZE_20 || menu.padSize() != PartSize.SIZE_20) {
            helper.fail("The pad size button did not set SIZE_20"); return;
        }
        menu.clickMenuButton(player, PartSize.SIZE_15.ordinal());

        CompoundTag tag = table.saveWithoutMetadata();
        if (!tag.contains("items", Tag.TAG_LIST) || !"Launch Test".equals(tag.getString("name"))) {
            helper.fail("The original items/name NBT envelope is missing"); return;
        }
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        if (list.size() != 2) { helper.fail("Expected two stored stacks, got " + list.size()); return; }
        if (tag.getLong("power") != 88_000L || tag.getInt("solidfuel") != 64_000
                || tag.getInt("padSize") != PartSize.SIZE_15.ordinal()) {
            helper.fail("The original power/solidfuel/padSize keys changed"); return;
        }
        if (tag.getInt("fuel") != 12_345 || tag.getInt("oxidizer") != 6_789) {
            helper.fail("The original fuel/oxidizer tank keys changed"); return;
        }

        LaunchTableEntity loaded = new LaunchTableEntity(table.getBlockPos(), table.getBlockState());
        loaded.load(tag);
        if (loaded.power != 88_000L || loaded.solid != 64_000 || loaded.padSize != PartSize.SIZE_15
                || loaded.fuelTank().getFill() != 12_345 || loaded.oxidizerTank().getFill() != 6_789
                || loaded.fuelTank().getTankType() != HbmFluids.KEROSENE
                || loaded.oxidizerTank().getTankType() != HbmFluids.PEROXIDE) {
            helper.fail("The table state did not round-trip through NBT"); return;
        }
        if (!"Launch Test".equals(loaded.getCustomName().getString())) { helper.fail("The custom name did not round-trip"); return; }
        if (!ItemStack.matches(table.getItem(0), loaded.getItem(0)) || !ItemStack.matches(table.getItem(1), loaded.getItem(1))) {
            helper.fail("The stored stacks did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneAcrossTheDeckLaunchesThroughTheDesignator(GameTestHelper helper) {
        LaunchTableEntity table = table(helper);
        if (table == null) { helper.fail("The launch table has no block entity"); return; }
        loadKeroseneMissile(table, "mp_c_5", "mp_warhead_10_he", "mp_fuselage_10_kerosene", "mp_thruster_10_kerosene");
        table.power = LaunchTableEntity.MAX_POWER;
        table.fuelTank().setFill(10_000);
        table.oxidizerTank().setFill(10_000);

        AABB area = new AABB(table.getBlockPos()).inflate(64D);
        table.tick();
        if (!helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class, area).isEmpty()) {
            helper.fail("The table launched without redstone or a designator"); return;
        }

        BlockPos poweredCell = table.getBlockPos().offset(4, 0, 4);
        helper.getLevel().setBlockAndUpdate(poweredCell.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        table.tick();
        if (!helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class, area).isEmpty()) {
            helper.fail("The table launched on redstone without a designator"); return;
        }
        if (table.power != LaunchTableEntity.MAX_POWER || !table.canLaunch()) {
            helper.fail("The failed redstone attempt consumed fuel or power"); return;
        }

        table.setItem(LaunchTableEntity.SLOT_DESIGNATOR, designator(64, -16));
        table.setChanged();
        table.tick();
        List<MissileCustomEntity> launched = helper.getLevel().getEntitiesOfClass(MissileCustomEntity.class, area);
        if (launched.size() != 1) { helper.fail("The 9 x 9 redstone scan launched " + launched.size() + " missiles"); return; }
        if (table.power != 25_000L || !table.getItem(LaunchTableEntity.SLOT_MISSILE).isEmpty()) {
            helper.fail("The redstone launch did not consume the original power and missile"); return;
        }
        launched.forEach(MissileCustomEntity::discard);
        helper.succeed();
    }

    private static BlockPos skyCore(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(POS);
        return new BlockPos(core.getX(), SKY_Y, core.getZ());
    }

    /** Places the table core directly (the placement path is covered by the footprint test). */
    private static LaunchTableEntity table(GameTestHelper helper) {
        BlockPos core = skyCore(helper);
        helper.getLevel().getChunk(core.getX() >> 4, core.getZ() >> 4);
        helper.getLevel().setBlockAndUpdate(core, LaunchTableRegistration.LAUNCH_TABLE.get().defaultBlockState()
                .setValue(LaunchTableBlock.FACING, Direction.EAST));
        LaunchTableBlock.createParts(helper.getLevel(), core);
        return helper.getLevel().getBlockEntity(core) instanceof LaunchTableEntity table ? table : null;
    }

    private static InteractionResult placeTable(Player player, BlockPos pos) {
        BlockItem item = (BlockItem) LaunchTableRegistration.LAUNCH_TABLE_ITEM.get();
        return item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    private static ItemStack missile(String chip, String warhead, String fuselage, String fins, String thruster) {
        return ItemCustomMissile.buildMissile(MissileParts.item(chip), MissileParts.item(warhead),
                MissileParts.item(fuselage), fins == null ? null : MissileParts.item(fins), MissileParts.item(thruster));
    }

    private static ItemStack designator(int x, int z) {
        ItemStack stack = new ItemStack(Missile3Registration.DESIGNATOR.get());
        stack.getOrCreateTag().putInt("xCoord", x);
        stack.getOrCreateTag().putInt("zCoord", z);
        return stack;
    }

    private static void loadKeroseneMissile(LaunchTableEntity table, String chip, String warhead, String fuselage, String thruster) {
        table.setItem(LaunchTableEntity.SLOT_MISSILE, missile(chip, warhead, fuselage, "mp_stability_10_flat", thruster));
        table.setPadSize(PartSize.SIZE_10);
        table.updateTypes();
    }

    /** Asserts one dispatched nuclear-family warhead and cleans it up; {@code strength 0} means balefire. */
    private static String lastDispatch = "";

    /** True once an entity added to the far chunks shows up in the level entity getters. */
    private static boolean farChunkVisible(ServerLevel level, BlockPos base) {
        for (int dz : new int[]{0, 32, -32}) {
            net.minecraft.world.entity.item.ItemEntity probe = new net.minecraft.world.entity.item.ItemEntity(level,
                    base.getX() + 0.5D, base.getY() + 0.5D, base.getZ() + dz + 0.5D, new ItemStack(Items.STICK));
            level.addFreshEntity(probe);
            boolean visible = false;
            for (Entity entity : level.getAllEntities()) {
                if (entity == probe) { visible = true; break; }
            }
            probe.discard();
            if (!visible) return false;
        }
        return true;
    }

    private static boolean nukeDispatch(GameTestHelper helper, BlockPos pos, WarheadType type, float strength,
            int expectedStrength, boolean expectedFallout) {
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;
        helper.getLevel().setChunkForced(chunkX, chunkZ, true);
        helper.getLevel().getChunk(chunkX, chunkZ);
        MissileCustomEntity missile = new MissileCustomEntity(helper.getLevel(),
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, pos.getX(), pos.getZ(), null);
        missile.impact(type, strength);

        AABB area = new AABB(pos).inflate(4D);
        ServerLevel level = helper.getLevel();
        if (type == WarheadType.BALEFIRE) {
            List<NukeBalefireExplosion> craters = entitiesNear(level, NukeBalefireExplosion.class, area);
            boolean ok = craters.size() == 1 && craters.get(0).destructionRange == (int) strength;
            craters.forEach(NukeBalefireExplosion::discard);
            entitiesNear(level, NukeTorex.class, area).forEach(NukeTorex::discard);
            level.setChunkForced(chunkX, chunkZ, false);
            return ok;
        }
        List<NukeExplosion> blasts = new ArrayList<>(entitiesNear(level, NukeExplosion.class, area));
        for (NukeExplosion found : level.getEntitiesOfClass(NukeExplosion.class, area)) {
            if (!blasts.contains(found)) blasts.add(found);
        }
        boolean ok = blasts.size() == 1 && blasts.get(0).strength == expectedStrength
                && blasts.get(0).fallout == expectedFallout;
        lastDispatch = type + ": blasts=" + blasts.size() + (blasts.isEmpty() ? "" : " strength=" + blasts.get(0).strength
                + " fallout=" + blasts.get(0).fallout);
        blasts.forEach(NukeExplosion::discard);
        entitiesNear(level, NukeTorex.class, area).forEach(NukeTorex::discard);
        level.setChunkForced(chunkX, chunkZ, false);
        return ok;
    }

    /** Same-tick safe lookup: scans every entity, including sections whose chunk is not yet entity-tracked. */
    private static <T extends Entity> List<T> entitiesNear(ServerLevel level, Class<T> type, AABB box) {
        List<T> found = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (type.isInstance(entity) && box.contains(entity.position())) found.add(type.cast(entity));
        }
        return found;
    }
}
