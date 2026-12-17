package com.hbm.port.item.tools5;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.machine.rbmk.RbmkColumnBlock;
import com.hbm.port.machine.rbmk.RbmkConsoleEntity;
import com.hbm.port.machine.rbmk.RbmkCraneConsoleEntity;
import com.hbm.port.machine.rbmk.RbmkDisplayEntity;
import com.hbm.port.machine.solar.SolarBoilerPartBlock;
import com.hbm.port.machine.solar.SolarMirrorEntity;
import com.hbm.port.machine.solar.SolarRegistration;
import com.hbm.port.sound.HbmSounds;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Fifth batch of small tools of the original {@code ModItems}:
 * <ul>
 *   <li>{@code rangefinder} ({@code ItemRangefinder}): shows the distance to the looked at block;</li>
 *   <li>{@code detonator_laser} ({@code ItemLaserDetonator}): detonates the bomb the player looks at, up to 500
 *       blocks away;</li>
 *   <li>{@code mirror_tool} ({@code ItemMirrorTool}): memorizes a solar boiler and turns solar mirrors towards it;</li>
 *   <li>{@code rbmk_tool} ({@code ItemRBMKTool}): memorizes an RBMK column and links RBMK consoles and displays to it.</li>
 * </ul>
 * The polarized rangefinder (damage value 1, no recipe) is not ported; the original sends the readouts as HUD
 * messages, the port uses the action bar.
 */
public final class Tools5 {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    public static final double RANGEFINDER_REACH = 300D;
    public static final double LASER_REACH = 500D;

    static {
        add("rangefinder", RangefinderItem::new);
        add("detonator_laser", LaserDetonatorItem::new);
        add("mirror_tool", MirrorToolItem::new);
        add("rbmk_tool", RbmkToolItem::new);
    }

    private Tools5() { }

