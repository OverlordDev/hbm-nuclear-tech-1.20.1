package com.hbm.port.item.tools6;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFillableItem;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.item.kits.JetpackItem;
import com.hbm.port.item.kits.JetpackPartType;
import com.hbm.port.item.kits.ModularJetpackItem;
import com.hbm.port.material.armor.FueledArmorItem;
import com.hbm.port.material.tool.special.BlowtorchItem;
import com.hbm.port.material.tool.special.ChainsawItem;
import com.hbm.port.weapon.sedna2.ItemGunChemthrower;
import com.hbm.port.weapon.sedna2.ItemGunDrill;
import com.hbm.port.weapon.sedna2.Weapons1Registration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Every original {@code IFillableItem} is filled by a machine's tank in its fluid slot, and never gives its fuel back. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FillableItemSlotGameTests {
    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    /** Puts the stack in slot 0, runs the tank's fill step and returns how much the tank lost; the stack is slots[0]. */
    private static int pour(ItemStack stack, HbmFluid type, int amount, List<ItemStack> slots) {
        slots.clear();
        slots.add(stack);
        slots.add(ItemStack.EMPTY);
        HbmFluidTank tank = new HbmFluidTank(type, 64_000);
        tank.setFill(amount);
        FluidContainerSlots.fillFrom(tank, slots, 0, 1);
        return amount - tank.getFill();
    }

    @GameTest(template = "empty")
    public static void fixedFuelItemsTakeTheirFuelAndKeepIt(GameTestHelper h) {
        List<ItemStack> slots = new ArrayList<>();
        // Jetpack: kerosene only; the amount goes in micro-buckets.
        ItemStack fly = new ItemStack(item("jetpack_fly"));
        ((JetpackItem) fly.getItem()).setFuel(fly, 0);
        if (pour(fly, HbmFluids.DIESEL, 500, slots) != 0) { h.fail("A kerosene jetpack takes no diesel"); return; }
        if (pour(fly, HbmFluids.KEROSENE, 500, slots) != 500 || ((JetpackItem) fly.getItem()).getFuel(fly) != 500) {
            h.fail("The jetpack takes 500 mB of kerosene: " + ((JetpackItem) fly.getItem()).getFuel(fly)); return;
        }
        HbmFluidTank back = new HbmFluidTank(HbmFluids.KEROSENE, 64_000);
        List<ItemStack> inSlot = new ArrayList<>(List.of(fly, ItemStack.EMPTY));
        if (FluidContainerSlots.drainInto(back, inSlot, 0, 1) || back.getFill() != 0) { h.fail("A jetpack never gives its fuel back"); return; }

        // Modular jetpack: needs a tank part first.
        ItemStack modular = new ItemStack(item("jetpack_modular"));
        if (pour(modular, HbmFluids.KEROSENE, 500, slots) != 0) { h.fail("A modular jetpack without a tank takes nothing"); return; }
        ModularJetpackItem.togglePart(modular, JetpackPartType.TANK_KEROSENE, true);
        if (pour(modular, HbmFluids.KEROSENE, 500, slots) != 500) { h.fail("A modular jetpack with a kerosene tank fills"); return; }

        // Blowtorch: gas; the acetylene torch takes unsaturates and oxygen.
        BlowtorchItem torchItem = (BlowtorchItem) item("blowtorch");
        ItemStack torch = torchItem.getEmptyTool();
        if (pour(torch, HbmFluids.OXYGEN, 100, slots) != 0 || pour(torch, HbmFluids.GAS, 500, slots) != 50 || torchItem.getFill(torch, HbmFluids.GAS) != 50) {
            h.fail("The blowtorch takes 50 mB of gas per step"); return;
        }
        BlowtorchItem acetylene = (BlowtorchItem) item("acetylene_torch");
        ItemStack lit = acetylene.getEmptyTool();
        if (pour(lit, HbmFluids.OXYGEN, 500, slots) != 50 || pour(lit, HbmFluids.GAS, 500, slots) != 0) { h.fail("The acetylene torch takes oxygen, not gas"); return; }

        // Chainsaw: diesel or kerosene.
        ChainsawItem saw = (ChainsawItem) item("chainsaw");
        ItemStack sawStack = saw.getEmptyTool();
        if (pour(sawStack, HbmFluids.GAS, 500, slots) != 0 || pour(sawStack, HbmFluids.DIESEL, 5_000, slots) <= 0) { h.fail("The chainsaw takes diesel, not gas"); return; }

        // Fueled armor: diesel suit takes diesel, the steam suit steam.
        FueledArmorItem dieselPlate = (FueledArmorItem) item("dieselsuit_plate");
        ItemStack plate = new ItemStack(dieselPlate);
        dieselPlate.setFuel(plate, 0);
        if (pour(plate, HbmFluids.STEAM, 500, slots) != 0 || pour(plate, HbmFluids.DIESEL, 5_000, slots) <= 0 || dieselPlate.getFuel(plate) <= 0) {
            h.fail("The diesel suit takes diesel and not steam"); return;
        }
        FueledArmorItem steamPlate = (FueledArmorItem) item("steamsuit_plate");
        ItemStack steam = new ItemStack(steamPlate);
        steamPlate.setFuel(steam, 0);
        if (pour(steam, HbmFluids.DIESEL, 500, slots) != 0 || pour(steam, HbmFluids.STEAM, 5_000, slots) <= 0) { h.fail("The steam suit takes steam"); return; }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void gunsAreFilledAndTheChemthrowerGivesItBack(GameTestHelper h) {
        List<ItemStack> slots = new ArrayList<>();
        ItemGunChemthrower thrower = (ItemGunChemthrower) Weapons1Registration.GUN_CHEMTHROWER.get();
        ItemStack gun = new ItemStack(thrower);
        if (!(thrower instanceof IFillableItem)) { h.fail("The chemthrower is fillable"); return; }
        if (pour(gun, HbmFluids.DIESEL, 300, slots) != 50 || thrower.getFill(gun) != 50 || thrower.getFluidType(gun) != HbmFluids.DIESEL) {
            h.fail("The chemthrower takes 50 mB per step and remembers the fluid"); return;
        }
        if (pour(gun, HbmFluids.WATER, 300, slots) != 0) { h.fail("A loaded chemthrower refuses another fluid"); return; }
        HbmFluidTank tank = new HbmFluidTank(HbmFluids.DIESEL, 64_000);
        List<ItemStack> inSlot = new ArrayList<>(List.of(gun, ItemStack.EMPTY));
        if (!FluidContainerSlots.drainInto(tank, inSlot, 0, 1) || tank.getFill() != 50 || thrower.getFill(gun) != 0) {
            h.fail("The chemthrower empties 50 mB back into the tank"); return;
        }
        ItemGunDrill drillItem = (ItemGunDrill) Weapons1Registration.GUN_DRILL.get();
        ItemStack drill = new ItemStack(drillItem);
        if (!(drillItem instanceof IFillableItem)) { h.fail("The drill is fillable"); return; }
        if (pour(drill, HbmFluids.WATER, 300, slots) != 0) { h.fail("The drill takes no water"); return; }
        int taken = pour(drill, HbmFluids.DIESEL, 300, slots);
        if (taken != 0 && drillItem.getFill(drill) != taken) { h.fail("The drill's engine got what the tank lost"); return; }
        h.succeed();
    }
}
