package com.hbm.port.item.melee2;

import com.hbm.port.HbmPort;
import com.hbm.port.material.tool.HbmSwordItem;
import com.hbm.port.material.tool.HbmToolMaterial;
import com.hbm.port.material.tool.ToolRegistration;
import com.hbm.port.pollution.Pollution2Registration;
import com.hbm.port.sound.HbmSounds;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * The plain sword class weapons of {@code ModItems}: the {@code WeaponSpecial} family (wooden and lead
 * gavel, Ullapool Caber, memespoon, flipped wrench, the sign battle axes), {@code RedstoneSword} and
 * {@code BigSword}. Every item keeps the original tool material: {@code ToolMaterial.WOOD/STONE/EMERALD}
 * map to the vanilla wood, stone and diamond tiers, {@code tMatSteel}, {@code tMatAlloy} and
 * {@code tMatElec} to the HBM values, and total damage is {@code 4 + material damage}.
 *
 * <p>Like the original, hitting with a {@code WeaponSpecial} does not wear the item. Left out on purpose:
 * {@code diamond_gavel} and {@code mese_gavel} (only reachable through the spell book recipes) and the
 * {@code ExplosionVNT} of the memespoon, which is approximated by a plain radial damage falloff.</p>
 */
public final class MeleeSpecials {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    /** {@code tMatAlloy}: harvest 3, 2000 uses, speed 15, damage 5, enchantability 5. */
    public static final HbmToolMaterial ALLOY = new HbmToolMaterial("alloy", 2000, 15.0F, 5, 3);
    /** {@code tMatElec}: harvest 3, unbreakable (0 uses), speed 30, damage 12, enchantability 2. */
    public static final HbmToolMaterial ELEC = new HbmToolMaterial("elec", 0, 30.0F, 2, 3);

    public enum Kind { WOOD_GAVEL, LEAD_GAVEL, ULLAPOOL_CABER, MEMESPOON, WRENCH_FLIPPED, STOPSIGN, SOPSIGN,
        CHERNOBYLSIGN, REDSTONE_SWORD, BIG_SWORD }

    static {
        add("wood_gavel", Kind.WOOD_GAVEL, Tiers.WOOD, 4F);
        add("lead_gavel", Kind.LEAD_GAVEL, ToolRegistration.STEEL, 6F);
        add("ullapool_caber", Kind.ULLAPOOL_CABER, ToolRegistration.STEEL, 6F);
        add("memespoon", Kind.MEMESPOON, ToolRegistration.STEEL, 6F);
        add("wrench_flipped", Kind.WRENCH_FLIPPED, ELEC, 16F);
        add("stopsign", Kind.STOPSIGN, ALLOY, 9F);
        add("sopsign", Kind.SOPSIGN, ALLOY, 9F);
        add("chernobylsign", Kind.CHERNOBYLSIGN, ALLOY, 9F);
        add("redstone_sword", Kind.REDSTONE_SWORD, Tiers.STONE, 5F);
        add("big_sword", Kind.BIG_SWORD, Tiers.DIAMOND, 7F);
    }

    private MeleeSpecials() { }

