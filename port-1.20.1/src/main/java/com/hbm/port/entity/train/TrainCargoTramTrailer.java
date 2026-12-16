package com.hbm.port.entity.train;

import com.hbm.port.block.rails.IRailNTM.TrackGauge;
import com.hbm.port.block.rails.RailVec3;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code TrainCargoTramTrailer}: the unpowered 45-slot trailer.
 * Right-click opens its inventory (unless the coupling tool just coupled it, in which
 * case the original returned false - kept here as PASS). Destruction discards it with
 * no drops, exactly like the original.
 */
public class TrainCargoTramTrailer extends EntityRailCarCargo implements MenuProvider {
    public TrainCargoTramTrailer(EntityType<? extends TrainCargoTramTrailer> type, Level level) {
        super(type, level);
    }

    public TrainCargoTramTrailer(Level level) {
        this(TrainRegistration.CARGO_TRAM_TRAILER.get(), level);
    }

    @Override public double getMaxRailSpeed() { return 1.0D; }
    @Override public TrackGauge getGauge() { return TrackGauge.STANDARD; }
    @Override public double getLengthSpan() { return 1.5D; }
    @Override public double getCollisionSpan() { return 2.5D; }
    @Override public int getContainerSize() { return 45; }

    @Override
    public String getInventoryName() {
        return hasCustomInventoryName() ? getEntityName() : "container.hbm.train_cargo_tram_trailer";
    }

    @Override public double getCouplingDist(TrainCoupling coupling) { return coupling != null ? 2.75D : 0.0D; }
    @Override public double getCurrentSpeed() { return 0.0D; }

    @Override
    public DummyConfig[] getDummies() {
        return new DummyConfig[] {
                new DummyConfig(2.0F, 1.0F, new RailVec3(0.0D, 0.0D, 1.5D)),
                new DummyConfig(2.0F, 1.0F, new RailVec3(0.0D, 0.0D, 0.0D)),
                new DummyConfig(2.0F, 1.0F, new RailVec3(0.0D, 0.0D, -1.5D))
        };
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isRemoved()) discard();
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (tryCouple(player, hand)) return InteractionResult.PASS;
        if (!level().isClientSide && player instanceof ServerPlayer server && server.connection != null) {
            NetworkHooks.openScreen(server, this, buf -> buf.writeVarInt(getId()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public Component getDisplayName() {
        return hasCustomInventoryName() ? Component.literal(getEntityName())
                : Component.translatable(getInventoryName());
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new TrainCargoTramTrailerMenu(id, inventory, this);
    }
}
