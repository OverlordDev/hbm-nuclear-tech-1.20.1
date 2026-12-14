package com.hbm.port.block.reactorleft;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.rbmk.RbmkAuxRegistration;
import com.hbm.port.machine.slopperradiolysis.RtgPelletItem;
import com.hbm.port.machine.slopperradiolysis.RtgPellets.Pellet;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ReactorLeftGameTests {
    private static final BlockPos POS = new BlockPos(5, 1, 5);

    @GameTest(template = "zirnox_layout")
    public static void reactorLeftRegistryAndStrength(GameTestHelper h) {
        String[] ids = {"machine_controller", "rbmk_loader", "machine_uf6_tank", "machine_rtg_furnace_off", "zirnox_destroyed", "fusion_heater"};
        int[] hardness = {5, 50, 5, 5, 100, 5};
        int[] resistance = {10, 60, 10, 10, 800, 10};
        for (int i = 0; i < ids.length; i++) {
            ResourceLocation id = new ResourceLocation("hbm", ids[i]);
            Block b = ForgeRegistries.BLOCKS.getValue(id);
            h.assertTrue(b != null && b.asItem() != Items.AIR && b.asItem() == ForgeRegistries.ITEMS.getValue(id), ids[i]);
            BlockState s = b.defaultBlockState();
            h.assertTrue(s.getDestroySpeed(h.getLevel(), h.absolutePos(POS)) == hardness[i] && b.getExplosionResistance() == resistance[i]
                    && s.getSoundType() == SoundType.STONE && s.getLightEmission() == 0 && s.canOcclude() == (i != 2 && i != 4), ids[i] + " properties");
        }
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void controllerAndPillarArePassive(GameTestHelper h) {
        Block control = ReactorLeftRegistration.CONTROLLER.get();
        Block heater = ReactorLeftRegistration.HEATER.get();
        h.assertTrue(control.getStateDefinition().getPossibleStates().size() == 4 && !control.defaultBlockState().hasBlockEntity(), "controller facing");
        h.assertTrue(heater.getStateDefinition().getPossibleStates().size() == 1 && !heater.defaultBlockState().hasBlockEntity(), "fixed heater");
        for (Block b : List.of(control, heater, ReactorLeftRegistration.LOADER.get())) {
            List<ItemStack> drops = Block.getDrops(b.defaultBlockState(), h.getLevel(), h.absolutePos(POS), null);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(b.asItem()), "self drop " + b);
        }
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void uf6TankIsOnlyAModel(GameTestHelper h) {
        BlockState s = ReactorLeftRegistration.TANK.get().defaultBlockState().setValue(Uf6TankBlock.FACING, Direction.WEST);
        h.setBlock(POS, s);
        h.assertTrue(h.getBlockEntity(POS) instanceof Uf6TankBlock.Tank tank && !tank.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent()
                && !tank.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent(), "empty tank entity");
        h.assertTrue(s.isCollisionShapeFullBlock(h.getLevel(), h.absolutePos(POS)) && Block.getDrops(s, h.getLevel(), h.absolutePos(POS), h.getBlockEntity(POS)).isEmpty(), "collision and loot");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void loaderFiltersTraitsByFace(GameTestHelper h) {
        RbmkLoaderBlock loader = ReactorLeftRegistration.LOADER.get();
        for (Direction side : Direction.values()) {
            h.assertTrue(loader.canConnect(HbmFluids.WATER, side) == (side == Direction.UP), "water " + side);
            h.assertTrue(loader.canConnect(HbmFluids.STEAM, side) == (side != Direction.UP), "steam " + side);
            h.assertTrue(loader.canConnect(HbmFluids.PERFLUOROMETHYL, side), "perfluoromethyl " + side);
            h.assertTrue(!loader.canConnect(HbmFluids.SPENTSTEAM, side), "spent steam " + side);
        }
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void loaderResolvesBothColumnHeightsAndSteamDuct(GameTestHelper h) {
        RbmkLoaderBlock loader = ReactorLeftRegistration.LOADER.get();
        h.setBlock(POS, loader);
        h.setBlock(POS.above(2), RbmkAuxRegistration.RBMK_BOILER.get());
        h.assertTrue(loader.resolve(h.getLevel(), h.absolutePos(POS), HbmFluids.STEAM, Direction.WEST) == h.getBlockEntity(POS.above(2)), "classic loader");
        h.setBlock(POS.above(), loader);
        h.assertTrue(loader.resolve(h.getLevel(), h.absolutePos(POS.above()), HbmFluids.STEAM, Direction.WEST) == null, "classic precedence");
        h.destroyBlock(POS.above());
        h.setBlock(POS.west(), FluidRegistration.FLUID_DUCT.get());
        FluidDuctEntity duct = (FluidDuctEntity) h.getBlockEntity(POS.west());
        duct.setFluidType(HbmFluids.STEAM);
        duct.tick(h.getLevel());
        FluidNodespace.tick(h.getLevel());
        h.assertTrue(duct.getNode().net.providerCount() == 1, "steam duct did not subscribe boiler");
        h.destroyBlock(POS);
        h.setBlock(POS.above(), loader);
        h.assertTrue(loader.resolve(h.getLevel(), h.absolutePos(POS.above()), HbmFluids.STEAM, Direction.DOWN) == h.getBlockEntity(POS.above(2)), "close loader");
        h.succeed();
    }

    private static RtgFurnaceEntity furnace(GameTestHelper h) {
        h.setBlock(POS, ReactorLeftRegistration.FURNACE.get().defaultBlockState().setValue(RtgFurnaceBlock.FACING, Direction.EAST));
        RtgFurnaceEntity f = (RtgFurnaceEntity) h.getBlockEntity(POS);
        f.setItem(0, new ItemStack(Items.SAND, 2));
        f.setItem(1, new ItemStack(SlopperRadiolysisRegistration.RTG_PELLETS.get(Pellet.GOLD).get()));
        return f;
    }

    private static void tick(RtgFurnaceEntity f) { RtgFurnaceEntity.serverTick(f.getLevel(), f.getBlockPos(), f.getBlockState(), f); }

    @GameTest(template = "zirnox_layout")
    public static void rtgHeatProgressAndContinuousLight(GameTestHelper h) {
        RtgFurnaceEntity f = furnace(h);
        for (int i = 0; i < 4; i++) tick(f);
        h.assertTrue(f.get(0) == 800 && f.getBlockState().getLightEmission() == 15 && f.getItem(4).isEmpty(), "gold pellet 200/t");
        tick(f);
        h.assertTrue(f.get(0) == 0 && f.getItem(4).is(Items.GLASS) && f.getBlockState().getValue(RtgFurnaceBlock.LIT), "continuous batch");
        f.setItem(2, new ItemStack(SlopperRadiolysisRegistration.RTG_PELLETS.get(Pellet.LEAD).get()));
        f.setItem(3, new ItemStack(SlopperRadiolysisRegistration.RTG_PELLETS.get(Pellet.PLUTONIUM).get()));
        tick(f);
        h.assertTrue(f.get(0) == 810, "sum of three pellets");
        tick(f);
        h.assertTrue(f.get(0) == 0 && f.getItem(4).getCount() == 2 && f.getItem(0).isEmpty() && f.getBlockState().getLightEmission() == 0
                && f.getBlockState().getValue(RtgFurnaceBlock.FACING) == Direction.EAST && h.getBlockEntity(POS) == f, "finish, discard excess and preserve entity");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void blockedRtgResetsAndDecays(GameTestHelper h) {
        RtgFurnaceEntity f = furnace(h);
        tick(f);
        f.setItem(4, new ItemStack(Items.GLASS, 64));
        f.getItem(1).getOrCreateTag().putLong(RtgPelletItem.TAG_DEPLETION, 1);
        tick(f);
        h.assertTrue(f.get(0) == 0 && f.getItem(1).getTag().getLong(RtgPelletItem.TAG_DEPLETION) == 0, "blocked progress or decay");
        tick(f);
        h.assertTrue(f.getItem(1).is(SlopperRadiolysisRegistration.PELLET_RTG_DEPLETED.get()) && f.getItem(0).getCount() == 2, "decay product");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void rtgMenuSidesAndNbt(GameTestHelper h) {
        RtgFurnaceEntity f = furnace(h);
        f.setName("Pellets");
        tick(f);
        CompoundTag tag = f.saveWithoutMetadata();
        f.clearContent();
        f.load(tag);
        h.assertTrue(f.get(0) == 200 && tag.getShort("cookTime") == 200 && f.getDisplayName().getString().equals("Pellets"), "save keys");
        h.assertTrue(Arrays.equals(f.getSlotsForFace(Direction.UP), new int[]{0}) && Arrays.equals(f.getSlotsForFace(Direction.WEST), new int[]{1, 2, 3})
                && Arrays.equals(f.getSlotsForFace(Direction.DOWN), new int[]{4}), "sided slots");
        Player player = h.makeMockPlayer();
        RtgFurnaceMenu menu = (RtgFurnaceMenu) f.createMenu(1, player.getInventory(), player);
        h.assertTrue(menu.slots.size() == 41 && menu.powered() && menu.scaledProgress() == 4 && !menu.getSlot(4).mayPlace(new ItemStack(Items.SAND)), "menu");
        h.assertTrue(Block.getDrops(f.getBlockState(), h.getLevel(), f.getBlockPos(), f).isEmpty(), "no furnace item");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void wreckRadiationFireAndShielding(GameTestHelper h) {
        h.setBlock(POS, ReactorLeftRegistration.WRECK.get());
        DestroyedZirnoxEntity wreck = (DestroyedZirnoxEntity) h.getBlockEntity(POS);
        h.assertTrue(wreck.dose(new Vec3(2, 0, 0)) == 125000F, "burning inverse square");
        h.setBlock(POS.east(), ReactorLeftRegistration.HEATER.get());
        h.assertTrue(wreck.dose(new Vec3(2, 0, 0)) == 12500F, "resistance attenuation");
        CompoundTag tag = wreck.saveWithoutMetadata();
        wreck.extinguish();
        h.assertTrue(wreck.dose(new Vec3(2, 0, 0)) == 1875F && !wreck.saveWithoutMetadata().getBoolean("onFire"), "cold dose");
        wreck.load(tag);
        h.assertTrue(wreck.dose(new Vec3(1, 0, 0)) == 500000F, "burning reload");
        h.destroyBlock(POS);
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void wreckFootprintSalvageAndDismantling(GameTestHelper h) {
        BlockPos core = h.absolutePos(POS);
        DestroyedZirnoxBlock block = ReactorLeftRegistration.WRECK.get();
        block.build(h.getLevel(), core, Direction.SOUTH);
        for (BlockPos p : BlockPos.betweenClosed(core.offset(-2, 0, -2), core.offset(2, 1, 2)))
            h.assertTrue(h.getLevel().getBlockState(p).is(block) && (h.getLevel().getBlockEntity(p) != null) == p.equals(core), "wreck cell " + p);
        List<ItemStack> drops = Block.getDrops(h.getLevel().getBlockState(core), h.getLevel(), core, h.getLevel().getBlockEntity(core));
        String[] ids = {"concrete_smooth", "pipes_steel", "steel_grate", "debris_metal", "debris_graphite", "fallout"};
        int[] counts = {6, 4, 2, 6, 2, 4};
        h.assertTrue(drops.size() == 6, "salvage " + drops);
        for (int i = 0; i < ids.length; i++) h.assertTrue(drops.get(i).getCount() == counts[i]
                && drops.get(i).is(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", ids[i]))), ids[i]);
        h.destroyBlock(POS.east().above());
        for (BlockPos p : BlockPos.betweenClosed(core.offset(-2, 0, -2), core.offset(2, 1, 2)))
            h.assertTrue(h.getLevel().isEmptyBlock(p), "orphan " + p);
        h.succeed();
    }
}
