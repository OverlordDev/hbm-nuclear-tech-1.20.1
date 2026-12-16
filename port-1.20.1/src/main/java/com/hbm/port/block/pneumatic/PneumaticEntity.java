package com.hbm.port.block.pneumatic;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.api.rtty.ROR;
import com.hbm.port.api.rtty.RTTYSystem;
import com.hbm.port.block.pneumatic.PneumaticRegistration.Kind;
import com.hbm.port.block.signals.RadioEndpoint;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.slopperradiolysis.BedrockOreItem;
import com.hbm.port.sound.HbmSounds;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.RangedWrapper;

public final class PneumaticEntity extends BlockEntity implements MenuProvider, IFluidStandardReceiver, RadioEndpoint.Interactive {
    static final int CAPACITY = 100_000;
    public static final int SLOT_DELAY = 10;
    static final int[] RANGE = {0, 10, 25, 100, 250, 1000};
    final Kind kind;
    final SimpleContainer items;
    final HbmFluidTank air = new HbmFluidTank(HbmFluids.AIR, 4000).withPressure(1);
    final int[] amounts = new int[3], delays = new int[9], patterns = new int[15];
    Direction input, output;
    BlockState paint;
    boolean hidden, whitelist, redstone, continuous, lastRedstone, keep;
    /** Original exporter RoR state: ignore ghost filters and use {@link #rorFilters}. */
    public boolean rorConfiguredMode;
    public final short[][] rorFilters = new short[9][3];
    int sendOrder, receiveOrder, counter, soundDelay, requestMode;
    private Component name;
    private LazyOptional<IItemHandler> handler = LazyOptional.of(this::automation);

    PneumaticEntity(BlockPos pos, BlockState state) {
        super(PneumaticRegistration.ENTITY.get(), pos, state);
        kind = ((PneumaticBlock) state.getBlock()).kind;
        items = new SimpleContainer(kind.slots) {
            @Override public void setItem(int index, ItemStack stack) {
                if (kind == Kind.MONO && amounts[index] > 0) return;
                super.setItem(index, stack);
                if (kind == Kind.IMPORTER && !stack.isEmpty()) delays[index] = Math.max(1, delays[index]);
            }
        };
        items.addListener(inv -> setChanged());
    }

