package com.hbm.port.block.machines3;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.foundry.FoundryAcceptor;
import com.hbm.port.machine.foundry.ItemMold;
import com.hbm.port.machine.foundry.ItemScraps;
import com.hbm.port.machine.foundry.MoltenMaterial;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

final class MachineEntity extends BlockEntity implements IEnergyReceiver, IFluidStandardTransceiver, FoundryAcceptor, IFluidCopiable{
    BlockPos core;
    boolean removing;
    final boolean mill, caster, intake, thresher;
    final SimpleContainer inventory;
    final HbmFluidTank input, output;
    long power, lastProgressTick;
    RockRecipes recipe;
    double progress;
    MoltenMaterial metal;
    int amount;
    boolean on, suspended;
    float angle;
    float rotation, speed, previousAngle;
    boolean running;
    private boolean sentRunning;
    private float sentAngle;
    private int sentAmount, sentCost, sentColor;
    int renderCost, renderColor;
    int phase, delay;
    private LazyOptional<IItemHandler> automation = LazyOptional.of(this::handler);

    MachineEntity(BlockPos pos, BlockState state) {
        super(Machines3Registration.ENTITY.get(), pos, state);
        core = pos;
        mill = state.is(Machines3Registration.MILL.get());
        caster = state.is(Machines3Registration.CASTER.get());
        intake = state.is(Machines3Registration.INTAKE.get());
        thresher = state.is(Machines3Registration.THRESHER.get());
        inventory = new SimpleContainer(state.getValue(MachineBlock.PART) ? 0 : mill ? 8 : caster ? 7 : 0) {
            @Override public boolean canPlaceItem(int slot, ItemStack stack) {
                if (caster) return slot == 0 && stack.getItem() instanceof ItemMold;
                if (slot == 0) return stack.getItem() instanceof IBatteryItem;
                if (slot == 1) return stack.is(AssemblyRegistration.BLUEPRINTS.get());
                if (slot != 2 || recipe == null) return false;
                return recipe.matches(stack) || recipe.yield() > 0 && RockRecipes.ALL.stream().anyMatch(r -> r.yield() > 0 && r.matches(stack));
            }
        };
        inventory.addListener(c -> setChanged());
        input = new HbmFluidTank(caster ? HbmFluids.WATER : thresher ? HbmFluids.WOODOIL : HbmFluids.NONE,
                caster ? 64000 : thresher ? 100 : mill ? 4000 : 0);
        output = new HbmFluidTank(caster ? HbmFluids.SPENTSTEAM : intake ? HbmFluids.AIR : HbmFluids.NONE,
                caster ? 64000 : intake ? 1000 : mill ? 4000 : 0);
    }

    MachineEntity root() {
        if (!getBlockState().getValue(MachineBlock.PART)) return this;
        if (level == null || !level.isLoaded(core) || !(level.getBlockEntity(core) instanceof MachineEntity root)) return null;
        return !root.getBlockState().getValue(MachineBlock.PART) && root.getBlockState().is(getBlockState().getBlock()) ? root : null;
    }

    private boolean port() {
        if (thresher || intake) return true;
        BlockPos delta = worldPosition.subtract(core);
        if (delta.getY() != 0) return false;
        int x = Math.abs(delta.getX()), z = Math.abs(delta.getZ());
        if (mill) return x + z == 3 && x * z == 2;
        int distance = getBlockState().getValue(MachineBlock.FACING).getAxis() == Direction.Axis.X ? x : z;
        return caster && (distance == 1 || distance == 5);
    }

