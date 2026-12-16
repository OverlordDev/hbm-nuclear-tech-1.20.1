package com.hbm.port.entity.fx;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code EntityFallingBlockNT}: a falling block that removes its source block on its
 * first tick, lands on replaceable blocks that can support it, merges stored {@code tileNBT}
 * into the landing block entity, optionally hurts entities with the original anvil/cap rules,
 * and drops its block item on failed landing or after the original timeout. Metadata is carried
 * in {@code fallingMeta} and the legacy NBT {@code Tile}/{@code TileID}/{@code Data} keys; the
 * real state is synced through {@code BlockState} and {@code BlockState} NBT for exact 1.20.1
 * block fidelity.
 */
public class FallingBlockNtEntity extends Entity {
    private static final EntityDataAccessor<BlockState> DATA_STATE =
            SynchedEntityData.defineId(FallingBlockNtEntity.class, EntityDataSerializers.BLOCK_STATE);

    private BlockState blockState = Blocks.AIR.defaultBlockState();
    private int fallingMeta = -1;
    public int fallingTicks;
    public boolean canDrop;
    private boolean destroyOnLand;
    private boolean canHurtEntities;
    private int damageCap;
    private float damageAmount;
    public CompoundTag tileNBT;

    public FallingBlockNtEntity(EntityType<? extends FallingBlockNtEntity> type, Level level) {
        super(type, level);
        this.canDrop = true;
        this.damageCap = 40;
        this.damageAmount = 2F;
        this.blocksBuilding = true;
    }

    public FallingBlockNtEntity(Level level, double x, double y, double z, Block block, int meta) {
        this(FxEntityRegistration.FALLING_BLOCK_NT.get(), level);
        this.applyBlock(block.defaultBlockState(), meta);
        this.setPos(x, y, z);
        this.setDeltaMovement(0D, 0D, 0D);
        this.xOld = x;
        this.yOld = y;
        this.zOld = z;
    }

