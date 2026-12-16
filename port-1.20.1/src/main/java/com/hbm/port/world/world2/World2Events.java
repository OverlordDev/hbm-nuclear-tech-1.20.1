package com.hbm.port.world.world2;

import com.hbm.port.HbmPort;
import com.hbm.port.config.MachineDynConfig;
import com.hbm.port.world.world2.dungeon.TimedGenerator;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus wiring of the world2 slice: the original {@code TimedGenerator.automaton(world, 100)}
 * call from {@code ModEventHandler}'s world-tick START phase, cleanup of the static queue on
 * server stop, and the {@code /hbmreload [machines]} command that re-reads
 * {@code config/hbmConfig/hbmMachines.json} through the original {@link MachineDynConfig}
 * protocol. The original had no reload command for the dynamic machine config (it was only read
 * at startup); the command is the port's runtime reload entry point for the brief.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class World2Events {
    private World2Events() { }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        if (event.level == null || event.level.isClientSide()) return;
        TimedGenerator.automaton(event.level);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TimedGenerator.clearAll();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal("hbmreload")
                .requires(source -> source.hasPermission(2))
                .executes(context -> reload(context.getSource(), true))
                .then(Commands.literal("machines")
                        .executes(context -> reload(context.getSource(), true)))
                .then(Commands.literal("config")
                        .executes(context -> reload(context.getSource(), false)));
        event.getDispatcher().register(command);
    }

    private static int reload(CommandSourceStack source, boolean machines) {
        if (machines) {
            MachineDynConfig.reload();
            source.sendSuccess(() -> Component.literal("Reloaded hbmMachines.json"), true);
        } else {
            source.sendSuccess(() -> Component.literal("No other runtime configs to reload; use /hbmreload machines"), false);
        }
        return 1;
    }
}
