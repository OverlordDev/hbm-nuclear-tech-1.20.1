package com.hbm.port.material.outgas;

import com.hbm.port.HbmPort;
import com.hbm.port.block.gases.GasesRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** The coal-dust half of the original {@code ModEventHandler.onBlockBreak}. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CoalDustEvents {
    private static final ResourceLocation LIGNITE = new ResourceLocation(HbmPort.MOD_ID, "ore_lignite");

    private CoalDustEvents() { }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer)
                || !(event.getLevel() instanceof ServerLevel level)) return;
        BlockState state = event.getState();
        if (!state.is(Blocks.COAL_ORE) && !state.is(Blocks.DEEPSLATE_COAL_ORE) && !state.is(Blocks.COAL_BLOCK)
                && !LIGNITE.equals(ForgeRegistries.BLOCKS.getKey(state.getBlock()))) return;

        // Check each of the six neighbours independently, before the mined block is removed.
        // The original also emits in creative mode and when using Silk Touch.
        for (Direction direction : Direction.values()) {
            BlockPos neighbour = event.getPos().relative(direction);
            if (level.random.nextInt(2) == 0 && level.getBlockState(neighbour).isAir()) {
                level.setBlockAndUpdate(neighbour, GasesRegistration.GAS_COAL.get().defaultBlockState());
            }
        }
    }
}
