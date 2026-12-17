package com.hbm.port.material.tool.ability;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import com.hbm.port.radiation.RadiationContamination;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.handler.ability.IWeaponAbility}.
 *
 * <p>BEHEADER and STUN are the weapon abilities the steel/titanium/cobalt tools use; VAMPIRE is the
 * CMB sword's second ability. All three keep the original triggers and numbers. The skull metadata
 * ids of 1.7.10 became separate head items in 1.20.1, and the player head stores a game profile
 * instead of a {@code SkullOwner} string.</p>
 */
public interface IWeaponAbility extends IBaseAbility {
    void onHit(int level, Level world, Player player, Entity victim, Item tool);

    int SORT_ORDER_BASE = 200;

    // region handlers
    IWeaponAbility NONE = new IWeaponAbility() {
        @Override public String getName() { return ""; }
        @Override public int sortOrder() { return SORT_ORDER_BASE; }
        @Override public void onHit(int level, Level world, Player player, Entity victim, Item tool) { }
    };

    IWeaponAbility VAMPIRE = new IWeaponAbility() {
        /** Original {@code amountAtLevel}. */
        float[] amountAtLevel = { 2F, 3F, 5F, 10F, 50F };

        @Override public String getName() { return "weapon.ability.vampire"; }
        @Override public int levels() { return amountAtLevel.length; }
        @Override public String getExtension(int level) { return " (" + amountAtLevel[level] + ")"; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 2; }

        @Override
        public void onHit(int level, Level world, Player player, Entity victim, Item tool) {
            if (!(victim instanceof LivingEntity living) || living.getHealth() <= 0.0F) return;
            float amount = amountAtLevel[level];
            living.setHealth(living.getHealth() - amount);
            if (living.getHealth() <= 0.0F) living.die(world.damageSources().magic());
            player.heal(amount);
        }
    };

    IWeaponAbility STUN = new IWeaponAbility() {
        /** Original {@code durationAtLevel}, in seconds. */
        int[] durationAtLevel = { 2, 3, 5, 10, 15 };

        @Override public String getName() { return "weapon.ability.stun"; }
        @Override public int levels() { return durationAtLevel.length; }
        @Override public String getExtension(int level) { return " (" + durationAtLevel[level] + ")"; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 3; }

        @Override
        public void onHit(int level, Level world, Player player, Entity victim, Item tool) {
            int duration = durationAtLevel[level];
            if (victim instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration * 20, 4));
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration * 20, 4));
            }
        }
    };

    IWeaponAbility BEHEADER = new IWeaponAbility() {
        @Override public String getName() { return "weapon.ability.beheader"; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 8; }

        @Override
        public void onHit(int level, Level world, Player player, Entity victim, Item tool) {
            if (!(victim instanceof LivingEntity living) || living.getHealth() > 0.0F) return;

            if (living instanceof WitherSkeleton) {
                // 1.7.10: skeleton meta 1 = wither skull, 1/20 chance, otherwise three coal
                if (world.getRandom().nextInt(20) == 0) {
                    living.spawnAtLocation(new ItemStack(Items.WITHER_SKELETON_SKULL), 0.0F);
                } else {
                    living.spawnAtLocation(new ItemStack(Items.COAL, 3), 0.0F);
                }
            } else if (living instanceof Skeleton) {
                living.spawnAtLocation(new ItemStack(Items.SKELETON_SKULL), 0.0F);
            } else if (living instanceof Zombie) {
                living.spawnAtLocation(new ItemStack(Items.ZOMBIE_HEAD), 0.0F);
            } else if (living instanceof Creeper) {
                living.spawnAtLocation(new ItemStack(Items.CREEPER_HEAD), 0.0F);
            } else if (living instanceof MagmaCube) {
                living.spawnAtLocation(new ItemStack(Items.MAGMA_CREAM, 3), 0.0F);
            } else if (living instanceof Slime) {
                living.spawnAtLocation(new ItemStack(Items.SLIME_BALL, 3), 0.0F);
            } else if (living instanceof Player other) {
                ItemStack head = new ItemStack(Items.PLAYER_HEAD);
                head.getOrCreateTag().putString("SkullOwner", other.getGameProfile().getName());
                living.spawnAtLocation(head, 0.0F);
            } else {
                living.spawnAtLocation(new ItemStack(Items.ROTTEN_FLESH, 3), 0.0F);
                living.spawnAtLocation(new ItemStack(Items.BONE, 2), 0.0F);
            }
        }
    };
    /** Original {@code RADIATION}: contaminates the victim with the creative-type dose of the level. */
    IWeaponAbility RADIATION = new IWeaponAbility() {
        float[] radAtLevel = { 15F, 50F, 500F };

        @Override public String getName() { return "weapon.ability.radiation"; }
        @Override public int levels() { return radAtLevel.length; }
        @Override public String getExtension(int level) { return " (" + radAtLevel[level] + ")"; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 1; }

        @Override
        public void onHit(int level, Level world, Player player, Entity victim, Item tool) {
            if (victim instanceof LivingEntity living) {
                RadiationContamination.contaminate(living, RadiationContamination.ContaminationType.CREATIVE,
                        radAtLevel[level]);
            }
        }
    };

    /** The 25 collectible heads the original {@code BobbleType} lists after the blank one. */
    String[] BOBBLEHEADS = { "strength", "perception", "endurance", "charisma", "intelligence", "agility", "luck",
            "bob", "frizzle", "pu238", "vt", "doc", "bluehat", "pheo", "adam29", "uffr", "vaer", "nos", "drillgon",
            "cirno", "microwave", "peep", "mellow", "abel", "wolf" };

    /** Original {@code BOBBLE}: a dead monster rarely drops a random collectible bobblehead. */
    IWeaponAbility BOBBLE = new IWeaponAbility() {
        @Override public String getName() { return "weapon.ability.bobble"; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 9; }

        @Override
        public void onHit(int level, Level world, Player player, Entity victim, Item tool) {
            if (!(victim instanceof Monster mob) || mob.getHealth() > 0.0F) return;
            int chance = mob.getMaxHealth() > 20 ? 750 : 1000;
            if (world.getRandom().nextInt(chance) != 0) return;
            String head = BOBBLEHEADS[world.getRandom().nextInt(BOBBLEHEADS.length)];
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "bobblehead_" + head));
            if (item != null) mob.spawnAtLocation(new ItemStack(item), 0.0F);
        }
    };
    // endregion handlers

    IWeaponAbility[] ABILITIES = { NONE, RADIATION, VAMPIRE, STUN, BEHEADER, BOBBLE };

    static IWeaponAbility getByName(String name) {
        for (IWeaponAbility ability : ABILITIES) {
            if (ability.getName().equals(name)) return ability;
        }
        return NONE;
    }
}
