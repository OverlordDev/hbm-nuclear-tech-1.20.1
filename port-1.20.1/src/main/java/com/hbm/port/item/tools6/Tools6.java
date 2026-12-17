package com.hbm.port.item.tools6;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob2.EntityBomber;
import com.hbm.port.item.tools5.Tools5;
import com.hbm.port.sound.HbmSounds;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Sixth batch of the original {@code ModItems}: the airstrike designator ({@code bomb_caller}, {@code ItemBombCaller}).
 * The original is one item with eight damage values; the port keeps one item per value
 * ({@code bomb_caller}, {@code bomb_caller_napalm}, {@code bomb_caller_gas}, {@code bomb_caller_orange},
 * {@code bomb_caller_atomic}, {@code bomb_caller_stinger}, {@code bomb_caller_boxcar} and {@code bomb_caller_cloud}).
 * Right click aims 500 blocks and calls in an {@link EntityBomber}; the creative tab lists the first five like the
 * original {@code getSubItems}.
 */
public final class Tools6 {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    /** The plane the last designator call created, for the tests. */
    static EntityBomber lastBomber;

    public static final double REACH = 500D;
    public static final String[] CALLER_IDS = {"bomb_caller", "bomb_caller_napalm", "bomb_caller_gas",
            "bomb_caller_orange", "bomb_caller_atomic", "bomb_caller_stinger", "bomb_caller_boxcar", "bomb_caller_cloud"};
    private static final String[] CALLER_TYPE_NAMES = {"Carpet bombing", "Napalm", "Poison gas", "Agent orange",
            "Atomic bomb", "VT stinger rockets", "PIP OH GOD", "Cloud the cloud oh god the cloud"};

    static {
        for (int i = 0; i < CALLER_IDS.length; i++) {
            int type = i;
            ITEM_MAP.put(CALLER_IDS[i], ITEMS.register(CALLER_IDS[i], () -> new BombCallerItem(type)));
        }
    }

    public static final String ARTY_RANGE_ID = "designator_arty_range";

    static {
        ITEM_MAP.put(ARTY_RANGE_ID, ITEMS.register(ARTY_RANGE_ID, ArtyRangeItem::new));
    }

    public static final String[] PIPETTE_IDS = {"pipette", "pipette_boron", "pipette_laboratory"};
    public static final String SIPHON_ID = "siphon";

    static {
        for (String id : PIPETTE_IDS) ITEM_MAP.put(id, ITEMS.register(id, () -> new PipetteItem(id)));
        ITEM_MAP.put(SIPHON_ID, ITEMS.register(SIPHON_ID, SiphonItem::new));
    }

