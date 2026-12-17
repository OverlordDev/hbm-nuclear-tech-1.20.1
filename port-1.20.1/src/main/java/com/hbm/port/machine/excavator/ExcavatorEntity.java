package com.hbm.port.machine.excavator;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.bedrock.BedrockOreEntity;
import com.hbm.port.machine.bedrock.BedrockRegistration;
import com.hbm.port.machine.shredder.ShredderRecipes;
import com.hbm.port.machine.slopperradiolysis.BedrockOreBaseItem;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.coltan.ColtanRegistration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineExcavator}.
 *
 * <p>Every original value is kept: {@code maxPower = 1_000_000}, {@code baseConsumption = 10_000},
 * the 16,000 mB tank, the 14 slots (battery, fluid identifier, three upgrade slots where slot 4 is
 * also the drill slot, nine output slots), the ring mining from {@code core.y - 4} down to absolute
 * Y 0, the per-ring hardness sum divided by the drill speed, fortune/silk/crusher/vein/walling
 * modes, the 40 tick chute timer, the upgrade formulas and the client drill extension/rotation
 * interpolation.</p>
 *
 * <p>The bedrock vein branch is ported (bedrock2 slice): an {@code ore_bedrock} cell fixes the
 * ring hardness at {@code 5 * 60 * 20}, disables the crusher and, once worked, runs
 * {@code collectBedrock} (tier gate, acid deduction, {@code bedrock_ore_base} amounts at
 * {@code 1 + fortune * 0.1}, chute container then buffer slots; the original leaves the ore block
 * in place). The mining rules that reference content this port does not have are still omitted
 * rather than replaced: the depth-rock {@code BlockDepth} guard, the gas material check and the
 * conveyor belt output. All of them are listed in {@code merge/excavator/NOTES.md}. The
 * output chute and the drill-bit fortune use 1.20 loot tables through a netherite pickaxe enchanted
 * with exactly the drill's fortune level, and silk touch uses {@code Block#getCloneItemStack},
 * the 1.20 equivalent of {@code createStackedBlock}.</p>
 */
