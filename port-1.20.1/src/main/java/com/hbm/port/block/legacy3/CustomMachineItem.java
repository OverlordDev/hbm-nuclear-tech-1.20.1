package com.hbm.port.block.legacy3;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ItemCustomMachine}: subtype identity is carried by the {@code machineType} item tag. */
public class CustomMachineItem extends BlockItem {
    public CustomMachineItem(net.minecraft.world.level.block.Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("machineType")) {
            var config = Legacy3CustomMachines.get(stack.getTag().getString("machineType"));
            if (config != null) return Component.literal(config.localizedName);
        }
        return Component.literal("INVALID MACHINE CONTROLLER");
    }
}
