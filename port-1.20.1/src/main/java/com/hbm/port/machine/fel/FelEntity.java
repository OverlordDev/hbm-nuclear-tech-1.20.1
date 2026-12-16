package com.hbm.port.machine.fel;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.silex.SilexBlock;
import com.hbm.port.machine.silex.SilexEntity;
import com.hbm.port.machine.silex.SilexRegistration;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.sound.LoopAudio;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import org.joml.Vector3f;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityFEL}.
 *
 * <p>Values are the original ones: a 20,000,000 HE buffer, a base draw of 1,250 HE per tick scaled
 * by {@code 3^mode.ordinal()}, the mode taken from the crystal in slot 1 while the machine is on, a
 * 24 block beam that starts at the third cell, entity effects per wavelength, the original fire
 * chance on opaque obstacles, and the SILEX re-lasing rules ({@code i >= 5}, one machine per
 * spacing, rotation equal or opposite). The buffer is voided when it cannot pay the mode's draw,
 * exactly like the original {@code this.power = 0}.</p>
 *
 * <p>Deviations, all documented in {@code merge/silex/NOTES.md}: the battery slot is inert because
 * {@code IBatteryItem} is not ported; {@code applyDigammaData} (DRX entity effect), the digamma fire
 * blocks and the looped sound are not ported, so DRX applies no entity effect and leaves obstacles
 * untouched; the visible beam is a server-side red dust particle line instead of the original TESR.</p>
 */
public class FelEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IEnergyReceiver {
    /** {@code TileEntityFEL.maxPower}. */
    public static final long MAX_POWER = 20_000_000L;
    /** {@code TileEntityFEL.powerReq}. */
    public static final int POWER_REQUIREMENT = FelWavelength.POWER_REQUIREMENT;
    /** {@code int range = 24}. */
    public static final int BEAM_RANGE = FelLayout.BEAM_RANGE;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_CRYSTAL = 1;
    public static final int INVENTORY_SIZE = 2;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_MODE = 2;
    public static final int DATA_ON = 3;
    public static final int DATA_MISSING_SILEX = 4;
    public static final int DATA_DISTANCE = 5;
    public static final int DATA_COUNT = 6;

