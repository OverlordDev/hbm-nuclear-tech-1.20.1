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
}
