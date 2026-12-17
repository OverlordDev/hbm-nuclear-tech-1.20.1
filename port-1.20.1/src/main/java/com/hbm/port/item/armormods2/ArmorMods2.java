package com.hbm.port.item.armormods2;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.hbm.port.HbmPort;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.material.armor.powered.PoweredArmorItem;
import com.hbm.port.radiation.EntityRadiation;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The armor mods of {@code ItemModBathwater}, {@code ItemModHealth}, {@code ItemModPads},
 * {@code ItemModLodestone}, {@code ItemModCharm}, {@code ItemModMedal} and {@code ItemModServos}:
 * bathwater (poisons or withers the attacker), the heart boosters (+40/+60 max health), the boot pads
 * (fall damage multiplier, the static pads also charge powered armor while walking), the magnets and
 * lodestone (pull items in), the meteor and protection charms (broadcaster damage), the liquidator
 * medal (-10 RAD/s) and the servo sets (haste and damage on the chestplate, speed and jump on the
 * leggings).
 *
 * <p>Not carried over: the original player keybind that toggles the magnets, the meteor handling of
 * the two charms (the port has no meteor shower yet) and the shield mod {@code australium_iii}, which
 * feeds a player shield system that does not exist here.</p>
 */
public final class ArmorMods2 {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final ResourceKey<DamageType> BROADCAST =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(HbmPort.MOD_ID, "broadcast"));
    private static boolean registered;

    static {
        add("bathwater", () -> new Bathwater(false));
        add("bathwater_mk2", () -> new Bathwater(true));
        add("heart_container", () -> new Health(20F, false));
        add("heart_booster", () -> new Health(40F, false));
        add("heart_fab", () -> new Health(60F, false));
        add("black_diamond", () -> new Health(40F, true));
        add("morning_glory", MorningGlory::new);
        add("quartz_plutonium", Quartz::new);
        add("spider_milk", Milk::new);
        add("ink", Ink::new);
        add("pads_rubber", () -> new Pads(0.5F, false));
        add("pads_slime", () -> new Pads(0.25F, false));
        add("pads_static", () -> new Pads(0.75F, true));
        add("horseshoe_magnet", () -> new Lodestone(8));
        add("industrial_magnet", () -> new Lodestone(12));
        add("lodestone", () -> new Lodestone(5));
        add("meteor_charm", () -> new Charm(true));
        add("protection_charm", () -> new Charm(false));
        add("medal_liquidator", Medal::new);
        add("servo_set", () -> new Servos(false));
        add("servo_set_desh", () -> new Servos(true));
    }

    private ArmorMods2() { }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(ArmorMods2::addCreativeItems);
    }

    private static void add(String id, Supplier<Item> factory) {
        ITEM_MAP.put(id, ITEMS.register(id, factory));
    }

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

    private static int index(ItemStack armor) {
        if (armor.getItem() instanceof ArmorItem armorItem) {
            return switch (armorItem.getType()) {
                case HELMET -> 0;
                case CHESTPLATE -> 1;
                case LEGGINGS -> 2;
                case BOOTS -> 3;
            };
        }
        return 0;
    }

    /** The original alternated two colors every half second. */
    private static ChatFormatting blink(ChatFormatting first, ChatFormatting second) {
        return System.currentTimeMillis() % 1000 < 500 ? first : second;
    }

    private static String one(float value) {
        return String.valueOf(Math.round(value * 10) * 0.1D);
    }

    /** {@code ItemModBathwater}: any melee attacker is poisoned (poison III) or withered (wither V) for ten seconds. */
    public static class Bathwater extends ArmorModItem {
        private final boolean mk2;

        public Bathwater(boolean mk2) {
            super(ArmorModHandler.extra, true, true, true, true);
            this.mk2 = mk2;
        }

        private ChatFormatting color() {
            return mk2 ? blink(ChatFormatting.GREEN, ChatFormatting.YELLOW) : blink(ChatFormatting.BLUE, ChatFormatting.LIGHT_PURPLE);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Inflicts poison on the attacker").withStyle(color()));
            lines.add(Component.literal(""));
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            lines.add(Component.literal("  " + stack.getHoverName().getString() + " (Poisons attackers)").withStyle(color()));
        }

        @Override
        public void modDamage(LivingHurtEvent event, ItemStack armor) {
            if (event.getEntity().level().isClientSide) return;
            Entity attacker = event.getSource().getEntity();
            if (attacker instanceof LivingEntity living && event.getSource().getDirectEntity() != null) {
                living.addEffect(mk2 ? new MobEffectInstance(MobEffects.WITHER, 200, 4)
                        : new MobEffectInstance(MobEffects.POISON, 200, 2));
            }
        }
    }

    /** {@code ItemModHealth}: adds the given amount of max health while the chestplate is worn. */
    public static class Health extends ArmorModItem {
        public final float health;

        private final boolean nostalgia;

        public Health(float health, boolean nostalgia) {
            super(ArmorModHandler.extra, false, true, false, false);
            this.health = health;
            this.nostalgia = nostalgia;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("+" + one(health) + " health").withStyle(blink(ChatFormatting.RED, ChatFormatting.LIGHT_PURPLE)));
            lines.add(Component.literal(""));
            if (nostalgia) {
                lines.add(Component.literal("Nostalgia").withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.literal(""));
            }
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            lines.add(Component.literal("  " + stack.getHoverName().getString() + " (+" + one(health) + " health)")
                    .withStyle(blink(ChatFormatting.RED, ChatFormatting.LIGHT_PURPLE)));
        }

        @Override
        public Multimap<String, AttributeModifier> getModifiers(ItemStack armor) {
            Multimap<String, AttributeModifier> multimap = ArrayListMultimap.create();
            multimap.put(Attributes.MAX_HEALTH.getDescriptionId(), new AttributeModifier(
                    ArmorModHandler.UUIDs[index(armor)], "NTM Armor Mod Health", health,
                    AttributeModifier.Operation.ADDITION));
            return multimap;
        }
    }

    /** {@code ItemModPads}: boots-only fall damage multiplier; the static pads also charge powered armor on every step. */
    public static class Pads extends ArmorModItem {
        public final float damageMod;
        private final boolean charging;

        public Pads(float damageMod, boolean charging) {
            super(ArmorModHandler.boots_only, false, false, false, true);
            this.damageMod = damageMod;
            this.charging = charging;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            if (damageMod != 1F) {
                lines.add(Component.literal("-" + Math.round((1F - damageMod) * 100) + "% fall damage").withStyle(ChatFormatting.RED));
            }
            if (charging) {
                lines.add(Component.literal("Passively charges electric armor when walking").withStyle(ChatFormatting.DARK_PURPLE));
            }
            lines.add(Component.literal(""));
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            String percent = String.valueOf(Math.round((1F - damageMod) * 100));
            lines.add(Component.literal("  " + stack.getHoverName().getString() + " (-" + percent + "% fall dmg"
                    + (charging ? " / passive charge)" : ")")).withStyle(ChatFormatting.DARK_PURPLE));
        }

        @Override
        public void modDamage(LivingHurtEvent event, ItemStack armor) {
            if (event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL)) {
                event.setAmount(event.getAmount() * damageMod);
            }
        }

        @Override
        public void modUpdate(LivingEntity entity, ItemStack armor) {
            if (!charging || entity.level().isClientSide || !(entity instanceof Player player)) return;
            if (player.walkDist == player.walkDistO) return;
            // Original hasFSBArmorIgnoreCharge: a full powered set of one kind.
            PoweredArmorItem first = null;
            for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
                if (!(player.getItemBySlot(slot).getItem() instanceof PoweredArmorItem piece)) return;
                if (first == null) first = piece;
                else if (!piece.set().id().equals(first.set().id())) return;
            }
            for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
                ItemStack stack = player.getItemBySlot(slot);
                PoweredArmorItem powered = (PoweredArmorItem) stack.getItem();
                long charge = powered.set().drain() / 2;
                if (charge == 0) charge = powered.set().consumption() / 40;
                powered.setCharge(stack, Math.min(powered.getMaxCharge(stack), powered.getCharge(stack) + charge));
            }
        }
    }

    /** {@code ItemModLodestone}: pulls dropped items within {@code range} blocks toward the wearer. */
    public static class Lodestone extends ArmorModItem {
        public final int range;

        public Lodestone(int range) {
            super(ArmorModHandler.extra, true, true, true, true);
            this.range = range;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Attracts nearby items").withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.literal("Item attraction range: " + range).withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.literal(""));
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            lines.add(Component.literal("  " + stack.getHoverName().getString() + " (Magnetic range: " + range + ")")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        @Override
        public void modUpdate(LivingEntity entity, ItemStack armor) {
            if (entity.level().isClientSide) return;
            List<ItemEntity> items = entity.level().getEntitiesOfClass(ItemEntity.class,
                    entity.getBoundingBox().inflate(range));
            for (ItemEntity item : items) {
                Vec3 vec = entity.position().subtract(item.position()).normalize();
                Vec3 motion = item.getDeltaMovement().add(vec.x * 0.75D, vec.y * 0.75D, vec.z * 0.75D);
                if (vec.y > 0 && motion.y < 0.04D) motion = motion.add(0, 0.2D, 0);
                item.setDeltaMovement(motion);
                item.hurtMarked = true;
            }
        }
    }

    /** {@code ItemModCharm}: protection halves, the meteor charm negates, broadcaster damage. */
    public static class Charm extends ArmorModItem {
        private final boolean meteor;

        public Charm(boolean meteor) {
            super(ArmorModHandler.helmet_only, true, true, false, false);
            this.meteor = meteor;
        }

        public boolean isMeteor() {
            return meteor;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("You feel blessed.").withStyle(ChatFormatting.AQUA));
            if (meteor) {
                lines.add(Component.literal("Disables meteorite spawning.").withStyle(ChatFormatting.AQUA));
                lines.add(Component.literal("Negates broadcaster damage").withStyle(ChatFormatting.AQUA));
            } else {
                lines.add(Component.literal("Diverts meteors away from the player.").withStyle(ChatFormatting.AQUA));
                lines.add(Component.literal("Meteors no longer destroy blocks.").withStyle(ChatFormatting.AQUA));
                lines.add(Component.literal("Halves broadcaster damage").withStyle(ChatFormatting.AQUA));
            }
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            lines.add(Component.literal("  " + stack.getHoverName().getString()).withStyle(ChatFormatting.GOLD));
        }

        @Override
        public void modDamage(LivingHurtEvent event, ItemStack armor) {
            if (!event.getSource().is(BROADCAST)) return;
            event.setAmount(meteor ? 0F : event.getAmount() * 0.5F);
        }
    }

    /** {@code ItemModMedal}: removes 0.5 RAD from the wearer every tick (10 RAD/s). */
    public static class Medal extends ArmorModItem {
        public Medal() {
            super(ArmorModHandler.plate_only, true, true, false, false);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("-10 RAD/s").withStyle(ChatFormatting.GOLD));
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            lines.add(Component.literal("  " + stack.getHoverName().getString() + " (-10 RAD/s)").withStyle(ChatFormatting.GOLD));
        }

        @Override
        public void modUpdate(LivingEntity entity, ItemStack armor) {
            if (entity.level().isClientSide) return;
            EntityRadiation.setRadiation(entity, Math.max(EntityRadiation.getRadiation(entity) - 0.5F, 0F));
        }
    }

    /** {@code ItemModServos}: chestplate haste and damage, leggings speed and jump. */
    public static class Servos extends ArmorModItem {
        private final boolean desh;

        public Servos(boolean desh) {
            super(ArmorModHandler.servos, false, true, true, false);
            this.desh = desh;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal(desh ? "Chestplate: Haste III / Damage +150%" : "Chestplate: Haste I / Damage +50%")
                    .withStyle(ChatFormatting.DARK_PURPLE));
            lines.add(Component.literal(desh ? "Leggings: Speed +50% / Jump III" : "Leggings: Speed +25% / Jump II")
                    .withStyle(ChatFormatting.DARK_PURPLE));
            lines.add(Component.literal(""));
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            String name = "  " + stack.getHoverName().getString();
            int slot = index(armor);
            if (slot == 1) {
                lines.add(Component.literal(name + (desh ? " (Haste III / Damage +150%)" : " (Haste I / Damage +50%)"))
                        .withStyle(ChatFormatting.DARK_PURPLE));
            } else if (slot == 2) {
                lines.add(Component.literal(name + (desh ? " (Speed +50% / Jump III)" : " (Speed +25% / Jump II)"))
                        .withStyle(ChatFormatting.DARK_PURPLE));
            }
        }

        @Override
        public void modUpdate(LivingEntity entity, ItemStack armor) {
            int slot = index(armor);
            if (slot == 1) {
                entity.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, desh ? 2 : 0));
            } else if (slot == 2) {
                entity.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, desh ? 2 : 1));
            }
        }

        @Override
        public Multimap<String, AttributeModifier> getModifiers(ItemStack armor) {
            Multimap<String, AttributeModifier> multimap = ArrayListMultimap.create();
            int slot = index(armor);
            if (slot == 1) {
                multimap.put(Attributes.ATTACK_DAMAGE.getDescriptionId(), new AttributeModifier(
                        ArmorModHandler.UUIDs[slot], "NTM Armor Mod Servos", desh ? 1.5D : 0.5D,
                        AttributeModifier.Operation.MULTIPLY_TOTAL));
            } else if (slot == 2) {
                multimap.put(Attributes.MOVEMENT_SPEED.getDescriptionId(), new AttributeModifier(
                        ArmorModHandler.UUIDs[slot], "NTM Armor Mod Servos", desh ? 0.5D : 0.25D,
                        AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
            return multimap;
        }
    }

    /** {@code ItemModMorningGlory}: a 5% chance to gain resistance V when hurt, and wither is removed at once. */
    public static class MorningGlory extends ArmorModItem {
        public MorningGlory() {
            super(ArmorModHandler.extra, true, true, true, true);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("5% chance to apply resistance when hit, wither immunity")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(Component.literal(""));
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            lines.add(Component.literal("  " + stack.getHoverName().getString() + " (5% for resistance, wither immunity)")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        @Override
        public void modDamage(LivingHurtEvent event, ItemStack armor) {
            LivingEntity entity = event.getEntity();
            if (!entity.level().isClientSide && entity.getRandom().nextInt(20) == 0) {
                entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
            }
        }

        @Override
        public void modUpdate(LivingEntity entity, ItemStack armor) {
            if (!entity.level().isClientSide && entity.hasEffect(MobEffects.WITHER)) {
                entity.removeEffect(MobEffects.WITHER);
            }
        }
    }

    /** {@code ItemModQuartz}: every hit taken removes 10 RAD. */
    public static class Quartz extends ArmorModItem {
        public Quartz() {
            super(ArmorModHandler.extra, true, true, true, true);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Taking damage removes 10 RAD").withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.literal(""));
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            lines.add(Component.literal("  " + stack.getHoverName().getString() + " (-10 RAD when hit)")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        @Override
        public void modDamage(LivingHurtEvent event, ItemStack armor) {
            LivingEntity entity = event.getEntity();
            if (!entity.level().isClientSide) {
                EntityRadiation.setRadiation(entity, Math.max(EntityRadiation.getRadiation(entity) - 10F, 0F));
            }
        }
    }

    /** {@code ItemModMilk}: every harmful potion effect is removed each tick. */
    public static class Milk extends ArmorModItem {
        public Milk() {
            super(ArmorModHandler.extra, true, true, true, true);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Removes bad potion effects").withStyle(ChatFormatting.WHITE));
            lines.add(Component.literal(""));
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            lines.add(Component.literal("  " + stack.getHoverName().getString() + " (Removes bad potion effects)")
                    .withStyle(ChatFormatting.WHITE));
        }

        @Override
        public void modUpdate(LivingEntity entity, ItemStack armor) {
            List<net.minecraft.world.effect.MobEffect> bad = new ArrayList<>();
            for (MobEffectInstance effect : entity.getActiveEffects()) {
                if (effect.getEffect().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) {
                    bad.add(effect.getEffect());
                }
            }
            for (net.minecraft.world.effect.MobEffect effect : bad) entity.removeEffect(effect);
        }
    }

    /** {@code ItemModInk}: a 10% chance to nullify damage, dropping flowers. */
    public static class Ink extends ArmorModItem {
        public Ink() {
            super(ArmorModHandler.extra, true, true, true, true);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("10% chance to nullify damage").withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(Component.literal("Flowers!").withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(Component.literal(""));
            super.appendHoverText(stack, level, lines, flag);
        }

        @Override
        public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
            lines.add(Component.literal("  " + stack.getHoverName().getString() + " (10% chance to nullify damage)")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        @Override
        public void modDamage(LivingHurtEvent event, ItemStack armor) {
            LivingEntity entity = event.getEntity();
            if (entity.getRandom().nextInt(10) != 0) return;
            event.setAmount(0F);
            if (entity.level().isClientSide) return;
            if (entity.getRandom().nextInt(10) == 0) entity.spawnAtLocation(new ItemStack(net.minecraft.world.item.Items.DANDELION), 1.0F);
            net.minecraft.world.item.Item[] red = { net.minecraft.world.item.Items.POPPY, net.minecraft.world.item.Items.BLUE_ORCHID,
                    net.minecraft.world.item.Items.ALLIUM, net.minecraft.world.item.Items.AZURE_BLUET,
                    net.minecraft.world.item.Items.RED_TULIP, net.minecraft.world.item.Items.ORANGE_TULIP,
                    net.minecraft.world.item.Items.WHITE_TULIP, net.minecraft.world.item.Items.PINK_TULIP,
                    net.minecraft.world.item.Items.OXEYE_DAISY };
            entity.spawnAtLocation(new ItemStack(red[entity.getRandom().nextInt(red.length)]), 1.0F);
        }
    }
}
