package com.hbm.port.machine.satellite;

import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;

/**
 * Client-to-server satellite terminal command for a {@link SatDockEntity}: the packet form of the
 * original SatLink RoR {@code tx} function ({@code sat.onCommand(world, cmd)} plus a dirty mark).
 * The server never trusts the client position or frequency: it resolves the dock block entity at
 * the sent position, requires the player to be within 16 blocks, and forwards the tokenized
 * command to the satellite linked by the dock's chip through
 * {@link SatDockEntity#sendCommand(String...)}. This covers every satellite type with a command
 * handler (targets, ASAT fire, detector survey, science, ...) including the scanner and miner
 * types, whose state the dock tick already drives.
 */
public final class SatelliteTerminalMessage {
    /** Longest accepted terminal command; the original RoR payloads are short command strings. */
    public static final int MAX_COMMAND_LENGTH = 256;
    /** Original terminal interaction range: the player must stand at the dock. */
    public static final double MAX_DISTANCE_SQR = 16D * 16D;

    private final BlockPos pos;
    private final String command;

    public SatelliteTerminalMessage(BlockPos pos, String command) {
        this.pos = pos;
        this.command = command == null ? "" : command;
    }

    public SatelliteTerminalMessage(FriendlyByteBuf buffer) {
        this.pos = buffer.readBlockPos();
        this.command = buffer.readUtf(MAX_COMMAND_LENGTH);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeUtf(this.command, MAX_COMMAND_LENGTH);
    }

    public BlockPos pos() { return this.pos; }
    public String command() { return this.command; }

    public static void handle(SatelliteTerminalMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player == null) return;
        context.enqueueWork(() -> handleOnServer(player.level(), player, message.pos, message.command));
        context.setPacketHandled(true);
    }

    /**
     * Server-side validation and dispatch, shared with the GameTests. Returns false without any
     * effect on the client side, for a missing/not-a-dock block entity, an out-of-range or null
     * player, an empty/overlong command, or a dock with no linked satellite.
     */
    public static boolean handleOnServer(@Nullable Level level, @Nullable Player player, @Nullable BlockPos pos,
            @Nullable String command) {
        if (level == null || level.isClientSide || player == null || pos == null || command == null) return false;
        String trimmed = command.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_COMMAND_LENGTH) return false;
        if (!(level.getBlockEntity(pos) instanceof SatDockEntity dock)) return false;
        double dx = player.getX() - (pos.getX() + 0.5D);
        double dy = player.getY() - (pos.getY() + 0.5D);
        double dz = player.getZ() - (pos.getZ() + 0.5D);
        if (dx * dx + dy * dy + dz * dz > MAX_DISTANCE_SQR) return false;
        if (dock.linkedSatellite() == null) return false;
        return dock.sendCommand(trimmed.split("\\s+"));
    }
}
