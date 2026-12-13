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
 * Recipe selector channel of the plasma forge. The original GUI opened a recipe list and sent the
 * chosen name through {@code NBTControlPacket} to {@code TileEntityFusionPlasmaForge.receiveControl}
 * ({@code index 0}, {@code selection}); the port sends the same two values with the same
 * server-side permission distance as the stage 1 channel, but on a slice-local channel so the
 * stage 1 files stay untouched.
 */
public final class FusionForgeControlNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(HbmPort.MOD_ID, "fusion_forge_control"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();
    private static boolean registered;

    private FusionForgeControlNetwork() { }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(Select.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Select::encode)
                .decoder(Select::decode)
                .consumerMainThread(Select::handle)
                .add();
    }

    public static void setRecipe(BlockPos pos, String recipe) {
        CHANNEL.sendToServer(new Select(pos, recipe));
    }

    public static final class Select {
        private final BlockPos pos;
        private final String recipe;

        private Select(BlockPos pos, String recipe) {
            this.pos = pos;
            this.recipe = recipe;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(this.pos);
            buf.writeUtf(this.recipe, 64);
        }

        public static Select decode(FriendlyByteBuf buf) {
            return new Select(buf.readBlockPos(), buf.readUtf(64));
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player == null || !player.level().isLoaded(this.pos)) return;
                BlockEntity be = player.level().getBlockEntity(this.pos);
                if (!(be instanceof FusionPlasmaForgeEntity forge)) return;
                if (player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D)
                        >= FusionPlasmaForgeEntity.USE_RANGE * FusionPlasmaForgeEntity.USE_RANGE) return;
                if (FusionForgeRecipes.byName(this.recipe) == null) return;
                forge.setRecipe(this.recipe);
            });
            context.get().setPacketHandled(true);
        }
    }
}
