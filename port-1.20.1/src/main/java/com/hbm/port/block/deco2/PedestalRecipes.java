package com.hbm.port.block.deco2;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

final class PedestalRecipes {
    private static final int[][] OFFSETS = {{-2,-2}, {0,-3}, {2,-2}, {-3,0}, {0,0}, {3,0}, {-2,2}, {0,3}, {2,2}};
    private static final String[][] RECIPES = {
        {null, "plate_lead", null, "plate_gold", "gun_light_revolver", "plate_gold", null, "plate_lead", null, "gun_light_revolver_dani"},
        {"barbed_wire", "plate_weaponsteel", "barbed_wire", "plate_weaponsteel", "gun_maresleg", "plate_weaponsteel",
                "barbed_wire", "plate_weaponsteel", "barbed_wire", "gun_maresleg_broken"}
    };

    static void activate(Level level, BlockPos pos) {
        DisplayEntity[] ring = new DisplayEntity[9];
        for (int i = 0; i < 9; i++) {
            BlockPos p = pos.offset(OFFSETS[i][0], 0, OFFSETS[i][1]);
            if (level.getBlockEntity(p) instanceof DisplayEntity display && display.getBlockState().is(Deco2PropsRegistration.PEDESTAL.get())) {
                ring[i] = display;
            }
        }
        recipes: for (String[] recipe : RECIPES) {
            for (int i = 0; i < 9; i++) {
                ItemStack stack = ring[i] == null ? ItemStack.EMPTY : ring[i].item();
                if (recipe[i] == null) {
                    if (!stack.isEmpty()) continue recipes;
                } else if (stack.getCount() != 1 || !stack.is(ForgeRegistries.ITEMS.getValue(id(recipe[i])))) continue recipes;
            }
            for (int i = 0; i < 9; i++) {
                if (i != 4 && recipe[i] != null) ring[i].display(ItemStack.EMPTY);
            }
            ring[4].display(new ItemStack(ForgeRegistries.ITEMS.getValue(id(recipe[9]))));
            return;
        }
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm", path); }
}
