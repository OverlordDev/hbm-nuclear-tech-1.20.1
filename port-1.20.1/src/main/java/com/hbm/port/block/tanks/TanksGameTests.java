package com.hbm.port.block.tanks;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.tool.special.BlowtorchItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TanksGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    @GameTest(template = "empty") public static void tanksRegistrationAndLoot(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(POS);
        for (String name : List.of("barrel_plastic", "barrel_corroded", "barrel_tcalloy", "barrel_antimatter", "refueler",
                "vent_chlorine", "vent_cloud", "vent_pink_cloud", "vent_chlorine_seal")) {
            ResourceLocation id = new ResourceLocation("hbm", name);
            Block block = ForgeRegistries.BLOCKS.getValue(id);
            h.assertTrue(block != null && block != Blocks.AIR && block.asItem() == ForgeRegistries.ITEMS.getValue(id), name + " item");
            boolean barrel = name.startsWith("barrel_");
            BlockState state = block.defaultBlockState();
            h.assertTrue(block.defaultDestroyTime() == (barrel ? 2 : 5) && block.getExplosionResistance() == (barrel ? 5 : 10), name + " strength");
            h.assertTrue(state.getSoundType() == (barrel && !name.equals("barrel_plastic") ? SoundType.METAL : SoundType.STONE)
                    && state.getLightEmission() == 0, name + " sound/light");
            h.setBlock(POS, block);
            if (barrel) h.assertTrue(state.getCollisionShape(level, pos).bounds().equals(new AABB(.125, 0, .125, .875, 1, .875)), name + " bounds");
            if (name.startsWith("vent")) h.assertTrue(state.isCollisionShapeFullBlock(level, pos), name + " full cube");
            var drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos));
            boolean empty = name.startsWith("vent_") && !name.endsWith("seal");
            h.assertTrue(empty ? drops.isEmpty() : drops.size() == 1 && drops.get(0).is(block.asItem()), name + " loot");
        }
        h.succeed();
    }

    private static BarrelEntity place(GameTestHelper h, Block block, int size, HbmFluid type) {
        h.setBlock(POS, block);
        BarrelEntity barrel = (BarrelEntity) h.getBlockEntity(POS);
        h.assertTrue(barrel.tank.getMaxFill() == size && barrel.tank.getTankType() == HbmFluids.NONE, "tank defaults");
        barrel.setTankType(type);
        h.assertTrue(barrel.getDemand(type, 0) == size && barrel.getDemand(type, 1) == 0, "pressure or capacity");
        barrel.tank.setFill(size / 2);
        h.assertTrue(barrel.getComparatorPower() == 8, "half full");
        return barrel;
    }

    @GameTest(template = "empty") public static void tanksSafeBarrelLimits(GameTestHelper h) {
        for (HbmFluid type : List.of(HbmFluids.STEAM, HbmFluids.PEROXIDE)) {
            BarrelEntity barrel = place(h, TanksRegistration.PLASTIC.get(), 12_000, type);
            barrel.tick();
            h.assertTrue(h.getBlockState(POS).isAir(), "plastic tolerated " + type);
        }
        place(h, TanksRegistration.PLASTIC.get(), 12_000, HbmFluids.WATER).tick();
        h.assertTrue(h.getBlockState(POS).is(TanksRegistration.PLASTIC.get()), "water melted plastic");
        h.succeed();
    }

    @GameTest(template = "empty") public static void tanksMagneticStorage(GameTestHelper h) {
        BarrelEntity barrel = place(h, TanksRegistration.MAGNETIC.get(), 16_000, HbmFluids.AMAT);
        for (HbmFluid type : List.of(HbmFluids.AMAT, HbmFluids.STELLAR_FLUX, HbmFluids.ASCHRAB)) {
            barrel.setTankType(type);
            barrel.tank.setFill(16_000);
            barrel.tick();
            h.assertTrue(!barrel.isRemoved() && barrel.tank.getFill() == 16_000 && barrel.getComparatorPower() == 15, "magnetic containment");
        }
        h.succeed();
    }

    @GameTest(template = "empty") public static void tanksTechnetiumPersistence(GameTestHelper h) {
        BarrelEntity barrel = place(h, TanksRegistration.TCALLOY.get(), 24_000, HbmFluids.NITRIC_ACID);
        barrel.setMode((short) 2);
        barrel.tick();
        h.assertTrue(barrel.getFluidAvailable(HbmFluids.NITRIC_ACID, 0) == 12_000, "high corrosion resistance");
        BlockPos pos = barrel.getBlockPos();
        BlockState state = barrel.getBlockState();
        ItemStack drop = Block.getDrops(state, h.getLevel(), pos, barrel).get(0);
        h.assertTrue(drop.getTagElement("persistent").getShort("mode") == 2, "drop mode");
        h.setBlock(POS, Blocks.AIR);
        h.setBlock(POS, state);
        state.getBlock().setPlacedBy(h.getLevel(), pos, state, h.makeMockPlayer(), drop);
        BarrelEntity restored = (BarrelEntity) h.getBlockEntity(POS);
        h.assertTrue(restored.getMode() == 0 && restored.tank.getFill() == 12_000 && restored.tank.getTankType() == HbmFluids.NITRIC_ACID, "placement NBT");
        h.succeed();
    }

    @GameTest(template = "empty") public static void tanksSteelCorrosion(GameTestHelper h) {
        BarrelEntity steel = place(h, BarrelRegistration.BARREL_STEEL.get(), 16_000, HbmFluids.NITRIC_ACID);
        steel.tick();
        BarrelEntity leaky = (BarrelEntity) h.getBlockEntity(POS);
        h.assertTrue(leaky.getBlockState().is(TanksRegistration.CORRODED.get()) && leaky.tank.getFill() == 8000
                && leaky.tank.getTankType() == HbmFluids.NITRIC_ACID, "steel conversion");
        h.setBlock(POS, Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = "empty") public static void tanksCorrodedLeaks(GameTestHelper h) {
        BarrelEntity barrel = place(h, TanksRegistration.CORRODED.get(), 16_000, HbmFluids.WATER);
        BlockPos pos = barrel.getBlockPos();
        h.assertTrue(barrel.getBlockState().use(h.getLevel(), h.makeMockPlayer(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)) == InteractionResult.PASS, "corroded GUI");
        RandomSource expected = RandomSource.create(42), actual = RandomSource.create(42);
        int fill = 8000;
        for (int i = 0; i < 24_000; i++) {
            if (expected.nextInt(3) == 0) fill--;
            boolean broken = expected.nextInt(3600) == 0;
            FluidBarrelBlock.react(barrel, actual);
            h.assertTrue(barrel.tank.getFill() == fill && barrel.isRemoved() == broken, "leak or failure roll " + i);
            if (broken) { h.succeed(); return; }
        }
        h.fail("no failure for fixed seed");
    }

    @GameTest(template = "empty") public static void tanksStationFacing(GameTestHelper h) {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            BlockState state = TanksRegistration.REFUELER.get().defaultBlockState().setValue(RefuelerBlock.FACING, front);
            h.setBlock(POS, state);
            RefuelerEntity station = (RefuelerEntity) h.getBlockEntity(POS);
            AABB shape = state.getCollisionShape(h.getLevel(), station.getBlockPos()).bounds();
            Vec3 center = new Vec3(.5, .5, .5).relative(front, -.375);
            h.assertTrue(shape.getCenter().equals(center) && shape.getXsize() * shape.getZsize() == .25, "station bounds " + front);
            for (Direction side : Direction.values()) {
                h.assertTrue(station.canConnect(HbmFluids.KEROSENE, side) == (side == front.getOpposite()), "port " + front + " / " + side);
                h.assertTrue(!station.canConnect(HbmFluids.WATER, side), "wrong fluid at " + side);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty") public static void tanksStationPortAndEquipment(GameTestHelper h) {
        h.setBlock(POS, TanksRegistration.REFUELER.get());
        RefuelerEntity station = (RefuelerEntity) h.getBlockEntity(POS);
        BlockPos pos = station.getBlockPos();
        h.assertTrue(station.getDemand(HbmFluids.KEROSENE, 0) == 100 && station.getDemand(HbmFluids.KEROSENE, 1) == 0, "station defaults");
        for (Direction side : Direction.values()) {
            h.assertTrue(station.canConnect(HbmFluids.KEROSENE, side) == (side == Direction.SOUTH), "station port " + side);
        }
        h.assertTrue(station.getBlockState().getShape(h.getLevel(), pos).bounds().equals(new AABB(0, 0, .75, 1, 1, 1)), "station depth");
        Player player = h.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.GAS, HbmFluids.NONE));
        station.getBlockState().use(h.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        h.assertTrue(station.transferFluid(HbmFluids.GAS, 0, 101) == 1, "station identifier/overflow");
        BlowtorchItem torch = (BlowtorchItem) ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "blowtorch"));
        ItemStack stack = torch.getEmptyTool();
        station.fill(stack);
        h.assertTrue(station.tank.getFill() == 50 && torch.getFill(stack, HbmFluids.GAS) == 50, "equipment fill step");
        RefuelerEntity copy = new RefuelerEntity(pos, station.getBlockState());
        copy.load(station.saveWithoutMetadata());
        h.assertTrue(copy.tank.getFill() == 50 && copy.tank.getTankType() == HbmFluids.GAS, "station NBT");
        h.succeed();
    }

    @GameTest(template = "empty") public static void tanksSealPoweredWalk(GameTestHelper h) {
        h.setBlock(POS, TanksRegistration.SEAL.get());
        VentBlock.VentEntity vent = (VentBlock.VentEntity) h.getBlockEntity(POS);
        BlockPos pos = vent.getBlockPos();
        for (Direction side : Direction.values()) h.setBlock(POS.relative(side), side == Direction.DOWN ? Blocks.REDSTONE_BLOCK : Blocks.STONE);
        VentBlock.VentEntity.tick(h.getLevel(), pos, vent.getBlockState(), vent);
        for (Direction side : Direction.values()) h.assertTrue(!h.getLevel().getBlockState(pos.relative(side)).is(VentBlock.gas()), "seal crossed stone");
        h.setBlock(POS.east(), Blocks.AIR);
        h.setBlock(POS.east(2), Blocks.STONE);
        for (Direction side : Direction.values()) if (side.getAxis() != Direction.Axis.X) h.setBlock(POS.east().relative(side), Blocks.STONE);
        VentBlock.spread(h.getLevel(), pos, RandomSource.create(0));
        h.assertTrue(h.getBlockState(POS.east()).is(VentBlock.gas()), "seal failed to fill air");
        h.setBlock(POS.east(), Blocks.AIR);
        h.setBlock(POS, Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = "empty") public static void tanksChlorineVent(GameTestHelper h) { vent(h, TanksRegistration.CHLORINE.get(), VentBlock.Kind.CHLORINE, 1.5); }
    @GameTest(template = "empty") public static void tanksCloudVent(GameTestHelper h) { vent(h, TanksRegistration.CLOUD.get(), VentBlock.Kind.CLOUD, 1.75); }
    @GameTest(template = "empty") public static void tanksPinkVent(GameTestHelper h) { vent(h, TanksRegistration.PINK.get(), VentBlock.Kind.PINK, 2); }

    private static void vent(GameTestHelper h, Block block, VentBlock.Kind kind, double width) {
        h.setBlock(POS, block);
        VentBlock.VentEntity vent = (VentBlock.VentEntity) h.getBlockEntity(POS);
        BlockPos pos = vent.getBlockPos();
        ServerLevel level = h.getLevel();
        RandomSource random = RandomSource.create(42);
        BlockPos target = pos.offset((int) (random.nextGaussian() * width), (int) (random.nextGaussian() * width), (int) (random.nextGaussian() * width));
        AABB box = new AABB(target).inflate(.1);
        vent.random.setSeed(42);
        VentBlock.VentEntity.tick(level, pos, vent.getBlockState(), vent);
        h.assertTrue(level.getEntitiesOfClass(VentCloud.class, box).isEmpty(), "unpowered vent emitted");
        h.setBlock(POS.below(), Blocks.REDSTONE_BLOCK);
        level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
        VentBlock.VentEntity.tick(level, pos, vent.getBlockState(), vent);
        List<VentCloud> clouds = level.getEntitiesOfClass(VentCloud.class, box);
        h.assertTrue(clouds.size() == 1 && clouds.get(0).kind() == kind, "vent offset or type " + target);
        VentCloud cloud = clouds.get(0);
        boolean chlorine = kind == VentBlock.Kind.CHLORINE;
        h.assertTrue(cloud.lifetime() >= (chlorine ? 700 : 900) && cloud.lifetime() <= (chlorine ? 800 : 1200), "cloud lifetime");
        Cow cow = h.spawn(EntityType.COW, POS.above());
        cloud.affect(cow.blockPosition());
        if (chlorine) h.assertTrue(cow.getEffect(MobEffects.POISON).getDuration() == 400 && cow.getEffect(MobEffects.POISON).getAmplifier() == 2
                && cow.getEffect(MobEffects.WITHER).getDuration() == 20 && cow.getActiveEffects().size() == 5, "chlorine effects");
        else h.assertTrue(cow.getHealth() == cow.getMaxHealth() - 5, "cloud damage");
        cow.discard();
        cloud.discard();
        h.setBlock(POS, Blocks.AIR);
        h.succeed();
    }
}
