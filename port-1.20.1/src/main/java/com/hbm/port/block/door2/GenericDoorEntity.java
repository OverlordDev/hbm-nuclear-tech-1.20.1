package com.hbm.port.block.door2;

import com.hbm.port.machine.keyforgemisc.ItemKeyPin;
import com.hbm.port.sound.HbmSounds;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

public final class GenericDoorEntity extends BlockEntity {
    static final byte CLOSED = 0, OPEN = 1, CLOSING = 2, OPENING = 3;
    final DoorType type;
    private final Set<BlockPos> powered = new HashSet<>();
    private boolean falling, locked;
    private int lock;
    private double lockMod = .1;
    private boolean cheesable = true;
    boolean removing;
    byte state;
    private byte audioState;
    int ticks, skin;

    GenericDoorEntity(BlockPos pos, BlockState block) {
        super(Door2Registration.ENTITY.get(), pos, block);
        type = ((GenericDoorBlock) block.getBlock()).type;
    }

    public void setPins(int pins) { lock = pins; setChanged(); }
    public int getPins() { return lock; }
    public double getMod() { return lockMod; }
    public void setMod(double mod) { lockMod = mod; setChanged(); }
    public void lock() { locked = true; setChanged(); }
    public void unlock() { locked = false; setChanged(); }
    public boolean isLocked() { return locked; }
    public boolean remoteToggle() { return type.offset > 0 && tryToggle(null); }

    public boolean tryToggle(Player player) {
        if (state != CLOSED && state != OPEN) return false;
        if (state == CLOSED && !powered.isEmpty()) return false;
        if (locked) {
            if (player == null) return false;
            ItemStack key = player.getMainHandItem();
            if (!(key.getItem() instanceof ItemKeyPin && ItemKeyPin.getPins(key) == lock)
                    && !"hbm:key_red".equals(String.valueOf(ForgeRegistries.ITEMS.getKey(key.getItem())))) return true;
            HbmSounds.playAt(player, "block.lockOpen", 1, 1);
        }
        return toggle();
    }

    public boolean tryToggle(int code) { return (!locked || code == lock) && toggle(); }

    private boolean toggle() {
        if (state != CLOSED && state != OPEN) return false;
        state = state == CLOSED ? OPENING : CLOSING;
        setOpen(0, true);
        sync();
        return true;
    }

    void cycleSkin() {
        skin = (skin + 1) % type.skins.length;
        sync();
    }

    void checkPower() {
        for (int i = 0; i < type.cells.size(); i++) {
            BlockPos p = position(i);
            power(p, level.hasNeighborSignal(p));
        }
    }

    void power(BlockPos p, boolean high) {
        if (high ? powered.add(p.immutable()) : powered.remove(p)) {
            falling = powered.isEmpty();
            setChanged();
        }
    }

    private BlockPos position(int index) {
        Direction facing = getBlockState().getValue(GenericDoorBlock.FACING);
        return worldPosition.offset(type.delta(index, facing));
    }

    private void setOpen(int index, boolean open) {
        BlockPos pos = position(index);
        BlockState block = level.getBlockState(pos);
        if (block.is(getBlockState().getBlock()) && block.getValue(((GenericDoorBlock) block.getBlock()).part()) == index
                && block.getValue(GenericDoorBlock.OPEN) != open) {
            level.setBlock(pos, block.setValue(GenericDoorBlock.OPEN, open), Block.UPDATE_ALL);
        }
    }

    void tick() {
        if (removing) return;
        if (level.isClientSide && audioState != state) {
            DoorRenderer.sound(this, audioState);
            audioState = state;
        }
        boolean opening = state == OPENING;
        if (opening || state == CLOSING) {
            if (!level.isClientSide && type == DoorType.VAULT_DOOR) {
                boolean scrape = ticks == (opening ? 0 : 30);
                if (scrape || ticks >= 45 && ticks <= 115 && ticks % 10 == 5) {
                    level.playSound(null, worldPosition, HbmSounds.get(scrape ? "block.vaultScrapeNew" : "block.vaultThudNew"),
                            net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
                }
            }
            ticks = Math.max(0, Math.min(type.ticks, ticks + (opening ? 1 : -1)));
            if (level.isClientSide) return;
            float progress = type.offset == 0 ? (float) ticks / type.ticks : ticks == 20 ? Float.NaN : ticks < 20 ? 0 : 1;
            if (type == DoorType.WATER_DOOR) progress = net.minecraft.util.Mth.clamp((ticks - 35) / 5F, 0, 1);
            for (int i = 1; i < type.cells.size(); i++) {
                float threshold = type.threshold(type.cells.get(i));
                if (threshold < 0 || (opening ? threshold > progress : threshold < progress)) continue;
                setOpen(i, opening);
            }
            setChanged();
            if (opening ? ticks == type.ticks : ticks == 0) {
                state = opening ? OPEN : CLOSED;
                setOpen(0, opening);
                sync();
            }
        }
        if (level.isClientSide) return;
        if ((falling && state == OPEN) || (!powered.isEmpty() && state == CLOSED)) tryToggle(-1);
        if (falling) {
            falling = false;
            setChanged();
        }
    }

    private void sync() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override public AABB getRenderBoundingBox() { return INFINITE_EXTENT_AABB; }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putByte("state", state);
        tag.putInt("openTicks", ticks);
        tag.putByte("skin", (byte) skin);
        return tag;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.merge(getUpdateTag());
        tag.putBoolean("isLocked", locked);
        tag.putInt("lock", lock);
        tag.putDouble("lockMod", lockMod);
        tag.putBoolean("cheesable", cheesable);
        tag.putInt("redstoned", falling ? -1 : powered.size());
        tag.putLongArray("activatedBlocks", powered.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        state = tag.getByte("state");
        ticks = tag.getInt("openTicks");
        skin = Math.floorMod(tag.getByte("skin"), Math.max(1, type.skins.length));
        locked = tag.getBoolean("isLocked");
        lock = tag.getInt("lock");
        lockMod = tag.contains("lockMod") ? tag.getDouble("lockMod") : .1;
        cheesable = !tag.contains("cheesable") || tag.getBoolean("cheesable");
        falling = tag.getInt("redstoned") == -1;
        powered.clear();
        for (long pos : tag.getLongArray("activatedBlocks")) powered.add(BlockPos.of(pos));
    }
}
