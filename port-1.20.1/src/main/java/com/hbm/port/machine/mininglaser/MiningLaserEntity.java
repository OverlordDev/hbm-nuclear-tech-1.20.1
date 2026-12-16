package com.hbm.port.machine.mininglaser;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardSender;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.item.battery.ItemBatteryCreative;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.centrifuge.CentrifugeRecipes;
import com.hbm.port.machine.cyclotron.CyclotronRegistration;
import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.machine.oreproc.CrystallizerRecipe;
import com.hbm.port.machine.oreproc.CrystallizerRecipes;
import com.hbm.port.machine.shredder.ShredderRecipes;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineMiningLaser}.
 *
 * <p>Values are the original ones: 30 slots (0 battery, 1..8 upgrades, 9..29 outputs), a
 * 100,000,000 HE buffer, 10,000 HE per mining cycle, a 64,000 mB OIL tank and the original scan
 * range/focus algorithm. The beam starts one block below the 3 x 3 x 3 shell at
 * {@code yCoord - 2}, sweeps a {@code (1 + 2 * effectLevel)} square in x-major order and moves
 * down one layer when the layer has no breakable block. Each cycle adds
 * {@code speed / (hardness * 15)} break progress; at 1.0 the block is broken with a fortune roll
 * and the drops are pulled into the output slots.</p>
 *
 * <p>Not ported, all documented in {@code merge/mininglaser/NOTES.md}: the {@code TESR}/beam
 * rendering, the {@code barricade} dam (the block does not exist in the port), the gas material
 * test (no gas material in the port), the {@code hbm:block.screm} sound and the upgrade info
 * provider. The four processing upgrades, the fortune upgrades, the nullifier and the screm
 * upgrade are not registered in the port; their branches are still implemented by looking the
 * original item ids up in the registry, so they start working if a later slice ports the items.</p>
 */
