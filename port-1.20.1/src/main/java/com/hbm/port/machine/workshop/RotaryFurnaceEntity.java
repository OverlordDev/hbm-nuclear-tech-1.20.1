package com.hbm.port.machine.workshop;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.pollution.PollutionSources;
import com.hbm.port.pollution.TileEntityMachinePolluting;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.module.ModuleBurnTime;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityMachineRotaryFurnace}.
 *
 * <p>Values are the original ones: five slots (three inputs, fluid identifier, solid fuel), three
 * tanks (16,000 mB {@code NONE}, 12,000 mB {@code STEAM}, 120 mB {@code SPENTSTEAM}), the original
 * {@link ModuleBurnTime} table, {@code burnTime = burnTime(fuel) / 2},
 * {@code processSpeed = max(burnHeat, 1)} and
 * {@code steamUseMult = 10 * log10(processSpeed) + 1}. The molten output is the original
 * {@code MaterialStack}: a material and an amount in material units, capped at
 * {@code MaterialShapes.BLOCK.q(16) = 10,368}.</p>
 *
 * <p>The original {@code super(5, 50)} smoke buffer is ported (pollution2 slice): while
 * progressing with burn time left, {@code pollute(SOOT, SOOT_PER_SECOND / 10)} fills the 50 mB
 * smoke tank and the {@code smoke} tank joins the sending tanks for a ducted smokestack.</p>
 *
 * <p>Not ported, documented in {@code merge/workshops/NOTES.md}:
 * {@code CrucibleUtil} pouring and the foundry particle packet (the port has no crucible acceptor,
 * so the output buffer never empties and blocks at {@code maxOutput}, exactly like a furnace whose
 * casting target is full), the configurable burn module and the client particles/animation.</p>
 */
