package com.hbm.port.machine.powergen;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FT_Combustible.FuelGrade;
import com.hbm.port.api.fluid.trait.FluidTrait.FluidReleaseType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.pollution.TileEntityMachinePolluting;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.sound.LoopAudio;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineTurbofan}.
 *
 * <p>Values are the original ones: a 24,000 mB KEROSENE fuel tank, a 24,000 mB BLOOD gore tank, a
 * 1,000,000 HE buffer ({@code maxPower}), five slots (0 filled container in, 1 emptied container
 * out, 2 afterburner upgrade, 3 battery, 4 fluid identifier) and the three 150 mB smoke tanks of
 * the original {@code super(5, 150)}.</p>
 *
 * <p>Only AERO-grade combustible fuel produces power. The burn value is
 * {@code combustionEnergy / 1,000} HE per mB; {@code 1 + afterburner} mB are burned per tick and the
 * output is multiplied by {@code 1 + min(afterburner / 3, 4)}, so KEROSENE
 * ({@code FT_Combustible(AERO, 1,250,000)}) yields 1,250 HE/mB and 1,250 HE/t without an
 * afterburner, 2,500 HE/t per mB at an afterburner level of 3 (4 mB/t, x2) and 6,250 HE/t per mB at
 * the formula's cap of 4 (5x). The afterburner level is the sum of the tiers of the AFTERBURN
 * upgrades in slot 2, capped at 3, exactly like {@code UpgradeManagerNT}. A fuel of another grade
 * is still consumed and pollutes, but produces no power, exactly like the original.</p>
 *
 * <p>A redstone signal at any of the four original {@code getConPos()} cells disables the burn
 * entirely. Every 20th world tick {@code amountToBurn * 5} units are passed to
 * {@code pollute(type, BURN, amount)}, the original multiplier.</p>
 *
 * <p>The exhaust behaviour is kept: entities in the 16-block exhaust corridor take 5 fire damage
 * and are set on fire when the afterburner is lit, entities in the 5-block intake corridor are
 * pulled in, and entities in the blade plane take the original 1000 damage and are stuck in a web.
 * A dying living entity fills the gore tank by 50 mB and sets {@code showBlood}.</p>
 *
 * <p>Deviations, documented in {@code merge/powergen/NOTES.md}: the battery slot is inert because
 * {@code IBatteryItem} is not ported; the gas-fire particles, the giblet packet, the
 * client-side duplicate motion and the
 * {@code getBlockMetadata() < 12} legacy migration are omitted; the blade damage uses the vanilla
 * absolute {@code genericKill} source because the original {@code ModDamageSource.turbofan} damage
 * type is not ported.</p>
 */