public class MiningLaserEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardSender, IEnergyReceiver, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code TileEntityMachineMiningLaser.maxPower}. */
    public static final long MAX_POWER = 100_000_000L;
    /** {@code TileEntityMachineMiningLaser.consumption}. */
    public static final int CONSUMPTION = 10_000;
    /** {@code super(30)}. */
    public static final int INVENTORY_SIZE = 30;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_UPGRADE = 1;
    public static final int SLOT_UPGRADE_END = 8;
    public static final int SLOT_OUTPUT = 9;
    public static final int SLOT_OUTPUT_END = 29;

    /** {@code tank = new FluidTank(Fluids.OIL, 64_000)}. */
    public static final int TANK_CAPACITY = 64_000;
    /** {@code getRange()} caps the GUI width at 25, i.e. {@code 1 + 12 * 2}. */
    public static final int MAX_RANGE = 25;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_ON = 3;
    public static final int DATA_TANK_FILL_LOW = 4;
    public static final int DATA_TANK_FILL_HIGH = 5;
    public static final int DATA_TANK_TYPE = 6;
    public static final int DATA_WIDTH = 7;
    public static final int DATA_COUNT = 8;

    /** {@code getAccessibleSlotsFromSide}: slots 9..29, identical for every side. */
    private static final int[] OUTPUT_FACE_SLOTS = new int[21];
    static {
        for (int i = 0; i < OUTPUT_FACE_SLOTS.length; i++) OUTPUT_FACE_SLOTS[i] = SLOT_OUTPUT + i;
    }

    public long power;
    public boolean isOn;
    public boolean redstonePowered;
    public int targetX;
    public int targetY;
    public int targetZ;
    public int lastTargetX;
    public int lastTargetY;
    public int lastTargetZ;
    public boolean beam;
    double breakProgress;

    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.OIL, TANK_CAPACITY);

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int storedPower = (int) Math.max(0L, Math.min(power, Integer.MAX_VALUE));
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low(storedPower);
                case DATA_POWER_HIGH -> ShortSync.high(storedPower);
                case DATA_PROGRESS -> getProgressScaled(1000);
                case DATA_ON -> isOn ? 1 : 0;
                case DATA_TANK_FILL_LOW -> ShortSync.low(tank.getFill());
                case DATA_TANK_FILL_HIGH -> ShortSync.high(tank.getFill());
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                case DATA_WIDTH -> getWidth();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public MiningLaserEntity(BlockPos pos, BlockState state) {
        super(MiningLaserRegistration.MACHINE_MINING_LASER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MiningLaserEntity laser) {
        laser.tick();
    }

    /** {@code TileEntityMachineMiningLaser.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        long previousPower = this.power;
        int previousProgress = getProgressScaled(1000);

        this.power = chargeFromBattery(this.items, SLOT_BATTERY, this.power, MAX_POWER);

        if (this.lastTargetX != this.targetX || this.lastTargetY != this.targetY || this.lastTargetZ != this.targetZ) {
            this.breakProgress = 0;
        }
        this.lastTargetX = this.targetX;
        this.lastTargetY = this.targetY;
        this.lastTargetZ = this.targetZ;

        boolean previousRedstone = this.redstonePowered;
        this.redstonePowered = this.isMultiblockRedstonePowered();
        if (previousRedstone != this.redstonePowered) this.setChanged();

        boolean shouldRun = this.isOn && !this.redstonePowered;

        if (shouldRun) {
            int cycles = 1 + upgradeLevel(UpgradeType.OVERDRIVE);
            int speed = 1 + upgradeLevel(UpgradeType.SPEED);
            int range = 1 + upgradeLevel(UpgradeType.EFFECT) * 2;
            int consumption = CONSUMPTION
                    - (CONSUMPTION * upgradeLevel(UpgradeType.POWER) / 16)
                    + (CONSUMPTION * upgradeLevel(UpgradeType.SPEED) / 16);

            for (int i = 0; i < cycles; i++) {
                if (this.power < consumption) {
                    this.beam = false;
                    break;
                }
                this.power -= consumption;

                if (this.targetY <= 0) this.targetY = this.worldPosition.getY() - 2;

                scan(range);

                BlockPos target = new BlockPos(this.targetX, this.targetY, this.targetZ);
                BlockState state = this.level.getBlockState(target);

                if (state.getBlock() instanceof LiquidBlock) {
                    this.level.removeBlock(target, false);
                    continue;
                }

                if (this.beam && canBreak(state, target)) {
                    this.breakProgress += getBreakSpeed(speed);
                    if (this.breakProgress < 1) {
                        this.level.destroyBlockProgress(-1, target, (int) Math.floor(this.breakProgress * 10));
                    } else {
                        breakBlock(fortuneLevel());
                    }
                }
            }
        } else {
            this.targetY = this.worldPosition.getY() - 2;
            this.beam = false;
        }

        for (BlockPos pos : getConPos()) tryFillContainer(pos);

        if (this.power != previousPower || getProgressScaled(1000) != previousProgress) this.setChanged();
    }

    /** {@code getConPos}: the four horizontal cells two blocks out, used for output containers. */
    private List<BlockPos> getConPos() {
        return List.of(
                this.worldPosition.offset(2, 0, 0),
                this.worldPosition.offset(-2, 0, 0),
                this.worldPosition.offset(0, 0, 2),
                this.worldPosition.offset(0, 0, -2));
    }

    /** {@code isMultiblockRedstonePowered}: any side port cell with a neighbour signal stops the laser. */
    private boolean isMultiblockRedstonePowered() {
        for (MiningLaserLayout.Port port : MiningLaserLayout.ports(this.worldPosition)) {
            if (port.type() != MiningLaserLayout.PortType.COMBO) continue;
            if (this.level.hasNeighborSignal(port.pos())) return true;
        }
        return false;
    }

    /** {@code getPorts()}: the five proxy definitions in {@code TilePortShapes.flare} order. */
    public List<MiningLaserLayout.Port> getPorts() {
        return MiningLaserLayout.ports(this.worldPosition);
    }

    /**
     * {@code TileEntityMachineMiningLaser.scan}: x-major, z-minor; the first breakable non-liquid
     * cell on the current layer becomes the target. With no target the beam goes out and the
     * layer moves one down.
     */
    public void scan(int range) {
        if (this.level == null) return;
        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                BlockPos pos = new BlockPos(this.worldPosition.getX() + x, this.targetY, this.worldPosition.getZ() + z);
                BlockState state = this.level.getBlockState(pos);
                if (state.getBlock() instanceof LiquidBlock) continue;
                if (canBreak(state, pos)) {
                    this.targetX = pos.getX();
                    this.targetZ = pos.getZ();
                    this.beam = true;
                    return;
                }
            }
        }
        this.beam = false;
        this.targetY--;
    }

    /**
     * {@code canBreak}: not air, hardness at least zero, not liquid and not bedrock. The original
     * gas-material test has no 1.20 equivalent in the port and is omitted; see the class notes.
     */
    public boolean canBreak(BlockState state, BlockPos pos) {
        if (state.isAir()) return false;
        if (state.getBlock() instanceof LiquidBlock) return false;
        if (state.is(Blocks.BEDROCK)) return false;
        return state.getDestroySpeed(this.level, pos) >= 0;
    }

    /** {@code getBreakSpeed}: {@code speed / (hardness * 15)}, or 1 for a zero-hardness block. */
    public double getBreakSpeed(int speed) {
        if (this.level == null) return 0;
        BlockPos pos = new BlockPos(this.targetX, this.targetY, this.targetZ);
        float hardness = this.level.getBlockState(pos).getDestroySpeed(this.level, pos) * 15F / speed;
        if (hardness == 0) return 1;
        return 1D / hardness;
    }

    /** {@code breakBlock}: processing upgrades first, then the normal drop with the fortune roll. */
    private void breakBlock(int fortune) {
        BlockPos target = new BlockPos(this.targetX, this.targetY, this.targetZ);
        BlockState state = this.level.getBlockState(target);

        // 1.7.10 had a separate lit_redstone_ore block without drops; 1.20 uses one redstone ore
        // block with a LIT property, so the original state substitution has no equivalent and is
        // unnecessary. The actual state is used so state-dependent loot tables stay exact.
        ItemStack stack = new ItemStack(state.getBlock().asItem());
        boolean normal = true;

        if (!stack.isEmpty() && stack.getItem() != Items.AIR) {
            if (hasUpgrade("upgrade_crystallizer")) {
                CrystallizerRecipe result = CrystallizerRecipes.getOutput(this.level, stack, HbmFluids.PEROXIDE);
                if (result == null) result = CrystallizerRecipes.getOutput(this.level, stack, HbmFluids.SULFURIC_ACID);
                if (result != null) {
                    Block.popResource(this.level, target, result.output());
                    normal = false;
                }
            } else if (hasUpgrade("upgrade_centrifuge")) {
                ItemStack[] result = CentrifugeRecipes.getOutput(this.level, stack);
                if (result != null) {
                    for (ItemStack out : result) {
                        if (!out.isEmpty()) {
                            Block.popResource(this.level, target, out.copy());
                            normal = false;
                        }
                    }
                }
            } else if (hasUpgrade("upgrade_shredder")) {
                ItemStack result = ShredderRecipes.getShredderResult(this.level, stack);
                if (!result.isEmpty()) {
                    Block.popResource(this.level, target, result.copy());
                    normal = false;
                }
            } else if (hasUpgrade("upgrade_smelter")) {
                SmeltingRecipe result = this.level.getRecipeManager()
                        .getRecipeFor(RecipeType.SMELTING, new net.minecraft.world.SimpleContainer(stack), this.level)
                        .orElse(null);
                if (result != null) {
                    Block.popResource(this.level, target, result.getResultItem(this.level.registryAccess()).copy());
                    normal = false;
                }
            }
        }

        if (normal && this.level instanceof ServerLevel serverLevel) {
            ItemStack tool = ItemStack.EMPTY;
            if (fortune > 0) {
                tool = new ItemStack(Items.DIAMOND_PICKAXE);
                tool.enchant(Enchantments.BLOCK_FORTUNE, fortune);
            }
            for (ItemStack drop : Block.getDrops(state, serverLevel, target, this.level.getBlockEntity(target), null, tool)) {
                Block.popResource(this.level, target, drop);
            }
        }

        this.level.destroyBlock(target, false);
        suckDrops(target);
        if (this.doesScream()) {
            com.hbm.port.sound.HbmSounds.play(this.level, target.getX() + 0.5D, target.getY() + 0.5D,
                    target.getZ() + 0.5D, "block.screm", 2000.0F, 1.0F);
        }
        this.breakProgress = 0;
    }

    /** {@code TileEntityMachineMiningLaser.doesScream}: a screm upgrade in slots 1..8. */
    public boolean doesScream() { return this.hasUpgrade("upgrade_screm"); }

    /** {@code suckDrops}: pulls item entities into slots 9..29, eats ore_oil, burns mobs. */
    private void suckDrops(BlockPos target) {
        int rangeHor = 3;
        int rangeVer = 1;
        boolean nullifier = hasUpgrade("upgrade_nullifier");
        Set<Item> badItems = nullifier ? badItems() : Set.of();

        AABB itemBox = new AABB(
                target.getX() + 0.5 - rangeHor,
                target.getY() + 0.5 - rangeVer,
                target.getZ() + 0.5 - rangeHor,
                target.getX() + 0.5 + rangeHor,
                target.getY() + 0.5 + rangeVer,
                target.getZ() + 0.5 + rangeHor);

        for (ItemEntity item : this.level.getEntitiesOfClass(ItemEntity.class, itemBox)) {
            if (item.isRemoved()) continue;

            if (nullifier && badItems.contains(item.getItem().getItem())) {
                item.discard();
                item.setPickUpDelay(60);
                continue;
            }

            if (item.getItem().is(OilRegistration.ORE_OIL_ITEM.get())) {
                this.tank.setTankType(HbmFluids.OIL);
                this.tank.setFill(this.tank.getFill() + 500);
                item.discard();
                item.setPickUpDelay(60);
                continue;
            }

            ItemStack remainder = addToOutput(item.getItem().copy());
            if (remainder.isEmpty()) {
                item.discard();
                item.setPickUpDelay(60);
            } else {
                item.setItem(remainder.copy());
            }
        }

        AABB mobBox = new AABB(
                target.getX() + 0.5 - 1,
                target.getY() + 0.5 - 1,
                target.getZ() + 0.5 - 1,
                target.getX() + 0.5 + 1,
                target.getY() + 0.5 + 1,
                target.getZ() + 0.5 + 1);

        for (LivingEntity mob : this.level.getEntitiesOfClass(LivingEntity.class, mobBox)) {
            mob.setSecondsOnFire(5);
        }
    }

    /** {@code InventoryUtil.tryAddItemToInventory(slots, 9, 29, stack)}. */
    private ItemStack addToOutput(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        for (int i = SLOT_OUTPUT; i <= SLOT_OUTPUT_END; i++) {
            ItemStack existing = this.items.get(i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, stack)) continue;
            int transfer = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
            if (transfer > 0) {
                existing.grow(transfer);
                stack.shrink(transfer);
                if (stack.isEmpty()) return ItemStack.EMPTY;
            }
        }
        for (int i = SLOT_OUTPUT; i <= SLOT_OUTPUT_END; i++) {
            if (this.items.get(i).isEmpty()) {
                this.items.set(i, stack);
                return ItemStack.EMPTY;
            }
        }
        return stack;
    }

    /** {@code tryFillContainer}: pushes output slots into a chest, trapped chest or hopper. */
    private void tryFillContainer(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        if (!state.is(Blocks.CHEST) && !state.is(Blocks.TRAPPED_CHEST) && !state.is(Blocks.HOPPER)) return;

        BlockEntity blockEntity = this.level.getBlockEntity(pos);
        if (!(blockEntity instanceof Container container)) return;

        for (int i = SLOT_OUTPUT; i <= SLOT_OUTPUT_END; i++) {
            ItemStack stack = this.items.get(i);
            if (stack.isEmpty()) continue;

            int previous = stack.getCount();
            ItemStack remainder = addToContainer(container, stack);
            this.items.set(i, remainder);
            if (remainder.isEmpty() || remainder.getCount() < previous) return;
        }
    }

    private static ItemStack addToContainer(Container container, ItemStack stack) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack existing = container.getItem(i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, stack)) continue;
            int transfer = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
            if (transfer > 0) {
                existing.grow(transfer);
                container.setItem(i, existing);
                stack.shrink(transfer);
                if (stack.isEmpty()) return ItemStack.EMPTY;
            }
        }
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).isEmpty()) {
                container.setItem(i, stack.copy());
                return ItemStack.EMPTY;
            }
        }
        return stack;
    }

    /** {@code Library.chargeTEFromItems(slots, 0, power, maxPower)}. */
    private static long chargeFromBattery(NonNullList<ItemStack> slots, int index, long power, long maxPower) {
        ItemStack stack = slots.get(index);
        if (stack.isEmpty()) return power;
        if (stack.getItem() instanceof ItemBatteryCreative) return maxPower;
        if (stack.getItem() instanceof IBatteryItem battery) {
            long batCharge = battery.getCharge(stack);
            long batRate = battery.getDischargeRate(stack);
            long toDischarge = Math.min(Math.min(maxPower - power, batRate), batCharge);
            battery.dischargeBattery(stack, toDischarge);
            power += toDischarge;
        }
        return power;
    }

    /// UPGRADES ///

    /**
     * {@code UpgradeManagerNT.getLevel}: tiers of the matching type, capped at the original
     * {@code getValidUpgrades} maximum. Only the four types registered in the port can occur.
     */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE_END);
        return this.upgradeManager.getLevel(type);
    }

    /** {@code upgradeManager.getLevel(FORTUNE)}: valid maximum 3 (the fortune items are registered). */
    public int fortuneLevel() {
        return this.upgradeLevel(UpgradeType.FORTUNE);
    }

    /** {@code getRange}: the GUI width helper that sums the effect item tiers, capped at 25. */
    public int getRange() {
        int range = 1;
        for (int slot = SLOT_UPGRADE; slot <= SLOT_UPGRADE_END; slot++) {
            ItemStack stack = this.items.get(slot);
            if (stack.getItem() instanceof MachineUpgradeItem upgrade && upgrade.type() == UpgradeType.EFFECT) {
                range += upgrade.tier() * 2;
            }
        }
        return Math.min(range, MAX_RANGE);
    }

    public int getWidth() { return 1 + getRange() * 2; }

    /** {@code suckDrops}' {@code bad} set, in its original order; built lazily after the registries exist. */
    private static Set<Item> badItems() {
        return Set.of(
                Items.DIRT,
                Items.STONE,
                Items.COBBLESTONE,
                Items.SAND,
                Items.SANDSTONE,
                Items.GRAVEL,
                com.hbm.port.block.deco.DecoRegistration.BASALT.get().asItem(),
                com.hbm.port.block.deco.DecoRegistration.STONE_GNEISS.get().asItem(),
                Items.FLINT,
                Items.SNOWBALL,
                Items.WHEAT_SEEDS);
    }

    /** {@code hasNullifier}/{@code hasSmelter}/...: item identity test for the original upgrade ids. */
    public boolean hasUpgrade(String id) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", id));
        if (item == Items.AIR) return false;
        for (int slot = SLOT_UPGRADE; slot <= SLOT_UPGRADE_END; slot++) {
            if (this.items.get(slot).is(item)) return true;
        }
        return false;
    }

    public int getConsumption() { return CONSUMPTION; }
    public long getPowerScaled(long scale) { return this.power * scale / MAX_POWER; }
    public int getProgressScaled(int scale) { return (int) (this.breakProgress * scale); }

    /// INVENTORY, MENU AND CAPABILITIES ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.miningLaser"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MiningLaserMenu(id, inventory, this, this.data);
    }

    public ContainerData data() { return this.data; }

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
        if (slot >= SLOT_UPGRADE && slot <= SLOT_UPGRADE_END && stack.getItem() instanceof MachineUpgradeItem && this.level != null) {
            this.level.playSound(null, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.5, this.worldPosition.getZ() + 0.5,
                    CyclotronRegistration.UPGRADE_PLUG.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code getAccessibleSlotsFromSide}: outputs only, for every face. */
    @Override public int[] getSlotsForFace(Direction side) { return OUTPUT_FACE_SLOTS; }

    /** {@code canInsertItem} delegates to {@code isItemValidForSlot}, which is false for every slot. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }

    /** {@code canExtractItem}: only slots 9..29. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= SLOT_OUTPUT && slot <= SLOT_OUTPUT_END;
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

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tank}; }
    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.tank}; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
    @Override public long getMaxPower() { return MAX_POWER; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /** {@code isOn = !isOn} from the GUI button, exactly like {@code AuxButtonPacket}. */
    public void toggle() {
        this.isOn = !this.isOn;
        this.setChanged();
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.tank.readFromNBT(tag, "oil");
        this.power = tag.getLong("power");
        this.isOn = tag.getBoolean("isOn");
        this.redstonePowered = false;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.tank.writeToNBT(tag, "oil");
        tag.putLong("power", this.power);
        tag.putBoolean("isOn", this.isOn);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE || type == UpgradeType.EFFECT || type == UpgradeType.FORTUNE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_mining_laser"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (100 - 100 / (level + 1)) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (100 * level / 16) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (100 * level / 16) + "%"));
        }
        if (type == UpgradeType.EFFECT) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_RANGE, "+" + (2 * level) + "m"));
        }
        if (type == UpgradeType.FORTUNE) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_FORTUNE, "+" + level));
        }
        if (type == UpgradeType.OVERDRIVE) {
            info.add(IUpgradeInfoProvider.blinkYes());
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 12);
        upgrades.put(UpgradeType.POWER, 12);
        upgrades.put(UpgradeType.EFFECT, 12);
        upgrades.put(UpgradeType.FORTUNE, 3);
        upgrades.put(UpgradeType.OVERDRIVE, 9);
        return upgrades;
    }

}