public class ExcavatorEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardReceiver, IEnergyReceiver, IFluidCopiable, IUpgradeInfoProvider {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code maxPower = 1_000_000}. */
    public static final long MAX_POWER = 1_000_000L;
    /** {@code baseConsumption = 10_000L}. */
    public static final long BASE_CONSUMPTION = 10_000L;
    /** {@code new FluidTank(Fluids.NONE, 16_000)}. */
    public static final int TANK_CAPACITY = 16_000;
    /** {@code super(14)}. */
    public static final int INVENTORY_SIZE = 14;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_FLUID_ID = 1;
    public static final int SLOT_UPGRADE_A = 2;
    public static final int SLOT_UPGRADE_B = 3;
    /** Third upgrade slot and the drill slot: {@code getInstalledDrill()} reads {@code slots[4]}. */
    public static final int SLOT_DRILL = 4;
    public static final int SLOT_BUFFER_FIRST = 5;
    public static final int SLOT_BUFFER_LAST = 13;
    /** {@code getValidUpgrades()}: SPEED 3, POWER 3, EFFECT 3. */
    public static final int MAX_SPEED_LEVEL = 3;
    public static final int MAX_POWER_LEVEL = 3;
    public static final int MAX_EFFECT_LEVEL = 3;
    /** {@code chuteTimer = 40} after every successful transfer. */
    public static final int CHUTE_TIME = 40;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_CONSUMPTION_LOW = 2;
    public static final int DATA_CONSUMPTION_HIGH = 3;
    public static final int DATA_TANK_FILL = 4;
    public static final int DATA_TANK_TYPE = 5;
    public static final int DATA_FLAGS = 6;
    public static final int DATA_TARGET_DEPTH = 7;
    public static final int DATA_CHUTE_TIMER = 8;
    public static final int DATA_COUNT = 9;

    public static final int FLAG_DRILL = 1;
    public static final int FLAG_CRUSHER = 1 << 1;
    public static final int FLAG_WALLING = 1 << 2;
    public static final int FLAG_VEIN_MINER = 1 << 3;
    public static final int FLAG_SILK_TOUCH = 1 << 4;
    public static final int FLAG_OPERATIONAL = 1 << 5;
    public static final int FLAG_HAS_DRILL = 1 << 6;
    public static final int FLAG_CAN_VEIN_MINE = 1 << 7;
    public static final int FLAG_CAN_SILK_TOUCH = 1 << 8;

    public final HbmFluidTank tank;
    public long power;
    public boolean operational = false;

    public boolean enableDrill = false;
    public boolean enableCrusher = false;
    public boolean enableWalling = false;
    public boolean enableVeinMiner = false;
    public boolean enableSilkTouch = false;

    protected int ticksWorked = 0;
    /** 0 is the first block below the null position; {@code getY()} is {@code y - targetDepth - 4}. */
    protected int targetDepth = 0;
    /** Set for the current ring while it contains an {@code ore_bedrock} cell. */
    protected boolean bedrockDrilling = false;

    public float drillRotation = 0F;
    public float prevDrillRotation = 0F;
    public float drillExtension = 0F;
    public float prevDrillExtension = 0F;
    public float crusherRotation = 0F;
    public float prevCrusherRotation = 0F;
    public int chuteTimer = 0;

    public double speed = 1.0D;
    public long consumption = BASE_CONSUMPTION;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private final Set<BlockPos> recursionBrake = new HashSet<>();
    private int minX = 0, minY = 0, minZ = 0, maxX = 0, maxY = 0, maxZ = 0;
    private ItemStack miningTool = ItemStack.EMPTY;
    private int miningToolFortune = -1;
    private int syncTimer;
    private int syncedFlags = -1;
    private int syncedDepth = -1;
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int stored = (int) Math.max(0L, Math.min(power, MAX_POWER));
            int draw = (int) Math.max(0L, Math.min(consumption, Integer.MAX_VALUE));
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low(stored);
                case DATA_POWER_HIGH -> ShortSync.high(stored);
                case DATA_CONSUMPTION_LOW -> ShortSync.low(draw);
                case DATA_CONSUMPTION_HIGH -> ShortSync.high(draw);
                case DATA_TANK_FILL -> tank.getFill();
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                case DATA_FLAGS -> flags();
                case DATA_TARGET_DEPTH -> targetDepth;
                case DATA_CHUTE_TIMER -> chuteTimer;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ExcavatorEntity(BlockPos pos, BlockState state) {
        super(ExcavatorRegistration.MACHINE_EXCAVATOR_ENTITY.get(), pos, state);
        this.tank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ExcavatorEntity excavator) {
        excavator.tick();
    }

    /** {@code TileEntityMachineExcavator.updateEntity}. */
    public void tick() {
        if (this.level == null) return;

        int speedLevel = this.upgradeLevel(UpgradeType.SPEED);
        int powerLevel = this.upgradeLevel(UpgradeType.POWER);
        int radiusLevel = this.upgradeLevel(UpgradeType.EFFECT);
        this.consumption = BASE_CONSUMPTION * (1 + speedLevel) / (1 + powerLevel);

        if (this.level.isClientSide) {
            this.clientTick();
            return;
        }
        this.loaded = true;
        this.applyFluidIdentifier();

        if (this.level.getGameTime() % 20 == 0) this.tryEjectBuffer();
        if (this.chuteTimer > 0) this.chuteTimer--;

        this.power = this.chargeFromItems(this.power, MAX_POWER);
        this.operational = false;

        DrillType type = this.getInstalledDrill();
        if (this.enableDrill && type != null && this.power >= this.getPowerConsumption()) {
            this.operational = true;
            this.power -= this.getPowerConsumption();

            this.speed = type.speed * (1 + speedLevel / 2D);

            int maxDepth = this.worldPosition.getY() - 4;
            if ((this.bedrockDrilling || this.targetDepth <= maxDepth) && this.tryDrill(1 + radiusLevel * 2)) {
                this.targetDepth++;
                if (this.targetDepth > maxDepth) this.enableDrill = false;
            }
        } else {
            this.targetDepth = 0;
        }

        this.setChanged();
        this.sync();
    }

    /** {@code serialize}/{@code deserialize}: the full state is pushed to the client. */
    private void sync() {
        int flags = this.flags();
        if (flags != this.syncedFlags || this.targetDepth != this.syncedDepth || ++this.syncTimer >= 20) {
            this.syncedFlags = flags;
            this.syncedDepth = this.targetDepth;
            this.syncTimer = 0;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /** Client half of {@code updateEntity}: drill extension and both spin animations. */
    protected void clientTick() {
        this.prevDrillExtension = this.drillExtension;
        if (this.drillExtension != this.targetDepth) {
            float diff = Math.abs(this.drillExtension - this.targetDepth);
            float step = Math.max(0.15F, diff / 10F);
            if (diff <= step) {
                this.drillExtension = this.targetDepth;
            } else {
                this.drillExtension -= Math.signum(this.drillExtension - this.targetDepth) * step;
            }
        }

        this.prevDrillRotation = this.drillRotation;
        this.prevCrusherRotation = this.crusherRotation;
        if (this.operational) {
            this.drillRotation += 15F;
            if (this.enableCrusher) this.crusherRotation += 15F;
        }
        if (this.drillRotation >= 360F) {
            this.drillRotation -= 360F;
            this.prevDrillRotation -= 360F;
        }
        if (this.crusherRotation >= 360F) {
            this.crusherRotation -= 360F;
            this.prevCrusherRotation -= 360F;
        }
    }

    /** {@code tanks[0].setType(1, slots)}: the identifier retypes the only tank. */
    protected void applyFluidIdentifier() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (type != this.tank.getTankType()) this.tank.setTankType(type);
    }

    /** {@code Library.chargeTEFromItems}: batteries only ever discharge into the machine. */
    protected long chargeFromItems(long power, long maxPower) {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        if (!(stack.getItem() instanceof IBatteryItem battery)) return power;
        long batCharge = battery.getCharge(stack);
        long batRate = battery.getDischargeRate(stack);
        long toDischarge = Math.min(Math.min(maxPower - power, batRate), batCharge);
        if (toDischarge <= 0) return power;
        battery.dischargeBattery(stack, toDischarge);
        return power + toDischarge;
    }

    /// MINING ///

    /** {@code getY()}: the block layer the drill is working on. */
    protected int getY() {
        return this.worldPosition.getY() - this.targetDepth - 4;
    }

    /**
     * {@code tryDrill}: works outwards ring by ring. A ring is only broken once
     * {@code ceil(sum(hardness) / speed)} ticks have been worked, then the wall and the outer ores
     * are handled and the drill may extend. Returns true when every ring was empty or ignorable.
     */
    protected boolean tryDrill(int radius) {
        int y = this.getY();
        if (this.targetDepth == 0 || y == 0) radius = 1;

        for (int ring = 1; ring <= radius; ring++) {
            boolean ignoreAll = true;
            float combinedHardness = 0F;
            BlockPos bedrockOre = null;
            this.bedrockDrilling = false;

            for (int x = this.worldPosition.getX() - ring; x <= this.worldPosition.getX() + ring; x++) {
                for (int z = this.worldPosition.getZ() - ring; z <= this.worldPosition.getZ() + ring; z++) {
                    if (ring != 1 && x != this.worldPosition.getX() - ring && x != this.worldPosition.getX() + ring
                            && z != this.worldPosition.getZ() - ring && z != this.worldPosition.getZ() + ring) continue;

                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = this.level.getBlockState(pos);
                    if (state.is(BedrockRegistration.ORE_BEDROCK.get())) {
                        combinedHardness = 5 * 60 * 20;
                        bedrockOre = pos;
                        this.bedrockDrilling = true;
                        this.enableCrusher = false;
                        ignoreAll = false;
                        break;
                    }
                    if (this.shouldIgnoreBlock(state, pos)) continue;

                    ignoreAll = false;
                    combinedHardness += state.getDestroySpeed(this.level, pos);
                }
            }

            if (!ignoreAll) {
                this.ticksWorked++;
                int ticksToWork = (int) Math.ceil(combinedHardness / this.speed);
                if (this.ticksWorked >= ticksToWork) {
                    if (bedrockOre == null) {
                        this.breakBlocks(ring);
                        this.buildWall(ring + 1, ring == radius && this.enableWalling);
                        if (ring == radius) this.mineOuterOres(ring + 1);
                        this.tryCollect(radius + 1);
                    } else {
                        this.collectBedrock(bedrockOre);
                    }
                    this.ticksWorked = 0;
                }
                return false;
            }
            this.tryCollect(radius + 1);
        }

        this.buildWall(radius + 1, this.enableWalling);
        this.ticksWorked = 0;
        return true;
    }

    /**
     * {@code collectBedrock}: harvest one bedrock-ore cell. The drill tier must cover the ore
     * tier and the tank must hold the acid requirement (deducted on success). A
     * {@code bedrock_ore_base} resource gains its ore amounts at
     * {@code 1 + fortune * 0.1}; the stack goes to the chute container first, then merges into
     * the buffer slots. The conveyor-belt branch is not ported (no conveyor network), and like
     * the original this never removes the ore block itself.
     */
    public void collectBedrock(BlockPos pos) {
        if (!(this.level.getBlockEntity(pos) instanceof BedrockOreEntity ore)) return;
        DrillType drill = this.getInstalledDrill();
        if (drill == null || ore.resource.isEmpty()) return;
        if (ore.tier > drill.tier) return;
        if (ore.acidFluid != null) {
            if (ore.acidFluid != this.tank.getTankType() || ore.acidAmount > this.tank.getFill()) return;
            this.tank.setFill(this.tank.getFill() - ore.acidAmount);
        }
        ItemStack stack = ore.resource.copy();
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(stack);
        if (stack.is(SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get())) {
            BedrockOreBaseItem.setOreAmount(stack, pos.getX(), pos.getZ(), 1D + drill.fortune * 0.1D);
        }
        this.supplyContainer(stacks);
        if (stack.isEmpty()) return;
        for (int i = SLOT_BUFFER_FIRST; i <= SLOT_BUFFER_LAST; i++) {
            ItemStack slot = this.items.get(i);
            if (slot.isEmpty() || slot.getCount() >= slot.getMaxStackSize()
                    || !ItemStack.isSameItemSameTags(slot, stack)) continue;
            int toAdd = Math.min(slot.getMaxStackSize() - slot.getCount(), stack.getCount());
            slot.grow(toAdd);
            stack.shrink(toAdd);
            this.chuteTimer = CHUTE_TIME;
            if (stack.isEmpty()) return;
        }
        for (int i = SLOT_BUFFER_FIRST; i <= SLOT_BUFFER_LAST; i++) {
            if (this.items.get(i).isEmpty()) {
                this.chuteTimer = CHUTE_TIME;
                this.items.set(i, stack.copy());
                return;
            }
        }
    }

    /**
     * {@code shouldIgnoreBlock}: air, fluids, unbreakable blocks and bedrock are not mined. The
     * original also ignores {@code ModBlocks.materialGas}; no gas-material block exists in the port.
     */
    public boolean shouldIgnoreBlock(BlockState state, BlockPos pos) {
        if (state.isAir()) return true;
        if (state.liquid()) return true;
        if (state.is(Blocks.BEDROCK)) return true;
        return state.getDestroySpeed(this.level, pos) < 0;
    }

    /** Breaks and drops every non-ignorable block of the given ring. */
    protected void breakBlocks(int ring) {
        int y = this.getY();
        for (int x = this.worldPosition.getX() - ring; x <= this.worldPosition.getX() + ring; x++) {
            for (int z = this.worldPosition.getZ() - ring; z <= this.worldPosition.getZ() + ring; z++) {
                if (ring != 1 && x != this.worldPosition.getX() - ring && x != this.worldPosition.getX() + ring
                        && z != this.worldPosition.getZ() - ring && z != this.worldPosition.getZ() + ring) continue;
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = this.level.getBlockState(pos);
                if (!this.shouldIgnoreBlock(state, pos)) this.tryMineAtLocation(pos);
            }
        }
    }

    /** {@code tryMineAtLocation}: vein mining when the drill supports it and the block is an ore. */
    public void tryMineAtLocation(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        if (this.enableVeinMiner && this.getInstalledDrill() != null && this.getInstalledDrill().vein
                && this.isOre(state)) {
            this.minX = pos.getX();
            this.minY = pos.getY();
            this.minZ = pos.getZ();
            this.maxX = pos.getX();
            this.maxY = pos.getY();
            this.maxZ = pos.getZ();
            this.breakRecursively(pos, state.getBlock(), 10);
            this.recursionBrake.clear();

            // Move every excavated drop to the drilled cell, which is inside the collection range.
            List<ItemEntity> drops = this.level.getEntitiesOfClass(ItemEntity.class, new AABB(
                    this.minX, this.minY, this.minZ, this.maxX + 1, this.maxY + 1, this.maxZ + 1));
            for (ItemEntity item : drops) item.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            return;
        }
        this.breakSingleBlock(pos);
    }

    /** {@code isOre}: the 1.20 equivalent of "any ore dictionary name starting with ore". */
    protected boolean isOre(BlockState state) {
        ItemStack stack = new ItemStack(state.getBlock().asItem());
        if (stack.isEmpty()) return false;
        for (TagKey<Item> tag : stack.getTags().toList()) {
            String path = tag.location().getPath();
            if (path.equals("ores") || path.startsWith("ores/")) return true;
        }
        return false;
    }

    /** {@code breakRecursively}: the same block up to ten steps away in all six directions. */
    protected void breakRecursively(BlockPos pos, Block block, int depth) {
        if (depth < 0) return;
        if (!this.recursionBrake.add(pos)) return;

        for (Direction dir : Direction.values()) {
            BlockPos next = pos.relative(dir);
            if (this.level.getBlockState(next).is(block)) this.breakRecursively(next, block, depth - 1);
        }

        this.breakSingleBlock(pos);

        if (pos.getX() < this.minX) this.minX = pos.getX();
        if (pos.getX() > this.maxX) this.maxX = pos.getX();
        if (pos.getY() < this.minY) this.minY = pos.getY();
        if (pos.getY() > this.maxY) this.maxY = pos.getY();
        if (pos.getZ() < this.minZ) this.minZ = pos.getZ();
        if (pos.getZ() > this.maxZ) this.maxZ = pos.getZ();

        if (this.enableWalling) this.level.setBlock(pos, ExcavatorRegistration.BARRICADE.get().defaultBlockState(), 3);
    }

    /**
     * {@code breakSingleBlock}: loot-table drops with the drill's fortune, optional silk touch,
     * optional shredder pass, then the block is removed without its own drops.
     */
    protected void breakSingleBlock(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        Block block = state.getBlock();
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, (ServerLevel) this.level, pos,
                this.level.getBlockEntity(pos), null, this.miningTool()));

        if (this.canSilkTouch()) {
            ItemStack result = block.getCloneItemStack(state,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false), this.level, pos, null);
            if (!result.isEmpty()) {
                drops.clear();
                drops.add(result);
            }
        }

        if (this.enableCrusher) {
            List<ItemStack> crushed = new ArrayList<>();
            for (ItemStack stack : drops) {
                ItemStack result = ShredderRecipes.getShredderResult(this.level, stack);
                if (this.keepsOriginalOnCrush(result)) {
                    crushed.add(stack);
                } else {
                    result.setCount(result.getCount() * stack.getCount());
                    crushed.add(result);
                }
            }
            drops = crushed;
        }

        if (state.is(ExcavatorRegistration.BARRICADE.get())) drops.clear();

        for (ItemStack stack : drops) {
            if (stack.isEmpty()) continue;
            this.level.addFreshEntity(new ItemEntity(this.level, pos.getX() + 0.5, pos.getY() + 0.5,
                    pos.getZ() + 0.5, stack));
        }
        this.level.destroyBlock(pos, false);
    }

    /** The original keeps the input when the shredder would return scrap or the generic dust. */
    private boolean keepsOriginalOnCrush(@Nullable ItemStack result) {
        if (result == null || result.isEmpty()) return true;
        Item dust = ColtanRegistration.item("dust");
        return dust != null && result.is(dust);
    }

    /**
     * The original {@code getDrops(..., fortune)} has no tool requirement; 1.20 loot tables do, but
     * only through the tool parameter, so a netherite pickaxe is passed and enchanted with exactly
     * the drill's fortune level.
     */
    private ItemStack miningTool() {
        int fortune = this.getFortuneLevel();
        if (this.miningTool.isEmpty() || fortune != this.miningToolFortune) {
            this.miningTool = new ItemStack(Items.NETHERITE_PICKAXE);
            if (fortune > 0) this.miningTool.enchant(Enchantments.BLOCK_FORTUNE, fortune);
            this.miningToolFortune = fortune;
        }
        return this.miningTool;
    }

    /** {@code buildWall}: walls the ring edge and clears fluid from the ring interior. */
    protected void buildWall(int ring, boolean wallEverything) {
        int y = this.getY();
        for (int x = this.worldPosition.getX() - ring; x <= this.worldPosition.getX() + ring; x++) {
            for (int z = this.worldPosition.getZ() - ring; z <= this.worldPosition.getZ() + ring; z++) {
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = this.level.getBlockState(pos);
                boolean edge = x == this.worldPosition.getX() - ring || x == this.worldPosition.getX() + ring
                        || z == this.worldPosition.getZ() - ring || z == this.worldPosition.getZ() + ring;
                if (edge) {
                    // The original requires isReplaceable and, unless wallEverything is set, a liquid.
                    boolean replaceable = state.liquid() || (wallEverything && state.canBeReplaced());
                    if (replaceable && (wallEverything || state.liquid())) {
                        this.level.setBlock(pos, ExcavatorRegistration.BARRICADE.get().defaultBlockState(), 3);
                    }
                } else if (state.liquid()) {
                    this.level.removeBlock(pos, false);
                }
            }
        }
    }

    /** {@code mineOuterOres}: ores on the outer edge of the last ring are always mined. */
    protected void mineOuterOres(int ring) {
        int y = this.getY();
        for (int x = this.worldPosition.getX() - ring; x <= this.worldPosition.getX() + ring; x++) {
            for (int z = this.worldPosition.getZ() - ring; z <= this.worldPosition.getZ() + ring; z++) {
                if (ring != 1 && x != this.worldPosition.getX() - ring && x != this.worldPosition.getX() + ring
                        && z != this.worldPosition.getZ() - ring && z != this.worldPosition.getZ() + ring) continue;
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = this.level.getBlockState(pos);
                if (!this.shouldIgnoreBlock(state, pos) && this.isOre(state)) this.tryMineAtLocation(pos);
            }
        }
    }

    /// COLLECTION ///

    /** The original chute position: four blocks forward of the core on its lowest layer. */
    protected BlockPos outputPos() {
        Direction facing = this.getBlockState().getValue(ExcavatorBlock.FACING);
        return this.worldPosition.relative(facing, 4).below(3);
    }

    protected Direction outputSide() {
        return this.getBlockState().getValue(ExcavatorBlock.FACING);
    }

    /** {@code tryEjectBuffer}: pushes the nine output slots into the connected container. */
    protected void tryEjectBuffer() {
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = SLOT_BUFFER_FIRST; slot <= SLOT_BUFFER_LAST; slot++) {
            ItemStack stack = this.items.get(slot);
            if (!stack.isEmpty()) stacks.add(stack.copy());
        }

        this.supplyContainer(stacks);
        stacks.removeIf(ItemStack::isEmpty);

        for (int slot = SLOT_BUFFER_FIRST; slot <= SLOT_BUFFER_LAST; slot++) {
            int index = slot - SLOT_BUFFER_FIRST;
            this.items.set(slot, index < stacks.size() ? stacks.get(index) : ItemStack.EMPTY);
        }
    }

    /** {@code tryCollect}: pulls item entities around the drill into the container or buffer. */
    protected void tryCollect(int radius) {
        int y = this.getY();
        List<ItemEntity> items = this.level.getEntitiesOfClass(ItemEntity.class, new AABB(
                this.worldPosition.getX() - radius, y - 1, this.worldPosition.getZ() - radius,
                this.worldPosition.getX() + radius + 1, y + 2, this.worldPosition.getZ() + radius + 1));

        List<ItemStack> stacks = new ArrayList<>();
        for (ItemEntity item : items) if (!item.isRemoved()) stacks.add(item.getItem());

        this.supplyContainer(stacks);
        items.removeIf(item -> item.isRemoved() || item.getItem().getCount() <= 0);

        outer:
        for (ItemEntity item : items) {
            if (item.isRemoved()) continue;
            ItemStack stack = item.getItem();

            for (int slot = SLOT_BUFFER_FIRST; slot <= SLOT_BUFFER_LAST; slot++) {
                ItemStack existing = this.items.get(slot);
                if (existing.isEmpty() || existing.getCount() >= existing.getMaxStackSize()
                        || !ItemStack.isSameItemSameTags(existing, stack)) continue;
                int toAdd = Math.min(existing.getMaxStackSize() - existing.getCount(), stack.getCount());
                existing.grow(toAdd);
                stack.shrink(toAdd);
                this.chuteTimer = CHUTE_TIME;
                if (stack.isEmpty()) {
                    item.discard();
                    item.setPickUpDelay(60);
                    continue outer;
                }
            }

            for (int slot = SLOT_BUFFER_FIRST; slot <= SLOT_BUFFER_LAST; slot++) {
                if (!this.items.get(slot).isEmpty()) continue;
                this.chuteTimer = CHUTE_TIME;
                this.items.set(slot, stack.copy());
                item.discard();
                item.setPickUpDelay(60);
                break;
            }
        }
    }

    /**
     * {@code supplyContainer} / {@code CraneInserter.addToInventory}: the original treats the block
     * at the chute position as a plain {@code IInventory} with optional sided access and never
     * requires an item-handler capability, so the 1.20 container interface is used directly.
     */
    protected void supplyContainer(List<ItemStack> stacks) {
        BlockEntity target = this.level.getBlockEntity(this.outputPos());
        if (!(target instanceof Container container)) return;
        Direction side = this.outputSide();
        int[] access = container instanceof WorldlyContainer sided ? sided.getSlotsForFace(side) : null;

        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) continue;
            this.addToContainer(container, access, stack, side);
            this.chuteTimer = CHUTE_TIME;
        }
    }

    /** {@code CraneInserter.addToInventory}: merge into existing stacks, then fill empty slots. */
    private void addToContainer(Container container, @Nullable int[] access, ItemStack toAdd, Direction side) {
        int limit = container.getMaxStackSize();
        int size = access == null ? container.getContainerSize() : access.length;

        for (int i = 0; i < size && !toAdd.isEmpty(); i++) {
            int index = access == null ? i : access[i];
            ItemStack existing = container.getItem(index);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(toAdd, existing)
                    || existing.getCount() >= Math.min(existing.getMaxStackSize(), limit)) continue;
            if (!this.canInsert(container, index, toAdd, side)) continue;
            int stackLimit = Math.min(existing.getMaxStackSize(), limit);
            int amount = Math.min(toAdd.getCount(), stackLimit - existing.getCount());
            existing.grow(amount);
            toAdd.shrink(amount);
            container.setChanged();
        }

        for (int i = 0; i < size && !toAdd.isEmpty(); i++) {
            int index = access == null ? i : access[i];
            if (!container.getItem(index).isEmpty() || !this.canInsert(container, index, toAdd, side)) continue;
            int amount = Math.min(toAdd.getCount(), limit);
            ItemStack copy = toAdd.copy();
            copy.setCount(amount);
            container.setItem(index, copy);
            toAdd.shrink(amount);
            container.setChanged();
        }
    }

    private boolean canInsert(Container container, int slot, ItemStack stack, Direction side) {
        if (!container.canPlaceItem(slot, stack)) return false;
        return !(container instanceof WorldlyContainer sided) || sided.canPlaceItemThroughFace(slot, stack, side);
    }

    /// VALUES ///

    public long getPowerConsumption() {
        return this.consumption;
    }

    public int getFortuneLevel() {
        DrillType type = this.getInstalledDrill();
        return type == null ? 0 : type.fortune;
    }

    @Nullable public DrillType getInstalledDrill() {
        ItemStack stack = this.items.get(SLOT_DRILL);
        return stack.getItem() instanceof ItemDrillbit drillbit ? drillbit.type() : null;
    }

    public boolean canVeinMine() {
        DrillType type = this.getInstalledDrill();
        return this.enableVeinMiner && type != null && type.vein;
    }

    public boolean canSilkTouch() {
        DrillType type = this.getInstalledDrill();
        return this.enableSilkTouch && type != null && type.silk;
    }

    /** {@code UpgradeManagerNT.checkSlots(this, slots, 2, 3)}: slots 2, 3 and 4, capped. */
    protected int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_A, SLOT_UPGRADE_B);
        return this.upgradeManager.getLevel(type);
    }

    public int flags() {
        int flags = 0;
        if (this.enableDrill) flags |= FLAG_DRILL;
        if (this.enableCrusher) flags |= FLAG_CRUSHER;
        if (this.enableWalling) flags |= FLAG_WALLING;
        if (this.enableVeinMiner) flags |= FLAG_VEIN_MINER;
        if (this.enableSilkTouch) flags |= FLAG_SILK_TOUCH;
        if (this.operational) flags |= FLAG_OPERATIONAL;
        if (this.getInstalledDrill() != null) flags |= FLAG_HAS_DRILL;
        if (this.canVeinMine()) flags |= FLAG_CAN_VEIN_MINE;
        if (this.canSilkTouch()) flags |= FLAG_CAN_SILK_TOUCH;
        return flags;
    }

    /** {@code receiveControl}: the GUI toggles, forwarded through the menu button channel. */
    public boolean toggle(int id) {
        if (this.level == null || this.level.isClientSide) return false;
        switch (id) {
            case 0 -> this.enableDrill = !this.enableDrill;
            case 1 -> this.enableCrusher = !this.enableCrusher;
            case 2 -> this.enableWalling = !this.enableWalling;
            case 3 -> this.enableVeinMiner = !this.enableVeinMiner;
            case 4 -> this.enableSilkTouch = !this.enableSilkTouch;
            default -> { return false; }
        }
        this.setChanged();
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        return true;
    }

    public ContainerData data() { return this.data; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.machineExcavator");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ExcavatorMenu(id, inventory, this, this.data);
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

    @Override public boolean stillValid(Player player) { return net.minecraft.world.Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** Slot access follows the original container: batteries, identifiers, upgrades and the drill. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_BATTERY -> stack.getItem() instanceof IBatteryItem;
            case SLOT_FLUID_ID -> stack.getItem() instanceof ItemFluidIdentifier;
            case SLOT_DRILL -> stack.getItem() instanceof MachineUpgradeItem || stack.getItem() instanceof ItemDrillbit;
            case SLOT_UPGRADE_A, SLOT_UPGRADE_B -> stack.getItem() instanceof MachineUpgradeItem;
            default -> false;
        };
    }

    /** Original {@code getAccessibleSlotsFromSide} is empty: no automation. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[0]; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    /// FLUID AND ENERGY NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.tank}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tank}; }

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

    /// NBT AND NETWORK ///

    /** Original {@code readFromNBT}, with the same single-letter keys. */
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.enableDrill = tag.getBoolean("d");
        this.enableCrusher = tag.getBoolean("c");
        this.enableWalling = tag.getBoolean("w");
        this.enableVeinMiner = tag.getBoolean("v");
        this.enableSilkTouch = tag.getBoolean("s");
        this.targetDepth = tag.getInt("t");
        this.power = tag.getLong("p");
        this.tank.readFromNBT(tag, "tank");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putBoolean("d", this.enableDrill);
        tag.putBoolean("c", this.enableCrusher);
        tag.putBoolean("w", this.enableWalling);
        tag.putBoolean("v", this.enableVeinMiner);
        tag.putBoolean("s", this.enableSilkTouch);
        tag.putInt("t", this.targetDepth);
        tag.putLong("p", this.power);
        this.tank.writeToNBT(tag, "tank");
    }

    /** The original {@code serialize} fields: toggles, running flag, depth, chute, power, tank. */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("drill", this.enableDrill);
        tag.putBoolean("crusher", this.enableCrusher);
        tag.putBoolean("walling", this.enableWalling);
        tag.putBoolean("veinminer", this.enableVeinMiner);
        tag.putBoolean("silktouch", this.enableSilkTouch);
        tag.putBoolean("operational", this.operational);
        tag.putInt("targetDepth", this.targetDepth);
        tag.putInt("chute", this.chuteTimer);
        tag.putLong("power", this.power);
        this.tank.writeToNBT(tag, "tank");
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.enableDrill = tag.getBoolean("drill");
        this.enableCrusher = tag.getBoolean("crusher");
        this.enableWalling = tag.getBoolean("walling");
        this.enableVeinMiner = tag.getBoolean("veinminer");
        this.enableSilkTouch = tag.getBoolean("silktouch");
        this.operational = tag.getBoolean("operational");
        this.targetDepth = tag.getInt("targetDepth");
        this.chuteTimer = tag.getInt("chute");
        this.power = tag.getLong("power");
        this.tank.readFromNBT(tag, "tank");
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_excavator"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (100 - 200 / (level + 2)) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 100) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (100 - 100 / (level + 1)) + "%"));
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.POWER, 3);
        upgrades.put(UpgradeType.EFFECT, 3);
        return upgrades;
    }

}
