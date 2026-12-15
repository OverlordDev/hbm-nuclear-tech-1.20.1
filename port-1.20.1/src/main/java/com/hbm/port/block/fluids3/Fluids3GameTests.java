package com.hbm.port.block.fluids3;

import com.hbm.port.HbmPort;
import com.hbm.port.block.fluids3.Fluids3Registration.Kind;
import com.hbm.port.material.hazmat.HazmatRegistration;
import com.hbm.port.missile.SellafieldBlock;
import com.hbm.port.radiation.EntityRadiation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Fluids3GameTests {
    private static final String TEMPLATE = "fluidvalves_layout";

    private static BlockPos center(GameTestHelper h) { return h.absolutePos(new BlockPos(2, 2, 2)); }

    private static void clear(GameTestHelper h) {
        BlockPos p = center(h);
        h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        for (Direction d : Direction.values()) h.getLevel().setBlock(p.relative(d), Blocks.AIR.defaultBlockState(), 2);
    }

    private static void touch(GameTestHelper h, Kind kind, Entity entity) {
        HazardBlock block = kind.block.get();
        block.entityInside(block.defaultBlockState(), h.getLevel(), center(h), entity);
    }

    private static RandomSource rolls(int... values) {
        return new LegacyRandomSource(0) {
            int index;
            @Override public int nextInt(int bound) {
                int value = values[index++];
                if (value < 0 || value >= bound) throw new IllegalArgumentException("Roll outside bound " + bound);
                return value;
            }
        };
    }

    @GameTest(template = TEMPLATE)
    public static void fluids3PhysicalValues(GameTestHelper h) {
        check(h, "acid", 2500, 1500, 2773, 5, 4, 5, 7);
        check(h, "toxic", 2500, 2000, 2773, 15, 4, 15, 10);
        check(h, "sulfuric_acid", 1840, 1000, 273, 0, 8, 5, 5);
        check(h, "schrabidic", 31200, 500, 273, 0, 4, 15, 2);
        check(h, "mud", 2500, 3000, 2773, 5, 4, 15, 15);
        check(h, "corium", 600000, 12000, 1500, 10, 5, 30, 30);
        check(h, "rad_lava", 3000, 3000, 1300, 15, 4, 15, 15);
        check(h, "volcanic_lava", 3000, 3000, 1300, 15, 4, 15, 15);
        h.succeed();
    }

    private static void check(GameTestHelper h, String name, int density, int viscosity, int temperature, int light,
            int full, int rate, int delay) {
        var id = new ResourceLocation("hbm", name + "_block");
        HazardBlock block = (HazardBlock) ForgeRegistries.BLOCKS.getValue(id);
        var state = block.defaultBlockState();
        var fluid = state.getFluidState();
        var type = fluid.getFluidType();
        h.assertTrue(block.asItem() == ForgeRegistries.ITEMS.getValue(id) && state.getDestroySpeed(h.getLevel(), center(h)) == 0
                && block.getExplosionResistance() == 300 && state.isRandomlyTicking() && state.getShape(h.getLevel(), center(h)).isEmpty()
                && state.canBeReplaced() == !name.equals("corium"), name + " block properties");
        h.assertTrue(type.getDensity() == density && type.getViscosity() == viscosity && type.getTemperature() == temperature
                && type.getLightLevel() == light && fluid.isSource() && fluid.getAmount() == full
                && fluid.getType().getTickDelay(h.getLevel()) == rate && block.kind.delay() == delay, name + " fluid properties");
        for (int q = 1; q <= full; q++) {
            var s = block.amount(q);
            h.assertTrue(s.getFluidState().createLegacyBlock() == s && s.getFluidState().getOwnHeight() == 0.875F * q / full
                    && s.getLightEmission() == (q - 1) * light / full,
                    name + " quanta " + q);
        }
    }

    @GameTest(template = TEMPLATE)
    public static void fluids3Acid(GameTestHelper h) {
        var level = h.getLevel();
        var p = center(h);
        var cow = new Cow(EntityType.COW, level);
        touch(h, Kind.ACID, cow);
        h.assertTrue(cow.isDeadOrDying(), "Acid contact");
        try {
            for (Direction d : Direction.values()) level.setBlock(p.relative(d), Blocks.BEDROCK.defaultBlockState(), 2);
            var acid = Kind.ACID.block.get();
            level.setBlock(p, acid.defaultBlockState(), 2);
            acid.neighborChanged(acid.defaultBlockState(), level, p, Blocks.BEDROCK, p.above(), false);
            for (Direction d : Direction.values()) h.assertTrue(level.isEmptyBlock(p.relative(d)), "Acid face " + d);
        } finally { clear(h); }
        h.succeed();
    }

    private static void irradiatedLiquid(GameTestHelper h, Kind kind) {
        var level = h.getLevel();
        var p = center(h);
        var cow = new Cow(EntityType.COW, level);
        touch(h, kind, cow);
        h.assertTrue(EntityRadiation.getRadiation(cow) == 1 && cow.getHealth() == 10, kind + " dose");
        try {
            level.setBlock(p, kind.block.get().defaultBlockState(), 2);
            level.setBlockAndUpdate(p.east(), Blocks.WATER.defaultBlockState());
            h.assertTrue(level.getBlockState(p).is(Reactions.hbm("sellafield_slaked")), kind + " foreign liquid");
        } finally { clear(h); }
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fluids3Toxic(GameTestHelper h) { irradiatedLiquid(h, Kind.TOXIC); }

    @GameTest(template = TEMPLATE)
    public static void fluids3Schrabidic(GameTestHelper h) { irradiatedLiquid(h, Kind.SCHRABIDIC); }

    @GameTest(template = TEMPLATE)
    public static void fluids3Sulfuric(GameTestHelper h) {
        var cow = new Cow(EntityType.COW, h.getLevel());
        cow.setDeltaMovement(1, -0.4, 1);
        touch(h, Kind.SULFURIC_ACID, cow);
        h.assertTrue(cow.getHealth() == 5 && cow.getDeltaMovement().equals(new Vec3(1, -0.2, 1)), "Sulfuric fall and damage");
        var item = new ItemEntity(h.getLevel(), 0, 0, 0, new ItemStack(Items.SLIME_BALL));
        item.tickCount = 19;
        touch(h, Kind.SULFURIC_ACID, item);
        h.assertTrue(item.getDeltaMovement().equals(Vec3.ZERO) && !item.isRemoved(), "Item immobilization");
        for (int tick = 20; tick <= 100; tick += 20) {
            item.tickCount = tick;
            touch(h, Kind.SULFURIC_ACID, item);
            h.assertTrue(item.isRemoved() == (tick == 100), "Item damage at tick " + tick);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fluids3Mud(GameTestHelper h) {
        var player = h.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(HazmatRegistration.item("hazmat_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(HazmatRegistration.item("hazmat_plate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(HazmatRegistration.item("hazmat_legs")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(HazmatRegistration.item("hazmat_boots")));
        touch(h, Kind.MUD, player);
        h.assertTrue(player.getHealth() == 20, "Full hazmat");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        touch(h, Kind.MUD, player);
        h.assertTrue(player.getHealth() == 12, "Mud bypasses incomplete armor");
        Block[] from = {Blocks.STONE, Blocks.COBBLESTONE, Blocks.SANDSTONE, Blocks.TERRACOTTA};
        Block[] to = {Blocks.COBBLESTONE, Blocks.GRAVEL, Blocks.SAND, Blocks.CLAY};
        int[] odds = {20, 15, 5, 10};
        for (int i = 0; i < from.length; i++) {
            var s = from[i].defaultBlockState();
            h.assertTrue(Reactions.mud(s, rolls(0)) == to[i] && Reactions.mud(s, rolls(odds[i] - 1)) == null, "Mud " + from[i]);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fluids3Corium(GameTestHelper h) {
        var level = h.getLevel();
        var p = center(h);
        var cow = new Cow(EntityType.COW, level);
        touch(h, Kind.CORIUM, cow);
        h.assertTrue(cow.getHealth() == 8 && cow.getRemainingFireTicks() == 60 && EntityRadiation.getRadiation(cow) == 1, "Corium dose");
        var block = Kind.CORIUM.block.get();
        try {
            clear(h);
            level.setBlock(p, block.amount(5), 2);
            new LegacyFlow(level, block).finite(p, 5, rolls());
            h.assertTrue(level.isEmptyBlock(p) && level.getBlockState(p.below()) == block.amount(5), "Gravity");
            level.setBlock(p, block.amount(5), 2);
            new LegacyFlow(level, block).finite(p, 5, rolls());
            for (Direction d : Direction.Plane.HORIZONTAL) h.assertTrue(level.getBlockState(p.relative(d)) == block.amount(1), "Share " + d);
            h.assertTrue(level.getBlockState(p) == block.amount(1), "Center share");
            level.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 2);
            Reactions.afterFlow(level, p, Kind.CORIUM, rolls(0, 2));
            h.assertTrue(level.getBlockState(p).is(Reactions.hbm("block_corium_cobble")), "Corium cooling");
        } finally { clear(h); }
        h.succeed();
    }

    private static void lava(GameTestHelper h, Kind kind, String[] products) {
        boolean rad = kind == Kind.RAD_LAVA;
        var level = h.getLevel();
        var p = center(h);
        var cow = new Cow(EntityType.COW, level);
        touch(h, kind, cow);
        h.assertTrue(cow.isOnFire() && EntityRadiation.getRadiation(cow) == (rad ? 5 : 0), kind + " contact");
        var overhead = level.getBlockState(p.above(10));
        for (int i = 0; i < (rad ? 400 : 200); i++) {
            String expected = i < products.length ? products[i] : rad ? "sellafield_slaked" : "basalt";
            h.assertTrue(Reactions.solid(rad, i, false) == Reactions.hbm(expected), kind + " roll " + i);
        }
        try {
            clear(h);
            level.setBlock(p, kind.block.get().amount(4), 2);
            level.setBlockAndUpdate(p.west(), Blocks.WATER.defaultBlockState());
            h.assertTrue(level.getBlockState(p.west()).is(Blocks.STONE), "Water reaction");
            Block rock = Reactions.hbm(rad ? "sellafield_slaked" : "basalt");
            for (Direction d : Direction.values()) level.setBlock(p.relative(d), rock.defaultBlockState(), 2);
            level.setBlock(p.above(10), rock.defaultBlockState(), 2);
            Reactions.afterFlow(level, p, kind, rolls(0, rad ? 19 : 14, 2));
            var result = level.getBlockState(p);
            h.assertTrue(result.is(Reactions.hbm(rad ? "ore_sellafield_radgem" : "ore_basalt_gem")), "Gem gate");
            if (rad) h.assertTrue(result.getValue(SellafieldBlock.CHAR) == 7, "Char 7");
        } finally {
            level.setBlock(p.above(10), overhead, 2);
            clear(h);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fluids3RadioactiveLava(GameTestHelper h) {
        lava(h, Kind.RAD_LAVA, new String[]{"ore_sellafield_diamond", "ore_sellafield_diamond", "ore_sellafield_emerald"});
    }

    @GameTest(template = TEMPLATE)
    public static void fluids3VolcanicLava(GameTestHelper h) {
        lava(h, Kind.VOLCANIC_LAVA, new String[]{"ore_basalt_sulfur", "ore_basalt_sulfur", "ore_basalt_fluorite",
                "ore_basalt_asbestos", "ore_basalt_molysite"});
    }

    @GameTest(template = TEMPLATE)
    public static void fluids3ClassicFlow(GameTestHelper h) {
        var level = h.getLevel();
        var p = center(h);
        var block = Kind.TOXIC.block.get();
        var floor = level.getBlockState(p.below(2));
        try {
            clear(h);
            level.setBlock(p, block.amount(4), 2);
            block.tick(block.amount(4), level, p, rolls());
            h.assertTrue(level.getBlockState(p) == block.amount(4) && level.getBlockState(p.below()) == block.amount(3), "Source flow");
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(p.below(2), Blocks.STONE.defaultBlockState(), 2);
            block.tick(block.amount(3), level, p.below(), rolls());
            h.assertTrue(level.isEmptyBlock(p.below()), "Disconnected decay");
        } finally {
            clear(h);
            level.setBlock(p.below(2), floor, 2);
        }
        h.succeed();
    }
}