    private IItemHandler automation() {
        int start = kind == Kind.EXPORTER ? 9 : 0;
        return new RangedWrapper(new InvWrapper(items), start, start + 9) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return kind == Kind.EXPORTER ? stack : super.insertItem(slot, stack, simulate);
            }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                return kind == Kind.IMPORTER && super.isItemValid(slot, stack);
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return kind == Kind.IMPORTER ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
            }
        };
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && (kind == Kind.IMPORTER || kind == Kind.EXPORTER)) return handler.cast();
        return super.getCapability(cap, side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); handler.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); handler = LazyOptional.of(this::automation); }
    @Override public HbmFluidTank[] getReceivingTanks() {
        return kind.storage() || input != null ? new HbmFluidTank[]{air} : HbmFluidTank.EMPTY_ARRAY;
    }
    @Override public HbmFluidTank[] getAllTanks() { return kind.tube() ? new HbmFluidTank[]{air} : getReceivingTanks(); }
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return type == HbmFluids.AIR && side != null && (kind.storage() || input != null && input != side && output != side);
    }
    @Override public long getReceiverSpeed(HbmFluid type, int pressure) {
        return kind.tube() ? Mth.clamp((4000 - air.getFill()) / 25, 1, 100) : IFluidStandardReceiver.super.getReceiverSpeed(type, pressure);
    }
    @Override public long transferFluid(HbmFluid type, int pressure, long amount) {
        long remainder = IFluidStandardReceiver.super.transferFluid(type, pressure, amount);
        if (remainder != amount) setChanged();
        return remainder;
    }
    int range() { return RANGE[air.getPressure()]; }

    void tick() {
        if (kind.storage()) {
            int fill = air.getFill();
            if (fill > 0) {
                air.setFill(fill - (fill * 9 / 4000 + 1));
                setChanged();
            }
        } else if (kind == Kind.IMPORTER) {
            PneumaticNetwork net = null;
            for (int i = 0; i < 9; i++) {
                if (delays[i] > 0) { delays[i]--; continue; }
                ItemStack stack = items.getItem(i);
                if (stack.isEmpty()) continue;
                if (net == null) net = new PneumaticNetwork(this);
                int moved = net.deposit(stack, stack.getCount());
                if (moved == 0) delays[i] = 100;
                else items.removeItem(i, moved);
            }
        } else if (kind == Kind.EXPORTER) {
            for (int i = 0; i < 9; i++) if (delays[i] > 0) { delays[i]--; setChanged(); }
            boolean powered = level.hasNeighborSignal(worldPosition);
            if (continuous || powered && !lastRedstone) request(!continuous);
            if (lastRedstone != powered) { lastRedstone = powered; setChanged(); }
        } else if (kind.tube()) {
            if (soundDelay > 0) soundDelay--;
            if (input == null || air.getFill() < 50 || level.hasNeighborSignal(worldPosition) != redstone
                    || (int) (level.getGameTime() + PneumaticNetwork.identifier(worldPosition)) % 5 != 0) return;
            IItemHandler source = PneumaticNetwork.inventory(this, input);
            if (source == null) return;
            if (new PneumaticNetwork(this).send(source)) {
                air.setFill(air.getFill() - 50);
                if (soundDelay <= 0) {
                    HbmSounds.play(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                            "weapon.reload.tubeFwoomp", 0.25F, 0.9F + level.random.nextFloat() * 0.2F);
                    soundDelay = 20;
                }
            }
            counter++;
            setChanged();
        }
    }

    public ItemStack getItem(int slot) { return this.items.getItem(slot); }
    void setItem(int slot, ItemStack stack) { this.items.setItem(slot, stack); }

    public boolean isExporter() { return kind == Kind.EXPORTER; }

    private static ItemStack legacyStack(short itemId, short meta, int amount) {
        if (itemId < 0) return null;
        Item item = BuiltInRegistries.ITEM.byId(itemId);
        if (item == null || item == net.minecraft.world.item.Items.AIR) return null;
        ItemStack stack = new ItemStack(item, Math.max(1, amount));
        if (meta != 0) stack.setDamageValue(meta & 0xFFFF);
        return stack;
    }

    /** Exporter request filter: RoR configured filters in RoR mode, ghost slots otherwise. */
    ItemStack filterStack(int slot) {
        if (kind == Kind.EXPORTER && rorConfiguredMode) {
            if (slot < 0 || slot >= 9 || rorFilters[slot][2] <= 0) return ItemStack.EMPTY;
            ItemStack stack = legacyStack(rorFilters[slot][0], rorFilters[slot][1], rorFilters[slot][2]);
            return stack == null ? ItemStack.EMPTY : stack;
        }
        return items.getItem(slot);
    }

    /** Original {@code getAvailability(itemId, meta)} resolved against the port's loaded pneumatic network. */
    public long getAvailability(int itemId, int meta) {
        if (itemId < 0 || itemId > Short.MAX_VALUE || level == null) return 0L;
        Item item = BuiltInRegistries.ITEM.byId(itemId);
        if (item == null || item == net.minecraft.world.item.Items.AIR) return 0L;
        ItemStack key = new ItemStack(item);
        if (meta != 0) key.setDamageValue(meta & 0xFFFF);
        return new PneumaticNetwork(this).count(requestKey(key));
    }

    /** Original {@code requestSlot(slot, force)} for one exporter filter slot. */
    public boolean requestSlot(int slot, boolean force) {
        if (kind != Kind.EXPORTER || slot < 0 || slot >= 9 || level == null) return false;
        if (!force && delays[slot] > 0) return true;
        ItemStack filter = filterStack(slot);
        if (filter.isEmpty()) return false;
        int requestSize = filter.getCount();
        ItemStack key = requestKey(filter);
        ItemStack existing = items.getItem(slot + 9);
        int existingSize = 0;
        if (!existing.isEmpty()) {
            if (ItemStack.isSameItemSameTags(existing, key)) existingSize = existing.getCount();
            else return false;
        }
        int capacityLeft = key.getMaxStackSize() - existingSize;
        if (capacityLeft < requestSize && requestMode != 0) return false;
        long available = new PneumaticNetwork(this).count(key);
        if (available < requestSize && requestMode != 0) return false;
        if (available <= 0L) return false;
        int toPull = (int) Math.min(Math.min(requestSize, available), capacityLeft);
        if (toPull <= 0) return false;
        int pulled = new PneumaticNetwork(this).withdraw(key, toPull);
        if (pulled <= 0) return false;
        items.setItem(slot + 9, key.copyWithCount(existingSize + pulled));
        setChanged();
        return true;
    }

    /** Original {@code getFunctionInfo} of TileEntityPneumoStorageExporter. */
    public String[] getFunctionInfo() {
        return new String[]{
                "FUN:setfilter!slot:itemid:itemmeta:amount",
                "FUN:setcontinuous!on/off",
                "FUN:request",
                "FUN:requestslot!slot",
                "FUN:checkavailability!itemid:itemmeta:returnchannel"
        };
    }

    @Override
    public void runRORFunction(String name, String[] params) {
        if (kind != Kind.EXPORTER) return;
        if ("FUN:setfilter".equals(name) && params.length == 4) {
            int slot = ROR.parseInt(params[0], 1, 9) - 1;
            int itemId = ROR.parseInt(params[1], 0, Short.MAX_VALUE);
            int meta = ROR.parseInt(params[2], 0, Short.MAX_VALUE);
            int amount = ROR.parseInt(params[3], 1, 64);
            rorFilters[slot][0] = (short) itemId;
            rorFilters[slot][1] = (short) meta;
            rorFilters[slot][2] = (short) amount;
            setChanged();
            return;
        }
        if ("FUN:setcontinuous".equals(name) && params.length == 1) {
            continuous = ROR.parseBool(params[0]);
            setChanged();
            return;
        }
        if ("FUN:request".equals(name)) {
            request(true);
            return;
        }
        if ("FUN:requestslot".equals(name) && params.length == 1) {
            int slot = ROR.parseInt(params[0], 1, 9) - 1;
            if (!requestSlot(slot, true)) delays[slot] = SLOT_DELAY;
            return;
        }
        if ("FUN:checkavailability".equals(name) && params.length == 3) {
            int itemId = ROR.parseInt(params[0], 0, Short.MAX_VALUE);
            int meta = ROR.parseInt(params[1], 0, Short.MAX_VALUE);
            String ret = params[2];
            long availability = getAvailability(itemId, meta);
            if (level != null) RTTYSystem.broadcast(level, ret, availability + "");
        }
    }

    private static ItemStack requestKey(ItemStack filter) {
        ItemStack key = new ItemStack(filter.getItem());
        if (filter.isDamageableItem() || filter.getDamageValue() != 0) key.setDamageValue(filter.getDamageValue());
        if (filter.getItem() instanceof BedrockOreItem && BedrockOreItem.meta(filter) != 0) {
            key.getOrCreateTag().putInt(BedrockOreItem.TAG_VARIANT, BedrockOreItem.meta(filter));
            key.getOrCreateTag().putInt("CustomModelData", BedrockOreItem.meta(filter));
        }
        return key;
    }

    void request(boolean force) {
        PneumaticNetwork net = null;
        int[] planned = new int[9];
        for (int i = 0; i < 9; i++) {
            ItemStack filter = filterStack(i);
            if (!force && delays[i] > 0) {
                if (requestMode == 2 && !filter.isEmpty()) return;
                continue;
            }
            if (filter.isEmpty()) {
                if (requestMode != 2) delays[i] = 10;
                continue;
            }
            if (net == null) net = new PneumaticNetwork(this);
            ItemStack key = requestKey(filter);
            ItemStack existing = items.getItem(i + 9);
            int room = existing.isEmpty() || ItemStack.isSameItemSameTags(existing, key) ? key.getMaxStackSize() - existing.getCount() : 0;
            long available = net.count(key);
            for (int j = 0; j < i; j++) {
                if (planned[j] > 0 && ItemStack.isSameItemSameTags(requestKey(filterStack(j)), key)) available -= planned[j];
            }
            int amount = (int) Math.min(Math.min(room, available), filter.getCount());
            if (amount <= 0 || requestMode != 0 && amount < filter.getCount()) {
                delays[i] = 10;
                setChanged();
                if (requestMode == 2) return;
            } else planned[i] = amount;
        }
        for (int i = 0; i < 9; i++) if (planned[i] > 0) {
            ItemStack key = requestKey(filterStack(i));
            key.setCount(items.getItem(i + 9).getCount() + net.withdraw(key, planned[i]));
            items.setItem(i + 9, key);
        }
    }

    void rotatePort(boolean eject) {
        Direction current = eject ? output : input;
        Direction next = null;
        for (int i = current == null ? 0 : current.ordinal() + 1; i < 6; i++) {
            Direction d = Direction.values()[i];
            if (d != (eject ? input : output) && PneumaticNetwork.inventory(this, d) != null) { next = d; break; }
        }
        if (eject) output = next;
        else input = next;
    }

    static List<String> tags(ItemStack filter) {
        return filter.getTags().map(tag -> tag.location().toString()).sorted().toList();
    }
    void pattern(int i, boolean cycle) {
        ItemStack stack = items.getItem(i);
        List<String> tags = tags(stack);
        boolean ore = stack.getItem() instanceof BedrockOreItem;
        if (cycle) {
            patterns[i] = ore && patterns[i] == 0 ? -1 : patterns[i] == -1 ? 1 : (patterns[i] + 1) % (2 + tags.size());
            setChanged();
            return;
        }
        patterns[i] = ore ? -1 : 1;
        for (String prefix : List.of("ingots", "storage_blocks", "dusts", "nuggets", "plates")) {
            for (int j = 0; j < tags.size(); j++) if (tags.get(j).startsWith("forge:" + prefix + "/")) {
                patterns[i] = j + 2;
                return;
            }
        }
    }
    boolean allows(ItemStack stack) {
        for (int i = 0; i < 15; i++) {
            ItemStack filter = items.getItem(i);
            if (filter.isEmpty()) continue;
            int mode = patterns[i];
            if (mode < 2 && stack.is(filter.getItem())) {
                if (mode == 1) return whitelist;
                if (filter.getItem() instanceof BedrockOreItem) {
                    int shift = mode == -1 ? 4 : 0;
                    if (BedrockOreItem.meta(stack) >> shift == BedrockOreItem.meta(filter) >> shift) return whitelist;
                } else if (stack.getDamageValue() == filter.getDamageValue()) return whitelist;
            }
            if (mode >= 2) {
                List<String> tags = tags(filter);
                if (mode - 2 < tags.size() && tags(stack).contains(tags.get(mode - 2))) return whitelist;
            }
        }
        return !whitelist;
    }

    @Override public Component getDisplayName() {
        String id = kind.name().toLowerCase(Locale.ROOT);
        return name != null ? name : Component.translatable(kind.tube() ? "container.pneumoTube" : "container.pneumoStorage" + Character.toUpperCase(id.charAt(0)) + id.substring(1));
    }
    @Override public PneumaticMenu createMenu(int id, Inventory inv, Player player) { return new PneumaticMenu(id, inv, this); }

    private void writeItems(CompoundTag tag) {
        for (int i = 0; i < kind.slots; i++) if (!items.getItem(i).isEmpty()) {
            tag.put("slot" + i, items.getItem(i).save(new CompoundTag()));
            if (kind == Kind.MONO) tag.putInt("amount" + i, amounts[i]);
        }
        if (name != null) tag.putString("CustomName", Component.Serializer.toJson(name));
    }
    private void readItems(CompoundTag tag) {
        Arrays.fill(amounts, 0);
        for (int i = 0; i < kind.slots; i++) {
            items.setItem(i, ItemStack.of(tag.getCompound("slot" + i)));
            if (kind == Kind.MONO) amounts[i] = Mth.clamp(tag.getInt("amount" + i), 0, CAPACITY);
        }
        name = tag.contains("CustomName") ? Component.Serializer.fromJson(tag.getString("CustomName")) : null;
    }
    ItemStack pack() {
        ItemStack result = new ItemStack(kind.block());
        CompoundTag tag = new CompoundTag();
        writeItems(tag);
        tag.remove("CustomName");
        if (!tag.isEmpty()) result.setTag(tag);
        if (name != null) result.setHoverName(name);
        return result;
    }
    void unpack(ItemStack stack) {
        if (stack.hasTag()) readItems(stack.getTag());
        if (kind == Kind.CLUTTER && stack.hasCustomHoverName()) name = stack.getHoverName();
        setChanged();
    }
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        if (input != null) tag.putInt("in", input.ordinal());
        if (output != null) tag.putInt("out", output.ordinal());
        if (paint != null) tag.put("paint", NbtUtils.writeBlockState(paint));
        tag.putBoolean("hidden", hidden);
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.merge(getUpdateTag());
        writeItems(tag);
        air.writeToNBT(tag, "tank");
        tag.putBoolean("whitelist", whitelist);
        tag.putBoolean("redstone", redstone);
        tag.putInt("sendOrder", sendOrder);
        tag.putInt("receiveOrder", receiveOrder);
        tag.putInt("counter", counter);
        if (kind.tube()) for (int i = 0; i < 15; i++) {
            if (items.getItem(i).isEmpty()) continue;
            List<String> names = tags(items.getItem(i));
            int mode = patterns[i];
            String value = switch (mode) {
                case -1 -> "bedrock";
                case 1 -> "wildcard";
                default -> mode >= 2 && mode - 2 < names.size() ? names.get(mode - 2) : "exact";
            };
            tag.putString("mode" + i, value);
        }
        tag.putBoolean("continuous", continuous);
        tag.putBoolean("lastRedstone", lastRedstone);
        tag.putInt("requestMode", requestMode);
        if (kind == Kind.EXPORTER) {
            tag.putIntArray("delays", delays);
            /* Original TileEntityPneumoStorageExporter NBT keys. */
            tag.putBoolean("continuousRequest", continuous);
            tag.putBoolean("rorConfiguredMode", rorConfiguredMode);
            for (int i = 0; i < 9; i++) {
                tag.putShort("filter_" + i + "_0", rorFilters[i][0]);
                tag.putShort("filter_" + i + "_1", rorFilters[i][1]);
                tag.putShort("filter_" + i + "_2", rorFilters[i][2]);
            }
            tag.putIntArray("slotDelay", delays);
        }
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        input = tag.contains("in") ? Direction.from3DDataValue(tag.getInt("in")) : null;
        output = tag.contains("out") ? Direction.from3DDataValue(tag.getInt("out")) : null;
        paint = tag.contains("paint") ? NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("paint")) : null;
        hidden = tag.getBoolean("hidden");
        if (!tag.contains("tank")) return;
        readItems(tag);
        air.withPressure(Mth.clamp(tag.getInt("tank_p"), 1, 5)).setFill(tag.getInt("tank"));
        whitelist = tag.getBoolean("whitelist");
        redstone = tag.getBoolean("redstone");
        sendOrder = tag.getInt("sendOrder");
        receiveOrder = tag.getInt("receiveOrder");
        counter = tag.getInt("counter");
        continuous = tag.contains("continuous") ? tag.getBoolean("continuous") : tag.getBoolean("continuousRequest");
        lastRedstone = tag.getBoolean("lastRedstone");
        requestMode = tag.getInt("requestMode");
        if (tag.getIntArray("delays").length == 9) System.arraycopy(tag.getIntArray("delays"), 0, delays, 0, 9);
        else if (tag.getIntArray("slotDelay").length == 9) System.arraycopy(tag.getIntArray("slotDelay"), 0, delays, 0, 9);
        if (kind == Kind.EXPORTER) {
            rorConfiguredMode = tag.getBoolean("rorConfiguredMode");
            for (int i = 0; i < 9; i++) {
                rorFilters[i][0] = tag.getShort("filter_" + i + "_0");
                rorFilters[i][1] = tag.getShort("filter_" + i + "_1");
                rorFilters[i][2] = tag.getShort("filter_" + i + "_2");
            }
        }
        if (kind.tube()) for (int i = 0; i < 15; i++) {
            String value = tag.getString("mode" + i);
            patterns[i] = switch (value) {
                case "bedrock" -> -1;
                case "wildcard" -> 1;
                case "exact", "" -> 0;
                default -> {
                    int index = tags(items.getItem(i)).indexOf(value);
                    yield index < 0 ? 0 : index + 2;
                }
            };
        }
    }
}