    public long power;
    public FelWavelength mode = FelWavelength.NULL;
    public boolean isOn;
    /** Original {@code audioDuration} spin-up counter; drives the loop pitch ramp. */
    public int audioDuration;
    /** Server loop state for the original {@code block.fel} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();
    public boolean missingValidSilex = true;
    public int distance;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;
    private int syncTimer;
    private int particleTimer;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int stored = (int) Math.max(0L, Math.min(power, MAX_POWER));
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low(stored);
                case DATA_POWER_HIGH -> ShortSync.high(stored);
                case DATA_MODE -> mode.ordinal();
                case DATA_ON -> isOn ? 1 : 0;
                case DATA_MISSING_SILEX -> missingValidSilex ? 1 : 0;
                case DATA_DISTANCE -> distance;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public FelEntity(BlockPos pos, BlockState state) {
        super(SilexRegistration.MACHINE_FEL_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, FelEntity fel) {
        fel.tick();
    }

    /** {@code TileEntityFEL.updateEntity}, server side, minus the ports/networkPackNT/audio. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        long oldPower = this.power;
        FelWavelength oldMode = this.mode;
        boolean oldOn = this.isOn;
        int oldDistance = this.distance;
        boolean oldMissing = this.missingValidSilex;

        // Library.chargeTEFromItems(slots, 0, power, maxPower).
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        ItemStack crystal = this.items.get(SLOT_CRYSTAL);
        if (this.isOn && !crystal.isEmpty() && crystal.getItem() instanceof ItemFelCrystal felCrystal) {
            this.mode = felCrystal.wavelength();
        } else {
            this.mode = FelWavelength.NULL;
        }

        int requirement = this.mode.powerRequirement();

        if (this.isOn && this.mode != FelWavelength.NULL && this.power < requirement) {
            this.power = 0;
        }

        if (this.isOn && this.power >= requirement && this.mode != FelWavelength.NULL) {
            this.applyEntityEffects();
            this.power -= requirement;
            this.castBeam();
        }

        if (oldPower != this.power || oldMode != this.mode || oldOn != this.isOn
                || oldDistance != this.distance || oldMissing != this.missingValidSilex) {
            this.setChanged();
        }
        boolean audible = this.isOn && this.mode != FelWavelength.NULL && this.distance - 3 > 0
                && this.power > 1250 * Math.pow(2, this.mode.ordinal());
        this.audioDuration = net.minecraft.util.Mth.clamp(this.audioDuration + (audible ? 2 : -3), 0, 60);
        float pitch = (this.audioDuration - 10) / 100F + 0.5F;
        this.loopAudio.tick(this.level, this.worldPosition, this.audioDuration > 10, "block.fel",
                2.0F, pitch, Math.max(20, Math.round(215F / pitch)));
        if (++this.syncTimer >= 40) {
            this.syncTimer = 0;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** The original entity loop, including the VISIBLE -> IR/UV fallthrough that sets targets on fire. */
    @SuppressWarnings("fallthrough")
    private void applyEntityEffects() {
        int reach = this.distance - 1;
        Direction facing = this.getFacing();
        double x = this.worldPosition.getX();
        double y = this.worldPosition.getY();
        double z = this.worldPosition.getZ();
        double blx = Math.min(x, x + facing.getStepX() * reach) + 0.2D;
        double bux = Math.max(x, x + facing.getStepX() * reach) + 0.8D;
        double bly = Math.min(y, 1D + y) + 0.2D;
        double buy = Math.max(y, 1D + y) + 0.8D;
        double blz = Math.min(z, z + facing.getStepZ() * reach) + 0.2D;
        double buz = Math.max(z, z + facing.getStepZ() * reach) + 0.8D;

        List<LivingEntity> entities = this.level.getEntitiesOfClass(LivingEntity.class,
                new AABB(blx, bly, blz, bux, buy, buz));
        for (LivingEntity entity : entities) {
            switch (this.mode) {
                case VISIBLE:
                    entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60 * 60 * 65536, 0));
                case IR:
                case UV:
                    entity.setSecondsOnFire(10);
                    break;
                case GAMMA:
                    RadiationContamination.contaminate(entity, RadiationContamination.ContaminationType.CREATIVE, 25F);
                    break;
                case DRX:
                    // ContaminationUtil.applyDigammaData is not ported; see the class note.
                    break;
                default:
                    break;
            }
        }
    }

    /**
     * The original beam loop. A non-opaque cell (TNT excluded) keeps the beam going and resets the
     * spacing flag; a SILEX is either re-lased or, when the geometry, distance or spacing rules fail,
     * destroyed with one machine item dropped; any other opaque cell stops the beam, sets the
     * distance and, with the original one-in-five chance and explosion resistance below 75, sets it
     * on fire (never for DRX, whose digamma fire blocks are not ported).
     */
    private void castBeam() {
        Direction facing = this.getFacing();
        boolean silexSpacing = false;

        for (int i = FelLayout.BEAM_START; i < BEAM_RANGE; i++) {
            BlockPos pos = FelLayout.beamCell(this.worldPosition, facing, i);
            BlockState state = this.level.getBlockState(pos);

            if (state.is(SilexRegistration.MACHINE_SILEX.get()) || state.is(SilexRegistration.MACHINE_SILEX_PART.get())) {
                BlockEntity target = this.level.getBlockEntity(pos.relative(facing).below());
                if (target instanceof SilexEntity silex) {
                    boolean valid = silex.getFacing() == facing || silex.getFacing() == facing.getOpposite();
                    if (valid && i >= FelLayout.SILEX_MIN_DISTANCE && !silexSpacing) {
                        if (silex.mode != this.mode) {
                            silex.mode = this.mode;
                            silex.setChanged();
                            this.missingValidSilex = false;
                            silexSpacing = true;
                            continue;
                        }
                    } else {
                        SilexBlock.breakFromBeam(this.level, silex);
                    }
                }
                continue;
            }

            if (!state.canOcclude() && !state.is(Blocks.TNT)) {
                this.distance = BEAM_RANGE;
                silexSpacing = false;
                continue;
            }

            this.distance = i;
            float resistance = state.getBlock().getExplosionResistance();
            if (resistance < 75F && this.level.random.nextInt(5) == 0) {
                this.level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1F, 1F);
                if (this.mode != FelWavelength.DRX) this.level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
            }
            break;
        }

        this.spawnBeamParticles();
    }

    /**
     * Simplified visible beam: one red dust particle per beam cell, every fourth tick. The original
     * draws the beam in a TESR; particles are the port's stand-in and are documented as such.
     */
    private void spawnBeamParticles() {
        if (!(this.level instanceof ServerLevel server) || ++this.particleTimer % 4 != 0) return;
        int reach = Math.max(this.distance - 1, 1);
        int color = this.mode == FelWavelength.VISIBLE
                ? 0x33FF55 : this.mode.renderedBeamColor;
        DustParticleOptions particle = new DustParticleOptions(new Vector3f(
                ((color >> 16) & 0xFF) / 255F, ((color >> 8) & 0xFF) / 255F, (color & 0xFF) / 255F), 1F);
        Direction facing = this.getFacing();
        for (int i = FelLayout.BEAM_START; i <= reach; i++) {
            BlockPos pos = FelLayout.beamCell(this.worldPosition, facing, i);
            server.sendParticles(particle, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    1, 0D, 0D, 0D, 0D);
        }
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(FelBlock.FACING);
    }

    /** {@code handleButtonPacket(value, 2)}: the GUI's on/off button. */
    public void toggle() {
        this.isOn = !this.isOn;
        this.setChanged();
    }

    /** {@code getPowerScaled}. */
    public long getPowerScaled(long scale) {
        return this.power * scale / MAX_POWER;
    }

    public ContainerData data() {
        return this.data;
    }

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.machineFEL");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FelMenu(id, inventory, this, this.data);
    }

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** Plain GUI slots accept any item, like the original {@code new Slot(...)}; hoppers cannot insert. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == SLOT_BATTERY || slot == SLOT_CRYSTAL; }

    @Override public int[] getSlotsForFace(Direction side) { return new int[0]; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    /// ENERGY NETWORK ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    /** {@code TileEntityFEL.getPorts()}: a cable may only attach at the back middle port cell. */
    @Override public boolean canConnect(Direction side) { return side == this.getFacing().getOpposite(); }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT AND NETWORK ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.mode = FelWavelength.byName(tag.getString("mode"));
        this.isOn = tag.getBoolean("isOn");
        this.missingValidSilex = tag.getBoolean("valid");
        this.distance = tag.getInt("distance");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putString("mode", this.mode.name());
        tag.putBoolean("isOn", this.isOn);
        tag.putBoolean("valid", this.missingValidSilex);
        tag.putInt("distance", this.distance);
    }

    @Override public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.load(packet.getTag());
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return this.handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.loaded = true;
        this.handlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 1, this.worldPosition.getY(), this.worldPosition.getZ() - 4,
                this.worldPosition.getX() + 2, this.worldPosition.getY() + 3, this.worldPosition.getZ() + 3);
    }
}
