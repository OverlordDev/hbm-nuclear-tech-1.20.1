package com.hbm.port.item.miscitems;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Port of {@code ItemModSensor} ({@code gas_tester}): extra-slot armor mod and inventory item
 * that every 20 server ticks scans a 7 x 3 x 7 grid (steps of 2) around the eye for HBM gas
 * blocks. Poison gases play {@code item.techBoop} at 2.0/1.5; the {@code weapon.follyAquired}
 * explosive warning is not present in the port sound catalog and is omitted (documented).
 */
public class SensorItem extends ArmorModItem {
    private static final String[] POISON_GASES = {
            "gas_asbestos", "gas_coal", "gas_radon", "gas_monoxide", "gas_radon_dense", "chlorine_gas"};
    private static final String[] EXPLOSIVE_GASES = {"gas_flammable", "gas_explosive"};

    public SensorItem() {
        super(ArmorModHandler.extra, true, true, true, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Beeps near hazardous gasses").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("Works in the inventory or when applied to armor")
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal(""));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (Detects gasses)")
                .withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (entity instanceof LivingEntity living) modUpdate(living, null);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", id));
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        Level level = entity.level();
        if (level.isClientSide || level.getGameTime() % 20L != 0L) return;
        int x = (int) Math.floor(entity.getX());
        int y = (int) Math.floor(entity.getEyeY());
        int z = (int) Math.floor(entity.getZ());
        Block[] poison = new Block[POISON_GASES.length];
        Block[] explosive = new Block[EXPLOSIVE_GASES.length];
        for (int i = 0; i < poison.length; i++) poison[i] = block(POISON_GASES[i]);
        for (int i = 0; i < explosive.length; i++) explosive[i] = block(EXPLOSIVE_GASES[i]);
        boolean hasPoison = false;
        boolean hasExplosive = false;
        for (int i = -3; i <= 3 && !hasExplosive; i++) {
            for (int j = -1; j <= 1 && !hasExplosive; j++) {
                for (int k = -3; k <= 3; k++) {
                    BlockPos pos = new BlockPos(x + i * 2, y + j * 2, z + k * 2);
                    for (Block b : poison) if (level.getBlockState(pos).is(b)) hasPoison = true;
                    for (Block b : explosive) if (level.getBlockState(pos).is(b)) { hasExplosive = true; break; }
                }
            }
        }
        if (hasExplosive) {
            // Original: hbm:weapon.follyAquired, absent from the port sounds.json catalog.
        } else if (hasPoison) {
            HbmSounds.play(level, entity.getX(), entity.getY(), entity.getZ(), "item.techBoop", 2F, 1.5F);
        }
    }
}
