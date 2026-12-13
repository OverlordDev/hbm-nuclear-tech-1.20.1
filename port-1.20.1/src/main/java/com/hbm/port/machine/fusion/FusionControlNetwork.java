package com.hbm.port.machine.fusion;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Control channel of the fusion slice. 1.7.10 sent an {@code NBTControlPacket} to
 * {@code TileEntityFusionTorus.receiveControl} (recipe name) and
 * {@code TileEntityFusionKlystron.receiveControl} (output target); the port sends the same two
 * values with an action byte and server-side permission checks (32 blocks for the torus, 20 for
 * the klystron, the original {@code hasPermission} distances).
 */
public final class FusionControlNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "fusion_control"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private FusionControlNetwork() { }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(Control.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Control::encode)
                .decoder(Control::decode)
                .consumerMainThread(Control::handle)
                .add();
    }

    public static void setRecipe(BlockPos pos, String recipe) {
        CHANNEL.sendToServer(new Control(Control.RECIPE, pos, 0L, recipe));
    }

    public static void setOutput(BlockPos pos, long amount) {
        CHANNEL.sendToServer(new Control(Control.OUTPUT, pos, amount, ""));
    }

    public static final class Control {
        private static final byte RECIPE = 0;
        private static final byte OUTPUT = 1;

        private final byte action;
        private final BlockPos pos;
        private final long amount;
        private final String recipe;

        private Control(byte action, BlockPos pos, long amount, String recipe) {
            this.action = action;
            this.pos = pos;
            this.amount = amount;
            this.recipe = recipe;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeByte(this.action);
            buf.writeBlockPos(this.pos);
            buf.writeLong(this.amount);
            buf.writeUtf(this.recipe);
        }

        public static Control decode(FriendlyByteBuf buf) {
            byte action = buf.readByte();
            BlockPos pos = buf.readBlockPos();
            long amount = buf.readLong();
            String recipe = buf.readUtf(64);
            return new Control(action, pos, amount, recipe);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null || !player.level().isLoaded(this.pos)) return;
                BlockEntity be = player.level().getBlockEntity(this.pos);
                if (be instanceof FusionTorusEntity torus) {
                    if (player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) >= 32D * 32D) return;
                    if (this.action == RECIPE && FusionRecipes.byName(this.recipe) != null) torus.setRecipe(this.recipe);
                } else if (be instanceof FusionKlystronEntity klystron) {
                    if (player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) >= 20D * 20D) return;
                    if (this.action == OUTPUT) klystron.setOutputTarget(this.amount);
                }
            });
            context.get().setPacketHandled(true);
        }
    }
}
