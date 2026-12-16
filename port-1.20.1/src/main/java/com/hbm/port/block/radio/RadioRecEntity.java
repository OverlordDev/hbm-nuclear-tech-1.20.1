package com.hbm.port.block.radio;

import com.hbm.port.api.rtty.RTTYSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code com.hbm.tileentity.machine.TileEntityRadioRec}. */
public class RadioRecEntity extends BlockEntity implements MenuProvider {
    public String channel = "";
    public boolean isOn = false;

    RadioRecEntity(BlockPos pos, BlockState state) {
        super(RadioRegistration.RADIOREC_ENTITY.get(), pos, state);
    }

    void tick() {
        if (level == null || level.isClientSide) return;
        RTTYSystem.serverTick(level);
        if (isOn && !channel.isEmpty()) {
            RTTYSystem.Channel chan = RadioBus.listen(level, channel);
            if (chan != null && chan.signal != null && chan.timeStamp == level.getGameTime()) {
                for (RadioNotes.Beat beat : RadioNotes.translate(chan.signal.toString())) {
                    float pitch = RadioNotes.pitch(beat.note(), beat.octave());
                    level.playSound(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                            worldPosition.getZ() + 0.5, RadioNotes.sound(beat.instrument()), SoundSource.RECORDS, 3.0F, pitch);
                }
            }
        }
    }

    void applyControl(CompoundTag data) {
        if (data.contains("channel")) channel = data.getString("channel");
        if (data.contains("isOn")) isOn = data.getBoolean("isOn");
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("channel", channel);
        tag.putBoolean("isOn", isOn);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        channel = tag.getString("channel");
        isOn = tag.getBoolean("isOn");
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public Component getDisplayName() { return Component.translatable("container.radiorec"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new RadioRecMenu(id, inv, this);
    }
}
