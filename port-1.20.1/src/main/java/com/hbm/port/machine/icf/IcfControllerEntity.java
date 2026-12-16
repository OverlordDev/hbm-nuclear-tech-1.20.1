package com.hbm.port.machine.icf;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.machine.ShortSync;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityICFController}.
 *
 * <p>The original energy values are unchanged: {@code capacitorPower = 2,500,000} and
 * {@code turboPower = 5,000,000}; the capacity is
 * {@code sqrt(capacitors) * 2,500,000 + sqrt(min(turbos, capacitors)) * 5,000,000}. The laser
 * travels forward from the controller, damages entities, destroys any non-air block with a
 * blast resistance below 6,000 and, when it reaches an {@code icf} block, feeds the reactor core
 * eight blocks further and three blocks down exactly like the original
 * {@code getTileEntity(x + dir * (i + 8), y - 3, z + dir * (i + 8))}.</p>
 *
 * <p>Assembly is the original six-connected flood fill: casings and ports terminate a branch,
 * cells/emitters/capacitors/turbos continue it, the maximum is 1,024 blocks, and the power counts
 * are the contiguous cell chain from the controller plus the emitter/capacitor/turbo adjacency
 * chains. The error marker packet is not ported; a failed scan simply leaves {@code assembled}
 * false.</p>
 */