public class RotaryFurnaceEntity extends TileEntityMachinePolluting implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IFluidCopiable{
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 2, worldPosition.getY(), worldPosition.getZ() - 2,
                worldPosition.getX() + 3, worldPosition.getY() + 5, worldPosition.getZ() + 3);
    }

    /** {@code super(5, 50)}. */
    public static final int INVENTORY_SIZE = 5;
    /** {@code new FluidTank(Fluids.NONE, 16_000)}, {@code STEAM 12_000}, {@code SPENTSTEAM 120}. */
    public static final int TANK_INPUT_CAPACITY = 16_000;
    public static final int TANK_STEAM_CAPACITY = 12_000;
    public static final int TANK_SPENT_CAPACITY = 120;
    /** {@code maxOutput = MaterialShapes.BLOCK.q(16)}. */
    public static final int MAX_OUTPUT = RotaryMaterial.MAX_OUTPUT;
    public static final int RETURN_PER_STEAM = 100;

    public static final int SLOT_INPUT_1 = 0;
    public static final int SLOT_INPUT_2 = 1;
    public static final int SLOT_INPUT_3 = 2;
    public static final int SLOT_FLUID_ID = 3;
    public static final int SLOT_FUEL = 4;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_BURN_TIME_LOW = 1;
    public static final int DATA_BURN_TIME_HIGH = 2;
    public static final int DATA_MAX_BURN_TIME_LOW = 3;
    public static final int DATA_MAX_BURN_TIME_HIGH = 4;
    public static final int DATA_OUTPUT_TYPE = 5;
    public static final int DATA_OUTPUT_AMOUNT_LOW = 6;
    public static final int DATA_OUTPUT_AMOUNT_HIGH = 7;
    public static final int DATA_INPUT_FILL = 8;
    public static final int DATA_INPUT_TYPE = 9;
    public static final int DATA_STEAM_FILL = 10;
    public static final int DATA_SPENT_FILL = 11;
    public static final int DATA_STEAM_USED_LOW = 12;
    public static final int DATA_STEAM_USED_HIGH = 13;
    public static final int DATA_PROGRESSING = 14;
    public static final int DATA_COUNT = 15;

    /** {@code TileEntityMachineRotaryFurnace.burnModule}, values unchanged. */
    public static final ModuleBurnTime BURN_MODULE = new ModuleBurnTime()
            .setCokeTimeMod(1.25)
            .setRocketTimeMod(1.5)
            .setSolidTimeMod(1.5)
            .setBalefireTimeMod(1.5)
            .setSolidHeatMod(1.5)
            .setRocketHeatMod(3)
            .setBalefireHeatMod(10);

    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_INPUT_CAPACITY),
            new HbmFluidTank(HbmFluids.STEAM, TANK_STEAM_CAPACITY),
            new HbmFluidTank(HbmFluids.SPENTSTEAM, TANK_SPENT_CAPACITY)
    };
    public boolean isProgressing;
    public float progress;
    public int burnTime;
    public double burnHeat = 1D;
    public int maxBurnTime;
    public int steamUsed = 0;
    @Nullable public RotaryMaterial outputMaterial;
    public int outputAmount;
    /** Original client animation state: {@code anim/lastAnim} and the synced burn-module step. */
    public int anim;
    public int lastAnim;
    public int animSpeed = 1;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;
    private int syncTimer;
    private boolean syncedProgressing;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> Math.min(1_000, (int) (progress * 1_000F));
                case DATA_BURN_TIME_LOW -> ShortSync.low(burnTime);
                case DATA_BURN_TIME_HIGH -> ShortSync.high(burnTime);
                case DATA_MAX_BURN_TIME_LOW -> ShortSync.low(maxBurnTime);
                case DATA_MAX_BURN_TIME_HIGH -> ShortSync.high(maxBurnTime);
                case DATA_OUTPUT_TYPE -> outputMaterial == null ? 0 : outputMaterial.id();
                case DATA_OUTPUT_AMOUNT_LOW -> ShortSync.low(outputAmount);
                case DATA_OUTPUT_AMOUNT_HIGH -> ShortSync.high(outputAmount);
                case DATA_INPUT_FILL -> tanks[0].getFill();
                case DATA_INPUT_TYPE -> tanks[0].getTankType().getId();
                case DATA_STEAM_FILL -> tanks[1].getFill();
                case DATA_SPENT_FILL -> tanks[2].getFill();
                case DATA_STEAM_USED_LOW -> ShortSync.low(steamUsed);
                case DATA_STEAM_USED_HIGH -> ShortSync.high(steamUsed);
                case DATA_PROGRESSING -> isProgressing ? 1 : 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public RotaryFurnaceEntity(BlockPos pos, BlockState state) {
        super(WorkshopRegistration.ROTARY_FURNACE_ENTITY.get(), pos, state, 50);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RotaryFurnaceEntity furnace) {
        furnace.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, RotaryFurnaceEntity furnace) {
        furnace.tickClientAnimation();
    }

    /** Original client branch: {@code lastAnim = anim; if (isProgressing) anim += animSpeed}. */
    public void tickClientAnimation() {
        this.lastAnim = this.anim;
        if (this.isProgressing) this.anim += this.animSpeed;
    }

    /** {@code TileEntityMachineRotaryFurnace.updateEntity}, server side, minus pouring. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        boolean changed = this.applyIdentifierSlot();
        RotaryFurnaceRecipe recipe = this.getRecipe();
        this.isProgressing = false;

        if (recipe != null) {
            if (this.burnTime <= 0 && !this.items.get(SLOT_FUEL).isEmpty()
                    && BURN_MODULE.getBurnTime(this.items.get(SLOT_FUEL)) > 0) {
                ItemStack fuel = this.items.get(SLOT_FUEL);
                this.burnHeat = BURN_MODULE.getHeatMod(fuel);
                this.maxBurnTime = this.burnTime = BURN_MODULE.getBurnTime(fuel) / 2;
                fuel.shrink(1);
                if (fuel.isEmpty()) this.items.set(SLOT_FUEL, ItemStack.EMPTY);
                this.setChanged();
            }

            float processSpeed = Math.max((float) this.burnHeat, 1);
            float steamUseMult = (float) (10 * Math.log10(processSpeed) + 1);

            if (this.canProcess(recipe, steamUseMult)) {
                this.progress += processSpeed / recipe.duration();

                this.tanks[1].setFill((int) (this.tanks[1].getFill() - recipe.steam() * steamUseMult));
                this.steamUsed += recipe.steam() * steamUseMult;
                this.isProgressing = true;

                if (this.progress >= 1F) {
                    this.progress -= 1F;
                    this.consumeItems(recipe);

                    if (this.outputMaterial == null) {
                        this.outputMaterial = recipe.output();
                        this.outputAmount = recipe.outputAmount();
                    } else {
                        this.outputAmount += recipe.outputAmount();
                    }
                    this.setChanged();
                }

                if (this.burnTime > 0) {
                    this.pollute(PollutionType.SOOT, PollutionSources.ROTARY_FURNACE_SOOT);
                    this.burnTime--;
                }

            } else {
                this.progress = 0;
            }

            if (this.steamUsed >= RETURN_PER_STEAM) {
                int steamReturn = this.steamUsed / RETURN_PER_STEAM;
                int canReturn = this.tanks[2].getMaxFill() - this.tanks[2].getFill();
                int doesReturn = Math.min(steamReturn, canReturn);
                this.steamUsed -= doesReturn * RETURN_PER_STEAM;
                this.tanks[2].setFill(this.tanks[2].getFill() + doesReturn);
            }

        } else {
            changed |= this.progress != 0F;
            this.progress = 0F;
        }

        this.animSpeed = (int) Math.max(BURN_MODULE.getHeatMod(this.items.get(SLOT_FUEL)), 1D);
        if (++this.syncTimer >= 50 || this.syncedProgressing != this.isProgressing) {
            this.syncTimer = 0;
            this.syncedProgressing = this.isProgressing;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
        if (changed) this.setChanged();
    }

    /** {@code tanks[0].setType(3, slots)}: a fluid identifier in slot 3 retypes the input tank. */
    private boolean applyIdentifierSlot() {
        ItemStack identifier = this.items.get(SLOT_FLUID_ID);
        if (identifier.isEmpty() || !(identifier.getItem() instanceof ItemFluidIdentifier)) return false;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
        if (this.tanks[0].getTankType() == type) return false;
        this.tanks[0].setTankType(type);
        return true;
    }

    /** {@code RotaryFurnaceRecipes.getRecipe(tanks[0].getTankType(), slots[0], slots[1], slots[2])}. */
    @Nullable
    public RotaryFurnaceRecipe getRecipe() {
        return RotaryFurnaceRecipes.find(this.level, this.tanks[0].getTankType(), this.items.get(SLOT_INPUT_1),
                this.items.get(SLOT_INPUT_2), this.items.get(SLOT_INPUT_3));
    }

    @Nullable public RotaryMaterial outputMaterial() { return this.outputMaterial; }
    public int outputAmount() { return this.outputAmount; }

    /** {@code canProcess}: burn time, optional fluid, steam room, return buffer and output space. */
    public boolean canProcess(RotaryFurnaceRecipe recipe, float steamUseMult) {
        if (this.burnTime <= 0) return false;

        if (recipe.fluid() != null) {
            if (this.tanks[0].getTankType() != recipe.fluid()) return false;
            if (this.tanks[0].getFill() < recipe.fluidAmount()) return false;
        }

        if (this.tanks[1].getFill() < recipe.steam() * steamUseMult) return false;
        if (this.tanks[2].getMaxFill() - this.tanks[2].getFill() < recipe.steam() * steamUseMult / 100) return false;
        if (this.steamUsed > RETURN_PER_STEAM) return false;

        if (this.outputMaterial != null) {
            if (this.outputMaterial != recipe.output()) return false;
            if (this.outputAmount + recipe.outputAmount() > MAX_OUTPUT) return false;
        }

        return true;
    }

    /** {@code consumeItems}: each ingredient from the first of slots 0..2, then the recipe fluid. */
    public void consumeItems(RotaryFurnaceRecipe recipe) {
        recipe.consume(this);
        if (recipe.fluid() != null) this.tanks[0].setFill(this.tanks[0].getFill() - recipe.fluidAmount());
    }

    public ContainerData data() { return this.data; }

    public HbmFluidTank getTank(int index) { return this.tanks[index]; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineRotaryFurnace"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RotaryFurnaceMenu(id, inventory, this, this.data);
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

    /** {@code getAccessibleSlotsFromSide}: the original returns an empty array. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[0]; }

    /** {@code isItemValidForSlot}: slots 0..2 and the fuel slot. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot < 3 || slot == SLOT_FUEL; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    /**
     * The original per-port routing of
     * {@code TileEntityMachineRotaryFurnace.getAccessibleSlotsFromSide(x, y, z, side)}. The port's
     * part proxies do not forward item handlers, so this table is informational only.
     */
    public int[] getAccessibleSlotsAt(BlockPos pos) {
        Direction facing = RotaryFurnaceLayout.facingOf(this.level, this.worldPosition);
        BlockPos core = this.worldPosition;
        BlockPos dir = new BlockPos(facing.getStepX(), 0, facing.getStepZ());
        BlockPos rot = new BlockPos(facing.getStepZ(), 0, -facing.getStepX());

        if (pos.equals(core.offset(-dir.getX() - rot.getX() * 2, 0, -dir.getZ() - rot.getZ() * 2))) return new int[]{SLOT_INPUT_1};
        if (pos.equals(core.offset(-dir.getX() - rot.getX(), 0, -dir.getZ() - rot.getZ()))) return new int[]{SLOT_INPUT_2};
        if (pos.equals(core.offset(-dir.getX(), 0, -dir.getZ()))) return new int[]{SLOT_INPUT_3};
        if (pos.equals(core.offset(dir.getX() - rot.getX(), 0, dir.getZ() - rot.getZ()))) return new int[]{SLOT_FUEL};
        return new int[]{};
    }

    /// FLUID NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.tanks[0], this.tanks[1], this.tanks[2], this.smoke}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[2], this.smoke}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0], this.tanks[1]}; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
        this.tanks[2].readFromNBT(tag, "t2");
        this.progress = tag.getFloat("prog");
        this.burnTime = tag.getInt("burn");
        this.burnHeat = tag.getDouble("heat");
        this.maxBurnTime = tag.getInt("maxBurn");
        if (tag.contains("outType")) {
            this.outputMaterial = RotaryMaterial.byId(tag.getInt("outType"));
            this.outputAmount = this.outputMaterial == null ? 0 : tag.getInt("outAmount");
        } else {
            this.outputMaterial = null;
            this.outputAmount = 0;
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
        this.tanks[2].writeToNBT(tag, "t2");
        tag.putFloat("prog", this.progress);
        tag.putInt("burn", this.burnTime);
        tag.putDouble("heat", this.burnHeat);
        tag.putInt("maxBurn", this.maxBurnTime);
        if (this.outputMaterial != null) {
            tag.putInt("outType", this.outputMaterial.id());
            tag.putInt("outAmount", this.outputAmount);
        }
    }

    /** Client sync of the renderer state: {@code isProgressing} and the burn-module animation step. */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("progressing", this.isProgressing);
        tag.putInt("animSpeed", this.animSpeed);
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.isProgressing = tag.getBoolean("progressing");
        this.animSpeed = Math.max(1, tag.getInt("animSpeed"));
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }
}