    private static void add(String id, Supplier<Item> factory) {
        ITEM_MAP.put(id, ITEMS.register(id, factory));
    }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(Tools5::addCreativeItems);
    }

    @Nullable
    public static Item item(String id) {
        RegistryObject<Item> object = ITEM_MAP.get(id);
        return object == null ? null : object.get();
    }

    public static List<String> ids() {
        return List.copyOf(ITEM_MAP.keySet());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.TOOLS_AND_UTILITIES) return;
        for (RegistryObject<Item> object : ITEM_MAP.values()) event.accept(object);
    }

    /**
     * First block along the look vector of the player. The rangefinder skips blocks without a collision box
     * ({@link ClipContext.Block#COLLIDER}), the laser detonator also hits charges and mines ({@link ClipContext.Block#OUTLINE}).
     */
    public static BlockHitResult rayTrace(Player player, double reach, ClipContext.Block mode) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(reach));
        return player.level().clip(new ClipContext(start, end, mode, ClipContext.Fluid.NONE, player));
    }

    /** {@code ((int) (dist * 10D)) / 10D + "m"}. */
    public static String formatDistance(double distance) {
        return ((int) (distance * 10D)) / 10D + "m";
    }

    public static final class RangefinderItem extends Item {
        public RangefinderItem() {
            super(new Item.Properties().stacksTo(1));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level.isClientSide) return InteractionResultHolder.success(stack);
            BlockHitResult hit = rayTrace(player, RANGEFINDER_REACH, ClipContext.Block.COLLIDER);
            if (hit.getType() == HitResult.Type.BLOCK) {
                double distance = player.getEyePosition().distanceTo(hit.getLocation());
                player.displayClientMessage(Component.literal(formatDistance(distance)), true);
            }
            return InteractionResultHolder.success(stack);
        }
    }

    public static final class LaserDetonatorItem extends Item {
        public LaserDetonatorItem() {
            super(new Item.Properties().stacksTo(1));
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.literal("Aim & click to detonate!"));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            BlockHitResult hit = rayTrace(player, LASER_REACH, ClipContext.Block.OUTLINE);
            BlockPos pos = hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
            if (!level.isClientSide) {
                if (pos != null && level.getBlockState(pos).getBlock() instanceof BombBlock bomb && bomb.detonatorTriggerable()) {
                    BombBlock.BombReturnCode code = bomb.explode(level, pos);
                    HbmSounds.playAt(player, "item.techBleep", 1F, 1F);
                    player.displayClientMessage(Component.translatable(code.getUnlocalizedMessage())
                            .withStyle(code.wasSuccessful() ? ChatFormatting.YELLOW : ChatFormatting.RED), true);
                } else {
                    HbmSounds.playAt(player, "item.techBoop", 1F, 1F);
                    player.displayClientMessage(Component.translatable(BombBlock.BombReturnCode.ERROR_NO_BOMB.getUnlocalizedMessage())
                            .withStyle(ChatFormatting.RED), true);
                }
            } else if (pos != null) {
                Vec3 beam = new Vec3(pos.getX() + 0.5D - player.getX(), pos.getY() + 0.5D - player.getY(), pos.getZ() + 0.5D - player.getZ());
                double length = Math.min(beam.length(), 15D);
                beam = beam.normalize();
                for (int i = 0; i < length; i++) {
                    double rand = level.random.nextDouble() * length + 3D;
                    level.addParticle(DustParticleOptions.REDSTONE, player.getX() + beam.x * rand,
                            player.getY() + beam.y * rand, player.getZ() + beam.z * rand, 0, 0, 0);
                }
            }
            return InteractionResultHolder.success(stack);
        }
    }

    /** Both link tools have {@code +2} attack damage in the original. */
    private abstract static class LinkTool extends Item {
        private final Multimap<Attribute, AttributeModifier> modifiers;

        LinkTool() {
            super(new Item.Properties().stacksTo(1));
            this.modifiers = ImmutableMultimap.of(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 2D, AttributeModifier.Operation.ADDITION));
        }

        abstract String id();

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return slot == EquipmentSlot.MAINHAND ? this.modifiers : super.getDefaultAttributeModifiers(slot);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            for (String line : Component.translatable("item.hbm." + id() + ".desc").getString().split("\\$")) {
                tooltip.add(Component.literal(line).withStyle(ChatFormatting.YELLOW));
            }
        }

        static void store(ItemStack stack, int x, int y, int z) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putInt("posX", x);
            tag.putInt("posY", y);
            tag.putInt("posZ", z);
        }

        void say(Player player, String suffix, ChatFormatting color) {
            player.sendSystemMessage(Component.translatable("item.hbm." + id() + "." + suffix).withStyle(color));
        }
    }

    /**
     * {@code ItemMirrorTool}: using it on a solar boiler stores the position one block above the core, using it on a
     * mirror points the mirror there when the boiler is within 100 blocks and at least 45 degrees above the mirror.
     */
    public static final class MirrorToolItem extends LinkTool {
        @Override String id() { return "mirror_tool"; }

        @Nullable
        public static BlockPos boilerCore(Level level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            if (state.is(SolarRegistration.MACHINE_SOLAR_BOILER.get())) return pos;
            if (state.getBlock() instanceof SolarBoilerPartBlock) return SolarBoilerPartBlock.core(pos, state);
            return null;
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            Level level = context.getLevel();
            Player player = context.getPlayer();
            BlockPos pos = context.getClickedPos();
            ItemStack stack = context.getItemInHand();
            BlockPos core = boilerCore(level, pos);
            if (core != null) {
                if (!level.isClientSide && player != null) {
                    store(stack, core.getX(), core.getY() + 1, core.getZ());
                    say(player, "linked", ChatFormatting.YELLOW);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (level.getBlockState(pos).is(SolarRegistration.SOLAR_MIRROR.get()) && stack.hasTag()) {
                if (!level.isClientSide && player != null && level.getBlockEntity(pos) instanceof SolarMirrorEntity mirror) {
                    CompoundTag tag = stack.getTag();
                    BlockPos target = new BlockPos(tag.getInt("posX"), tag.getInt("posY"), tag.getInt("posZ"));
                    if (!SolarMirrorEntity.isWithinReach(pos, target)) say(player, "reach", ChatFormatting.RED);
                    else if (!SolarMirrorEntity.isWithinAngle(pos, target)) say(player, "angle", ChatFormatting.RED);
                    else mirror.setTarget(target.getX(), target.getY(), target.getZ());
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }
    }

    /**
     * {@code ItemRBMKTool}: using it on an RBMK column stores the column, using it on a console, a crane console or a
     * display points that device at the stored column.
     */
    public static final class RbmkToolItem extends LinkTool {
        @Override String id() { return "rbmk_tool"; }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            Level level = context.getLevel();
            Player player = context.getPlayer();
            BlockPos pos = context.getClickedPos();
            ItemStack stack = context.getItemInHand();
            if (level.getBlockState(pos).getBlock() instanceof RbmkColumnBlock) {
                if (!level.isClientSide && player != null) {
                    store(stack, pos.getX(), pos.getY(), pos.getZ());
                    say(player, "linked", ChatFormatting.YELLOW);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            BlockEntity entity = level.getBlockEntity(pos);
            boolean device = entity instanceof RbmkConsoleEntity || entity instanceof RbmkCraneConsoleEntity
                    || entity instanceof RbmkDisplayEntity;
            if (device && stack.hasTag()) {
                if (!level.isClientSide && player != null) {
                    CompoundTag tag = stack.getTag();
                    int x = tag.getInt("posX");
                    int y = tag.getInt("posY");
                    int z = tag.getInt("posZ");
                    if (entity instanceof RbmkConsoleEntity console) console.setTarget(x, y, z);
                    else if (entity instanceof RbmkCraneConsoleEntity crane) crane.setTarget(x, y, z);
                    else if (entity instanceof RbmkDisplayEntity display) display.setTarget(x, y, z);
                    say(player, "set", ChatFormatting.YELLOW);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }
    }
}
