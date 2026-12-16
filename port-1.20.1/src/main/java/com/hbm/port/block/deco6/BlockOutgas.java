package com.hbm.port.block.deco6;

import com.hbm.port.HbmPort;
import com.hbm.port.block.gases.GasExposure;
import com.hbm.port.block.gases.GasProtection;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID)
public final class BlockOutgas extends Block {
    private static final ResourceLocation GAS = new ResourceLocation(HbmPort.MOD_ID, "gas_asbestos");

    BlockOutgas(boolean roof) {
        super((roof ? Properties.of().strength(5, 10) : Deco6Registration.stone(5, 1000)).randomTicks());
    }

    @SubscribeEvent public static void inventory(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        if (living.level().isClientSide || GasExposure.asbestosDisabled()) return;
        if (living instanceof Player player) {
            for (ItemStack stack : player.getInventory().items) expose(living, stack);
            expose(living, player.getOffhandItem());
        } else {
            for (ItemStack stack : living.getHandSlots()) expose(living, stack);
        }
        for (ItemStack stack : living.getArmorSlots()) expose(living, stack);
    }

    private static void expose(LivingEntity living, ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Deco6Registration.BRICK.get().asItem())) return;
        if (GasProtection.hasProtection(living, HazardClass.PARTICLE_FINE)) GasProtection.damageGasMaskFilter(living, 1);
        else GasExposure.incrementAsbestos(living, 1);
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        if (this == Deco6Registration.BRICK.get()) {
            lines.add(Component.literal("[").append(Component.translatable("trait.asbestos")).append("]").withStyle(ChatFormatting.WHITE));
        }
    }

    private static void emit(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.AIR)) return;
        Block gas = ForgeRegistries.BLOCKS.getValue(GAS);
        if (gas != null && gas != Blocks.AIR) level.setBlockAndUpdate(pos, gas.defaultBlockState());
    }

    // Legacy tickRate 5 never scheduled a loop. Random ticks delegate to tick.
    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        emit(level, pos.relative(Direction.getRandom(random)));
    }

    @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.getBlockState(pos.above()).is(Blocks.AIR)) return;
        if (!level.isClientSide) {
            if (level.random.nextInt(10) == 0) emit(level, pos.above());
        } else {
            for (int i = 0; i < 5; i++) {
                level.addParticle(ParticleTypes.MYCELIUM, pos.getX() + level.random.nextFloat(), pos.getY() + 1.1,
                        pos.getZ() + level.random.nextFloat(), 0, 0, 0);
            }
        }
    }

    @Override public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean xp) {
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) == 0) emit(level, pos);
    }
}