    private static void add(String id, Kind kind, Tier tier, float totalDamage) {
        ITEM_MAP.put(id, ITEMS.register(id, () -> new Special(kind, tier, totalDamage)));
    }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(MeleeSpecials::addCreativeItems);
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
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        for (RegistryObject<Item> object : ITEM_MAP.values()) event.accept(object);
    }

    /** One class for the whole family; {@link Kind} selects the original {@code this == ModItems.x} branch. */
    public static final class Special extends HbmSwordItem {
        private final Kind kind;

        Special(Kind kind, Tier tier, float totalDamage) {
            super(tier, totalDamage - 1F, ToolRegistration.SWORD_SPEED, new Item.Properties());
            this.kind = kind;
        }

        public Kind kind() { return kind; }

        @Override
        public Rarity getRarity(ItemStack stack) {
            return kind == Kind.ULLAPOOL_CABER ? Rarity.UNCOMMON : Rarity.COMMON;
        }

        private static void whack(LivingEntity target, String key, float pitch) {
            HbmSounds.play(target.level(), target.getX(), target.getY(), target.getZ(), key, 3.0F, pitch);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            Level level = target.level();
            switch (kind) {
                case WOOD_GAVEL -> whack(target, "weapon.whack", 1.0F);
                case LEAD_GAVEL -> {
                    whack(target, "weapon.whack", 1.0F);
                    var lead = Pollution2Registration.leadEffect();
                    if (!level.isClientSide && lead != null) target.addEffect(new MobEffectInstance(lead, 15 * 20, 4));
                }
                case ULLAPOOL_CABER -> {
                    if (!level.isClientSide) {
                        level.explode(null, target.getX(), target.getY(), target.getZ(), 7.5F, Level.ExplosionInteraction.TNT);
                    }
                    stack.hurtAndBreak(505, attacker, e -> e.broadcastBreakEvent(InteractionHand.MAIN_HAND));
                }
                case MEMESPOON -> memespoon(target, attacker);
                case STOPSIGN, SOPSIGN -> HbmSounds.play(level, target.getX(), target.getY(), target.getZ(), "weapon.stop", 1.0F, 1.0F);
                default -> { }
            }
            return true;
        }

        /** Crits while falling: 50 damage after a fall of 2 blocks, a 15 block blast after a fall of 20. */
        private static void memespoon(LivingEntity target, LivingEntity attacker) {
            Level level = target.level();
            if (level.isClientSide || !(attacker instanceof Player player)) return;
            if (player.fallDistance >= 2) {
                HbmSounds.play(level, target.getX(), target.getY(), target.getZ(), "weapon.bang", 3.0F, 0.75F);
                target.hurt(level.damageSources().playerAttack(player), 50F);
            }
            if (player.fallDistance >= 20 && !player.getAbilities().instabuild) {
                double cx = target.getX();
                double cy = target.getY() + target.getBbHeight() / 2D;
                double cz = target.getZ();
                if (level instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 1, 0D, 0D, 0D, 0D);
                    server.playSound(null, cx, cy, cz, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 4.0F, 1.0F);
                }
                DamageSource source = level.damageSources().explosion(null, player);
                for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(cx - 15, cy - 15, cz - 15, cx + 15, cy + 15, cz + 15))) {
                    double distance = Math.sqrt(victim.distanceToSqr(cx, cy, cz));
                    if (distance >= 15D || victim == player) continue;
                    victim.hurt(source, (float) (150D * (1D - distance / 15D)));
                }
            }
        }

        /** {@code RedstoneSword.onItemUse}: puts a redstone wire on the clicked face and wears 14 uses. */
        @Override
        public InteractionResult useOn(UseOnContext context) {
            if (kind != Kind.REDSTONE_SWORD) return super.useOn(context);
            Level level = context.getLevel();
            Player player = context.getPlayer();
            BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
            ItemStack stack = context.getItemInHand();
            if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack)) return InteractionResult.FAIL;
            if (level.isEmptyBlock(pos)) {
                BlockState wire = Blocks.REDSTONE_WIRE.defaultBlockState();
                level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, SoundEvents.ITEM_BREAK,
                        SoundSource.PLAYERS, 1.0F, level.random.nextFloat() * 0.4F + 0.8F);
                if (!level.isClientSide && wire.canSurvive(level, pos)) level.setBlock(pos, wire, 3);
            }
            if (player != null) stack.hurtAndBreak(14, player, e -> e.broadcastBreakEvent(context.getHand()));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            switch (kind) {
                case ULLAPOOL_CABER -> {
                    tooltip.add(Component.literal("High-yield Scottish face removal."));
                    tooltip.add(Component.literal("A sober person would throw it..."));
                }
                case WRENCH_FLIPPED -> tooltip.add(Component.literal("Wrench 2: The Wrenchening"));
                case MEMESPOON -> {
                    tooltip.add(Component.literal("Level 10 Shovel").withStyle(ChatFormatting.DARK_GRAY));
                    tooltip.add(Component.literal("Deals crits while the wielder is rocket jumping").withStyle(ChatFormatting.AQUA));
                    tooltip.add(Component.literal("20% slower firing speed").withStyle(ChatFormatting.RED));
                    tooltip.add(Component.literal("No random critical hits").withStyle(ChatFormatting.RED));
                }
                case WOOD_GAVEL -> tooltip.add(Component.literal("Thunk!"));
                case LEAD_GAVEL -> tooltip.add(Component.literal("You are hereby sentenced to lead poisoning."));
                default -> { }
            }
        }
    }
}
