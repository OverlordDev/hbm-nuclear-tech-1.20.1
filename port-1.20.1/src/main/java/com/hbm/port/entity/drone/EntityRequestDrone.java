package com.hbm.port.entity.drone;

import com.hbm.port.block.drone.DockEntity;
import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.entity.item.EntityRequestDrone}: the logistics drone that follows a
 * programmed route (dock -> provider -> requester -> dock), picks one whole stack up at the
 * provider below it, unloads it at the requester below it and docks itself at the dock below
 * it.
 *
 * <p>The program list holds {@link BlockPos} flight targets, {@link DockEntity.Request} pickup
 * patterns (the port form of the original {@code AStack} entries) and the {@link DroneProgram}
 * actions, in the original order. Action checks run only while the flight motion is below
 * 0.01, look 4 blocks straight down for the block entity, and wait 5 ticks after a pickup or
 * unload attempt. The original program NBT read two fields from the wrong compound (its comment
 * admits the comp/dict entries were broken); the port reads the fields the writer stored.</p>
 */
public class EntityRequestDrone extends EntityDroneBase {
    public enum DroneProgram {
        UNLOAD, DOCK
    }

    public ItemStack heldItem = ItemStack.EMPTY;
    public final List<Object> program = new ArrayList<>();
    int nextActionTimer = 0;

    public EntityRequestDrone(EntityType<? extends EntityRequestDrone> type, Level level) {
        super(type, level);
    }

    public EntityRequestDrone(Level level) {
        this(DroneEntityRegistration.REQUEST.get(), level);
    }

    /** Original override: every flight target is raised by one block. */
    @Override
    public void setTarget(double x, double y, double z) {
        this.targetX = x;
        this.targetY = y + 1;
        this.targetZ = z;
    }

    @Override
    public double getSpeed() {
        return 0.625D;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isRemoved()) return false;
        if (source.getEntity() instanceof Player && !this.level().isClientSide) {
            this.discard();
            this.dropItem(this.heldItem);
            this.dropItem(DroneEntityRegistration.requestStack());
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || this.isRemoved()) return;
        if (this.getDeltaMovement().length() >= 0.01D) return;
        if (this.nextActionTimer > 0) {
            this.nextActionTimer--;
            return;
        }
        if (this.program.isEmpty()) {
            this.discard();
            this.dropItem(DroneEntityRegistration.requestStack());
            return;
        }
        Object next = this.program.remove(0);
        if (next instanceof BlockPos pos) {
            this.setTarget(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        } else if (next instanceof DockEntity.Request request && this.heldItem.isEmpty()) {
            if (this.level().getBlockEntity(this.below()) instanceof DockEntity provider) {
                ItemStack picked = provider.pickup(request);
                if (!picked.isEmpty()) {
                    this.heldItem = picked;
                    this.setAppearance(1);
                    HbmSounds.play(this.level(), this.getX(), this.getY(), this.getZ(), "item.unpack", 0.5F, 0.75F);
                }
            }
            this.nextActionTimer = 5;
        } else if (next == DroneProgram.UNLOAD && !this.heldItem.isEmpty()) {
            if (this.level().getBlockEntity(this.below()) instanceof DockEntity requester) {
                requester.unload(this.heldItem);
                if (this.heldItem.isEmpty()) {
                    this.setAppearance(0);
                    HbmSounds.play(this.level(), this.getX(), this.getY(), this.getZ(), "item.unpack", 0.5F, 0.75F);
                }
            }
            this.nextActionTimer = 5;
        } else if (next == DroneProgram.DOCK) {
            boolean docked = false;
            if (this.level().getBlockEntity(this.below()) instanceof DockEntity dock) {
                BlockPos at = dock.getBlockPos();
                docked = dock.dock(DroneEntityRegistration.requestStack(), this.heldItem);
                if (docked) {
                    this.heldItem = ItemStack.EMPTY;
                    HbmSounds.play(this.level(), at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D,
                            "block.storageClose", 2.0F, 1.0F);
                    this.discard();
                }
            }
            if (!docked) {
                this.discard();
                this.dropItem(this.heldItem);
                this.dropItem(DroneEntityRegistration.requestStack());
            }
        }
    }

    /** The original downward ray: 4 blocks from the drone position, block colliders only. */
    private BlockPos below() {
        Vec3 from = this.position();
        BlockHitResult hit = this.level().clip(new ClipContext(from, from.add(0, -4, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : BlockPos.containing(from.x, from.y - 4, from.z);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!this.heldItem.isEmpty()) tag.put("held", this.heldItem.save(new CompoundTag()));
        tag.putByte("app", this.entityData.get(APPEARANCE));
        tag.putInt("programSize", this.program.size());
        for (int i = 0; i < this.program.size(); i++) {
            Object entry = this.program.get(i);
            CompoundTag data = new CompoundTag();
            if (entry instanceof BlockPos pos) {
                data.putString("type", "pos");
                data.putIntArray("pos", new int[]{pos.getX(), pos.getY(), pos.getZ()});
            } else if (entry instanceof DockEntity.Request request) {
                if ("exact".equals(request.mode()) || "wildcard".equals(request.mode())) {
                    data.putString("type", "comp");
                    var id = ForgeRegistries.ITEMS.getKey(request.pattern().getItem());
                    data.putString("item", id == null ? "" : id.toString());
                    data.putInt("meta", request.pattern().getDamageValue());
                    data.putString("mode", request.mode());
                } else {
                    data.putString("type", "dict");
                    data.putString("dict", request.mode());
                }
            } else if (entry == DroneProgram.UNLOAD) {
                data.putString("type", "unload");
            } else if (entry == DroneProgram.DOCK) {
                data.putString("type", "dock");
            }
            tag.put("program" + i, data);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.heldItem = ItemStack.EMPTY;
        if (tag.contains("held", Tag.TAG_COMPOUND)) this.heldItem = ItemStack.of(tag.getCompound("held"));
        this.nextActionTimer = 5;
        this.entityData.set(APPEARANCE, tag.getByte("app"));
        this.program.clear();
        int size = tag.getInt("programSize");
        for (int i = 0; i < size; i++) {
            CompoundTag data = tag.getCompound("program" + i);
            switch (data.getString("type")) {
                case "pos" -> {
                    int[] pos = data.getIntArray("pos");
                    if (pos.length == 3) this.program.add(new BlockPos(pos[0], pos[1], pos[2]));
                }
                case "unload" -> this.program.add(DroneProgram.UNLOAD);
                case "dock" -> this.program.add(DroneProgram.DOCK);
                case "comp" -> {
                    ItemStack pattern = ItemStack.EMPTY;
                    var id = ForgeRegistries.ITEMS.getValue(net.minecraft.resources.ResourceLocation.tryParse(data.getString("item")));
                    if (id != null) {
                        pattern = new ItemStack(id);
                        pattern.setDamageValue(data.getInt("meta"));
                    }
                    String mode = data.getString("mode");
                    this.program.add(new DockEntity.Request(pattern, mode.isEmpty() ? "exact" : mode));
                }
                case "dict" -> this.program.add(new DockEntity.Request(ItemStack.EMPTY, data.getString("dict")));
                default -> { }
            }
        }
    }
}