    @Override public boolean isLoaded() { return !isRemoved() && level != null && root() != null; }
    @Override public boolean canConnect(Direction side) {
        return side != null && side.getAxis().isHorizontal() && (intake || mill && port());
    }
    @Override public boolean canConnect(HbmFluid fluid, Direction side) {
        MachineEntity r = root();
        if (r == null || !port() || side == null || !side.getAxis().isHorizontal() || fluid == HbmFluids.NONE) return false;
        if ((thresher || caster) && side.getAxis() == getBlockState().getValue(MachineBlock.FACING).getAxis()) return false;
        return fluid == r.input.getTankType() || fluid == r.output.getTankType();
    }
    @Override public long getPower() { MachineEntity r = root(); return r == null ? 0 : r.power; }
    @Override public long getMaxPower() { return intake ? 2000 : mill ? Math.max(2500, getPower()) : 0; }
    @Override public void setPower(long value) {
        MachineEntity r = root();
        if (r == null) return;
        r.power = Math.max(0, Math.min(value, getMaxPower()));
        r.setChanged();
    }
    @Override public HbmFluidTank[] getAllTanks() {
        MachineEntity r = root();
        if (r == null) return HbmFluidTank.EMPTY_ARRAY;
        if (mill || caster) return new HbmFluidTank[]{r.input, r.output};
        return intake ? getSendingTanks() : getReceivingTanks();
    }
    @Override public HbmFluidTank[] getReceivingTanks() {
        MachineEntity r = root();
        return r != null && (mill || thresher || caster) ? new HbmFluidTank[]{r.input} : HbmFluidTank.EMPTY_ARRAY;
    }
    @Override public HbmFluidTank[] getSendingTanks() {
        MachineEntity r = root();
        return r != null && (mill || intake || caster) ? new HbmFluidTank[]{r.output} : HbmFluidTank.EMPTY_ARRAY;
    }

    /// COPY TOOL ///

    /** Only the thresher was copiable in the original; the other kinds copy nothing. */
    @Override public int[] getFluidIDToCopy() {
        return thresher ? IFluidCopiable.super.getFluidIDToCopy() : new int[0];
    }

    @Override public HbmFluidTank getTankToPaste() {
        return thresher ? IFluidCopiable.super.getTankToPaste() : null;
    }

    @Override public CompoundTag getSettings(Level level, BlockPos pos) {
        return thresher && root() != null ? IFluidCopiable.super.getSettings(level, pos) : null;
    }

    @Override public void pasteSettings(CompoundTag nbt, int index, Level level,
            @javax.annotation.Nullable net.minecraft.world.entity.player.Player player, BlockPos pos) {
        IFluidCopiable.super.pasteSettings(nbt, index, level, player, pos);
        MachineEntity r = root();
        if (r != null) r.setChanged();
    }
    @Override public long transferFluid(HbmFluid fluid, int pressure, long amount) {
        long remaining = IFluidStandardTransceiver.super.transferFluid(fluid, pressure, amount);
        if (remaining != amount && root() != null) root().setChanged();
        return remaining;
    }
    @Override public void useUpFluid(HbmFluid fluid, int pressure, long amount) {
        IFluidStandardTransceiver.super.useUpFluid(fluid, pressure, amount);
        if (root() != null) root().setChanged();
    }

