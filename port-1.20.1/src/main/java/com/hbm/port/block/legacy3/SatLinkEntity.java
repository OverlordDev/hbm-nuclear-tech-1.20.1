package com.hbm.port.block.legacy3;

import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.api.rtty.ROR;
import com.hbm.port.api.rtty.RTTYSystem;
import com.hbm.port.block.signals.RadioEndpoint;
import com.hbm.port.machine.satellite.SatelliteBase;
import com.hbm.port.machine.satellite.SatelliteSavedData;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Port of {@code TileEntityMachineSatLink}: frequency, the line-of-sight height gate, the orbit
 * lookup and the original RoR {@code connected}/{@code freq}/{@code type}/{@code rx} values and
 * {@code setfreq}/{@code tx}/{@code txrx} functions. {@code SatelliteRayScan.reportEvent} is not
 * ported because the ray-scan satellite map is outside this port.
 */
public class SatLinkEntity extends BlockEntity implements RadioEndpoint.Provider, RadioEndpoint.Interactive, ComputerPeripheral {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 2, worldPosition.getY(), worldPosition.getZ() - 2,
                worldPosition.getX() + 3, worldPosition.getY() + 10, worldPosition.getZ() + 3);
    }

    public static final float SPEED = 0.25F;
    public static final float ACTIVE_ROT = -15F;
    public static final float ACTIVE_LIFT = -45F;
    public static final float INACTIVE_ROT = 0F;
    public static final float INACTIVE_LIFT = -85F;

    public boolean connected;
    public int freq;
    public float rot = INACTIVE_ROT;
    public float prevRot = INACTIVE_ROT;
    public float lift = INACTIVE_LIFT;
    public float prevLift = INACTIVE_LIFT;
    public List<Component> info = List.of();

    public SatLinkEntity(BlockPos pos, BlockState state) {
        super(Legacy3Registration.SATLINK_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SatLinkEntity link) {
        link.tick();
    }

    /** {@code TileEntityMachineSatLink.updateEntity}. */
    public void tick() {
        if (this.level == null) return;
        if (this.level.isClientSide) {
            this.prevRot = this.rot;
            this.prevLift = this.lift;
            float targetR = this.connected ? ACTIVE_ROT : INACTIVE_ROT;
            float targetL = this.connected ? ACTIVE_LIFT : INACTIVE_LIFT;
            if (Math.abs(this.rot - targetR) <= SPEED) this.rot = targetR;
            else if (this.rot < targetR) this.rot += SPEED;
            else if (this.rot > targetR) this.rot -= SPEED;
            if (Math.abs(this.lift - targetL) <= SPEED) this.lift = targetL;
            else if (this.lift < targetL) this.lift += SPEED;
            else if (this.lift > targetL) this.lift -= SPEED;
            return;
        }
        this.connected = false;
        if (Legacy3Height.terrainHeight(this.level, this.worldPosition.getX(), this.worldPosition.getZ())
                <= this.worldPosition.getY()) {
            SatelliteSavedData data = SatelliteSavedData.get(this.level);
            this.connected = data.isFreqTaken(this.freq);
        }
        this.updateInfo(this.connected);
    }

    /** {@code updateInfo}: copies the linked satellite's status lines or clears them. */
    protected void updateInfo(boolean canConnect) {
        if (!canConnect) {
            if (!this.info.isEmpty()) this.info = List.of();
            return;
        }
        SatelliteBase sat = SatelliteSavedData.get(this.level).getSatFromFreq(this.freq);
        if (sat != null) this.info = List.copyOf(sat.getInfo(this.level));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.freq = tag.getInt("freq");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("freq", this.freq);
    }

    public String[] getFunctionInfo() { return this.functionInfo(); }

    public String[] functionInfo() {
        return new String[]{
                Legacy3Ror.PREFIX_VALUE + "connected", Legacy3Ror.PREFIX_VALUE + "freq",
                Legacy3Ror.PREFIX_VALUE + "rx", Legacy3Ror.PREFIX_VALUE + "type",
                Legacy3Ror.PREFIX_FUNCTION + "setfreq" + Legacy3Ror.NAME_SEPARATOR + "freq",
                Legacy3Ror.PREFIX_FUNCTION + "tx" + Legacy3Ror.NAME_SEPARATOR + "payload",
                Legacy3Ror.PREFIX_FUNCTION + "txrx" + Legacy3Ror.NAME_SEPARATOR + "return freq"
                        + Legacy3Ror.PARAM_SEPARATOR + "payload"
        };
    }

    @Override
    public String provideRORValue(String name) {
        if (name.equals(Legacy3Ror.PREFIX_VALUE + "connected")) {
            return this.connected ? "TRUE" : "FALSE";
        }
        if (name.equals(Legacy3Ror.PREFIX_VALUE + "freq")) {
            return "" + this.freq;
        }
        if (this.level == null) return null;
        if (name.equals(Legacy3Ror.PREFIX_VALUE + "type")) {
            SatelliteBase sat = SatelliteSavedData.get(this.level).getSatFromFreq(this.freq);
            return sat != null ? sat.getType() : "";
        }
        if (name.equals(Legacy3Ror.PREFIX_VALUE + "rx")) {
            SatelliteBase sat = SatelliteSavedData.get(this.level).getSatFromFreq(this.freq);
            return sat != null ? sat.tx : "";
        }
        return null;
    }

    @Override
    public void runRORFunction(String name, String[] params) {
        if (this.level == null) return;
        if (name.equals(Legacy3Ror.PREFIX_FUNCTION + "setfreq") && params.length == 1) {
            this.freq = ROR.parseInt(params[0], 0, 100_000);
            this.setChanged();
        }
        if (name.equals(Legacy3Ror.PREFIX_FUNCTION + "tx") && params.length > 0) {
            SatelliteSavedData data = SatelliteSavedData.get(this.level);
            SatelliteBase sat = data.getSatFromFreq(this.freq);
            String[] cmd = String.join(Legacy3Ror.PARAM_SEPARATOR, params).split(" ");
            if (sat != null) {
                sat.onCommand(this.level, cmd);
                data.setDirty();
            }
            this.setChanged();
        }
        if (name.equals(Legacy3Ror.PREFIX_FUNCTION + "txrx") && params.length > 1) {
            SatelliteSavedData data = SatelliteSavedData.get(this.level);
            SatelliteBase sat = data.getSatFromFreq(this.freq);
            String[] args = Arrays.copyOfRange(params, 1, params.length);
            String[] cmd = String.join(Legacy3Ror.PARAM_SEPARATOR, args).split(" ");
            if (sat != null) {
                sat.onCommand(this.level, cmd);
                RTTYSystem.broadcast(this.level, params[0], sat.tx);
                data.setDirty();
            }
            this.setChanged();
        }
    }

    /* ComputerPeripheral: the original OC component of TileEntityMachineSatLink. */

    @Override public String componentName() { return "ntm_satlink"; }

    @Override public String[] methods() {
        return new String[]{"isConnected", "setFreq", "getFreq", "getType", "send", "read"};
    }

    @Override
    public Object[] invoke(String method, Arguments args) throws Exception {
        return switch (method) {
            case "isConnected" -> new Object[]{this.connected};
            case "setFreq" -> { this.freq = args.checkInteger(0); yield new Object[0]; }
            case "getFreq" -> new Object[]{this.freq};
            case "getType" -> new Object[]{provideRORValue("VAL:type")};
            case "send" -> { runRORFunction("FUN:tx", new String[]{args.checkString(0)}); yield new Object[0]; }
            case "read" -> new Object[]{provideRORValue("VAL:rx")};
            default -> throw new NoSuchMethodException(method);
        };
    }
}