    private Tools6() { }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(Tools6::addCreativeItems);
    }

    @Nullable
    public static Item item(String id) {
        RegistryObject<Item> object = ITEM_MAP.get(id);
        return object == null ? null : object.get();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.TOOLS_AND_UTILITIES) return;
        for (int i = 0; i < 5; i++) event.accept(ITEM_MAP.get(CALLER_IDS[i]));
        event.accept(ITEM_MAP.get(ARTY_RANGE_ID));
        for (String id : PIPETTE_IDS) event.accept(ITEM_MAP.get(id));
        event.accept(ITEM_MAP.get(SIPHON_ID));
    }

    public static final class BombCallerItem extends Item {
        public final int type;

        public BombCallerItem(int type) {
            super(new Item.Properties().stacksTo(1));
            this.type = type;
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return this.type >= 4;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.literal("Aim & click to call an airstrike!"));
            tooltip.add(Component.literal("Type: " + CALLER_TYPE_NAMES[this.type]));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(stack);

            BlockHitResult hit = Tools5.rayTrace(player, REACH, ClipContext.Block.COLLIDER);
            if (hit.getType() != HitResult.Type.BLOCK) {
                HbmSounds.playAt(player, "item.techBoop", 1F, 1F);
                return InteractionResultHolder.fail(stack);
            }
            EntityBomber bomber = EntityBomber.statFac(level, this.type, hit.getBlockPos().getX(),
                    hit.getBlockPos().getY(), hit.getBlockPos().getZ());
            bomber.spawn((net.minecraft.server.level.ServerLevel) level);
            lastBomber = bomber;
            player.displayClientMessage(Component.literal("Called in airstrike!"), false);
            HbmSounds.playAt(player, "item.techBleep", 1F, 1F);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            return InteractionResultHolder.success(stack);
        }
    }

    /**
     * {@code ItemDesignatorArtyRange}: click an artillery turret (any part of it) to link it, then right click anywhere
     * to queue the looked at block as a target. Only targets inside the turret's detector range are queued.
     */
    public static final class ArtyRangeItem extends Item {
        public ArtyRangeItem() {
            super(new Item.Properties().stacksTo(1));
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            var tag = stack.getTag();
            if (tag == null || !tag.contains("x")) {
                tooltip.add(Component.literal("No turret linked!").withStyle(net.minecraft.ChatFormatting.RED));
            } else {
                tooltip.add(Component.literal("Linked to " + tag.getInt("x") + ", " + tag.getInt("y") + ", " + tag.getInt("z"))
                        .withStyle(net.minecraft.ChatFormatting.YELLOW));
            }
        }

        @Override
        public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
            Level level = context.getLevel();
            var pos = context.getClickedPos();
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof com.hbm.port.machine.turret.TurretPartBlock part) pos = part.coreOf(pos, state);
            if (!(level.getBlockEntity(pos) instanceof com.hbm.port.machine.turret.TurretArtilleryEntity)) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                var tag = context.getItemInHand().getOrCreateTag();
                tag.putInt("x", pos.getX());
                tag.putInt("y", pos.getY());
                tag.putInt("z", pos.getZ());
                if (context.getPlayer() != null) HbmSounds.playAt(context.getPlayer(), "item.techBleep", 1F, 1F);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            var tag = stack.getTag();
            if (tag == null || !tag.contains("x")) return InteractionResultHolder.pass(stack);
            if (level.isClientSide) return InteractionResultHolder.success(stack);
            BlockHitResult hit = Tools5.rayTrace(player, REACH, ClipContext.Block.COLLIDER);
            if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
            var turret = level.getBlockEntity(new net.minecraft.core.BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")));
            if (turret instanceof com.hbm.port.machine.turret.TurretArtilleryEntity arty) {
                var target = hit.getBlockPos();
                arty.enqueueTarget(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
                HbmSounds.playAt(player, "item.techBoop", 1F, 1F);
            }
            return InteractionResultHolder.success(stack);
        }
    }

    /**
     * {@code ItemPipette}: a small fluid container (1000 mB, the laboratory one 50 mB) that keeps its fluid and amount in
     * NBT. Right click while empty changes its capacity (sneak lowers it). The plain pipette fizzles when it takes a
     * corrosive fluid other than peroxide. It is an {@link com.hbm.port.api.fluid.IFillableItem}, so a pipette in a machine's
     * fluid slots is filled from or emptied into the tank in place ({@code FluidContainerSlots}); the siphon fills it too.
     */
    public static final class PipetteItem extends Item implements com.hbm.port.api.fluid.IFillableItem {
        public final String id;

        public PipetteItem(String id) {
            super(new Item.Properties().stacksTo(1));
            this.id = id;
        }

        public int maxFill() {
            return this.id.equals("pipette_laboratory") ? 50 : 1_000;
        }

        private void init(ItemStack stack) {
            var tag = stack.getOrCreateTag();
            if (!tag.contains("capacity")) {
                tag.putShort("type", (short) com.hbm.port.api.fluid.HbmFluids.NONE.getId());
                tag.putShort("fill", (short) 0);
                tag.putShort("capacity", (short) this.maxFill());
            }
        }

        public com.hbm.port.api.fluid.HbmFluid getType(ItemStack stack) {
            this.init(stack);
            return com.hbm.port.api.fluid.HbmFluids.fromId(stack.getTag().getShort("type"));
        }

        public int getFill(ItemStack stack) {
            this.init(stack);
            return stack.getTag().getShort("fill");
        }

        public int getCapacity(ItemStack stack) {
            this.init(stack);
            return stack.getTag().getShort("capacity");
        }

        private void setFill(ItemStack stack, com.hbm.port.api.fluid.HbmFluid type, int fill) {
            this.init(stack);
            stack.getTag().putShort("type", (short) type.getId());
            stack.getTag().putShort("fill", (short) fill);
        }

        /** {@code willFizzle}: only the plain pipette, for corrosive fluids that are not peroxide. */
        public boolean willFizzle(com.hbm.port.api.fluid.HbmFluid type) {
            return this.id.equals("pipette") && type.hasTrait(com.hbm.port.api.fluid.trait.FT_Corrosive.class)
                    && type != com.hbm.port.api.fluid.HbmFluids.PEROXIDE;
        }

        @Override
        public boolean providesFluid(com.hbm.port.api.fluid.HbmFluid type, ItemStack stack) {
            return this.getType(stack) == type;
        }

        @Override
        public boolean acceptsFluid(com.hbm.port.api.fluid.HbmFluid type, ItemStack stack) {
            return (type == this.getType(stack) || this.getFill(stack) == 0)
                    && !type.hasTrait(com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Amat.class);
        }

        /** {@code tryFill}: returns what did not fit. A fizzling fluid destroys the pipette. */
        @Override
        public int tryFill(com.hbm.port.api.fluid.HbmFluid type, int amount, ItemStack stack) {
            if (!this.acceptsFluid(type, stack)) return amount;
            int toFill = Math.min(this.getCapacity(stack) - this.getFill(stack), amount);
            this.setFill(stack, type, this.getFill(stack) + toFill);
            if (this.getFill(stack) > 0 && this.willFizzle(type)) stack.setCount(0);
            return amount - toFill;
        }

        /** {@code tryEmpty}: returns what was taken out. */
        @Override
        public int tryEmpty(com.hbm.port.api.fluid.HbmFluid type, int amount, ItemStack stack) {
            if (this.getType(stack) != type) return 0;
            int toUnload = Math.min(amount, this.getFill(stack));
            int left = this.getFill(stack) - toUnload;
            this.setFill(stack, left == 0 ? com.hbm.port.api.fluid.HbmFluids.NONE : type, left);
            return toUnload;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            this.init(stack);
            if (!level.isClientSide) {
                if (this.getFill(stack) == 0) {
                    boolean lab = this.id.equals("pipette_laboratory");
                    int step = lab ? 1 : 50;
                    int low = lab ? 1 : 50;
                    int capacity = player.isShiftKeyDown() ? Math.max(this.getCapacity(stack) - step, low)
                            : Math.min(this.getCapacity(stack) + step, this.maxFill());
                    stack.getTag().putShort("capacity", (short) capacity);
                    player.displayClientMessage(Component.literal(capacity + "/" + this.maxFill() + "mB"), true);
                } else {
                    player.displayClientMessage(Component.translatable("desc.item.pipette.noEmpty"), true);
                }
            }
            return InteractionResultHolder.success(stack);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            if (this.id.equals("pipette_laboratory")) {
                tooltip.add(Component.translatable("desc.item.pipette.corrosive"));
                tooltip.add(Component.translatable("desc.item.pipette.laboratory"));
            } else if (this.id.equals("pipette_boron")) {
                tooltip.add(Component.translatable("desc.item.pipette.corrosive"));
            } else {
                tooltip.add(Component.translatable("desc.item.pipette.noCorrosive"));
            }
            tooltip.add(Component.literal("Fluid: ").append(Component.translatable(this.getType(stack).getUnlocalizedName())));
            tooltip.add(Component.literal("Amount: " + this.getFill(stack) + "/" + this.getCapacity(stack) + "mB (" + this.maxFill() + "mB)"));
        }
    }

    /**
     * {@code ItemFluidSiphon}: right click a machine to drain one of its input tanks into the containers in the
     * player's inventory (full cans, tanks, barrels), and what is left, if under 1000 mB, into a pipette. One fluid
     * per click; fluids with the unsiphonable trait are skipped, laboratory pipettes are not used.
     */
    public static final class SiphonItem extends Item {
        public SiphonItem() {
            super(new Item.Properties().stacksTo(1));
        }

        @Override
        public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
            Level level = context.getLevel();
            Player player = context.getPlayer();
            if (player == null) return net.minecraft.world.InteractionResult.PASS;
            var core = com.hbm.port.item.lock.LockResolver.core(level, context.getClickedPos());
            if (!(core instanceof com.hbm.port.api.fluid.IFluidStandardReceiver receiver)) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            if (level.isClientSide) return net.minecraft.world.InteractionResult.SUCCESS;

            for (var tank : receiver.getReceivingTanks()) {
                if (tank.getFill() <= 0) continue;
                var type = tank.getTankType();
                if (type.hasTrait(com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Unsiphonable.class)) continue;

                boolean drained = false;
                ItemStack pipetteStack = null;
                var inventory = player.getInventory();
                for (int slot = 0; slot < inventory.items.size(); slot++) {
                    ItemStack held = inventory.items.get(slot);
                    if (held.isEmpty()) continue;
                    var container = com.hbm.port.fluid.container.FluidContainerRegistry.getContainer(type, held);
                    if (pipetteStack == null && held.getItem() instanceof PipetteItem pipette
                            && !pipette.willFizzle(type) && !pipette.id.equals("pipette_laboratory")) {
                        pipetteStack = held;
                    }
                    if (container == null) continue;
                    ItemStack full = com.hbm.port.fluid.container.FluidContainerRegistry.getFullContainer(held, type);
                    while (full != null && tank.getFill() >= container.content && !held.isEmpty()) {
                        drained = true;
                        held.shrink(1);
                        tank.setFill(tank.getFill() - container.content);
                        if (!inventory.add(full.copy())) player.drop(full.copy(), false);
                    }
                }
                if (pipetteStack != null && tank.getFill() < 1000) {
                    PipetteItem pipette = (PipetteItem) pipetteStack.getItem();
                    if (pipette.acceptsFluid(type, pipetteStack)) {
                        drained = true;
                        tank.setFill(pipette.tryFill(type, tank.getFill(), pipetteStack));
                    }
                }
                if (drained) {
                    core.setChanged();
                    return net.minecraft.world.InteractionResult.CONSUME;
                }
            }
            return net.minecraft.world.InteractionResult.PASS;
        }
    }
}