public class IcfControllerEntity extends BlockEntity implements IEnergyReceiver, MenuProvider,
        com.hbm.port.config.IConfigurableMachine {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 49.5, worldPosition.getY(), worldPosition.getZ() - 49.5,
                worldPosition.getX() + 50.5, worldPosition.getY() + 1, worldPosition.getZ() + 50.5);
    }

    /** Synced controller values for {@link IcfControllerMenu} (15-bit halves for the longs). */
    public static final int DATA_COUNT = 11;
    public static final int DATA_ASSEMBLED = 0;
    public static final int DATA_POWER_LOW = 1;
    public static final int DATA_POWER_HIGH = 2;
    public static final int DATA_MAX_POWER_LOW = 3;
    public static final int DATA_MAX_POWER_HIGH = 4;
    public static final int DATA_CELL_COUNT = 5;
    public static final int DATA_EMITTER_COUNT = 6;
    public static final int DATA_CAPACITOR_COUNT = 7;
    public static final int DATA_TURBOCHARGER_COUNT = 8;
    public static final int DATA_LASER_LENGTH = 9;
    public static final int DATA_PORT_COUNT = 10;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_ASSEMBLED -> assembled ? 1 : 0;
                case DATA_POWER_LOW -> ShortSync.low((int) Math.min(getPower(), Integer.MAX_VALUE));
                case DATA_POWER_HIGH -> ShortSync.high((int) Math.min(getPower(), Integer.MAX_VALUE));
                case DATA_MAX_POWER_LOW -> ShortSync.low((int) Math.min(getMaxPower(), Integer.MAX_VALUE));
                case DATA_MAX_POWER_HIGH -> ShortSync.high((int) Math.min(getMaxPower(), Integer.MAX_VALUE));
                case DATA_CELL_COUNT -> cellCount;
                case DATA_EMITTER_COUNT -> emitterCount;
                case DATA_CAPACITOR_COUNT -> capacitorCount;
                case DATA_TURBOCHARGER_COUNT -> turbochargerCount;
                case DATA_LASER_LENGTH -> laserLength;
                case DATA_PORT_COUNT -> ports.size();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.icf_controller");
    }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new IcfControllerMenu(id, inventory, this.data, this.worldPosition);
    }
    /** {@code TileEntityICFController.capacitorPower}; default 2,500,000, configurable. */
    public static final long CAPACITOR_POWER = 2_500_000L;
    /** {@code TileEntityICFController.turboPower}; default 5,000,000, configurable. */
    public static final long TURBO_POWER = 5_000_000L;
    /** Mutable {@code TileEntityICFController.capacitorPower} fed by {@code hbmMachines.json}. */
    public static int capacitorPower = 2_500_000;
    /** Mutable {@code TileEntityICFController.turboPower} fed by {@code hbmMachines.json}. */
    public static int turboPower = 5_000_000;

    /** {@code TileEntityICFController.getConfigName}. */
    public String getConfigName() {
        return "icfLaser";
    }

    /** {@code TileEntityICFController.readIfPresent}. */
    public void readIfPresent(com.google.gson.JsonObject obj) {
        readMachineConfig(obj);
    }

    /** {@code TileEntityICFController.writeConfig}. */
    public void writeConfig(com.google.gson.stream.JsonWriter writer) throws java.io.IOException {
        writeMachineConfig(writer);
    }

    /** Static entry used by {@link com.hbm.port.config.MachineDynConfig}: original keys and defaults. */
    public static void readMachineConfig(com.google.gson.JsonObject obj) {
        capacitorPower = com.hbm.port.config.IConfigurableMachine.grab(obj, "I:capacitorPower", capacitorPower);
        turboPower = com.hbm.port.config.IConfigurableMachine.grab(obj, "I:turboPower", turboPower);
    }

    public static void writeMachineConfig(com.google.gson.stream.JsonWriter writer) throws java.io.IOException {
        writer.name("I:capacitorPower").value(capacitorPower);
        writer.name("I:turboPower").value(turboPower);
    }
    /** {@code MachineICFController.maxSize}. */
    public static final int MAX_SIZE = 1024;
    /** {@code for(int i = 1; i < 50; i++)}. */
    public static final int MAX_LASER_LENGTH = 49;

    public long power;
    public int laserLength;
    public int cellCount;
    public int emitterCount;
    public int capacitorCount;
    public int turbochargerCount;
    public boolean assembled;
    public List<BlockPos> ports = new ArrayList<>();

    private boolean loaded = true;

    public IcfControllerEntity(BlockPos pos, BlockState state) {
        super(IcfRegistration.ICF_CONTROLLER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IcfControllerEntity controller) {
        controller.tick();
    }

    /** {@code TileEntityICFController.getMaxPower}. */
    @Override
    public long getMaxPower() {
        int capacitors = Math.max(0, this.capacitorCount);
        int turbochargers = Math.max(0, this.turbochargerCount);
        return (long) (Math.sqrt(capacitors) * capacitorPower
                + Math.sqrt(Math.min(turbochargers, capacitors)) * turboPower);
    }

    @Override
    public long getPower() {
        return Math.min(this.power, this.getMaxPower());
    }

    @Override
    public void setPower(long power) {
        this.power = power;
    }

    /** The controller itself is not one of the original port cells; only the laser ports connect. */
    @Override
    public boolean canConnect(Direction side) {
        return false;
    }

    @Override
    public boolean isLoaded() {
        return this.loaded && !this.isRemoved() && this.level != null;
    }

    @Override
    public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    public Direction facing() {
        return IcfControllerBlock.facing(this.getBlockState());
    }

    /** {@code TileEntityICFController.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (!this.assembled) {
            this.laserLength = 0;
            return;
        }

        if (this.power <= 0) {
            this.laserLength = 0;
            return;
        }

        Direction dir = this.facing();
        for (int i = 1; i <= MAX_LASER_LENGTH; i++) {
            this.laserLength = i;
            BlockPos beam = this.worldPosition.relative(dir, i);
            BlockState state = this.level.getBlockState(beam);

            if (state.is(IcfRegistration.ICF.get())) {
                BlockPos target = this.worldPosition.relative(dir, i + 8).below(3);
                if (this.level.getBlockEntity(target) instanceof IcfReactorEntity reactor) {
                    reactor.laser += this.getPower();
                    reactor.maxLaser += this.getMaxPower();
                    break;
                }
            }

            if (!state.isAir()) {
                float resistance = state.getBlock().getExplosionResistance();
                if (resistance < 6000F) this.level.destroyBlock(beam, false);
                break;
            }
        }

        this.burnEntities(dir);
        this.setPower(0L);
    }

    /** {@code DamageSource.inFire}, 50 damage and five seconds of fire in the beam box. */
    private void burnEntities(Direction dir) {
        int length = this.laserLength;
        if (length <= 0 || this.level == null) return;
        double blx = Math.min(this.worldPosition.getX(), this.worldPosition.getX() + dir.getStepX() * length) + 0.2;
        double bux = Math.max(this.worldPosition.getX(), this.worldPosition.getX() + dir.getStepX() * length) + 0.8;
        double bly = Math.min(this.worldPosition.getY(), this.worldPosition.getY() + dir.getStepY() * length) + 0.2;
        double buy = Math.max(this.worldPosition.getY(), this.worldPosition.getY() + dir.getStepY() * length) + 0.8;
        double blz = Math.min(this.worldPosition.getZ(), this.worldPosition.getZ() + dir.getStepZ() * length) + 0.2;
        double buz = Math.max(this.worldPosition.getZ(), this.worldPosition.getZ() + dir.getStepZ() * length) + 0.8;

        AABB box = new AABB(blx, bly, blz, bux, buy, buz);
        for (Entity entity : this.level.getEntitiesOfClass(Entity.class, box)) {
            entity.hurt(this.level.damageSources().onFire(), 50F);
            entity.setSecondsOnFire(5);
        }
    }

    /// ASSEMBLY ///

    /**
     * {@code MachineICFController.assemble}: clears the (now local) assembly maps, floods from the
     * controller front, converts every reached part to {@code icf_block} and fills the counts.
     */
    public boolean assemble(Level level, BlockPos controllerPos, @Nullable Player player) {
        Map<BlockPos, Integer> assembly = new HashMap<>();
        Set<BlockPos> casingSet = new HashSet<>();
        Set<BlockPos> portSet = new HashSet<>();
        Set<BlockPos> cellSet = new HashSet<>();
        Set<BlockPos> emitterSet = new HashSet<>();
        Set<BlockPos> capacitorSet = new HashSet<>();
        Set<BlockPos> turboSet = new HashSet<>();
        boolean[] errored = {false};

        assembly.put(controllerPos.immutable(), -1);
        Direction inward = this.facing().getOpposite();
        this.floodFill(level, controllerPos.relative(inward), assembly, casingSet, portSet, cellSet,
                emitterSet, capacitorSet, turboSet, errored);
        assembly.remove(controllerPos);

        if (!errored[0]) {
            for (Map.Entry<BlockPos, Integer> entry : assembly.entrySet()) {
                BlockPos pos = entry.getKey();
                boolean port = portSet.contains(pos);
                BlockState converted = IcfRegistration.ICF_BLOCK.get().defaultBlockState()
                        .setValue(IcfBlock.PORT, port);
                level.setBlock(pos, converted, 3);
                if (level.getBlockEntity(pos) instanceof IcfBlockEntity block) {
                    BlockState original = IcfRegistration.ICF_LASER_COMPONENT.get().defaultBlockState()
                            .setValue(IcfLaserComponentBlock.VARIANT, entry.getValue());
                    block.setOriginal(original, controllerPos);
                }
            }

            this.setup(controllerPos, portSet, cellSet, emitterSet, capacitorSet, turboSet);
            this.setChanged();
        }

        this.assembled = !errored[0];
        return this.assembled;
    }

    private void floodFill(Level level, BlockPos pos, Map<BlockPos, Integer> assembly, Set<BlockPos> casingSet,
            Set<BlockPos> portSet, Set<BlockPos> cellSet, Set<BlockPos> emitterSet,
            Set<BlockPos> capacitorSet, Set<BlockPos> turboSet, boolean[] errored) {
        if (assembly.containsKey(pos)) return;
        if (assembly.size() >= MAX_SIZE) {
            errored[0] = true;
            return;
        }

        BlockState state = level.getBlockState(pos);
        if (!state.is(IcfRegistration.ICF_LASER_COMPONENT.get())) {
            errored[0] = true;
            return;
        }

        int variant = state.getValue(IcfLaserComponentBlock.VARIANT);
        boolean validCasing = variant == IcfLaserComponentBlock.CASING || variant == IcfLaserComponentBlock.PORT;
        boolean validCore = variant == IcfLaserComponentBlock.CELL || variant == IcfLaserComponentBlock.EMITTER
                || variant == IcfLaserComponentBlock.CAPACITOR || variant == IcfLaserComponentBlock.TURBO;

        if (validCasing) {
            assembly.put(pos.immutable(), variant);
            if (variant == IcfLaserComponentBlock.PORT) portSet.add(pos.immutable());
            return;
        }

        if (!validCore) {
            errored[0] = true;
            return;
        }

        assembly.put(pos.immutable(), variant);
        if (variant == IcfLaserComponentBlock.CELL) cellSet.add(pos.immutable());
        if (variant == IcfLaserComponentBlock.EMITTER) emitterSet.add(pos.immutable());
        if (variant == IcfLaserComponentBlock.CAPACITOR) capacitorSet.add(pos.immutable());
        if (variant == IcfLaserComponentBlock.TURBO) turboSet.add(pos.immutable());

        for (Direction dir : Direction.values()) this.floodFill(level, pos.relative(dir), assembly, casingSet,
                portSet, cellSet, emitterSet, capacitorSet, turboSet, errored);
    }

    /** {@code TileEntityICFController.setup}: the original adjacency chains. */
    public void setup(BlockPos controllerPos, Set<BlockPos> ports, Set<BlockPos> cells, Set<BlockPos> emitters,
            Set<BlockPos> capacitors, Set<BlockPos> turbochargers) {
        this.cellCount = 0;
        this.emitterCount = 0;
        this.capacitorCount = 0;
        this.turbochargerCount = 0;
        Direction dir = this.facing().getOpposite();

        Set<BlockPos> validCells = new HashSet<>();
        Set<BlockPos> validEmitters = new HashSet<>();
        Set<BlockPos> validCapacitors = new HashSet<>();

        for (int i = 0; i < cells.size(); i++) {
            if (cells.contains(controllerPos.relative(dir, i + 1))) {
                this.cellCount++;
                validCells.add(controllerPos.relative(dir, i + 1));
            } else {
                break;
            }
        }

        for (BlockPos emitter : emitters) {
            for (Direction offset : Direction.values()) {
                if (validCells.contains(emitter.relative(offset))) {
                    this.emitterCount++;
                    validEmitters.add(emitter);
                    break;
                }
            }
        }

        for (BlockPos capacitor : capacitors) {
            for (Direction offset : Direction.values()) {
                if (validEmitters.contains(capacitor.relative(offset))) {
                    this.capacitorCount++;
                    validCapacitors.add(capacitor);
                    break;
                }
            }
        }

        for (BlockPos turbo : turbochargers) {
            for (Direction offset : Direction.values()) {
                if (validCapacitors.contains(turbo.relative(offset))) {
                    this.turbochargerCount++;
                    break;
                }
            }
        }

        this.ports = new ArrayList<>(ports);
    }

    /// NBT ///

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.power = tag.getLong("power");
        this.assembled = tag.getBoolean("assembled");
        this.cellCount = tag.getInt("cellCount");
        this.emitterCount = tag.getInt("emitterCount");
        this.capacitorCount = tag.getInt("capacitorCount");
        this.turbochargerCount = tag.getInt("turbochargerCount");

        int portCount = tag.getInt("portCount");
        this.ports = new ArrayList<>();
        for (int i = 0; i < portCount; i++) {
            int[] port = tag.getIntArray("p" + i);
            if (port.length >= 3) this.ports.add(new BlockPos(port[0], port[1], port[2]));
        }
        this.loaded = true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("power", this.power);
        tag.putBoolean("assembled", this.assembled);
        tag.putInt("cellCount", this.cellCount);
        tag.putInt("emitterCount", this.emitterCount);
        tag.putInt("capacitorCount", this.capacitorCount);
        tag.putInt("turbochargerCount", this.turbochargerCount);
        tag.putInt("portCount", this.ports.size());
        for (int i = 0; i < this.ports.size(); i++) {
            BlockPos port = this.ports.get(i);
            tag.putIntArray("p" + i, new int[]{port.getX(), port.getY(), port.getZ()});
        }
    }
}
