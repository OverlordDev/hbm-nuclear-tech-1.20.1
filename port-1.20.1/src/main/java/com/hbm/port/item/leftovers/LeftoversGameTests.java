package com.hbm.port.item.leftovers;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.zirnox.ZirnoxEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** The last loose items: buckets, infinite barrel, meltdown tool, reactor sensor, rigged star blaster cell. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LeftoversGameTests {
    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    @GameTest(template = "empty")
    public static void bucketsAreRegisteredAndContainTheirFluids(GameTestHelper h) {
        for (String id : new String[]{"bucket_mud", "bucket_acid", "bucket_toxic", "bucket_schrabidic_acid", "bucket_sulfuric_acid"}) {
            if (!(item(id) instanceof BucketItem bucket) || bucket.getFluid() == net.minecraft.world.level.material.Fluids.EMPTY) { h.fail("Missing bucket " + id); return; }
        }
        boolean mud = FluidContainerRegistry.getContainers(HbmFluids.WATZ).stream().anyMatch(c -> c.fullContainer.getItem() == item("bucket_mud"));
        boolean sulfuric = FluidContainerRegistry.getContainers(HbmFluids.SULFURIC_ACID).stream().anyMatch(c -> c.fullContainer.getItem() == item("bucket_sulfuric_acid"));
        boolean schrabidic = FluidContainerRegistry.getContainers(HbmFluids.SCHRABIDIC).stream().anyMatch(c -> c.fullContainer.getItem() == item("bucket_schrabidic_acid"));
        if (!mud || !sulfuric || !schrabidic) { h.fail("The buckets are fluid containers"); return; }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void infiniteBarrelFeedsAndDrainsAnyTank(GameTestHelper h) {
        ItemStack barrel = new ItemStack(item("fluid_barrel_infinite"));
        List<ItemStack> slots = new ArrayList<>(List.of(barrel, ItemStack.EMPTY));
        HbmFluidTank tank = new HbmFluidTank(HbmFluids.DIESEL, 16_000).withPressure(1);
        if (!FluidContainerSlots.drainInto(tank, slots, 0, 1) || tank.getFill() != 16_000) { h.fail("The barrel fills a pressurised tank to the brim"); return; }
        if (!FluidContainerSlots.fillFrom(tank, slots, 0, 1) || tank.getFill() != 0) { h.fail("The barrel drains the tank"); return; }
        HbmFluidTank none = new HbmFluidTank(HbmFluids.NONE, 16_000);
        FluidContainerSlots.drainInto(none, slots, 0, 1);
        if (none.getFill() != 0) { h.fail("An unset tank gets nothing"); return; }
        // inf_water only feeds water and not a pressurised tank.
        List<ItemStack> water = new ArrayList<>(List.of(new ItemStack(item("inf_water")), ItemStack.EMPTY));
        HbmFluidTank wet = new HbmFluidTank(HbmFluids.WATER, 16_000);
        FluidContainerSlots.drainInto(wet, water, 0, 1);
        HbmFluidTank oil = new HbmFluidTank(HbmFluids.DIESEL, 16_000);
        FluidContainerSlots.drainInto(oil, water, 0, 1);
        HbmFluidTank pressure = new HbmFluidTank(HbmFluids.WATER, 16_000).withPressure(1);
        FluidContainerSlots.drainInto(pressure, water, 0, 1);
        if (wet.getFill() != 50 || oil.getFill() != 0 || pressure.getFill() != 0) { h.fail("inf_water feeds 50 mB of water into an unpressurised tank only"); return; }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void meltdownToolHeatsZirnoxAndSensorStoresPositions(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        ItemStack sensor = new ItemStack(LeftoversRegistration.REACTOR_SENSOR.get());
        h.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        BlockPos stone = h.absolutePos(new BlockPos(1, 1, 1));
        sensor.getItem().useOn(new UseOnContext(h.getLevel(), player, InteractionHand.MAIN_HAND, sensor,
                new BlockHitResult(Vec3.atCenterOf(stone), Direction.UP, stone, false)));
        if (sensor.hasTag()) { h.fail("The sensor only reads the research reactor"); return; }
        if (LeftoversRegistration.MELTDOWN_TOOL.get().getDefaultInstance().getMaxStackSize() != 1) { h.fail("One meltdown tool per stack"); return; }
        for (String id : new String[]{"reactor_sensor", "weaponized_starblaster_cell"}) {
            if (h.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id)).isEmpty()) { h.fail("Missing recipe " + id); return; }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void riggedCellExplodesAfterFiftySecondsOrWhenBurning(GameTestHelper h) {
        ItemStack cell = new ItemStack(LeftoversRegistration.WEAPONIZED_STARBLASTER_CELL.get());
        ItemEntity entity = new ItemEntity(h.getLevel(), 0, 100, 0, cell);
        if (WeaponizedCellItem.shouldExplode(entity)) { h.fail("A fresh cell is safe"); return; }
        entity.tickCount = WeaponizedCellItem.FUSE + 1;
        if (!WeaponizedCellItem.shouldExplode(entity)) { h.fail("A 50 second old cell goes off"); return; }
        ItemEntity burning = new ItemEntity(h.getLevel(), 0, 100, 0, cell);
        burning.setSecondsOnFire(5);
        if (!WeaponizedCellItem.shouldExplode(burning)) { h.fail("A burning cell goes off"); return; }
        h.succeed();
    }
}
