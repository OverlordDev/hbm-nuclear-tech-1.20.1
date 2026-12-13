package com.hbm.port.machine.satellite;

import com.hbm.port.machine.ShortSync;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * The map view of {@code GUIMachineRadarNT}, ported as a slot-less menu: the original GUI 0 was a
 * plain {@code GuiScreen} without slots, while GUI 1 held the linker slots. The panel is still
 * 216 x 234 and the six flags, the power buffer, the range and the target count come through the
 * same {@link ContainerData} as the slot view.
 *
 * <p>The map is a 40,000 byte array; the server sends it once on request
 * ({@link RadarRequestMessage}) and then one 100 byte row per five ticks, exactly the slice
 * {@code serialize()} wrote. The target list is sent every ten ticks.</p>
 */
public class RadarViewMenu extends AbstractContainerMenu {
    private final ContainerData data;
    @Nullable private final BlockPos pos;
    private byte[] map = new byte[RadarEntity.MAP_SIZE];
    private final List<RadarEntry> entries = new ArrayList<>();

    /** Client factory: the block position arrives in the open-screen extra data. */
    public RadarViewMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos(), new SimpleContainerData(RadarEntity.DATA_COUNT));
    }

    /** Server constructor. */
    public RadarViewMenu(int id, Inventory inventory, RadarEntity radar, ContainerData data) {
        this(id, inventory, radar.getBlockPos(), data);
    }

    public RadarViewMenu(int id, Inventory inventory, BlockPos pos, ContainerData data) {
        super(SatelliteRegistration.RADAR_VIEW_MENU.get(), id);
        checkContainerDataCount(data, RadarEntity.DATA_COUNT);
        this.pos = pos;
        this.data = data;
        addDataSlots(data);
    }

    public boolean matches(BlockPos other) { return other != null && other.equals(this.pos); }
    @Nullable public BlockPos radarPos() { return this.pos; }

    public void applyFullMap(byte[] full) {
        if (full.length == RadarEntity.MAP_SIZE) this.map = full;
    }

    public void applySlice(int index, byte[] slice) {
        int offset = index * 100;
        if (offset < 0 || offset + 100 > this.map.length) return;
        System.arraycopy(slice, 0, this.map, offset, 100);
    }

    public void setEntries(List<RadarEntry> values) {
        this.entries.clear();
        this.entries.addAll(values);
    }

    public byte[] map() { return this.map; }
    public List<RadarEntry> entries() { return this.entries; }

    public long power() { return ShortSync.join(this.data.get(RadarEntity.DATA_POWER_LOW), this.data.get(RadarEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return RadarEntity.MAX_POWER; }
    public boolean scanMissiles() { return this.data.get(RadarEntity.DATA_SCAN_MISSILES) != 0; }
    public boolean scanShells() { return this.data.get(RadarEntity.DATA_SCAN_SHELLS) != 0; }
    public boolean scanPlayers() { return this.data.get(RadarEntity.DATA_SCAN_PLAYERS) != 0; }
    public boolean smartMode() { return this.data.get(RadarEntity.DATA_SMART) != 0; }
    public boolean redMode() { return this.data.get(RadarEntity.DATA_RED) != 0; }
    public boolean showMap() { return this.data.get(RadarEntity.DATA_SHOW_MAP) != 0; }
    public boolean jammed() { return this.data.get(RadarEntity.DATA_JAMMED) != 0; }
    public int range() { return this.data.get(RadarEntity.DATA_RANGE); }
    public int entryCount() { return this.data.get(RadarEntity.DATA_ENTRIES); }

    @Override public boolean stillValid(Player player) {
        if (this.pos == null) return true;
        if (!player.level().hasChunkAt(this.pos)) return false;
        return player.level().getBlockEntity(this.pos) instanceof RadarEntity radar && radar.stillValid(player);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == RadarMenu.BUTTON_TOGGLE_VIEW) {
            if (this.pos != null && player instanceof ServerPlayer serverPlayer
                    && player.level().getBlockEntity(this.pos) instanceof RadarEntity radar) {
                radar.openSlots(serverPlayer);
            }
            return true;
        }
        if (this.pos == null) return false;
        if (!(player.level().getBlockEntity(this.pos) instanceof RadarEntity radar) || !radar.stillValid(player)) return false;
        return radar.handleButton(id);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
