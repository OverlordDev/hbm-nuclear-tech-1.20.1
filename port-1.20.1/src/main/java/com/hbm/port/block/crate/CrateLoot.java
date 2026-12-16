package com.hbm.port.block.crate;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.grenade.GrenadeExtra;
import com.hbm.port.weapon.grenade.GrenadeFilling;
import com.hbm.port.weapon.grenade.GrenadeFuze;
import com.hbm.port.weapon.grenade.GrenadeShell;
import com.hbm.port.weapon.grenade.ItemGrenadeUniversal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The seven original crate loot pools. Missing entries drop out at build time (relative
 * weights are preserved). After the kits1 slice the RED pool resolves all ten original entries
 * (including {@code ntm_dirt}); only the unported gun implementations
 * ({@code gun_liberator}/{@code gun_flaregun} in WEAPON, {@code gun_autoshotgun_sexy} in RED)
 * and the unported {@code EnumAmmoSecret} equestrian rounds in RED stay unresolved;
 * {@code machine_reactor_breeding} maps to the port's {@code machine_reactor} block. The CAN
 * pool is fully resolved (36 entries).
 */
public enum CrateLoot {
    SUPPLY, LEAD, METAL, RED, AMMO, CAN, WEAPON;

    private static final String[] AMMUNITION = ("p9_sp p9_fmj m357_sp m357_fmj m44_sp m44_fmj r556_sp r556_fmj "
            + "r762_sp r762_fmj g12 g12_slug g40_he rocket_he").split(" ");

    private static ItemStack stack(String id) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static void weight(List<ItemStack> pool, ItemStack entry, int weight) {
        if (!entry.isEmpty()) for (int i = 0; i < weight; i++) pool.add(entry);
    }

    // Retain relative weights when a dependency has not yet landed in this port.
    private static void add(List<ItemStack> pool, String ids, int... weights) {
        int i = 0;
        for (String id : ids.split(" ")) weight(pool, stack(id), weights.length == 0 ? 1 : weights[i++]);
    }

    public List<ItemStack> pool() {
        List<ItemStack> pool = new ArrayList<>();
        switch (this) {
            case SUPPLY -> {
                add(pool, "syringe_metal_stimpak syringe_antidote", 10, 5);
                weight(pool, ItemGrenadeUniversal.make(GrenadeShell.FRAG, GrenadeFilling.HE, GrenadeFuze.S3, GrenadeExtra.FRAG_SLEEVE), 8);
                weight(pool, ItemGrenadeUniversal.make(GrenadeShell.STICK, GrenadeFilling.HE, GrenadeFuze.IMPACT), 6);
                weight(pool, ItemGrenadeUniversal.make(GrenadeShell.FRAG, GrenadeFilling.INC, GrenadeFuze.S7), 4);
                add(pool, "ammo_container", 2);
            }
            case LEAD -> {
                for (String prefix : List.of("ingot_", "nugget_")) {
                    add(pool, prefix + String.join(" " + prefix, "uranium", "u238", "plutonium", "pu240", "neptunium",
                            "uranium_fuel", "plutonium_fuel", "mox_fuel"), 10, 8, 7, 6, 7, 8, 7, 6);
                }
                add(pool, "cell_deuterium cell_tritium cell_uf6 cell_puf6 pellet_rtg pellet_rtg_weak powder_yellowcake", 8, 8, 8, 8, 6, 7, 10);
            }
            case METAL -> {
                add(pool, "machine_press machine_reactor machine_wood_burner machine_diesel machine_rtg red_pylon", 10, 6, 10, 8, 4, 9);
                add(pool, "battery_pack_battery_lead machine_electric_furnace machine_assembly_machine machine_fluidtank", 10, 8, 10, 7);
                add(pool, "centrifuge_element motor coil_tungsten photo_panel coil_copper blade_titanium piston_selenium", 6, 8, 7, 3, 10, 3, 6);
            }
            case RED -> add(pool, "mysteryshovel gun_heavy_revolver_lilmac gun_autoshotgun_sexy gun_maresleg_broken "
                    + "ammo_m44_equestrian ammo_g12_equestrian ammo_bmg50_equestrian battery_spark bottle_sparkle bottle_rad "
                    + "ring_starmetal flame_pony ntm_dirt broadcaster_pc");
            case CAN -> {
                for (String food : ("beef tuna mystery pashtet cheese slime milk ass pizza tube tomato asbestos bhole hotdogs "
                        + "leftovers yogurt stew chinese oil fist spam fried napalm diesel kerosene recursion bark").split(" ")) {
                    add(pool, "canned_" + food);
                }
                add(pool, "can_smart can_creature can_redbomb can_mrsugar can_overcharge can_luna can_breen can_bepis pudding");
            }
            case WEAPON -> add(pool, "gun_light_revolver gun_maresleg gun_heavy_revolver gun_greasegun "
                    + "gun_liberator gun_flaregun gun_panzerschreck gun_fliegerfaust", 10, 7, 5, 5, 2, 8, 1, 2);
            case AMMO -> throw new IllegalStateException("Independent rolls");
        }
        return pool;
    }