public class TurbofanEntity extends TileEntityMachinePolluting
        implements Container, MenuProvider, IFluidStandardTransceiver, IEnergyProvider, IFluidCopiable, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code TileEntityMachineTurbofan.maxPower}. */
    public static final long MAX_POWER = 1_000_000L;
    /** {@code new FluidTank(Fluids.KEROSENE, 24000)}. */
    public static final int TANK_CAPACITY = 24_000;
    /** {@code new FluidTank(Fluids.BLOOD, 24000)}. */
    public static final int BLOOD_CAPACITY = 24_000;
    /** {@code super(5, 150)}. */
    public static final int INVENTORY_SIZE = 5;
    /** {@code super(5, 150)}: 150 mB per smoke tank. */
    public static final int SMOKE_BUFFER = 150;
    /** {@code getValidUpgrades().put(UpgradeType.AFTERBURN, 3)}. */
    public static final int MAX_AFTERBURNER = 3;
    /** {@code worldObj.getTotalWorldTime() % 20 == 0}. */
    public static final int POLLUTION_INTERVAL = 20;
    /** {@code pollute(tank.getTankType(), BURN, amountToBurn * 5)}. */
    public static final int POLLUTION_MULTIPLIER = 5;
    /** {@code e.setFire(5); e.attackEntityFrom(DamageSource.onFire, 5F)}. */
    public static final float EXHAUST_FIRE_DAMAGE = 5.0F;
    /** {@code e.attackEntityFrom(ModDamageSource.turbofan, 1000)}. */
    public static final float BLADE_DAMAGE = 1_000.0F;
    /** {@code blood.setFill(blood.getFill() + 50)}. */
    public static final int BLOOD_PER_KILL = 50;

    public static final int SLOT_FLUID_IN = 0;
    public static final int SLOT_FLUID_OUT = 1;
    public static final int SLOT_UPGRADE = 2;
    public static final int SLOT_BATTERY = 3;
    public static final int SLOT_FLUID_ID = 4;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_FILL_LOW = 2;
    public static final int DATA_FILL_HIGH = 3;
    public static final int DATA_AFTERBURNER = 4;
    public static final int DATA_WAS_ON = 5;
    public static final int DATA_SHOW_BLOOD = 6;
    public static final int DATA_TANK_TYPE = 7;
    public static final int DATA_BLOOD_LOW = 8;
    public static final int DATA_BLOOD_HIGH = 9;
    public static final int DATA_COUNT = 10;

    public final HbmFluidTank tank;
    public final HbmFluidTank blood;
    private final HbmFluidTank[] tanks;

    public long power;
    public int afterburner;
    public boolean wasOn;
    public boolean showBlood;
    /** {@code protected int output} / {@code protected int consumption}: the last tick's values. */
    public int output;
    public int consumption;
    /** Original {@code momentum} 0..100; drives the loop volume/pitch (now server-side). */
    public int momentum;
    /** Server loop state for the original {@code TURBOFAN_LOOP} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> (int) (power & 0xFFFFL);
                case DATA_POWER_HIGH -> (int) (power >>> 16);
                case DATA_FILL_LOW -> tank.getFill() & 0xFFFF;
                case DATA_FILL_HIGH -> tank.getFill() >>> 16;
                case DATA_AFTERBURNER -> afterburner;
                case DATA_WAS_ON -> wasOn ? 1 : 0;
                case DATA_SHOW_BLOOD -> showBlood ? 1 : 0;
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                case DATA_BLOOD_LOW -> blood.getFill() & 0xFFFF;
                case DATA_BLOOD_HIGH -> blood.getFill() >>> 16;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public TurbofanEntity(BlockPos pos, BlockState state) {
        super(PowerGenRegistration.MACHINE_TURBOFAN_ENTITY.get(), pos, state, SMOKE_BUFFER);
        this.tank = new HbmFluidTank(HbmFluids.KEROSENE, TANK_CAPACITY);
        this.blood = new HbmFluidTank(HbmFluids.BLOOD, BLOOD_CAPACITY);
        this.tanks = new HbmFluidTank[]{this.tank, this.blood, this.smoke, this.smoke_leaded, this.smoke_poison};
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TurbofanEntity turbofan) {
        turbofan.tick();
    }

    /**
     * The original output expression:
     * {@code burnValue * amountToBurn * (1 + min(afterburner / 3, 4))}, truncated to an int.
     */
    public static int outputFor(long burnValue, int amountToBurn, int afterburner) {
        return (int) (burnValue * amountToBurn * (1 + Math.min(afterburner / 3D, 4)));
    }

    /** {@code TileEntityMachineTurbofan.updateEntity}, server side, minus ports/audio/migration. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        this.output = 0;
        this.consumption = 0;
        boolean changed = this.applyIdentifierSlot();
        changed |= FluidContainerSlots.drainInto(this.tank, this.items, SLOT_FLUID_IN, SLOT_FLUID_OUT);
        this.blood.setTankType(HbmFluids.BLOOD);

        this.wasOn = false;
        this.afterburner = this.upgradeLevel();
        if (this.items.get(SLOT_UPGRADE).is(net.minecraft.core.registries.BuiltInRegistries.ITEM
                .get(new net.minecraft.resources.ResourceLocation("hbm", "flame_pony")))) {
            this.afterburner = 100;
        }

        long burnValue = 0L;
        int amount = 1 + this.afterburner;
        int amountToBurn = Math.min(amount, this.tank.getFill());

        if (!this.hasRedstoneSignal()) {
            FT_Combustible trait = this.tank.getTankType().getTrait(FT_Combustible.class);
            if (trait != null && trait.getGrade() == FuelGrade.AERO) burnValue = trait.getCombustionEnergy() / 1_000L;

            if (amountToBurn > 0) {
                this.wasOn = true;
                this.tank.setFill(this.tank.getFill() - amountToBurn);
                this.output = outputFor(burnValue, amountToBurn, this.afterburner);
                this.power += this.output;
                this.consumption = amountToBurn;

                if (this.level.getGameTime() % POLLUTION_INTERVAL == 0) {
                    this.pollute(this.tank.getTankType(), FluidReleaseType.BURN, amountToBurn * POLLUTION_MULTIPLIER);
                }
                changed = true;
            }
        }

        // Library.chargeItemsFromTE(slots, 3, power, power), after the burn pass.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeItemsFromTE(this.items, SLOT_BATTERY, this.power, this.power);
        changed |= this.power != powerBeforeBattery;

        if (this.power > MAX_POWER) this.power = MAX_POWER;
        if (burnValue > 0 && amountToBurn > 0) this.applyExhaust();

        if (changed) this.setChanged();

        if (this.afterburner > 90 && this.level.random.nextInt(30) == 0) {
            HbmSounds.play(this.level, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 1.5D,
                    this.worldPosition.getZ() + 0.5D, "block.damage", 3.0F,
                    0.95F + this.level.random.nextFloat() * 0.2F);
        }
        this.momentum = this.wasOn ? Math.min(100, this.momentum + 1) : Math.max(0, this.momentum - 1);
        this.loopAudio.tick(this.level, this.worldPosition, this.momentum > 0, LoopAudio.TURBOFAN.key(),
                LoopAudio.turbofanVolume(this.momentum), LoopAudio.turbofanPitch(this.momentum, this.afterburner),
                LoopAudio.turbofanInterval(this.momentum, this.afterburner));
    }

    /** {@code tank.setType(4, slots)}: the identifier changes the type and voids the tank. */
    private boolean applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return false;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tank.getTankType() == type) return false;
        this.tank.setTankType(type);
        return true;
    }

    /** {@code UpgradeManagerNT.getLevel(AFTERBURN)}, capped at the machine's valid maximum of 3. */
    public int upgradeLevel() {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE);
        return this.upgradeManager.getLevel(UpgradeType.AFTERBURN);
    }

    /** {@code getConPos()}: the four port cells carry the redstone gate. */
    public boolean hasRedstoneSignal() {
        for (TurbofanLayout.Port port : this.getPorts()) {
            if (this.level.hasNeighborSignal(port.pos())) return true;
        }
        return false;
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(TurbofanBlock.FACING);
    }

    /** {@code TileEntityMachineTurbofan.getPorts()}, core-relative. */
    public List<TurbofanLayout.Port> getPorts() {
        return TurbofanLayout.ports(this.worldPosition, this.getFacing());
    }

    /**
     * The original entity interaction block: {@code dir = facing.getRotation(UP)} (the engine's
     * intake axis), {@code rot = dir.getRotation(UP)} (the lateral axis of the corridors).
     */
    public void applyExhaust() {
        Direction dir = this.getFacing().getClockWise();
        Direction rot = dir.getClockWise();
        double x = this.worldPosition.getX() + 0.5D;
        double y = this.worldPosition.getY();
        double z = this.worldPosition.getZ() + 0.5D;

        if (this.afterburner > 0) {
            for (Entity entity : this.entitiesIn(x, y, z, dir, rot, -3.5D, -19.5D)) {
                entity.setSecondsOnFire(5);
                entity.hurt(this.level.damageSources().onFire(), EXHAUST_FIRE_DAMAGE);
                entity.setDeltaMovement(entity.getDeltaMovement().subtract(dir.getStepX() * 0.2D, 0, dir.getStepZ() * 0.2D));
            }
        }

        for (Entity entity : this.entitiesIn(x, y, z, dir, rot, 3.5D, 8.5D)) {
            entity.setDeltaMovement(entity.getDeltaMovement().subtract(dir.getStepX() * 0.2D, 0, dir.getStepZ() * 0.2D));
        }

        for (Entity entity : this.entitiesIn(x, y, z, dir, rot, 3.5D, 3.75D)) {
            entity.hurt(this.level.damageSources().genericKill(), BLADE_DAMAGE);
            entity.makeStuckInBlock(Blocks.COBWEB.defaultBlockState(), new Vec3(0.25D, 0.05D, 0.25D));

            if (!entity.isAlive() && entity instanceof LivingEntity) {
                float pitch = 0.95F + this.level.random.nextFloat() * 0.2F;
                HbmSounds.note("mob.zombie.woodbreak", entity.getX(), entity.getY(), entity.getZ(), 2.0F, pitch);
                this.level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        net.minecraft.sounds.SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR,
                        net.minecraft.sounds.SoundSource.BLOCKS, 2.0F, pitch);
                this.blood.setFill(Math.min(this.blood.getFill() + BLOOD_PER_KILL, this.blood.getMaxFill()));
                this.showBlood = true;
            }
        }
    }

    /** {@code worldObj.getEntitiesWithinAABB(Entity.class, ...)} with the original corridor bounds. */
    private List<Entity> entitiesIn(double x, double y, double z, Direction dir, Direction rot, double near, double far) {
        double minX = x + dir.getStepX() * near - rot.getStepX() * 1.5D;
        double maxX = x + dir.getStepX() * far + rot.getStepX() * 1.5D;
        double minZ = z + dir.getStepZ() * near - rot.getStepZ() * 1.5D;
        double maxZ = z + dir.getStepZ() * far + rot.getStepZ() * 1.5D;
        AABB box = new AABB(Math.min(minX, maxX), y, Math.min(minZ, maxZ),
                Math.max(minX, maxX), y + 3.0D, Math.max(minZ, maxZ));
        return this.level.getEntitiesOfClass(Entity.class, box);
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineTurbofan"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new TurbofanMenu(id, inventory, this, this.data);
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
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tank}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.blood, this.smoke, this.smoke_leaded, this.smoke_poison}; }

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

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("powerTime");
        this.tank.readFromNBT(tag, "fuel");
        this.blood.readFromNBT(tag, "blood");
        this.showBlood = tag.getBoolean("showBlood");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("powerTime", this.power);
        this.tank.writeToNBT(tag, "fuel");
        this.blood.writeToNBT(tag, "blood");
        tag.putBoolean("showBlood", this.showBlood);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.AFTERBURN;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_turbofan"));
        if (type == UpgradeType.AFTERBURN) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_EFFICIENCY, "+" + (int) (level * 100 * (1 + Math.min(level / 3D, 4D))) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 100) + "%"));
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.AFTERBURN, 3);
        return upgrades;
    }

}