    private IItemHandler handler() {
        return new InvWrapper(inventory) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return mill && slot == 2 ? super.insertItem(slot, stack, simulate) : stack;
            }
            @Override public ItemStack extractItem(int slot, int count, boolean simulate) {
                if (caster ? slot == 0 : slot < 2 || slot < 5 && inventory.canPlaceItem(slot, inventory.getItem(slot))) return ItemStack.EMPTY;
                return super.extractItem(slot, count, simulate);
            }
        };
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER && (mill || caster) && port()) {
            MachineEntity r = root();
            if (r != null) return r.automation.cast();
        }
        return super.getCapability(capability, side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); automation.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); automation = LazyOptional.of(this::handler); }

    @Override public AABB getRenderBoundingBox() { return INFINITE_EXTENT_AABB; }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("running", running);
        tag.putFloat("angle", angle);
        if (caster && !getBlockState().getValue(MachineBlock.PART)) {
            tag.putInt("amount", amount);
            tag.putInt("cost", mold() == null ? 0 : mold().getCost());
            tag.putInt("color", metal == null ? 0 : metal.moltenColor());
        }
        return tag;
    }
    @Override public void handleUpdateTag(CompoundTag tag) {
        running = tag.getBoolean("running");
        angle = tag.getFloat("angle");
        amount = tag.getInt("amount");
        renderCost = tag.getInt("cost");
        renderColor = tag.getInt("color");
    }
    @Override public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag());
    }
    void animate() {
        if ((intake || thresher) && running && !sentRunning) MachineRenderer.loop(this);
        sentRunning = running;
        previousAngle = angle;
        if (mill) speed = Mth.clamp(speed + (running ? .1F : -.1F), 0, 15);
        else speed = !running ? 0 : intake ? 45 : thresher && angle > 0 ? 15 : 0;
        rotation = (rotation + speed) % 360;
    }
    void tick() {
        process();
        if (intake) running = power >= 100;
        if (thresher) running = on && !suspended;
        int cost = caster && mold() != null ? mold().getCost() : 0;
        int color = metal == null ? 0 : metal.moltenColor();
        if (running == sentRunning && angle == sentAngle && amount == sentAmount && cost == sentCost && color == sentColor) return;
        sentRunning = running;
        sentAngle = angle;
        sentAmount = amount;
        sentCost = cost;
        sentColor = color;
        level.sendBlockUpdated(core, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
    private void process() {
        if (intake) {
            if (power < 100) return;
            output.setFill(1000);
            power -= 100;
        } else if (mill) {
            if (!inventory.getItem(0).isEmpty()) power = BatteryEntity.chargeTEFromItems(NonNullList.withSize(1, inventory.getItem(0)), 0, power, getMaxPower());
            long before = power;
            if (recipe != null) recipe.tick(this);
            else if (inventory.getItem(0).isEmpty()) return;
            running = before > power;
            int identity = (core.getY() + core.getZ() * 27644437) * 27644437 + core.getX();
            if (running && (level.getGameTime() + identity) % 3 == 0) {
                Block block = Block.byItem(Machines3Registration.item(recipe.input().isEmpty() ? "minecraft:air" : recipe.input()));
                SoundType sound = block.defaultBlockState().isAir() ? SoundType.STONE : block.defaultBlockState().getSoundType();
                level.playSound(null, core.above(), sound.getStepSound(), SoundSource.BLOCKS, 1, .75F);
            }
        } else if (caster) {
            if (amount == 0 && metal == null) return;
            cast(level.getDayTime());
        } else if (thresher) {
            if (suspended || !on && level.getGameTime() % 20 != 0) return;
            Thresher.tick(this, level.getGameTime());
        }
        setChanged();
    }

    ItemMold.Mold mold() {
        return caster && inventory.getItem(0).getItem() instanceof ItemMold ? ItemMold.getMold(inventory.getItem(0)) : null;
    }
    int capacity() { return mold() == null ? 50000 : mold().getCost() * 10; }
    ItemStack scraps(int count) {
        if (count <= 0 || metal == null) return ItemStack.EMPTY;
        ItemStack stack = ItemScraps.create(new MoltenStack(metal, count));
        amount -= count;
        if (amount == 0) metal = null;
        return stack;
    }
    @Override public boolean canAcceptPartialFlow(Level world, BlockPos pos, Direction side, MoltenStack stack) { return false; }
    @Override public MoltenStack flow(Level world, BlockPos pos, Direction side, MoltenStack stack) { return stack; }
    @Override public boolean canAcceptPartialPour(Level world, BlockPos pos, double x, double y, double z, Direction side, MoltenStack stack) {
        MachineEntity r = root();
        return caster && side == Direction.UP && r != null && pos.getY() == core.getY() + 2 && pos.equals(worldPosition)
                && r.mold() != null && (r.metal == null || r.metal == stack.material) && r.amount < r.mold().getCost() * 9;
    }
    @Override public MoltenStack pour(Level world, BlockPos pos, double x, double y, double z, Direction side, MoltenStack stack) {
        if (!canAcceptPartialPour(world, pos, x, y, z, side, stack)) return stack;
        MachineEntity r = root();
        int take = Math.min(r.mold().getCost() * 9 - r.amount, stack.amount);
        r.metal = stack.material;
        r.amount += take;
        r.setChanged();
        if (take == stack.amount) return null;
        r.lastProgressTick = world.getDayTime();
        stack.amount -= take;
        return stack;
    }

    void cast(long time) {
        if (amount > capacity()) Block.popResource(level, core.above(2), scraps(amount - capacity()));
        if (amount == 0) metal = null;
        ItemMold.Mold mold = mold();
        if (metal == null || mold == null) return;
        ItemStack product = mold.getOutput(metal);
        if (product == null || product.isEmpty()) return;
        int cost = mold.getCost(), water = 5 * cost, room = 0;
        for (int i = 1; i <= 6; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty() || ItemStack.isSameItemSameTags(product, stack)) room += product.getMaxStackSize() - stack.getCount();
        }
        int casts = Math.min(Math.min(room / product.getCount(), amount / cost),
                Math.min(input.getFill() / water, (output.getMaxFill() - output.getFill()) / water));
        if (casts == 0 || casts < 9 && time < lastProgressTick + 200) return;
        int left = product.getCount() * casts;
        for (int i = 1; i <= 6 && left > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && !ItemStack.isSameItemSameTags(product, stack)) continue;
            int add = Math.min(left, product.getMaxStackSize() - stack.getCount());
            inventory.setItem(i, product.copyWithCount(stack.getCount() + add));
            left -= add;
        }
        amount -= casts * cost;
        input.setFill(input.getFill() - casts * water);
        output.setFill(output.getFill() + casts * water);
        lastProgressTick = time;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("core", core.asLong());
        if (!worldPosition.equals(core)) return;
        if (mill || caster) {
            NonNullList<ItemStack> items = NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
            for (int i = 0; i < items.size(); i++) items.set(i, inventory.getItem(i));
            ContainerHelper.saveAllItems(tag, items);
            input.writeToNBT(tag, mill ? "i0" : "w");
            output.writeToNBT(tag, mill ? "o0" : "s");
        }
        if (mill || intake) tag.putLong("power", power);
        if (mill) {
            tag.putLong("maxPower", getMaxPower());
            tag.putString("recipe0", recipe == null ? "null" : recipe.id());
            tag.putDouble("progress0", progress);
        } else if (caster) {
            tag.putInt("type", metal == null ? -1 : metal.id());
            tag.putInt("amount", amount);
            tag.putLong("t", lastProgressTick);
        } else if (intake) output.writeToNBT(tag, "compair");
        else if (thresher) {
            input.writeToNBT(tag, "t");
            tag.putBoolean("isOn", on);
            tag.putBoolean("isSuspended", suspended);
            tag.putFloat("angle", angle);
            tag.putInt("state", phase);
        }
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        core = tag.contains("core") ? BlockPos.of(tag.getLong("core")) : worldPosition;
        if (!core.equals(worldPosition)) return;
        if (mill || caster) {
            NonNullList<ItemStack> items = NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag, items);
            for (int i = 0; i < items.size(); i++) inventory.setItem(i, items.get(i));
            input.readFromNBT(tag, mill ? "i0" : "w");
            output.readFromNBT(tag, mill ? "o0" : "s");
        }
        power = tag.getLong("power");
        if (mill) {
            recipe = RockRecipes.ALL.stream().filter(r -> r.id().equals(tag.getString("recipe0"))).findFirst().orElse(null);
            progress = tag.getDouble("progress0");
        } else if (caster) {
            metal = MoltenMaterials.byId(tag.getInt("type"));
            amount = tag.getInt("amount");
            lastProgressTick = tag.getLong("t");
        } else if (intake) output.readFromNBT(tag, "compair");
        else if (thresher) {
            input.readFromNBT(tag, "t");
            on = tag.getBoolean("isOn");
            suspended = tag.getBoolean("isSuspended");
            angle = tag.getFloat("angle");
            phase = tag.getInt("state");
        }
    }
}