    public List<ItemStack> contents(RandomSource random) {
        List<ItemStack> result = new ArrayList<>();
        if (this == AMMO) {
            result.add(stack("cap_nuka").copyWithCount(12 + random.nextInt(21)));
            result.add(stack("syringe_metal_stimpak").copyWithCount(1 + random.nextInt(3)));
            for (int i = 0; i < AMMUNITION.length; i++) {
                if (random.nextBoolean()) result.add(stack("ammo_" + AMMUNITION[i]).copyWithCount(
                        i < 12 ? 16 + random.nextInt(17) : 2 + random.nextInt(3)));
            }
            if (random.nextInt(10) == 0) result.add(stack("syringe_metal_super").copyWithCount(2));
            result.removeIf(ItemStack::isEmpty);
            return result;
        }
        List<ItemStack> pool = pool();
        if (this == RED || pool.isEmpty()) return pool;
        int count;
        if (this == WEAPON) {
            count = 1 + random.nextInt(2);
            if (random.nextInt(100) == 34) count = 25;
        } else {
            count = this == CAN ? 5 + random.nextInt(4) : 3 + random.nextInt(3);
        }
        for (int i = 0; i < count; i++) result.add(pool.get(random.nextInt(pool.size())).copy());
        return result;
    }

    /** Original {@code Block.spawnAsEntity}: random offset inside one block, small upward bounce. */
    static void eject(Level level, BlockPos pos, RandomSource random, ItemStack item) {
        ItemEntity entity = new ItemEntity(level, pos.getX() + .1 + random.nextFloat() * .8,
                pos.getY() + .1 + random.nextFloat() * .8, pos.getZ() + .1 + random.nextFloat() * .8, item);
        entity.setDeltaMovement(random.nextGaussian() * .05, random.nextGaussian() * .05 + .2, random.nextGaussian() * .05);
        level.addFreshEntity(entity);
    }

    InteractionResult open(Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).is(CrateRegistration.CROWBAR.get())) return InteractionResult.PASS;
        if (!level.isClientSide) {
            RandomSource random = level.random;
            for (ItemStack item : contents(random)) {
                if (this == AMMO || this == CAN) Block.popResource(level, pos, item);
                else eject(level, pos, random, item);
            }
            level.removeBlock(pos, false);
            HbmSounds.play(level, pos.getX(), pos.getY(), pos.getZ(), "block.crateBreak", .5F, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

final class BlockCrate extends FallingBlock {
    final CrateLoot loot;

    BlockCrate(Properties properties, CrateLoot loot) {
        super(properties);
        this.loot = loot;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return loot.open(level, pos, player, hand);
    }
}

final class BlockAmmoCrate extends Block {
    BlockAmmoCrate() {
        super(Properties.of().strength(1, 2.5F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return CrateLoot.AMMO.open(level, pos, player, hand);
    }
}

final class BlockCanCrate extends Block {
    BlockCanCrate() {
        super(Properties.of().strength(1, 2.5F).sound(SoundType.WOOD).noOcclusion());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return CrateLoot.CAN.open(level, pos, player, hand);
    }
}

final class BlockJungleCrate extends Block {
    BlockJungleCrate() {
        super(Properties.of().strength(1, 2.5F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    }
}