    private void applyBlock(BlockState state, int meta) {
        this.blockState = state;
        this.entityData.set(DATA_STATE, state);
        this.fallingMeta = meta;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_STATE, Blocks.AIR.defaultBlockState());
    }

    public Block getBlock() { return this.blockState.getBlock(); }
    public int getMeta() { return this.fallingMeta == -1 ? 0 : this.fallingMeta; }
    public BlockState getBlockForRender() { return this.blockState; }
    public BlockState getBlockState() { return this.blockState; }
    public void setHurtEntities(boolean hurt) { this.canHurtEntities = hurt; }

    @Override
    public boolean canBeCollidedWith() { return !this.isRemoved(); }
    @Override public boolean isPickable() { return !this.isRemoved(); }

    @Override
    public void tick() {
        super.tick();
        if (this.blockState.isAir()) {
            this.discard();
            return;
        }
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        this.fallingTicks++;
        this.setDeltaMovement(this.getDeltaMovement().subtract(0D, 0.04D, 0D));
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.98D, 0.98D, 0.98D));

        if (this.level().isClientSide) return;

        BlockPos pos = this.blockPosition();
        int meta = this.getMeta();
        if (this.fallingTicks == 1) {
            if (!this.level().getBlockState(pos).is(this.getBlock())) {
                this.discard();
                return;
            }
            this.level().removeBlock(pos, false);
        }

        if (this.onGround()) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.7D, -0.5D, 0.7D));
            if (!this.level().getBlockState(pos).is(Blocks.MOVING_PISTON)) {
                this.discard();
                if (!this.destroyOnLand && this.replacementCheck(pos) && this.level().setBlock(pos, this.blockState, 3)) {
                    if (this.tileNBT != null && this.getBlock() instanceof EntityBlock) {
                        BlockEntity be = this.level().getBlockEntity(pos);
                        if (be != null) {
                            CompoundTag merged = be.saveWithoutMetadata();
                            for (String key : this.tileNBT.getAllKeys()) {
                                if (!key.equals("x") && !key.equals("y") && !key.equals("z") && !key.equals("id")) {
                                    merged.put(key, this.tileNBT.get(key).copy());
                                }
                            }
                            be.load(merged);
                            be.setChanged();
                        }
                    }
                } else if (this.canDrop && !this.destroyOnLand) {
                    this.dropBlockItem();
                }
            }
        } else if ((this.fallingTicks > 100 && (pos.getY() < 1 || pos.getY() > 256)) || this.fallingTicks > 600) {
            if (this.canDrop) this.dropBlockItem();
            this.discard();
        }
    }

    public boolean replacementCheck(BlockPos pos) {
        return this.level().getBlockState(pos).canBeReplaced() && this.blockState.canSurvive(this.level(), pos);
    }

    private void dropBlockItem() {
        Block block = this.getBlock();
        if (block == Blocks.AIR) return;
        Item item = block.asItem();
        if (item == Items.AIR) return;
        ItemEntity drop = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), new ItemStack(item));
        drop.setDefaultPickUpDelay();
        this.level().addFreshEntity(drop);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        if (this.canHurtEntities) {
            int fall = Mth.ceil(fallDistance - 1F);
            if (fall > 0) {
                boolean isAnvil = this.getBlock() == Blocks.ANVIL;
                DamageSource damage = isAnvil ? this.level().damageSources().anvil(this)
                        : this.level().damageSources().fallingBlock(this);
                for (Entity entity : this.level().getEntities(this, this.getBoundingBox())) {
                    entity.hurt(damage, Math.min(Mth.floor(fall * this.damageAmount), this.damageCap));
                }
                if (isAnvil && this.random.nextFloat() < 0.05F + fall * 0.05F) {
                    int j = this.getMeta() >> 2;
                    int k = this.getMeta() & 3;
                    j++;
                    if (j > 2) {
                        this.destroyOnLand = true;
                    } else {
                        this.fallingMeta = k | j << 2;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        int id = BuiltInRegistries.BLOCK.getId(this.getBlock());
        tag.putByte("Tile", (byte) id);
        tag.putInt("TileID", id);
        tag.putByte("Data", (byte) this.fallingMeta);
        tag.putByte("Time", (byte) this.fallingTicks);
        tag.putBoolean("DropItem", this.canDrop);
        tag.putBoolean("HurtEntities", this.canHurtEntities);
        tag.putFloat("FallHurtAmount", this.damageAmount);
        tag.putInt("FallHurtMax", this.damageCap);
        tag.put("BlockState", NbtUtils.writeBlockState(this.blockState));
        if (this.tileNBT != null) tag.put("TileEntityData", this.tileNBT.copy());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        BlockState state;
        if (tag.contains("BlockState")) {
            state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("BlockState"));
        } else if (tag.contains("TileID")) {
            state = BuiltInRegistries.BLOCK.byId(tag.getInt("TileID")).defaultBlockState();
        } else {
            state = BuiltInRegistries.BLOCK.byId(tag.getByte("Tile") & 255).defaultBlockState();
        }
        this.fallingMeta = tag.getByte("Data") & 255;
        if (tag.contains("Time")) this.fallingTicks = tag.getByte("Time") & 255;
        if (tag.contains("HurtEntities")) {
            this.canHurtEntities = tag.getBoolean("HurtEntities");
            this.damageAmount = tag.getFloat("FallHurtAmount");
            this.damageCap = tag.getInt("FallHurtMax");
        } else if (state.is(Blocks.ANVIL)) {
            this.canHurtEntities = true;
        }
        if (tag.contains("DropItem")) this.canDrop = tag.getBoolean("DropItem");
        if (tag.contains("TileEntityData", 10)) this.tileNBT = tag.getCompound("TileEntityData").copy();
        if (state.isAir()) state = Blocks.SAND.defaultBlockState();
        this.applyBlock(state, this.fallingMeta);
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
