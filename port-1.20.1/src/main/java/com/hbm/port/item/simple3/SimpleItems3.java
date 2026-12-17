package com.hbm.port.item.simple3;

import com.hbm.port.HbmPort;
import com.hbm.port.item.miscitems.LoreItem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Small single purpose items of the original {@code ModItems}: the 3x3x3 fertilizer powder
 * ({@code ItemFertilizer}), the fuse ({@code ItemCustomLore}), the Polaroid ({@code ItemPolaroid}) and the
 * dead man's explosive detonator ({@code ItemDrop}, {@code detonator_de} branch).
 *
 * <p>The original rolls {@code polaroidID} once per launch (1 to 18) and picks the texture and the quote from it;
 * the port keeps the first one, {@link #POLAROID_ID}.</p>
 */
public final class SimpleItems3 {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    public static final int POLAROID_ID = 1;

    static {
        add("powder_fertilizer", FertilizerItem::new);
        add("fuse", () -> new LoreItem(new Item.Properties()));
        add("polaroid", PolaroidItem::new);
        add("detonator_de", DeadDropDetonatorItem::new);
    }

    private SimpleItems3() { }

    private static void add(String id, Supplier<Item> factory) {
        ITEM_MAP.put(id, ITEMS.register(id, factory));
    }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(SimpleItems3::addCreativeItems);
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

    /** {@code ItemFertilizer}: bone meal on every growable block of the 3x3x3 cube around the clicked one. */
    public static final class FertilizerItem extends Item {
        public FertilizerItem() {
            super(new Item.Properties());
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            Level level = context.getLevel();
            Player player = context.getPlayer();
            BlockPos center = context.getClickedPos();
            ItemStack stack = context.getItemInHand();
            if (player != null && !player.mayUseItemAt(center, context.getClickedFace(), stack)) return InteractionResult.FAIL;
            boolean didSomething = false;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                boolean success = fertilize(level, pos.immutable());
                didSomething |= success;
                if (success && !level.isClientSide) level.levelEvent(2005, pos, 0);
            }
            if (didSomething && (player == null || !player.getAbilities().instabuild)) stack.shrink(1);
            return didSomething ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
        }

        /** Applies bone meal at one position; the 1.20.1 helper already handles the server only growth. */
        public static boolean fertilize(Level level, BlockPos pos) {
            if (level.isClientSide) {
                // The client cannot grow anything, but it must know whether the server will (same test as vanilla).
                var state = level.getBlockState(pos);
                return state.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock growable
                        && growable.isValidBonemealTarget(level, pos, state, true);
            }
            return BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, null);
        }
    }

    /** {@code ItemPolaroid}: a short resistance III while the holder is below five hearts. */
    public static final class PolaroidItem extends Item {
        public PolaroidItem() {
            super(new Item.Properties().stacksTo(1));
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            if (level.isClientSide || !(entity instanceof Player player)) return;
            if (player.getHealth() < 10F) player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 10, 2));
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.literal("Fate chosen"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal(quote(POLAROID_ID)));
        }

        /** The original per id quotes: only the ones that read as plain text, the rest are ciphers kept verbatim. */
        static String quote(int id) {
            return switch (id) {
                case 2 -> "Clear as glass.";
                case 3 -> "'M";
                case 4 -> "It's about time.";
                case 5 -> "If you stare long into the abyss, the abyss stares back.";
                case 6 -> "public Party celebration = new Party();";
                case 7 -> "V urnerq lbh yvxr EBG13!";
                case 8 -> "11011100";
                case 9 -> "Vg'f nobhg gvzr.";
                case 10 -> "Schrabidium dislikes the breeding reactor.";
                case 11 -> "yss stares back.6public Party cel";
                case 12 -> "Red streaks.";
                case 13 -> "Q1";
                case 14 -> "Q4";
                case 15 -> "Q3";
                case 16 -> "Q2";
                case 17 -> "Two friends before christmas.";
                case 18 -> "Duchess of the boxcars.";
                default -> "...";
            };
        }
    }

    /** {@code ItemDrop}: dropped on the ground, the dead man's explosive goes off as a 15 block flaming blast. */
    public static final class DeadDropDetonatorItem extends Item {
        public DeadDropDetonatorItem() {
            super(new Item.Properties().stacksTo(1));
        }

        @Override
        public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
            if (entity == null || entity.level().isClientSide) return false;
            if (entity.isRemoved()) return true;
            entity.level().explode(entity, entity.getX(), entity.getY(), entity.getZ(), 15.0F, true,
                    Level.ExplosionInteraction.TNT);
            entity.discard();
            return true;
        }
    }
}
