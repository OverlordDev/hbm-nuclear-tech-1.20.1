package com.hbm.port.machine.bedrock;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of one flattened variant of {@code ModItems.bedrock_ore_fragment} ({@code ItemAutogen}
 * with the {@code FRAGMENT} shape, metadata = material id). The variant is the material itself,
 * so each material is its own item; the display name keeps the original two-part form
 * {@code item.bedrock_ore_fragment.name} formatted with the material name.
 */
public class BedrockFragmentItem extends Item {
    public final BedrockMaterial material;

    public BedrockFragmentItem(Properties properties, BedrockMaterial material) {
        super(properties);
        this.material = material;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.bedrock_ore_fragment.name",
                Component.translatable(this.material.translationKey()));
    }
}
