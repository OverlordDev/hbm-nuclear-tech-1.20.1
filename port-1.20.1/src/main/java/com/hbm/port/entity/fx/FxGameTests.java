package com.hbm.port.entity.fx;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.bomb.multi.ChlorineMistEntity;
import com.hbm.port.block.bomb.nuke.NukeCloud;
import com.hbm.port.block.bomb.nuke.NukeMK3Explosion;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.gases.GasesRegistration;
import com.hbm.port.block.legacy3.GeysirBlock;
import com.hbm.port.block.legacy3.GeysirEntity;
import com.hbm.port.block.legacy3.Legacy3Registration;
import com.hbm.port.block.rad2.Digamma;
import com.hbm.port.block.rad2.Rad2Registration;
import com.hbm.port.block.radio.RadioRegistration;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.entity.mob.EntityRubble;
import com.hbm.port.item.exp.SingularityItem;
import com.hbm.port.item.kits.KitRegistration;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.rbmk.RbmkStage3Registration;
import com.hbm.port.machine.satellite.SatelliteHorizons;
import com.hbm.port.machine.satellite.SatellitePrecisionLaser;
import com.hbm.port.machine.sawmill.SawmillBlock;
import com.hbm.port.machine.sawmill.SawmillEntity;
import com.hbm.port.machine.sawmill.SawmillRegistration;
import com.hbm.port.machine.welder.ArcWelderRecipe;
import com.hbm.port.machine.welder.ArcWelderRecipes;
import com.hbm.port.material.Components;
import com.hbm.port.missile.AbmMissileEntity;
import com.hbm.port.missile.LaunchPadEntity;
import com.hbm.port.missile.LaunchPadLargeEntity;
import com.hbm.port.missile.Missile3Registration;
import com.hbm.port.missile.Missile3Type;
import com.hbm.port.missile.Missile4Type;
import com.hbm.port.missile.MissileEntity;
import com.hbm.port.missile.MissileItem;
import com.hbm.port.missile.MissileProfiles;
import com.hbm.port.missile.MissileRegistration;
import com.hbm.port.missile.MissileSpecialType;
import com.hbm.port.missile.MissileType;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeRegistration;
import com.hbm.port.radiation.RadiationRegistration;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests of the fxentities1 slice: the ten special missile profiles (values, items,
 * dedicated entity ids, warhead dispatch, ABM interception, pad wiring, restored recipes and
 * recipe counts) and all ported effect/projectile entities (Tom family, orbital laser, black
 * hole family, digamma spear, cloud/fog FX, Zirnox debris, bomblets, mines, FOEQ, EMP logic,
 * falling building and falling block NT, coin, waste pearl, waste/buoyant items, disperser,
 * stray cog/sawblade), plus the call-site wiring (geyser, Stirling engine, sawmill, Horizons,
 * precision laser, singularity item entities) and the copied assets, lang fragments and client
 * renderer class.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FxGameTests {
    private static final String BATCH = "fxentities1";
    private static final String TEMPLATE = "empty";
    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
    private static final List<String> LOCALES = List.of("de_de", "en_us", "fr_fr", "it_it", "ja_jp",
            "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn");
    private static final float EPS = 1.0E-4F;

    private static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }

    private static Item item(String path) {
        Item item = ForgeRegistries.ITEMS.getValue(id(path));
        return item == null ? Items.AIR : item;
    }

    private static Block block(String path) {
        Block block = ForgeRegistries.BLOCKS.getValue(id(path));
        return block == null ? Blocks.AIR : block;
    }

    private static ItemStack stack(String path, int count) { return new ItemStack(item(path), count); }
    private static ItemStack stack(String path) { return new ItemStack(item(path)); }

    private static String readResource(String path) {
        try (InputStream stream = FxGameTests.class.getResourceAsStream(path)) {
            return stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    private static byte[] readBytes(String path) {
        try (InputStream stream = FxGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : stream.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    /** Compares a port asset under assets/hbm with the byte-identical original under src/main/resources. */
    private static boolean byteIdentical(String portPath, String originalPath) {
        byte[] port = readBytes("/assets/hbm/" + portPath);
        try {
            Path original = ROOT.resolve("../src/main/resources/assets/hbm/" + originalPath);
            return port != null && Files.isRegularFile(original) && Arrays.equals(port, Files.readAllBytes(original));
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Per-test remote work area above the terrain, unique per slot so the concurrently running
     * tests of this batch cannot touch each other's platforms, blocks or entities.
     */
    private static BlockPos area(GameTestHelper helper, int slot) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int x = origin.getX() + 320 + (slot % 4) * 96;
        int z = origin.getZ() + 320 + (slot / 4) * 96;
        int y = 150 + (slot % 3) * 24;
        return new BlockPos(x, y, z);
    }

    private static void ensureChunks(ServerLevel level, BlockPos center, int radius) {
        int minX = (center.getX() - radius) >> 4, maxX = (center.getX() + radius) >> 4;
        int minZ = (center.getZ() - radius) >> 4, maxZ = (center.getZ() + radius) >> 4;
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                level.getChunk(cx, cz);
            }
        }
    }

    private static void platform(ServerLevel level, BlockPos center, int radius, Block block) {
        ensureChunks(level, center, radius + 4);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                level.setBlockAndUpdate(center.offset(dx, -1, dz), block.defaultBlockState());
            }
        }
    }

    private static void cube(ServerLevel level, BlockPos center, int radius, Block block) {
        ensureChunks(level, center, radius + 4);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            level.setBlockAndUpdate(pos, block.defaultBlockState());
        }
    }

    private static Zombie zombie(ServerLevel level, double x, double y, double z) {
        Zombie zombie = new Zombie(EntityType.ZOMBIE, level);
        zombie.setPos(x, y, z);
        level.getChunkAt(zombie.blockPosition());
        level.addFreshEntity(zombie);
        return zombie;
    }

    private static Cow cow(ServerLevel level, double x, double y, double z) {
        Cow cow = new Cow(EntityType.COW, level);
        cow.setPos(x, y, z);
        level.getChunkAt(cow.blockPosition());
        level.addFreshEntity(cow);
        return cow;
    }

    private static void clearEntities(ServerLevel level, AABB box, Class<? extends Entity> type) {
        for (Entity entity : level.getEntitiesOfClass(type, box)) entity.discard();
    }

    /** Finds live Tom payloads near a position through the level's full entity list. */
    private static List<TomEntity> tomsNear(ServerLevel level, double x, double y, double z) {
        List<TomEntity> result = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof TomEntity tom && !tom.isRemoved()
                    && Math.abs(tom.getX() - x) <= 2D && Math.abs(tom.getY() - y) <= 2D
                    && Math.abs(tom.getZ() - z) <= 2D) {
                result.add(tom);
            }
        }
        return result;
    }

    private static boolean inventoryHas(Player player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) return true;
        }
        return false;
    }

    private static boolean isType(Entity entity, String path) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return key != null && key.equals(id(path));
    }

    /** Saves through the protected Entity NBT hook of classes from other packages (virtual dispatch). */
    private static void saveAdditional(Entity entity, CompoundTag tag) {
        try {
            Method method = Entity.class.getDeclaredMethod("addAdditionalSaveData", CompoundTag.class);
            method.setAccessible(true);
            method.invoke(entity, tag);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to save entity NBT", e);
        }
    }

    /** Reads through the protected Entity NBT hook of classes from other packages (virtual dispatch). */
    private static void readAdditional(Entity entity, CompoundTag tag) {
        try {
            Method method = Entity.class.getDeclaredMethod("readAdditionalSaveData", CompoundTag.class);
            method.setAccessible(true);
            method.invoke(entity, tag);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to read entity NBT", e);
        }
    }

    private static int findInputIndex(AssemblyRecipe recipe, ItemStack sample) {
        for (int i = 0; i < recipe.inputCount(); i++) {
            if (recipe.input(i).test(sample)) return i;
        }
        return -1;
    }

    /* ------------------------------------------------------------------ 1. registration / assets / lang */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void registrationIdsItemsAndAssets(GameTestHelper h) {
        Object[][] entities = {
                {"entity_missile_anti", FxEntityRegistration.ABM.get()},
                {"entity_missile_emp", FxEntityRegistration.MISSILE_EMP.get()},
                {"entity_missile_emp_strong", FxEntityRegistration.MISSILE_EMP_STRONG.get()},
                {"entity_missile_taint", FxEntityRegistration.MISSILE_TAINT.get()},
                {"entity_missile_micronuclear", FxEntityRegistration.MISSILE_MICRONUCLEAR.get()},
                {"entity_missile_blackhole", FxEntityRegistration.MISSILE_BLACKHOLE.get()},
                {"entity_missile_schrabidium", FxEntityRegistration.MISSILE_SCHRABIDIUM.get()},
                {"entity_missile_stealth", FxEntityRegistration.MISSILE_STEALTH.get()},
                {"entity_missile_shuttle", FxEntityRegistration.MISSILE_SHUTTLE.get()},
                {"entity_missile_doomsday_rusted", FxEntityRegistration.MISSILE_DOOMSDAY_RUSTED.get()},
                {"entity_tom_the_moonstone", FxEntityRegistration.TOM.get()},
                {"entity_tom_bust", FxEntityRegistration.TOM_BLAST.get()},
                {"entity_moonstone_blast", FxEntityRegistration.CLOUD_TOM.get()},
                {"entity_orbital_laser", FxEntityRegistration.ORBITAL_LASER.get()},
                {"entity_black_hole", FxEntityRegistration.BLACKHOLE.get()},
                {"entity_vortex", FxEntityRegistration.VORTEX.get()},
                {"entity_raging_vortex", FxEntityRegistration.RAGING_VORTEX.get()},
                {"entity_digamma_quasar", FxEntityRegistration.QUASAR.get()},
                {"entity_digamma_spear", FxEntityRegistration.SPEAR.get()},
                {"entity_chlorine_fx", FxEntityRegistration.CHLORINE_FX.get()},
                {"entity_pink_cloud_fx", FxEntityRegistration.PINK_CLOUD_FX.get()},
                {"entity_cloud_fx", FxEntityRegistration.CLOUD_FX.get()},
                {"entity_agent_orange", FxEntityRegistration.ORANGE_FX.get()},
                {"entity_nuclear_fog", FxEntityRegistration.FOG_FX.get()},
                {"entity_zeta", FxEntityRegistration.ZETA.get()},
                {"entity_chopper_mine", com.hbm.port.entity.mob2.Mob2Registration.CHOPPER_MINE.get()},
                {"entity_burning_foeq", FxEntityRegistration.BURNING_FOEQ.get()},
                {"entity_emp_logic", FxEntityRegistration.EMP_LOGIC.get()},
                {"entity_zirnox_debris", FxEntityRegistration.ZIRNOX_DEBRIS.get()},
                {"entity_falling_building", FxEntityRegistration.BUILDING.get()},
                {"entity_falling_block_nt", FxEntityRegistration.FALLING_BLOCK_NT.get()},
                {"entity_coin", FxEntityRegistration.COIN.get()},
                {"entity_waste_pearl", FxEntityRegistration.WASTE_PEARL.get()},
                {"entity_item_waste", FxEntityRegistration.ITEM_WASTE.get()},
                {"entity_item_buoyant", FxEntityRegistration.ITEM_BUOYANT.get()},
                {"entity_disperser", FxEntityRegistration.DISPERSER.get()},
                {"entity_stray_cog", FxEntityRegistration.COG.get()},
                {"entity_stray_saw", FxEntityRegistration.SAWBLADE.get()}};
        for (Object[] row : entities) {
            ResourceLocation key = id((String) row[0]);
            if (BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null) != row[1]) {
                h.fail("Missing or misregistered entity id hbm:" + row[0]); return;
            }
        }
        Object[][] items = {
                {"missile_anti_ballistic", MissileSpecialType.ANTI_BALLISTIC},
                {"missile_emp_strong", MissileSpecialType.EMP_STRONG},
                {"missile_stealth", MissileSpecialType.STEALTH},
                {"missile_shuttle", MissileSpecialType.SHUTTLE},
                {"missile_taint", MissileSpecialType.TAINT},
                {"missile_micro", MissileSpecialType.MICRONUCLEAR},
                {"missile_bhole", MissileSpecialType.BLACKHOLE},
                {"missile_schrabidium", MissileSpecialType.SCHRABIDIUM},
                {"missile_emp", MissileSpecialType.EMP}};
        for (Object[] row : items) {
            Item it = item((String) row[0]);
            if (!(it instanceof MissileItem missile) || missile.profile != row[1]
                    || new ItemStack(it).getMaxStackSize() != 1) {
                h.fail("Missile item hbm:" + row[0] + " is not the real " + row[1] + " missile item"); return;
            }
            String model = readResource("/assets/hbm/models/item/" + row[0] + ".json");
            if (!model.contains("builtin/entity") || !model.contains("particle")) {
                h.fail("Missile item model is not builtin/entity with a particle texture: " + row[0]); return;
            }
        }
        if (MissileRegistration.MISSILE_ENTITY.get() == null
                || !BuiltInRegistries.ENTITY_TYPE.containsKey(id("entity_missile"))) {
            h.fail("The existing entity_missile id disappeared"); return;
        }
        String[][] assets = {
                {"models/missile_abm.obj", "models/missile_abm.obj"},
                {"models/missile_stealth.obj", "models/missile_stealth.obj"},
                {"models/missileshuttle.obj", "models/missileShuttle.obj"},
                {"models/bomblettheta.obj", "models/bombletTheta.obj"},
                {"models/ring.obj", "models/Ring.obj"},
                {"models/sat_foeq_burning.obj", "models/sat_foeq_burning.obj"},
                {"models/sat_foeq_fire.obj", "models/sat_foeq_fire.obj"},
                {"models/weapons/tom_main.obj", "models/weapons/tom_main.obj"},
                {"models/weapons/lance.obj", "models/weapons/lance.obj"},
                {"models/weapons/building.obj", "models/weapons/building.obj"},
                {"models/trinkets/chip.obj", "models/trinkets/chip.obj"},
                {"models/zirnox/deb_blank.obj", "models/zirnox/deb_blank.obj"},
                {"models/zirnox/deb_concrete.obj", "models/zirnox/deb_concrete.obj"},
                {"models/zirnox/deb_element.obj", "models/zirnox/deb_element.obj"},
                {"models/zirnox/deb_exchanger.obj", "models/zirnox/deb_exchanger.obj"},
                {"models/zirnox/deb_shrapnel.obj", "models/zirnox/deb_shrapnel.obj"},
                {"models/projectiles/deb_element.obj", "models/projectiles/deb_element.obj"},
                {"models/projectiles/deb_graphite.obj", "models/projectiles/deb_graphite.obj"},
                {"textures/models/missile/missile_abm.png", "textures/models/missile/missile_abm.png"},
                {"textures/models/missile/missile_stealth.png", "textures/models/missile/missile_stealth.png"},
                {"textures/models/missile/missile_shuttle.png", "textures/models/missile/missile_shuttle.png"},
                {"textures/models/missile/missile_micro.png", "textures/models/missile/missile_micro.png"},
                {"textures/models/missile/missile_micro_taint.png", "textures/models/missile/missile_micro_taint.png"},
                {"textures/models/missile/missile_micro_bhole.png", "textures/models/missile/missile_micro_bhole.png"},
                {"textures/models/missile/missile_micro_emp.png", "textures/models/missile/missile_micro_emp.png"},
                {"textures/models/missile/missile_micro_schrab.png", "textures/models/missile/missile_micro_schrab.png"},
                {"textures/models/missile/missile_strong_emp.png", "textures/models/missile/missile_strong_emp.png"},
                {"textures/models/blackhole.png", "textures/models/BlackHole.png"},
                {"textures/entity/bhole.png", "textures/entity/bhole.png"},
                {"textures/entity/bholed.png", "textures/entity/bholeD.png"},
                {"textures/entity/bholedisc.png", "textures/entity/bholeDisc.png"},
                {"textures/models/bombletzetatexture.png", "textures/models/bombletZetaTexture.png"},
                {"textures/models/chopperbomb.png", "textures/models/chopperBomb.png"},
                {"textures/models/sat_foeq_burning.png", "textures/models/sat_foeq_burning.png"},
                {"textures/models/empblast.png", "textures/models/EMPBlast.png"},
                {"textures/models/explosion/tomblast.png", "textures/models/explosion/tomblast.png"},
                {"textures/models/weapons/tom_main.png", "textures/models/weapons/tom_main.png"},
                {"textures/models/weapons/tom_flame.png", "textures/models/weapons/tom_flame.png"},
                {"textures/models/weapons/lance.png", "textures/models/weapons/lance.png"},
                {"textures/models/weapons/building.png", "textures/models/weapons/building.png"},
                {"textures/models/trinkets/chip_gold.png", "textures/models/trinkets/chip_gold.png"},
                {"textures/particle/fog.png", "textures/particle/fog.png"},
                {"textures/models/zirnox.png", "textures/models/zirnox.png"},
                {"textures/models/zirnox_destroyed.png", "textures/models/zirnox_destroyed.png"},
                {"textures/models/machines/zirnox_deb_element.png", "textures/models/machines/zirnox_deb_element.png"},
                {"textures/models/machines/stirling.png", "textures/models/machines/stirling.png"},
                {"textures/models/machines/stirling_steel.png", "textures/models/machines/stirling_steel.png"},
                {"textures/models/machines/sawmill.png", "textures/models/machines/sawmill.png"},
                {"textures/item/missile_anti_ballistic.png", "textures/items/missile_anti_ballistic.png"},
                {"textures/item/missile_emp_strong.png", "textures/items/missile_emp_strong.png"},
                {"textures/item/missile_stealth.png", "textures/items/missile_stealth.png"},
                {"textures/item/missile_shuttle.png", "textures/items/missile_shuttle.png"},
                {"textures/item/disperser_canister.png", "textures/items/disperser_canister.png"},
                {"textures/item/chlorine1.png", "textures/items/chlorine1.png"},
                {"textures/item/chlorine8.png", "textures/items/chlorine8.png"},
                {"textures/item/pc1.png", "textures/items/pc1.png"},
                {"textures/item/pc8.png", "textures/items/pc8.png"},
                {"textures/item/cloud1.png", "textures/items/cloud1.png"},
                {"textures/item/cloud8.png", "textures/items/cloud8.png"},
                {"textures/item/orange1.png", "textures/items/orange1.png"},
                {"textures/item/orange8.png", "textures/items/orange8.png"}};
        for (String[] row : assets) {
            if (!byteIdentical(row[0], row[1])) { h.fail("Asset is not byte-identical: " + row[0]); return; }
        }
        /* The four 8-frame cloud strips are complete in the port (copied from textures/items). */
        for (String prefix : new String[]{"chlorine", "pc", "cloud", "orange"}) {
            for (int frame = 1; frame <= 8; frame++) {
                String name = prefix + frame + ".png";
                if (!byteIdentical("textures/item/" + name, "textures/items/" + name)) {
                    h.fail("Missing or changed cloud sprite " + name); return;
                }
            }
        }
        Set<String> enKeys = null;
        for (String code : LOCALES) {
            Path file = ROOT.resolve("merge/fxentities1/lang_" + code + ".json");
            if (!Files.isRegularFile(file)) { h.fail("Missing lang fragment " + code); return; }
            try {
                JsonObject fragment = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (fragment.size() != 42) { h.fail("Lang " + code + " has " + fragment.size() + " keys"); return; }
                Set<String> keys = new HashSet<>(fragment.keySet());
                if (enKeys == null) enKeys = keys; else if (!enKeys.equals(keys)) {
                    h.fail("Lang keys differ in " + code); return;
                }
                JsonObject existing = JsonParser.parseString(readResource("/assets/hbm/lang/" + code + ".json"))
                        .getAsJsonObject();
                for (String key : keys) {
                    if (!fragment.get(key).isJsonPrimitive() || fragment.get(key).getAsString().isBlank()) {
                        h.fail("Blank lang key " + key + " in " + code); return;
                    }
                    if (!existing.has(key) || !existing.get(key).getAsString().equals(fragment.get(key).getAsString())) {
                        h.fail("Lang " + code + " merged file does not match fragment for " + key); return;
                    }
                }
            } catch (IOException e) { h.fail("Lang fragment read failed: " + code); return; }
        }
        Path enFile = ROOT.resolve("merge/fxentities1/lang_en_us.json");
        try {
            JsonObject en = JsonParser.parseString(Files.readString(enFile)).getAsJsonObject();
            if (!en.get("item.hbm.missile_anti_ballistic").getAsString().equals("Anti-Ballistic Missile")
                    || !en.get("item.hbm.missile_emp_strong").getAsString().equals("Strong EMP Missile")
                    || !en.get("item.hbm.missile_stealth").getAsString().equals("Stealth Missile")
                    || !en.get("item.hbm.missile_shuttle").getAsString().equals("Reliant Robin Space Shuttle")
                    || !en.get("entity.hbm.entity_tom_the_moonstone").getAsString().equals("Tom the Moonstone")
                    || !en.get("entity.hbm.entity_emp_logic").getAsString().equals("EMP")) {
                h.fail("en_us fragment values changed"); return;
            }
            for (String locale : LOCALES) {
                JsonObject other = JsonParser.parseString(Files.readString(
                        ROOT.resolve("merge/fxentities1/lang_" + locale + ".json"))).getAsJsonObject();
                if (!other.keySet().equals(en.keySet())) { h.fail("Locale key mismatch: " + locale); return; }
            }
        } catch (IOException e) { h.fail("en_us fragment read failed"); return; }

        /* Guarded self-registration surface; the client renderer class must remain self-registered. */
        try {
            Method register = FxEntityRegistration.class.getMethod("register",
                    net.minecraftforge.eventbus.api.IEventBus.class);
            if (!java.lang.reflect.Modifier.isStatic(register.getModifiers())
                    || !java.lang.reflect.Modifier.isPublic(register.getModifiers())) {
                h.fail("FxEntityRegistration.register(IEventBus) is not public static"); return;
            }
            FxEntityRegistration.register(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            h.fail("FxEntityRegistration guarded register failed: " + e); return;
        }
        byte[] renderer = readBytes("/com/hbm/port/client/tesr/FxRenderers.class");
        if (renderer == null) { h.fail("FxRenderers class file is missing"); return; }
        String rendererBytes = new String(renderer, StandardCharsets.ISO_8859_1);
        if (!rendererBytes.contains("registerEntityRenderer") || !rendererBytes.contains("EventBusSubscriber")) {
            h.fail("FxRenderers lost its self-registered RegisterRenderers hook"); return;
        }
        for (String field : new String[]{"ABM", "MISSILE_EMP", "MISSILE_EMP_STRONG", "MISSILE_TAINT",
                "MISSILE_MICRONUCLEAR", "MISSILE_BLACKHOLE", "MISSILE_SCHRABIDIUM", "MISSILE_STEALTH",
                "MISSILE_SHUTTLE", "MISSILE_DOOMSDAY_RUSTED", "TOM", "TOM_BLAST", "CLOUD_TOM", "ORBITAL_LASER",
                "BLACKHOLE", "VORTEX", "RAGING_VORTEX", "QUASAR", "SPEAR", "CHLORINE_FX", "PINK_CLOUD_FX",
                "CLOUD_FX", "ORANGE_FX", "FOG_FX", "ZETA", "BURNING_FOEQ", "EMP_LOGIC",
                "ZIRNOX_DEBRIS", "BUILDING", "FALLING_BLOCK_NT", "COIN", "DISPERSER", "COG", "SAWBLADE",
                "ITEM_WASTE", "ITEM_BUOYANT", "MISSILE_ENTITY"}) {
            if (!rendererBytes.contains(field)) {
                h.fail("FxRenderers does not reference entity field " + field); return;
            }
        }
        h.succeed();
    }

    /* ------------------------------------------------------------------ 2. profiles, items, recipes */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void missileProfilesItemsAndRecipes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        if (MissileProfiles.all().size() != 28) {
            h.fail("Expected 28 missile profiles, got " + MissileProfiles.all().size()); return;
        }
        int offset = MissileType.values().length + Missile3Type.values().length + Missile4Type.values().length;
        if (offset != 18) { h.fail("Earlier missile profile indices moved"); return; }
        MissileSpecialType[] special = MissileSpecialType.values();
        if (special.length != 10) { h.fail("Expected 10 special missile rows"); return; }
        for (int i = 0; i < special.length; i++) {
            if (MissileProfiles.byIndex(offset + i) != special[i]
                    || MissileProfiles.indexOf(special[i]) != offset + i) {
                h.fail("Special missile profile index changed: " + special[i]); return;
            }
        }
        if (MissileProfiles.byIndex(0) != MissileType.TEST || MissileProfiles.byIndex(1) != MissileType.GENERIC
                || MissileProfiles.byIndex(14) != Missile4Type.NUCLEAR) {
            h.fail("Existing missile profile indices shifted"); return;
        }
        Object[][] fields = {
                {MissileSpecialType.ANTI_BALLISTIC, MissileItem.MissileTier.TIER1, MissileItem.MissileFormFactor.ABM,
                        MissileItem.MissileFuel.SOLID, MissileType.Effect.ABM, 0F, 0, false, 0, true},
                {MissileSpecialType.EMP, MissileItem.MissileTier.TIER0, MissileItem.MissileFormFactor.MICRO,
                        MissileItem.MissileFuel.SOLID, MissileType.Effect.EMP_WAVE, 50F, 0, false, 0, true},
                {MissileSpecialType.EMP_STRONG, MissileItem.MissileTier.TIER2, MissileItem.MissileFormFactor.STRONG,
                        MissileItem.MissileFuel.KEROSENE_PEROXIDE, MissileType.Effect.EMP_LOGIC, 0F, 0, false, 0, true},
                {MissileSpecialType.TAINT, MissileItem.MissileTier.TIER0, MissileItem.MissileFormFactor.MICRO,
                        MissileItem.MissileFuel.SOLID, MissileType.Effect.TAINT, 5F, 0, true, 100, true},
                {MissileSpecialType.MICRONUCLEAR, MissileItem.MissileTier.TIER0, MissileItem.MissileFormFactor.MICRO,
                        MissileItem.MissileFuel.SOLID, MissileType.Effect.MICRO_NUKE, 35F, 0, false, 0, true},
                {MissileSpecialType.BLACKHOLE, MissileItem.MissileTier.TIER0, MissileItem.MissileFormFactor.MICRO,
                        MissileItem.MissileFuel.SOLID, MissileType.Effect.BLACKHOLE, 1.5F, 0, true, 0, true},
                {MissileSpecialType.SCHRABIDIUM, MissileItem.MissileTier.TIER0, MissileItem.MissileFormFactor.MICRO,
                        MissileItem.MissileFuel.SOLID, MissileType.Effect.SCHRABIDIUM, 20F, 0, false, 0, true},
                {MissileSpecialType.STEALTH, MissileItem.MissileTier.TIER1, MissileItem.MissileFormFactor.STRONG,
                        MissileItem.MissileFuel.KEROSENE_PEROXIDE, MissileType.Effect.STANDARD, 20F, 24, false, 0, true},
                {MissileSpecialType.SHUTTLE, MissileItem.MissileTier.TIER3, MissileItem.MissileFormFactor.OTHER,
                        MissileItem.MissileFuel.KEROSENE_PEROXIDE, MissileType.Effect.SHUTTLE, 20F, 64, false, 0, true},
                {MissileSpecialType.DOOMSDAY_RUSTED, MissileItem.MissileTier.TIER4, MissileItem.MissileFormFactor.ATLAS,
                        MissileItem.MissileFuel.JETFUEL_LOXY, MissileType.Effect.NUKE, 100F, 0, false, 0, false}};
        for (Object[] row : fields) {
            MissileSpecialType type = (MissileSpecialType) row[0];
            if (type.tier() != row[1] || type.formFactor() != row[2] || type.fuel() != row[3]
                    || type.effect() != row[4] || Math.abs(type.radius() - (Float) row[5]) > EPS
                    || type.resolution() != (Integer) row[6] || type.fire() != (Boolean) row[7]
                    || type.count() != (Integer) row[8] || type.launchable() != (Boolean) row[9]) {
                h.fail("Special missile values changed: " + type); return;
            }
        }
        if (!MissileSpecialType.STEALTH.stealth() || MissileSpecialType.SHUTTLE.stealth()
                || MissileSpecialType.SHUTTLE.fuelCap() != 8000 || MissileSpecialType.ANTI_BALLISTIC.fuelCap() != 0
                || MissileSpecialType.DOOMSDAY_RUSTED.falloutAdd() != 100
                || MissileSpecialType.DOOMSDAY_RUSTED.radius() != 100F
                || MissileSpecialType.SCHRABIDIUM.radius() != HbmConfig.aSchrabRadius()) {
            h.fail("Special missile caps/stealth/fallout/radius changed"); return;
        }
        if (MissileSpecialType.TAINT.rareDrop().getItem() != item("powder_spark_mix")
                || MissileSpecialType.MICRONUCLEAR.rareDrop().getItem() != item("ammo_nuke_high")
                || MissileSpecialType.BLACKHOLE.rareDrop().getItem() != item("singularity_bhole")
                || MissileSpecialType.EMP.rareDrop().getItem() != item("emp_bomb")
                || MissileSpecialType.EMP_STRONG.rareDrop().getItem() != item("warhead_generic_medium")
                || MissileSpecialType.STEALTH.rareDrop().getItem() != item("ash_misc")
                || MissileSpecialType.SHUTTLE.rareDrop().getItem() != item("missile_generic")
                || !MissileSpecialType.SCHRABIDIUM.rareDrop().isEmpty()
                || !MissileSpecialType.DOOMSDAY_RUSTED.rareDrop().isEmpty()
                || !MissileSpecialType.ANTI_BALLISTIC.rareDrop().isEmpty()) {
            h.fail("Special missile rare drops changed"); return;
        }
        if (MissileSpecialType.EMP.debris().size() != 4 || !MissileSpecialType.EMP.debris().get(0).is(item("wire_fine_aluminium"))
                || MissileSpecialType.EMP_STRONG.debris().size() != 3
                || !MissileSpecialType.EMP_STRONG.debris().get(0).is(item("plate_steel"))
                || MissileSpecialType.EMP_STRONG.debris().get(0).getCount() != 10
                || MissileSpecialType.STEALTH.debris().size() != 1
                || !MissileSpecialType.STEALTH.debris().get(0).is(item("bolt_steel"))
                || MissileSpecialType.SHUTTLE.debris().size() != 4
                || !MissileSpecialType.SHUTTLE.debris().get(1).is(item("thruster_medium"))
                || !MissileSpecialType.DOOMSDAY_RUSTED.debris().isEmpty()) {
            h.fail("Special missile debris lists changed"); return;
        }
        /* Dedicated original entity ids are bound to their profiles and back. */
        Object[][] bindings = {
                {MissileSpecialType.EMP, FxEntityRegistration.MISSILE_EMP.get()},
                {MissileSpecialType.EMP_STRONG, FxEntityRegistration.MISSILE_EMP_STRONG.get()},
                {MissileSpecialType.TAINT, FxEntityRegistration.MISSILE_TAINT.get()},
                {MissileSpecialType.MICRONUCLEAR, FxEntityRegistration.MISSILE_MICRONUCLEAR.get()},
                {MissileSpecialType.BLACKHOLE, FxEntityRegistration.MISSILE_BLACKHOLE.get()},
                {MissileSpecialType.SCHRABIDIUM, FxEntityRegistration.MISSILE_SCHRABIDIUM.get()},
                {MissileSpecialType.STEALTH, FxEntityRegistration.MISSILE_STEALTH.get()},
                {MissileSpecialType.SHUTTLE, FxEntityRegistration.MISSILE_SHUTTLE.get()},
                {MissileSpecialType.DOOMSDAY_RUSTED, FxEntityRegistration.MISSILE_DOOMSDAY_RUSTED.get()}};
        for (Object[] row : bindings) {
            if (MissileEntity.typeFor((MissileSpecialType) row[0]) != row[1]) {
                h.fail("Special missile is not bound to its original entity id: " + row[0]); return;
            }
        }
        if (MissileEntity.typeFor(MissileSpecialType.ANTI_BALLISTIC) != MissileRegistration.MISSILE_ENTITY.get()
                || MissileEntity.typeFor(MissileType.GENERIC) != MissileRegistration.MISSILE_ENTITY.get()) {
            h.fail("Fallback missile entity binding changed"); return;
        }
        MissileEntity bound = new MissileEntity(FxEntityRegistration.MISSILE_TAINT.get(), level);
        if (bound.getProfile() != MissileSpecialType.TAINT) {
            h.fail("Dedicated missile entity constructor did not select its profile"); return;
        }
        MissileEntity built = new MissileEntity(level, 0.5D, 100D, 0.5D, 10, 10, MissileSpecialType.STEALTH);
        if (built.getType() != FxEntityRegistration.MISSILE_STEALTH.get()
                || built.getProfile() != MissileSpecialType.STEALTH || built.accelXZ <= 0D || built.decelY <= 0D) {
            h.fail("Profile constructor did not use the dedicated type"); return;
        }
        /* Kits items stay registered under the same ids and still total 58; now with real profiles. */
        if (KitRegistration.ids().size() != 58) {
            h.fail("KitRegistration.ids() size changed: " + KitRegistration.ids().size()); return;
        }
        for (String kitMissile : new String[]{"missile_taint", "missile_micro", "missile_bhole",
                "missile_schrabidium", "missile_emp"}) {
            if (!KitRegistration.ids().contains(kitMissile)) {
                h.fail("KitRegistration lost " + kitMissile); return;
            }
        }
        /* Restored recipes and their counts. */
        List<ArcWelderRecipe> welder = ArcWelderRecipes.all(level);
        if (welder.size() != 32) { h.fail("Expected 32 arc welder recipes, got " + welder.size()); return; }
        ArcWelderRecipe abm = ArcWelderRecipes.byId(level, id("arc_welder/missile_anti_ballistic"));
        if (abm == null || !abm.output().is(item("missile_anti_ballistic")) || abm.duration() != 100
                || abm.consumption() != 5000L || abm.ingredients().size() != 3
                || abm.ingredients().get(0).count() != 3
                || !abm.ingredients().get(0).ingredient().test(stack("ball_tnt"))
                || !abm.ingredients().get(0).ingredient().test(stack("ball_tatb"))
                || abm.ingredients().get(1).count() != 1
                || !abm.ingredients().get(1).ingredient().test(stack("missile_assembly"))
                || abm.ingredients().get(2).count() != 4
                || !abm.ingredients().get(2).ingredient().test(stack("thruster_small"))) {
            h.fail("missile_anti_ballistic arc welder recipe changed"); return;
        }
        ArcWelderRecipe empStrong = ArcWelderRecipes.byId(level, id("arc_welder/missile_emp_strong"));
        if (empStrong == null || !empStrong.output().is(item("missile_emp_strong")) || empStrong.duration() != 200
                || empStrong.consumption() != 10000L || empStrong.ingredients().size() != 3
                || empStrong.ingredients().get(0).count() != 3
                || !empStrong.ingredients().get(0).ingredient().test(stack("emp_bomb"))
                || !empStrong.ingredients().get(1).ingredient().test(stack("fuel_tank_medium"))
                || !empStrong.ingredients().get(2).ingredient().test(stack("thruster_medium"))) {
            h.fail("missile_emp_strong arc welder recipe changed"); return;
        }
        if (level.getRecipeManager().byKey(id("arc_welder/missile_burst")).isPresent()
                || level.getRecipeManager().byKey(id("arc_welder/missile_nuclear")).isPresent()) {
            h.fail("Unported missile recipes must stay absent"); return;
        }
        List<AssemblyRecipe> assembly = AssemblyRecipes.all(level);
        List<AssemblyRecipe> available = AssemblyRecipes.available(level, AssemblyRecipes.POOL_PLATES);
        if (assembly.size() != 563 || available.size() != 560) {
            h.fail("Assembly counts are " + assembly.size() + "/" + available.size() + " instead of 563/560"); return;
        }
        int copper = -1;
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getId().toString().endsWith("assembly/plate_copper")) copper = i;
        }
        if (copper != 480) { h.fail("plate_copper index is " + copper + " instead of 480"); return; }
        AssemblyRecipe stealth = (AssemblyRecipe) level.getRecipeManager()
                .byKey(id("assembly/ass_stealthmissile")).orElse(null);
        if (stealth == null || !stealth.output().is(item("missile_stealth")) || stealth.duration() != 1200
                || stealth.power() != 100L || stealth.inputCount() != 7 || stealth.pool() != null) {
            h.fail("ass_stealthmissile header changed"); return;
        }
        int highExp = findInputIndex(stealth, stack("ball_tnt"));
        if (highExp < 0 || !stealth.input(highExp).test(stack("ball_tatb")) || stealth.count(highExp) != 4
                || findInputIndex(stealth, stack("plate_titanium")) < 0
                || stealth.count(findInputIndex(stealth, stack("plate_titanium"))) != 20
                || findInputIndex(stealth, stack("circuit_advanced")) < 0) {
            h.fail("ass_stealthmissile ingredients changed"); return;
        }
        AssemblyRecipe shuttle = (AssemblyRecipe) level.getRecipeManager()
                .byKey(id("assembly/ass_shuttlemissile")).orElse(null);
        if (shuttle == null || !shuttle.output().is(item("missile_shuttle")) || shuttle.duration() != 200
                || shuttle.power() != 100L || shuttle.inputCount() != 9) {
            h.fail("ass_shuttlemissile header changed"); return;
        }
        int canister = findInputIndex(shuttle, stack("canister_full"));
        int plastic = findInputIndex(shuttle, stack("ingot_semtex"));
        if (canister < 0 || shuttle.count(canister) != 24
                || plastic < 0 || !shuttle.input(plastic).test(stack("ingot_c4")) || shuttle.count(plastic) != 8) {
            h.fail("ass_shuttlemissile ingredients changed"); return;
        }
        /* Ingredient matching ignores the canister fluid NBT (documented deviation). */
        ItemStack filled = stack("canister_full");
        CompoundTag fluidTag = new CompoundTag();
        fluidTag.putString("fluid", "kerosene");
        filled.getOrCreateTag().put("Fluid", fluidTag);
        if (!shuttle.input(canister).test(filled)) {
            h.fail("ass_shuttlemissile canister ingredient does not ignore fluid NBT"); return;
        }
        TagKey<Item> highExplosive = ItemTags.create(id("any_highexplosive"));
        TagKey<Item> plasticExplosive = ItemTags.create(id("any_plastic_explosive"));
        if (!stack("ball_tnt").is(highExplosive) || !stack("ball_tatb").is(highExplosive)
                || stack("ingot_semtex").is(highExplosive)
                || !stack("ingot_semtex").is(plasticExplosive) || !stack("ingot_c4").is(plasticExplosive)
                || stack("ball_tnt").is(plasticExplosive)) {
            h.fail("New explosive item tags changed"); return;
        }
        h.succeed();
    }

    /* ------------------------------------------------------------------ 3. special missile warheads */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void specialMissileWarheadsDispatch(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = area(h, 0);
        ensureChunks(level, base, 64);
        platform(level, base, 12, Blocks.STONE);
        double ix = base.getX() + 0.5D, iy = base.getY() + 1.0D, iz = base.getZ() + 0.5D;

        /* EMP: 50 block energy wipe + the existing bombs2 EMP blast wave entity. */
        BlockPos receiverPos = base.offset(4, 0, 4);
        level.setBlockAndUpdate(receiverPos, EnergyRegistration.POWER_TEST_RECEIVER.get().defaultBlockState());
        PowerTestContent.ReceiverEntity receiver =
                (PowerTestContent.ReceiverEntity) level.getBlockEntity(receiverPos);
        if (receiver == null) { h.fail("EMP test receiver block has no block entity"); return; }
        receiver.setPower(5000L);
        MissileEntity emp = new MissileEntity(level, ix, iy, iz, base.getX() + 1, base.getZ(), MissileSpecialType.EMP);
        emp.onMissileImpact();
        if (!emp.isRemoved() || receiver.power != 0L) {
            h.fail("EMP missile did not discard or drain the energy block: " + receiver.power); return;
        }
        List<Entity> waves = level.getEntitiesOfClass(Entity.class, new AABB(base).inflate(4D),
                e -> isType(e, "entity_emp_blast"));
        if (waves.size() != 1) { h.fail("EMP missile spawned " + waves.size() + " blast waves"); return; }
        waves.forEach(Entity::discard);

        /* EMP_STRONG: spawns the ten minute EntityEMP machine killer. */
        MissileEntity empStrong = new MissileEntity(level, ix + 8D, iy, iz, base.getX() + 9, base.getZ(),
                MissileSpecialType.EMP_STRONG);
        empStrong.onMissileImpact();
        List<EmpLogicEntity> logics = level.getEntitiesOfClass(EmpLogicEntity.class,
                new AABB(base).inflate(12D));
        if (!empStrong.isRemoved() || logics.size() != 1 || !isType(logics.get(0), "entity_emp_logic")) {
            h.fail("EMP_STRONG did not spawn entity_emp_logic"); return;
        }
        logics.forEach(Entity::discard);

        /* TAINT: 5F explosion plus 100 taint blocks in an 11^3 cube. */
        BlockPos taintCenter = base.offset(0, 4, 8);
        cube(level, taintCenter, 5, Blocks.STONE);
        MissileEntity taint = new MissileEntity(level, taintCenter.getX() + 0.5D, taintCenter.getY() + 0.5D,
                taintCenter.getZ() + 0.5D, taintCenter.getX(), taintCenter.getZ(), MissileSpecialType.TAINT);
        taint.onMissileImpact();
        int taintBlocks = 0, stoneLeft = 0;
        for (BlockPos pos : BlockPos.betweenClosed(taintCenter.offset(-5, -5, -5), taintCenter.offset(5, 5, 5))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Rad2Registration.TAINT.get())) taintBlocks++;
            if (state.is(Blocks.STONE)) stoneLeft++;
        }
        if (!taint.isRemoved() || taintBlocks == 0 || stoneLeft == 1331) {
            h.fail("TAINT warhead did not explode/taint: taint=" + taintBlocks + " stone=" + stoneLeft); return;
        }
        clearEntities(level, new AABB(taintCenter).inflate(14D), ItemEntity.class);

        /* MICRONUCLEAR: MK5 at fatmanRadius (added as an entity, not ticked). */
        MissileEntity micro = new MissileEntity(level, ix, iy + 40D, iz, base.getX() + 1, base.getZ(),
                MissileSpecialType.MICRONUCLEAR);
        micro.onMissileImpact();
        List<NukeExplosion> nukes = level.getEntitiesOfClass(NukeExplosion.class,
                new AABB(ix, iy + 40D, iz, ix, iy + 40D, iz).inflate(8D));
        if (!micro.isRemoved() || nukes.size() != 1) {
            h.fail("MICRONUCLEAR did not spawn a NukeExplosion: " + nukes.size()); return;
        }
        NukeExplosion nuke = nukes.get(0);
        int expectedStrength = NukeExplosion.blastStrength(HbmConfig.fatmanRadius());
        if (nuke.strength != expectedStrength || nuke.length != NukeExplosion.blastLength(expectedStrength)) {
            h.fail("MICRONUCLEAR strength/length changed: " + nuke.strength + "/" + nuke.length); return;
        }
        nuke.discard();

        /* BLACKHOLE: vanilla 1.5F explosion plus a 1.5F BlackHoleEntity. */
        MissileEntity bhole = new MissileEntity(level, ix + 24D, iy + 30D, iz, base.getX() + 25, base.getZ(),
                MissileSpecialType.BLACKHOLE);
        bhole.onMissileImpact();
        List<BlackHoleEntity> holes = level.getEntitiesOfClass(BlackHoleEntity.class,
                new AABB(ix + 24.5D, iy + 30.5D, iz + 0.5D, ix + 24.5D, iy + 30.5D, iz + 0.5D).inflate(6D));
        if (!bhole.isRemoved() || holes.size() != 1 || holes.get(0).getType() != FxEntityRegistration.BLACKHOLE.get()
                || Math.abs(holes.get(0).getHoleSize() - 1.5F) > EPS) {
            h.fail("BLACKHOLE did not spawn entity_black_hole size 1.5"); return;
        }
        holes.forEach(Entity::discard);

        /* SCHRABIDIUM: MK3 fleija at aSchrabRadius plus the Fleija cloud (both discarded unticked). */
        double sx = ix + 16D, sy = iy + 50D, sz = iz;
        MissileEntity schrab = new MissileEntity(level, sx, sy, sz, base.getX() + 17, base.getZ(),
                MissileSpecialType.SCHRABIDIUM);
        schrab.onMissileImpact();
        List<NukeMK3Explosion> fleijas = level.getEntitiesOfClass(NukeMK3Explosion.class,
                new AABB(sx, sy, sz, sx, sy, sz).inflate(8D));
        List<NukeCloud> clouds = level.getEntitiesOfClass(NukeCloud.class,
                new AABB(sx, sy, sz, sx, sy, sz).inflate(8D));
        if (!schrab.isRemoved() || fleijas.size() != 1 || clouds.size() != 1
                || fleijas.get(0).destructionRange != HbmConfig.aSchrabRadius()
                || fleijas.get(0).extType != NukeMK3Explosion.TYPE_FLEIJA
                || clouds.get(0).getCloudType() != NukeCloud.CloudType.FLEIJA
                || clouds.get(0).getMaxAge() != HbmConfig.aSchrabRadius()) {
            h.fail("SCHRABIDIUM did not spawn the MK3 fleija and Fleija cloud: " + fleijas.size() + "/"
                    + clouds.size()); return;
        }
        fleijas.forEach(Entity::discard);
        clouds.forEach(Entity::discard);

        /* STEALTH: standard 20F / resolution 24 warhead; check it hurts a target entity. */
        BlockPos stealthBase = base.offset(0, 0, 24);
        platform(level, stealthBase, 4, Blocks.STONE);
        Zombie stealthTarget = zombie(level, stealthBase.getX() + 0.5D, stealthBase.getY(),
                stealthBase.getZ() + 0.5D);
        MissileEntity stealth = new MissileEntity(level, stealthBase.getX() + 0.5D, stealthBase.getY() + 1D,
                stealthBase.getZ() + 0.5D, stealthBase.getX() + 1, stealthBase.getZ(), MissileSpecialType.STEALTH);
        stealth.onMissileImpact();
        if (!stealth.isRemoved() || stealthTarget.getHealth() >= 20F) {
            h.fail("STEALTH standard warhead did not discard/damage: " + stealthTarget.getHealth()); return;
        }
        stealthTarget.discard();
        clearEntities(level, new AABB(stealthBase).inflate(30D), ItemEntity.class);

        /* SHUTTLE: 20F / resolution 64 VNT plus the robin explosion sound (sound key validated live). */
        BlockPos shuttleBase = base.offset(24, 0, 24);
        platform(level, shuttleBase, 5, Blocks.STONE);
        Zombie shuttleTarget = zombie(level, shuttleBase.getX() + 1.5D, shuttleBase.getY(),
                shuttleBase.getZ() + 0.5D);
        MissileEntity shuttle = new MissileEntity(level, shuttleBase.getX() + 0.5D, shuttleBase.getY() + 1D,
                shuttleBase.getZ() + 0.5D, shuttleBase.getX() + 1, shuttleBase.getZ(), MissileSpecialType.SHUTTLE);
        shuttle.onMissileImpact();
        if (!shuttle.isRemoved() || shuttleTarget.getHealth() >= 20F) {
            h.fail("SHUTTLE warhead did not discard/damage: " + shuttleTarget.getHealth()); return;
        }
        shuttleTarget.discard();
        clearEntities(level, new AABB(shuttleBase).inflate(30D), ItemEntity.class);
        h.succeed();
    }

    /* ------------------------------------------------------------------ 4. ABM and pads */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void abmInterceptionAndPadWiring(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = area(h, 1);
        ensureChunks(level, base, 48);

        /* LaunchPadEntity: ABM instantiate/launch-to-coordinate/launch-to-entity wiring. */
        BlockPos padPos = base;
        level.setBlockAndUpdate(padPos, MissileRegistration.LAUNCH_PAD.get().defaultBlockState());
        LaunchPadEntity pad = (LaunchPadEntity) level.getBlockEntity(padPos);
        if (pad == null) { h.fail("Launch pad core was not created"); return; }
        pad.setItem(LaunchPadEntity.SLOT_MISSILE, new ItemStack(item("missile_anti_ballistic")));
        pad.setPower(LaunchPadEntity.MAX_POWER);
        pad.setDelay(0);
        if (!pad.isMissileValid() || !pad.hasFuel() || !pad.canLaunch()) {
            h.fail("ABM item is not launchable from the pad"); return;
        }
        AbmMissileEntity preview = pad.instantiateAbm();
        if (preview == null || preview.getType() != FxEntityRegistration.ABM.get() || preview.tracking != null
                || Math.abs(preview.getX() - (padPos.getX() + 0.5D)) > 1.0E-9D
                || Math.abs(preview.getY() - (padPos.getY() + 1D)) > 1.0E-9D
                || Math.abs(preview.getZ() - (padPos.getZ() + 0.5D)) > 1.0E-9D
                || Math.abs(preview.getDeltaMovement().y - AbmMissileEntity.BASE_SPEED) > 1.0E-9D) {
            h.fail("instantiateAbm does not match the original launch position/motion"); return;
        }
        if (!pad.launchToCoordinate(500, -500)) { h.fail("Pad refused the ABM launch"); return; }
        List<AbmMissileEntity> launched = level.getEntitiesOfClass(AbmMissileEntity.class,
                new AABB(padPos).inflate(4D));
        launched.removeIf(Entity::isRemoved);
        if (launched.size() != 1 || pad.getPower() != 25_000L || pad.delay() != 100
                || !pad.getItem(LaunchPadEntity.SLOT_MISSILE).isEmpty()) {
            h.fail("Pad ABM launch did not spawn/consume the original cost: " + launched.size()
                    + " power=" + pad.getPower()); return;
        }
        launched.forEach(Entity::discard);

        pad.setDelay(0);
        pad.setPower(LaunchPadEntity.MAX_POWER);
        pad.setItem(LaunchPadEntity.SLOT_MISSILE, new ItemStack(item("missile_anti_ballistic")));
        MissileEntity target = new MissileEntity(level, base.getX() + 16.5D, base.getY() + 20D,
                base.getZ() + 0.5D, base.getX() + 17, base.getZ(), MissileSpecialType.EMP);
        level.addFreshEntity(target);
        if (!pad.launchToEntity(target)) { h.fail("Pad refused the ABM entity launch"); return; }
        List<AbmMissileEntity> entityLaunched = level.getEntitiesOfClass(AbmMissileEntity.class,
                new AABB(padPos).inflate(4D));
        entityLaunched.removeIf(Entity::isRemoved);
        if (entityLaunched.size() != 1 || entityLaunched.get(0).tracking != target
                || pad.getPower() != 25_000L || !pad.getItem(LaunchPadEntity.SLOT_MISSILE).isEmpty()) {
            h.fail("launchToEntity did not store the target on the ABM"); return;
        }
        entityLaunched.forEach(Entity::discard);
        target.discard();

        /* LaunchPadLargeEntity: ABM branch uses its +2 launch offset and consumes the same cost. */
        BlockPos largePos = base.offset(40, 0, 0);
        level.setBlockAndUpdate(largePos, Missile3Registration.LAUNCH_PAD_LARGE.get().defaultBlockState());
        LaunchPadLargeEntity large = (LaunchPadLargeEntity) level.getBlockEntity(largePos);
        if (large == null) { h.fail("Large launch pad core was not created"); return; }
        large.setItem(LaunchPadLargeEntity.SLOT_MISSILE, new ItemStack(item("missile_anti_ballistic")));
        large.setPower(LaunchPadLargeEntity.LAUNCH_POWER);
        AbmMissileEntity largeAbm = large.instantiateAbm();
        if (largeAbm == null || Math.abs(largeAbm.getX() - (largePos.getX() + 0.5D)) > 1.0E-9D
                || Math.abs(largeAbm.getY() - (largePos.getY() + 2D)) > 1.0E-9D
                || Math.abs(largeAbm.getZ() - (largePos.getZ() + 0.5D)) > 1.0E-9D) {
            h.fail("Large pad ABM offset is not +2"); return;
        }
        large.finalizeAbmLaunch(largeAbm);
        List<AbmMissileEntity> largeLaunched = level.getEntitiesOfClass(AbmMissileEntity.class,
                new AABB(largePos).inflate(4D));
        largeLaunched.removeIf(Entity::isRemoved);
        if (largeLaunched.size() != 1 || large.getPower() != 0L
                || !large.getItem(LaunchPadLargeEntity.SLOT_MISSILE).isEmpty()) {
            h.fail("Large pad ABM launch/cost wiring changed"); return;
        }
        largeLaunched.forEach(Entity::discard);

        /* Standalone flight, NBT, target selection (stealth ignored) and intercept detonation. */
        if (AbmMissileEntity.BASE_SPEED != 1.5D || AbmMissileEntity.ACTIVATION_TICKS != 40
                || AbmMissileEntity.STRAY_LIFETIME != 600 || AbmMissileEntity.TARGET_RANGE != 1_000D
                || AbmMissileEntity.INTERCEPT_BLAST != 15F || AbmMissileEntity.IMPACT_BLAST != 20F) {
            h.fail("ABM constants changed"); return;
        }
        AbmMissileEntity flyer = new AbmMissileEntity(FxEntityRegistration.ABM.get(), level);
        flyer.setPos(base.getX() + 0.5D, base.getY() + 60D, base.getZ() + 0.5D);
        flyer.setDeltaMovement(0D, AbmMissileEntity.BASE_SPEED, 0D);
        flyer.tick();
        if (Math.abs(flyer.velocity - 0.1D) > 1.0E-9D || flyer.activationTimer != 1
                || Math.abs(flyer.getDeltaMovement().y - AbmMissileEntity.BASE_SPEED) > 1.0E-9D) {
            h.fail("ABM flight did not accelerate/activate like the original"); return;
        }
        flyer.velocity = 2.5D;
        flyer.activationTimer = 17;
        CompoundTag abmTag = new CompoundTag();
        saveAdditional(flyer, abmTag);
        AbmMissileEntity abmCopy = new AbmMissileEntity(FxEntityRegistration.ABM.get(), level);
        readAdditional(abmCopy, abmTag);
        if (Math.abs(abmCopy.velocity - 2.5D) > 1.0E-9D || abmCopy.activationTimer != 17
                || !abmTag.contains("veloc") || !abmTag.contains("activationTimer")) {
            h.fail("ABM NBT round trip changed"); return;
        }

        double ax = base.getX() + 0.5D, ay = base.getY() + 60D, az = base.getZ() + 0.5D;
        AbmMissileEntity hunter = new AbmMissileEntity(FxEntityRegistration.ABM.get(), level);
        hunter.setPos(ax, ay, az);
        hunter.activationTimer = AbmMissileEntity.ACTIVATION_TICKS;
        MissileEntity decoy = new MissileEntity(level, ax - 1.5D, ay, az, base.getX(), base.getZ(),
                MissileSpecialType.STEALTH);
        MissileEntity prey = new MissileEntity(level, ax + 3D, ay, az, base.getX() + 1, base.getZ(),
                MissileType.GENERIC);
        level.addFreshEntity(decoy);
        level.addFreshEntity(prey);
        hunter.targetMissile();
        if (hunter.tracking != prey) {
            h.fail("ABM did not ignore the stealth missile and lock the visible one: " + hunter.tracking); return;
        }
        hunter.tick();
        if (!hunter.isRemoved()) { h.fail("ABM did not detonate within 10 blocks of its target"); return; }
        decoy.discard();
        prey.discard();

        /* Block impact branch: armed ABM hitting a block detonates with the 20F blast. */
        BlockPos ramFloor = base.offset(60, -10, 0);
        level.setBlockAndUpdate(ramFloor, Blocks.STONE.defaultBlockState());
        AbmMissileEntity ram = new AbmMissileEntity(FxEntityRegistration.ABM.get(), level);
        ram.setPos(ramFloor.getX() + 0.5D, ramFloor.getY() + 4D, ramFloor.getZ() + 0.5D);
        ram.setDeltaMovement(0D, -1D, 0D);
        ram.velocity = 5D;
        ram.activationTimer = AbmMissileEntity.ACTIVATION_TICKS;
        ram.tick();
        if (!ram.isRemoved()) { h.fail("Armed ABM did not detonate on block impact"); return; }
        h.succeed();
    }

    /* ------------------------------------------------------------------ 5. Tom family */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void tomPayloadBlastAndSaveData(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        /* The floor sits in the always-loaded spawn region (chunk 0,1) at y=250, so the blast and
           cloud entities spawned by the ticked payload are tracked and addressable immediately. */
        BlockPos base = new BlockPos(8, 250, 24);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                level.setBlockAndUpdate(base.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
            }
        }
        if (TomEntity.FALL_SPEED != -0.5D || TomEntity.CHIME_INTERVAL != 100
                || TomEntity.BLAST_RANGE != 600 || TomEntity.CLOUD_AGE != 500) {
            h.fail("Tom constants changed"); return;
        }
        /* Falling body: 0.5/tick, on the floor block it spawns a 600 blast and the 500 tick cloud. */
        TomEntity tom = new TomEntity(level);
        tom.setPos(base.getX() + 0.5D, base.getY() + 1.6D, base.getZ() + 0.5D);
        tom.tick();
        tom.tick();
        if (tom.isRemoved() || Math.abs(tom.getY() - (base.getY() + 1.6D - 0.5D)) > 1.0E-6D) {
            h.fail("Tom did not fall 0.5 in its second tick: " + tom.getY()); return;
        }
        tom.tick();
        if (!tom.isRemoved()) { h.fail("Tom did not detonate on the floor block"); return; }
        List<TomBlastEntity> blasts = level.getEntitiesOfClass(TomBlastEntity.class,
                new AABB(base).inflate(5D));
        List<CloudTomEntity> clouds = level.getEntitiesOfClass(CloudTomEntity.class,
                new AABB(base).inflate(5D));
        if (blasts.size() != 1 || blasts.get(0).destructionRange != 600
                || clouds.size() != 1 || clouds.get(0).getMaxAge() != 500) {
            h.fail("Tom did not spawn the original 600 blast / 500 tick cloud: " + blasts.size() + "/"
                    + clouds.size()); return;
        }
        blasts.forEach(Entity::discard);
        clouds.forEach(Entity::discard);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                level.setBlockAndUpdate(base.offset(dx, 0, dz), Blocks.AIR.defaultBlockState());
            }
        }

        /* TomBlastEntity driver and ExplosionTom crater use the remote slot area so the spawn
           region stays untouched. */
        BlockPos remote = area(h, 2);
        BlockPos blastPos = remote.offset(30, 4, 0);
        ensureChunks(level, blastPos, 12);
        TomBlastEntity blast = new TomBlastEntity(level);
        blast.setPos(blastPos.getX() + 0.5D, blastPos.getY(), blastPos.getZ() + 0.5D);
        blast.destructionRange = 4;
        level.addFreshEntity(blast);
        blast.tick();
        if (!blast.did || blast.exp == null || blast.exp.radius != 4 || blast.age != 1 || blast.speed != 2) {
            h.fail("TomBlast first tick did not start ExplosionTom with speed 2: did=" + blast.did
                    + " speed=" + blast.speed + " age=" + blast.age); return;
        }
        CompoundTag blastTag = new CompoundTag();
        blast.addAdditionalSaveData(blastTag);
        if (!blastTag.contains("age") || !blastTag.contains("destructionRange") || !blastTag.contains("speed")
                || !blastTag.contains("did") || !blastTag.contains("exp_posX") || !blastTag.contains("exp_radius")) {
            h.fail("TomBlast NBT keys changed"); return;
        }
        TomBlastEntity blastCopy = new TomBlastEntity(level);
        blastCopy.setPos(blast.getX(), blast.getY(), blast.getZ());
        blastCopy.readAdditionalSaveData(blastTag);
        if (blastCopy.destructionRange != 4 || blastCopy.age != 1 || blastCopy.speed != 2 || !blastCopy.did
                || blastCopy.exp == null || blastCopy.exp.radius != 4 || blastCopy.exp.posX != blast.exp.posX) {
            h.fail("TomBlast NBT round trip changed"); return;
        }
        blast.discard();
        if (!blast.isRemoved()) { h.fail("TomBlast did not discard"); return; }

        /* TomSaveData SavedData under the original impactData key. */
        TomSaveData data = TomSaveData.get(level);
        float oldDust = data.dust, oldFire = data.fire;
        boolean oldImpact = data.impact;
        data.dust = 1.25F;
        data.fire = 0.5F;
        data.impact = true;
        data.setDirty();
        CompoundTag dataTag = data.save(new CompoundTag());
        TomSaveData loaded = TomSaveData.load(dataTag);
        TomSaveData stored = level.getDataStorage().get(TomSaveData::load, TomSaveData.KEY);
        if (!TomSaveData.KEY.equals("impactData") || Math.abs(loaded.dust - 1.25F) > EPS
                || Math.abs(loaded.fire - 0.5F) > EPS || !loaded.impact
                || stored != data || Math.abs(stored.dust - 1.25F) > EPS || !stored.impact) {
            h.fail("TomSaveData did not round trip under impactData"); return;
        }
        data.dust = oldDust;
        data.fire = oldFire;
        data.impact = oldImpact;
        data.setDirty();

        /* CloudTomEntity age/scale/discard and NBT. */
        CloudTomEntity cloud = new CloudTomEntity(level, 5);
        cloud.setPos(base.getX(), base.getY() + 10D, base.getZ());
        cloud.tick();
        cloud.tick();
        if (cloud.age != 2 || cloud.getScale() != 2 || cloud.isRemoved()) {
            h.fail("CloudTom did not age/scale: " + cloud.age + "/" + cloud.getScale()); return;
        }
        CompoundTag cloudTag = new CompoundTag();
        cloud.addAdditionalSaveData(cloudTag);
        CloudTomEntity cloudCopy = new CloudTomEntity(level, 0);
        cloudCopy.readAdditionalSaveData(cloudTag);
        if (cloudCopy.age != 2 || cloudCopy.getMaxAge() != 5) {
            h.fail("CloudTom NBT round trip changed"); return;
        }
        for (int i = 0; i < 3; i++) cloud.tick();
        if (!cloud.isRemoved()) { h.fail("CloudTom did not expire at maxAge 5"); return; }

        /* ExplosionTom spiral machine: NBT round trip and a radius 3 crater with tektite. */
        BlockPos crater = new BlockPos(remote.getX() + 48, 63, remote.getZ());
        ensureChunks(level, crater, 12);
        ExplosionTom exp = new ExplosionTom(crater.getX(), crater.getY(), crater.getZ(), level, 3);
        if (exp.posX != crater.getX() || exp.posY != crater.getY() || exp.posZ != crater.getZ()
                || exp.radius != 3 || exp.radius2 != 9) {
            h.fail("ExplosionTom constructor values changed"); return;
        }
        exp.update();
        CompoundTag expTag = new CompoundTag();
        exp.saveToNbt(expTag, "exp_");
        ExplosionTom expCopy = new ExplosionTom(0, 0, 0, level, 0);
        expCopy.readFromNbt(expTag, "exp_");
        if (expCopy.posX != crater.getX() || expCopy.posY != crater.getY() || expCopy.posZ != crater.getZ()
                || expCopy.radius != 3 || expCopy.radius2 != 9 || !expTag.contains("exp_posX")
                || !expTag.contains("exp_n") || !expTag.contains("exp_nlimit")) {
            h.fail("ExplosionTom NBT round trip changed"); return;
        }
        /* Continue one update on both: the private spiral counter must have round tripped as well. */
        boolean doneOriginal = false, doneCopy = false;
        for (int i = 0; i < 40; i++) {
            doneOriginal = exp.update();
            doneCopy = expCopy.update();
            if (doneOriginal != doneCopy || exp.lastposX != expCopy.lastposX || exp.lastposZ != expCopy.lastposZ) {
                h.fail("ExplosionTom spiral counter did not round trip at step " + i); return;
            }
            if (doneOriginal) break;
        }
        if (!doneOriginal) { h.fail("ExplosionTom radius 3 did not finish within 40 more updates"); return; }
        int tektite = 0;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(crater.getX() - 4, 0, crater.getZ() - 4),
                new BlockPos(crater.getX() + 4, 70, crater.getZ() + 4))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(DecoRegistration.TEKTITE.get()) || state.is(DecoRegistration.ORE_TEKTITE_OSMIRIDIUM.get())) {
                tektite++;
            }
        }
        if (tektite == 0) { h.fail("ExplosionTom crater did not place tektite"); return; }
        h.succeed();
    }

    /* ------------------------------------------------------------------ 6. black hole family, spear, laser, digamma */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void blackHoleFamilySpearLaserAndDigamma(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = area(h, 3);
        ensureChunks(level, base, 48);
        double hx = base.getX() + 0.5D, hy = base.getY() + 40D, hz = base.getZ() + 0.5D;

        /* BlackHoleEntity: pulls at range, kills inside size*1.5, NBT round trip. */
        BlackHoleEntity hole = new BlackHoleEntity(FxEntityRegistration.BLACKHOLE.get(), level, 0.4F).noBreak();
        hole.setPos(hx, hy, hz);
        Zombie pulled = zombie(level, hx + 2D, hy, hz);
        hole.tick();
        var toward = new net.minecraft.world.phys.Vec3(hx - pulled.getX(), 0D, hz - pulled.getZ());
        if (!pulled.isAlive() || pulled.getDeltaMovement().dot(toward) <= 0D) {
            h.fail("Black hole did not pull an entity at range"); return;
        }
        pulled.discard();
        Zombie victim = zombie(level, hx + 0.2D, hy, hz);
        hole.tick();
        if (victim.isAlive()) { h.fail("Black hole did not kill an entity inside size*1.5"); return; }
        victim.discard();
        hole.setHoleSize(0.4F);
        CompoundTag holeTag = new CompoundTag();
        hole.addAdditionalSaveData(holeTag);
        BlackHoleEntity holeCopy = new BlackHoleEntity(FxEntityRegistration.BLACKHOLE.get(), level);
        holeCopy.readAdditionalSaveData(holeTag);
        if (Math.abs(holeCopy.getHoleSize() - 0.4F) > EPS || holeCopy.breaksBlocks
                || !holeTag.contains("size") || !holeTag.contains("breaksBlocks")) {
            h.fail("BlackHole NBT round trip changed"); return;
        }
        hole.discard();

        /* VortexEntity shrink, discard at 0 and shrinkRate NBT. */
        VortexEntity vortex = new VortexEntity(FxEntityRegistration.VORTEX.get(), level, 1.5F);
        vortex.noBreak();
        vortex.setShrinkRate(0.125F);
        vortex.setPos(hx, hy, hz);
        vortex.tick();
        if (Math.abs(vortex.getHoleSize() - 1.375F) > EPS) {
            h.fail("Vortex shrink did not subtract 0.125: " + vortex.getHoleSize()); return;
        }
        CompoundTag vortexTag = new CompoundTag();
        vortex.addAdditionalSaveData(vortexTag);
        VortexEntity vortexCopy = new VortexEntity(FxEntityRegistration.VORTEX.get(), level);
        vortexCopy.readAdditionalSaveData(vortexTag);
        if (Math.abs(vortexCopy.shrinkRate - 0.125F) > EPS || Math.abs(vortexCopy.getHoleSize() - 1.375F) > EPS
                || !vortexTag.contains("shrinkRate")) {
            h.fail("Vortex NBT round trip changed"); return;
        }
        vortex.discard();
        VortexEntity tiny = new VortexEntity(FxEntityRegistration.VORTEX.get(), level, 0.05F);
        tiny.noBreak();
        tiny.setShrinkRate(1F);
        tiny.setPos(hx, hy, hz);
        tiny.tick();
        if (!tiny.isRemoved()) { h.fail("Vortex did not die when its size reached 0"); return; }

        /* RagingVortex pulse and timer NBT. */
        RagingVortexEntity raging = new RagingVortexEntity(FxEntityRegistration.RAGING_VORTEX.get(), level, 2F);
        raging.noBreak();
        raging.setPos(hx, hy + 20D, hz);
        raging.tick();
        CompoundTag ragingTag = new CompoundTag();
        raging.addAdditionalSaveData(ragingTag);
        if (raging.isRemoved() || ragingTag.getInt("vortexTimer") != -19
                || Math.abs(raging.getHoleSize() - 2F) < 1E-5D) {
            h.fail("RagingVortex tick/NBT changed: timer=" + ragingTag.getInt("vortexTimer")
                    + " size=" + raging.getHoleSize()); return;
        }
        RagingVortexEntity ragingCopy = new RagingVortexEntity(FxEntityRegistration.RAGING_VORTEX.get(), level);
        ragingCopy.readAdditionalSaveData(ragingTag);
        CompoundTag ragingTag2 = new CompoundTag();
        ragingCopy.addAdditionalSaveData(ragingTag2);
        if (ragingTag2.getInt("vortexTimer") != -19) { h.fail("RagingVortex timer did not round trip"); return; }
        raging.discard();

        /* Quasar entity type and shared black hole data. */
        QuasarEntity quasar = new QuasarEntity(FxEntityRegistration.QUASAR.get(), level, 1.5F);
        quasar.noBreak();
        quasar.setPos(hx + 10D, hy, hz);
        quasar.tick();
        if (quasar.getType() != FxEntityRegistration.QUASAR.get() || !(quasar instanceof BlackHoleEntity)
                || Math.abs(quasar.getHoleSize() - 1.5F) > EPS) {
            h.fail("Quasar registration/size changed"); return;
        }
        quasar.discard();

        /* SpearEntity grounded counter: 99 -> 100 survives; the >100 overload is covered through
           Digamma.contaminate2 directly so the level-wide living entity sweep cannot disturb the
           other batches that run concurrently in the shared GameTest level. */
        BlockPos spearPos = base.offset(24, 0, 0);
        level.setBlockAndUpdate(spearPos, Blocks.STONE.defaultBlockState());
        SpearEntity spear = new SpearEntity(level);
        spear.setPos(spearPos.getX() + 0.5D, spearPos.getY() + 1.0D, spearPos.getZ() + 0.5D);
        spear.ticksInGround = 99;
        spear.tick();
        if (spear.isRemoved() || spear.ticksInGround != 100) {
            h.fail("Spear grounded counter did not advance 99 -> 100: " + spear.ticksInGround); return;
        }
        CompoundTag spearTag = new CompoundTag();
        spear.addAdditionalSaveData(spearTag);
        SpearEntity spearCopy = new SpearEntity(level);
        spearCopy.readAdditionalSaveData(spearTag);
        if (!spearTag.contains("ticksInGround") || spearCopy.ticksInGround != 100) {
            h.fail("Spear NBT key/round trip changed"); return;
        }
        spear.discard();

        /* Digamma public helpers used by the spear overload: 10 DIGAMMA2 kills, 2 halves max health. */
        Zombie lethalDose = zombie(level, base.getX() + 0.5D, base.getY() + 10D, base.getZ() + 0.5D);
        if (!Digamma.contaminate2(lethalDose, 10F) || lethalDose.isAlive()
                || Math.abs(lethalDose.getPersistentData().getFloat("hfr_digamma") - 10F) > EPS) {
            h.fail("Digamma.contaminate2(10) did not apply the lethal dose: dose="
                    + lethalDose.getPersistentData().getFloat("hfr_digamma") + " alive=" + lethalDose.isAlive()); return;
        }
        lethalDose.discard();
        Zombie dose = zombie(level, base.getX() + 0.5D, base.getY() + 10D, base.getZ() + 0.5D);
        if (!Digamma.contaminate(dose, 2F)
                || Math.abs(dose.getPersistentData().getFloat("hfr_digamma") - 2F) > EPS
                || Math.abs(dose.getMaxHealth() - 5F) > 0.01F) {
            h.fail("Digamma.contaminate(2) did not halve max health twice: " + dose.getMaxHealth()); return;
        }
        dose.discard();

        /* FxEffects.digammaBlast: 7.5F corner-ray expansion turning cubes into digamma ash. */
        BlockPos blastCenter = base.offset(-30, 20, 0);
        cube(level, blastCenter, 3, Blocks.STONE);
        FxEffects.digammaBlast(level, blastCenter.getX() + 0.5D, blastCenter.getY() + 0.5D,
                blastCenter.getZ() + 0.5D, false);
        int ash = 0, fire = 0, pribris = 0, remaining = 0;
        for (BlockPos pos : BlockPos.betweenClosed(blastCenter.offset(-3, -3, -3), blastCenter.offset(3, 3, 3))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(DecoRegistration.ASH_DIGAMMA.get())) ash++;
            else if (state.is(Rad2Registration.FIRE_DIGAMMA.get())) fire++;
            else if (state.is(RbmkStage3Registration.PRIBRIS_DIGAMMA.get())) pribris++;
            else if (state.is(Blocks.STONE)) remaining++;
        }
        if (ash == 0 || remaining == 343 || pribris != 0) {
            h.fail("Digamma blast did not convert cubes to ash: ash=" + ash + " stone=" + remaining
                    + " pribris=" + pribris + " fire=" + fire); return;
        }

        /* OrbitalLaserEntity: explode() kills a target with the 1,000 laser hit; expires after 5 ticks. */
        if (OrbitalLaserEntity.MAX_AGE != 5) { h.fail("OrbitalLaser MAX_AGE changed"); return; }
        BlockPos laserPos = base.offset(-48, 0, 0);
        platform(level, laserPos, 3, Blocks.STONE);
        Zombie lasered = zombie(level, laserPos.getX() + 0.5D, laserPos.getY() + 1D, laserPos.getZ() + 0.5D);
        OrbitalLaserEntity laser = new OrbitalLaserEntity(level);
        laser.setPos(laserPos.getX() + 0.5D, laserPos.getY() + 1D, laserPos.getZ() + 0.5D);
        laser.explode();
        if (lasered.isAlive()) { h.fail("Orbital laser explosion did not kill the target"); return; }
        lasered.discard();
        /* ServerLevel.tickNonPassenger increments tickCount before Entity.tick(); mirror that here. */
        for (int i = 0; i < OrbitalLaserEntity.MAX_AGE; i++) {
            laser.tickCount++;
            laser.tick();
            if (i < OrbitalLaserEntity.MAX_AGE - 1 && laser.isRemoved()) {
                h.fail("OrbitalLaserEntity expired early at tick " + (i + 1)); return;
            }
        }
        if (!laser.isRemoved()) { h.fail("OrbitalLaserEntity did not expire after 5 ticks"); return; }
        h.succeed();
    }

    /* ------------------------------------------------------------------ 7. cloud FX and gas/cloud effects */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void cloudFxEntitiesAndAreaEffects(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = area(h, 4);
        ensureChunks(level, base, 48);
        double x = base.getX() + 0.5D, y = base.getY() + 20D, z = base.getZ() + 0.5D;

        /* ChlorineFxEntity: 700..800 tick lifetime, 4 subdivisions movement, expiry. */
        ChlorineFxEntity chlorine = new ChlorineFxEntity(FxEntityRegistration.CHLORINE_FX.get(), level,
                x, y, z, 0D, 0D, 0D);
        chlorine.tick();
        if (chlorine.particleAge != 1 || chlorine.maxAge < 700 || chlorine.maxAge > 800) {
            h.fail("ChlorineFx age/maxAge changed: " + chlorine.particleAge + "/" + chlorine.maxAge); return;
        }
        chlorine.particleAge = chlorine.maxAge - 1;
        chlorine.tick();
        if (!chlorine.isRemoved()) { h.fail("ChlorineFx did not expire at maxAge"); return; }

        /* CloudFxEntity (taint): 900..1200 lifetime, ModFxEntity NBT. */
        CloudFxEntity taintCloud = new CloudFxEntity(FxEntityRegistration.CLOUD_FX.get(), level,
                x + 4D, y, z, 0D, 0D, 0D);
        taintCloud.tick();
        if (taintCloud.particleAge != 1 || taintCloud.maxAge < 900 || taintCloud.maxAge > 1200) {
            h.fail("CloudFx age/maxAge changed: " + taintCloud.particleAge + "/" + taintCloud.maxAge); return;
        }
        CloudFxEntity cloudSource = new CloudFxEntity(FxEntityRegistration.CLOUD_FX.get(), level);
        cloudSource.particleAge = 12;
        cloudSource.maxAge = 1000;
        cloudSource.particleScale = 1.5F;
        CompoundTag cloudTag = new CompoundTag();
        cloudSource.addAdditionalSaveData(cloudTag);
        CloudFxEntity cloudCopy = new CloudFxEntity(FxEntityRegistration.CLOUD_FX.get(), level);
        cloudCopy.readAdditionalSaveData(cloudTag);
        if (cloudCopy.particleAge != 12 || cloudCopy.maxAge != 1000
                || Math.abs(cloudCopy.particleScale - 1.5F) > EPS
                || !cloudTag.contains("age") || !cloudTag.contains("maxAge") || !cloudTag.contains("particleScale")) {
            h.fail("ModFxEntity NBT round trip changed"); return;
        }
        taintCloud.particleAge = taintCloud.maxAge - 1;
        taintCloud.tick();
        if (!taintCloud.isRemoved()) { h.fail("CloudFx did not expire at maxAge"); return; }

        /* FogFxEntity: minimum 400 tick lifetime and expiry. */
        FogFxEntity fog = new FogFxEntity(FxEntityRegistration.FOG_FX.get(), level, x + 8D, y, z, 0D, 0D, 0D);
        fog.tick();
        if (fog.maxAge != 400 || fog.particleAge != 1) {
            h.fail("FogFx did not clamp maxAge to 400: " + fog.maxAge + "/" + fog.particleAge); return;
        }
        fog.particleAge = 399;
        fog.tick();
        if (!fog.isRemoved()) { h.fail("FogFx did not expire at maxAge 400"); return; }

        /* OrangeFxEntity: dead on reload, and impact converts grass to coarse dirt + solinium. */
        OrangeFxEntity orangeSource = new OrangeFxEntity(FxEntityRegistration.ORANGE_FX.get(), level);
        CompoundTag orangeTag = new CompoundTag();
        orangeSource.addAdditionalSaveData(orangeTag);
        OrangeFxEntity orangeReload = new OrangeFxEntity(FxEntityRegistration.ORANGE_FX.get(), level);
        orangeReload.readAdditionalSaveData(orangeTag);
        if (!orangeTag.getBoolean("agentOrange") || !orangeReload.isRemoved()) {
            h.fail("OrangeFx reload behaviour changed"); return;
        }
        BlockPos orangePos = base.offset(20, 4, 0);
        level.setBlockAndUpdate(orangePos, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(orangePos.east(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(orangePos.west(), Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(orangePos.north(), Blocks.OAK_LOG.defaultBlockState());
        OrangeFxEntity orange = new OrangeFxEntity(FxEntityRegistration.ORANGE_FX.get(), level,
                orangePos.getX() + 0.5D, orangePos.getY() + 0.5D, orangePos.getZ() + 0.5D, 0D, 0D, 0D);
        orange.setDeltaMovement(0D, 0D, 0D);
        orange.maxAge = 1000;
        orange.tick();
        if (!orange.isRemoved() || orange.maxAge != 1000
                || !level.getBlockState(orangePos).is(Blocks.COARSE_DIRT)
                || !level.getBlockState(orangePos.east()).is(Blocks.STONE)
                || !level.getBlockState(orangePos.west()).isAir()
                || !level.getBlockState(orangePos.north()).isAir()) {
            h.fail("OrangeFx impact/solinium conversion changed: " + level.getBlockState(orangePos)); return;
        }

        /* PinkCloudFxEntity: radiorec converts to broadcaster_pc with the same facing. */
        BlockPos radioPos = base.offset(28, 4, 0);
        level.setBlockAndUpdate(radioPos, RadioRegistration.RADIOREC.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        PinkCloudFxEntity pink = new PinkCloudFxEntity(FxEntityRegistration.PINK_CLOUD_FX.get(), level,
                radioPos.getX() + 0.5D, radioPos.getY() + 0.5D, radioPos.getZ() + 0.5D, 0D, 0D, 0D);
        pink.setDeltaMovement(0D, 0D, 0D);
        pink.maxAge = 1000;
        pink.tick();
        BlockState converted = level.getBlockState(radioPos);
        if (!pink.isRemoved() || !converted.is(RadioRegistration.BROADCASTER.get())
                || converted.getValue(BlockStateProperties.HORIZONTAL_FACING) != Direction.EAST
                || pink.maxAge != 1000 || pink.particleAge != 1) {
            h.fail("PinkCloudFx radiorec conversion changed: " + converted); return;
        }

        /* FxEffects.poisonCloud applies the original five gas effects with original durations.
           Cows are used because vanilla undead are immune to Poison. */
        BlockPos effectPos = base.offset(0, 4, 20);
        platform(level, effectPos, 2, Blocks.STONE);
        Cow poisoned = cow(level, effectPos.getX() + 0.5D, effectPos.getY() + 1D, effectPos.getZ() + 0.5D);
        FxEffects.poisonCloud(level, effectPos.getX() + 0.5D, effectPos.getY() + 1.5D, effectPos.getZ() + 0.5D, 2D);
        MobEffectInstance poison = poisoned.getEffect(MobEffects.POISON);
        MobEffectInstance wither = poisoned.getEffect(MobEffects.WITHER);
        MobEffectInstance blindness = poisoned.getEffect(MobEffects.BLINDNESS);
        MobEffectInstance slow = poisoned.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        MobEffectInstance fatigue = poisoned.getEffect(MobEffects.DIG_SLOWDOWN);
        if (poison == null || poison.getAmplifier() != 2 || poison.getDuration() != 400
                || wither == null || wither.getAmplifier() != 1 || wither.getDuration() != 20
                || blindness == null || blindness.getAmplifier() != 0 || blindness.getDuration() != 100
                || slow == null || slow.getAmplifier() != 1 || slow.getDuration() != 600
                || fatigue == null || fatigue.getAmplifier() != 2 || fatigue.getDuration() != 600) {
            h.fail("poisonCloud effects changed: poison=" + poison + " wither=" + wither + " blind=" + blindness
                    + " slow=" + slow + " fatigue=" + fatigue); return;
        }
        poisoned.discard();

        /* pcCloud and taintCloud deal the original 5 cloud damage (data damage types). */
        Cow pcTarget = cow(level, effectPos.getX() + 0.5D, effectPos.getY() + 1D, effectPos.getZ() + 0.5D);
        FxEffects.pcCloud(level, effectPos.getX() + 0.5D, effectPos.getY() + 1.5D, effectPos.getZ() + 0.5D, 2D);
        if (Math.abs(pcTarget.getHealth() - 5F) > 0.01F) {
            h.fail("pcCloud did not deal 5 damage: " + pcTarget.getHealth()); return;
        }
        pcTarget.discard();
        Cow taintTarget = cow(level, effectPos.getX() + 0.5D, effectPos.getY() + 1D, effectPos.getZ() + 0.5D);
        FxEffects.taintCloud(level, effectPos.getX() + 0.5D, effectPos.getY() + 1.5D, effectPos.getZ() + 0.5D, 2D);
        if (Math.abs(taintTarget.getHealth() - 5F) > 0.01F) {
            h.fail("taintCloud did not deal 5 damage: " + taintTarget.getHealth()); return;
        }
        taintTarget.discard();
        h.succeed();
    }

    /* ------------------------------------------------------------------ 8. Zirnox debris, bomblets, mine, FOEQ, waste, coin */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void zirnoxDebrisBombletsMineFoeqAndWaste(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = area(h, 5);
        ensureChunks(level, base, 64);
        double x = base.getX() + 0.5D, y = base.getY() + 30D, z = base.getZ() + 0.5D;

        /* Zirnox debris table, pickup and NBT. */
        Object[][] table = {
                {ZirnoxDebrisEntity.DebrisType.BLANK, 0.5F, 0.5F, 3 * 60 * 20, "debris_metal"},
                {ZirnoxDebrisEntity.DebrisType.ELEMENT, 0.75F, 0.5F, 10 * 60 * 20, "debris_element"},
                {ZirnoxDebrisEntity.DebrisType.SHRAPNEL, 0.5F, 0.5F, 15 * 60 * 20, "debris_shrapnel"},
                {ZirnoxDebrisEntity.DebrisType.GRAPHITE, 0.25F, 0.25F, 15 * 60 * 20, "debris_graphite"},
                {ZirnoxDebrisEntity.DebrisType.CONCRETE, 0.75F, 0.5F, 60 * 20, "debris_concrete"},
                {ZirnoxDebrisEntity.DebrisType.EXCHANGER, 1F, 0.5F, 60 * 20, "debris_exchanger"}};
        for (Object[] row : table) {
            ZirnoxDebrisEntity.DebrisType type = (ZirnoxDebrisEntity.DebrisType) row[0];
            if (type.width != (Float) row[1] || type.height != (Float) row[2] || type.lifetime != (Integer) row[3]
                    || !type.itemId.equals(row[4]) || item(type.itemId) == Items.AIR) {
                h.fail("Zirnox debris type table changed: " + type); return;
            }
            ZirnoxDebrisEntity debris = new ZirnoxDebrisEntity(level, x, y, z, type);
            var dims = debris.getDimensions(Pose.STANDING);
            if (debris.getDebrisType() != type || debris.getLifetime() != type.lifetime
                    || Math.abs(dims.width - type.width) > EPS || Math.abs(dims.height - type.height) > EPS) {
                h.fail("Zirnox debris dimensions/lifetime changed: " + type); return;
            }
            Player picker = h.makeMockPlayer();
            debris.interact(picker, InteractionHand.MAIN_HAND);
            if (!debris.isRemoved() || !inventoryHas(picker, item(type.itemId))) {
                h.fail("Zirnox debris pickup failed for " + type.itemId); return;
            }
        }
        ZirnoxDebrisEntity nbtDebris = new ZirnoxDebrisEntity(level, x, y, z, ZirnoxDebrisEntity.DebrisType.CONCRETE);
        CompoundTag debrisTag = new CompoundTag();
        nbtDebris.addAdditionalSaveData(debrisTag);
        ZirnoxDebrisEntity debrisCopy = new ZirnoxDebrisEntity(level, x, y, z, ZirnoxDebrisEntity.DebrisType.BLANK);
        debrisCopy.readAdditionalSaveData(debrisTag);
        if (debrisTag.getInt("debtype") != ZirnoxDebrisEntity.DebrisType.CONCRETE.ordinal()
                || debrisCopy.getDebrisType() != ZirnoxDebrisEntity.DebrisType.CONCRETE) {
            h.fail("Zirnox debris NBT round trip changed"); return;
        }

        /* ELEMENT amp 7 / GRAPHITE amp 4 radiation in a 2.5 box for 60 seconds. */
        BlockPos radPos = base.offset(0, 30, 20);
        Zombie radiated = zombie(level, radPos.getX() + 0.5D, radPos.getY(), radPos.getZ() + 0.5D);
        ZirnoxDebrisEntity element = new ZirnoxDebrisEntity(level, radPos.getX() + 0.5D, radPos.getY(),
                radPos.getZ() + 0.5D, ZirnoxDebrisEntity.DebrisType.ELEMENT);
        element.tick();
        MobEffectInstance effect = radiated.getEffect(RadiationRegistration.RADIATION_EFFECT.get());
        if (effect == null || effect.getAmplifier() != 7 || effect.getDuration() != 1200) {
            h.fail("ELEMENT debris radiation changed: " + effect); return;
        }
        radiated.removeEffect(RadiationRegistration.RADIATION_EFFECT.get());
        ZirnoxDebrisEntity graphite = new ZirnoxDebrisEntity(level, radPos.getX() + 0.5D, radPos.getY(),
                radPos.getZ() + 0.5D, ZirnoxDebrisEntity.DebrisType.GRAPHITE);
        graphite.tick();
        effect = radiated.getEffect(RadiationRegistration.RADIATION_EFFECT.get());
        if (effect == null || effect.getAmplifier() != 4 || effect.getDuration() != 1200) {
            h.fail("GRAPHITE debris radiation changed: " + effect); return;
        }
        radiated.discard();

        /* CONCRETE/EXCHANGER ceiling ray erases the 3x3x3 shell around the hit block. */
        BlockPos ceiling = base.offset(16, 30, 0);
        level.setBlockAndUpdate(ceiling.offset(0, 1, 0), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(ceiling.offset(1, 1, 0), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(ceiling.offset(0, 1, 1), Blocks.STONE.defaultBlockState());
        ZirnoxDebrisEntity concrete = new ZirnoxDebrisEntity(level, ceiling.getX() + 0.5D, ceiling.getY() + 0.2D,
                ceiling.getZ() + 0.5D, ZirnoxDebrisEntity.DebrisType.CONCRETE);
        concrete.setDeltaMovement(0D, 1D, 0D);
        concrete.tick();
        if (!concrete.isRemoved() || !level.getBlockState(ceiling.offset(0, 1, 0)).isAir()
                || !level.getBlockState(ceiling.offset(1, 1, 0)).isAir()) {
            h.fail("Zirnox CONCRETE ceiling ray changed"); return;
        }

        /* BombletZeta NBT, type 2 chlorine mist, type 1 fireball and type 4 MK5 nuke. */
        BombletZetaEntity bomblet = new BombletZetaEntity(level, 1);
        CompoundTag bombletTag = new CompoundTag();
        bomblet.addAdditionalSaveData(bombletTag);
        BombletZetaEntity bombletCopy = new BombletZetaEntity(level, 0);
        bombletCopy.readAdditionalSaveData(bombletTag);
        if (bombletTag.getInt("type") != 1 || bombletCopy.type != 1) {
            h.fail("BombletZeta type NBT changed"); return;
        }
        BlockPos mistPos = base.offset(0, 30, 32);
        level.setBlockAndUpdate(mistPos, Blocks.STONE.defaultBlockState());
        BombletZetaEntity zetaMist = new BombletZetaEntity(level, 2);
        zetaMist.setPos(mistPos.getX() + 0.5D, mistPos.getY() + 0.5D, mistPos.getZ() + 0.5D);
        zetaMist.tick();
        List<ChlorineMistEntity> mists = level.getEntitiesOfClass(ChlorineMistEntity.class,
                new AABB(mistPos).inflate(3D));
        if (!zetaMist.isRemoved() || mists.size() != 1 || mists.get(0).getWidth() != 15F
                || mists.get(0).getHeight() != 7.5F) {
            h.fail("BombletZeta type 2 did not spawn the 15 x 7.5 chlorine mist: " + mists.size()); return;
        }
        mists.forEach(Entity::discard);

        BlockPos firePos = base.offset(24, 30, 32);
        cube(level, firePos, 3, Blocks.STONE);
        BombletZetaEntity zetaFire = new BombletZetaEntity(level, 1);
        zetaFire.setPos(firePos.getX() + 0.5D, firePos.getY() + 0.5D, firePos.getZ() + 0.5D);
        zetaFire.tick();
        int airAfterFire = 0;
        for (BlockPos pos : BlockPos.betweenClosed(firePos.offset(-3, -3, -3), firePos.offset(3, 3, 3))) {
            if (level.getBlockState(pos).isAir()) airAfterFire++;
        }
        if (!zetaFire.isRemoved() || airAfterFire == 0) {
            h.fail("BombletZeta type 1 fireball explosion did not remove blocks"); return;
        }
        clearEntities(level, new AABB(firePos).inflate(12D), ItemEntity.class);

        BlockPos nukePos = base.offset(32, 40, 20);
        level.setBlockAndUpdate(nukePos, Blocks.STONE.defaultBlockState());
        BombletZetaEntity zetaNuke = new BombletZetaEntity(level, 4);
        zetaNuke.setPos(nukePos.getX() + 0.5D, nukePos.getY() + 0.5D, nukePos.getZ() + 0.5D);
        zetaNuke.tick();
        List<NukeExplosion> zetaNukes = level.getEntitiesOfClass(NukeExplosion.class,
                new AABB(nukePos).inflate(4D));
        int radius = (int) (HbmConfig.fatmanRadius() * 1.5F);
        if (!zetaNuke.isRemoved() || zetaNukes.size() != 1 || zetaNukes.get(0).strength != NukeExplosion.blastStrength(radius)) {
            h.fail("BombletZeta type 4 MK5 nuke changed: " + zetaNukes.size()); return;
        }
        zetaNukes.forEach(Entity::discard);

        /* ChopperMine (registered by mobs2): fuse expiry, block hit and original empty NBT. */
        com.hbm.port.entity.mob2.EntityChopperMine mine = new com.hbm.port.entity.mob2.EntityChopperMine(
                com.hbm.port.entity.mob2.Mob2Registration.CHOPPER_MINE.get(), level, x, y, z, 0D, 0D, 0D, null);
        mine.timer = 100;
        mine.tick();
        if (!mine.isRemoved()) { h.fail("Chopper mine did not explode at timer 100"); return; }
        CompoundTag mineTag = new CompoundTag();
        mine.saveWithoutId(mineTag);
        com.hbm.port.entity.mob2.EntityChopperMine mineCopy = new com.hbm.port.entity.mob2.EntityChopperMine(
                com.hbm.port.entity.mob2.Mob2Registration.CHOPPER_MINE.get(), level, x, y, z, 0D, 0D, 0D, null);
        mineCopy.load(mineTag);
        if (mineTag.contains("timer") || mineCopy.timer != 0) {
            h.fail("Chopper mine NBT should stay empty as in the original"); return;
        }
        BlockPos mineBlock = base.offset(0, 60, 40);
        level.setBlockAndUpdate(mineBlock, Blocks.STONE.defaultBlockState());
        com.hbm.port.entity.mob2.EntityChopperMine mineHit = new com.hbm.port.entity.mob2.EntityChopperMine(
                com.hbm.port.entity.mob2.Mob2Registration.CHOPPER_MINE.get(), level, mineBlock.getX() + 0.5D,
                mineBlock.getY() + 0.5D, mineBlock.getZ() + 0.5D, 0D, 0D, 0D, null);
        mineHit.tick();
        if (!mineHit.isRemoved()) { h.fail("Chopper mine did not explode inside a block"); return; }

        /* BurningFOEQ gravity and impact (25 vanilla 10F explosions + 35 block waste). */
        BurningFoeqEntity foeq = new BurningFoeqEntity(level);
        foeq.setPos(x, y, z);
        foeq.tick();
        if (Math.abs(foeq.getDeltaMovement().y + 0.1D) > 1E-9D || Math.abs(foeq.getY() - y) > 1E-9D) {
            h.fail("BurningFOEQ gravity changed: " + foeq.getDeltaMovement().y); return;
        }
        foeq.tick();
        if (Math.abs(foeq.getDeltaMovement().y + 0.2D) > 1E-9D || Math.abs(foeq.getY() - (y - 0.1D)) > 1E-9D) {
            h.fail("BurningFOEQ second tick changed"); return;
        }
        foeq.discard();
        BlockPos foeqHit = base.offset(0, 70, 8);
        ensureChunks(level, foeqHit, 40);
        level.setBlockAndUpdate(foeqHit, Blocks.STONE.defaultBlockState());
        BurningFoeqEntity impact = new BurningFoeqEntity(level);
        impact.setPos(foeqHit.getX() + 0.5D, foeqHit.getY() + 0.5D, foeqHit.getZ() + 0.5D);
        impact.tick();
        if (!impact.isRemoved()) { h.fail("BurningFOEQ did not die on impact"); return; }

        /* FxEffects.waste block conversion table. */
        BlockPos wastePos = base.offset(48, 40, 0);
        level.setBlockAndUpdate(wastePos, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(wastePos.east(), Blocks.MYCELIUM.defaultBlockState());
        level.setBlockAndUpdate(wastePos.east(2), Blocks.CLAY.defaultBlockState());
        level.setBlockAndUpdate(wastePos.east(3), Blocks.OAK_LOG.defaultBlockState());
        level.setBlockAndUpdate(wastePos.east(4), Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(wastePos.east(5), Blocks.STONE.defaultBlockState());
        FxEffects.waste(level, wastePos.getX() + 2, wastePos.getY(), wastePos.getZ(), 8);
        if (!level.getBlockState(wastePos).is(DecoRegistration.WASTE_EARTH.get())
                || !level.getBlockState(wastePos.east()).is(DecoRegistration.WASTE_MYCELIUM.get())
                || !level.getBlockState(wastePos.east(2)).is(Blocks.TERRACOTTA)
                || !level.getBlockState(wastePos.east(3)).is(DecoRegistration.WASTE_LOG.get())
                || !level.getBlockState(wastePos.east(4)).is(DecoRegistration.WASTE_PLANKS.get())
                || !level.getBlockState(wastePos.east(5)).is(Blocks.STONE)) {
            h.fail("FxEffects.waste conversion table changed: " + level.getBlockState(wastePos.east(4))); return;
        }

        /* CoinEntity flight and block impact. */
        CoinEntity coin = new CoinEntity(level);
        coin.setPos(x, y + 30D, z);
        coin.setDeltaMovement(1D, 0D, 0D);
        coin.tick();
        if (coin.isRemoved() || Math.abs(coin.getX() - (x + 1D)) > 1E-9D
                || Math.abs(coin.getDeltaMovement().y + 0.02D) > 1E-9D) {
            h.fail("Coin flight changed: x=" + coin.getX() + " my=" + coin.getDeltaMovement().y); return;
        }
        coin.discard();
        BlockPos coinWall = base.offset(56, 30, 24);
        level.setBlockAndUpdate(coinWall, Blocks.STONE.defaultBlockState());
        CoinEntity wallCoin = new CoinEntity(level);
        wallCoin.setPos(coinWall.getX() - 0.3D, coinWall.getY() + 0.5D, coinWall.getZ() + 0.5D);
        wallCoin.setDeltaMovement(1D, 0D, 0D);
        wallCoin.tick();
        if (!wallCoin.isRemoved()) { h.fail("Coin did not die on block impact"); return; }
        h.succeed();
    }

    /* ------------------------------------------------------------------ 9. waste pearl, items, stray projectiles, disperser */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void wastePearlItemsStrayAndDisperser(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = area(h, 6);
        ensureChunks(level, base, 48);
        double x = base.getX() + 0.5D, y = base.getY() + 30D, z = base.getZ() + 0.5D;

        /* WastePearl: 7x7x7 cube of fallout or radon gas. */
        WastePearlEntity pearl = new WastePearlEntity(level, x, y, z);
        pearl.explode();
        int fallout = 0, radon = 0, dense = 0, other = 0;
        BlockPos pc = BlockPos.containing(x, y, z);
        for (BlockPos pos : BlockPos.betweenClosed(pc.offset(-3, -3, -3), pc.offset(3, 3, 3))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(NukeRegistration.FALLOUT.get())) fallout++;
            else if (state.is(GasesRegistration.GAS_RADON.get())) radon++;
            else if (state.is(GasesRegistration.GAS_RADON_DENSE.get())) dense++;
            else other++;
        }
        if (!pearl.isRemoved() || other != 0 || fallout + radon + dense != 343 || radon + dense == 0) {
            h.fail("WastePearl cube changed: fallout=" + fallout + " radon=" + radon + " dense=" + dense
                    + " other=" + other); return;
        }
        /* Clear the generated blocks so the shared test world stays clean. */
        for (BlockPos pos : BlockPos.betweenClosed(pc.offset(-3, -3, -3), pc.offset(3, 3, 3))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        /* ItemWaste: never hurtable, always invulnerable. */
        ItemWasteEntity waste = new ItemWasteEntity(level, x, y, z, new ItemStack(Items.STONE, 3));
        if (waste.getType() != FxEntityRegistration.ITEM_WASTE.get() || !waste.getItem().is(Items.STONE)
                || waste.getItem().getCount() != 3 || waste.hurt(level.damageSources().generic(), 100F)
                || !waste.isInvulnerableTo(level.damageSources().generic())) {
            h.fail("ItemWaste contract changed"); return;
        }
        level.addFreshEntity(waste);
        if (waste.hurt(level.damageSources().generic(), 100F) || waste.isRemoved()) {
            h.fail("Added ItemWaste took damage"); return;
        }
        waste.discard();

        /* ItemBuoyant: +0.045 upward in source water compared with the same item in air. */
        BlockPos waterPos = base.offset(10, 30, 0);
        level.setBlockAndUpdate(waterPos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(waterPos, Blocks.WATER.defaultBlockState());
        ItemBuoyantEntity wet = new ItemBuoyantEntity(level, waterPos.getX() + 0.5D, waterPos.getY() + 0.5D,
                waterPos.getZ() + 0.5D, new ItemStack(Items.STONE));
        wet.setDeltaMovement(0D, 0D, 0D);
        wet.tick();
        ItemBuoyantEntity dry = new ItemBuoyantEntity(level, waterPos.getX() + 4.5D, waterPos.getY() + 0.5D,
                waterPos.getZ() + 0.5D, new ItemStack(Items.STONE));
        dry.setDeltaMovement(0D, 0D, 0D);
        dry.tick();
        if (wet.getType() != FxEntityRegistration.ITEM_BUOYANT.get()
                || wet.getDeltaMovement().y <= dry.getDeltaMovement().y + 0.03D) {
            h.fail("ItemBuoyant water lift changed: wet=" + wet.getDeltaMovement().y + " dry="
                    + dry.getDeltaMovement().y); return;
        }
        level.setBlockAndUpdate(waterPos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(waterPos.below(), Blocks.AIR.defaultBlockState());

        /* CogEntity: meta 0 -> gear_large, meta 1 -> gear_large_steel, orientation/meta NBT. */
        CogEntity cog = new CogEntity(level, x + 20D, y, z);
        cog.setOrientation(7);
        cog.setMeta(1);
        CompoundTag cogTag = new CompoundTag();
        cog.addAdditionalSaveData(cogTag);
        CogEntity cogCopy = new CogEntity(level, x + 20D, y, z);
        cogCopy.readAdditionalSaveData(cogTag);
        if (cogCopy.getOrientation() != 7 || cogCopy.getMeta() != 1
                || cogTag.getInt("rot") != 7 || cogTag.getInt("meta") != 1) {
            h.fail("Cog NBT round trip changed"); return;
        }
        for (int meta = 0; meta < 2; meta++) {
            CogEntity pickup = new CogEntity(level, x, y, z).setMeta(meta);
            Player picker = h.makeMockPlayer();
            pickup.interact(picker, InteractionHand.MAIN_HAND);
            Item expected = meta == 0 ? Components.GEAR_LARGE.get() : Components.GEAR_LARGE_STEEL.get();
            if (!pickup.isRemoved() || !inventoryHas(picker, expected)) {
                h.fail("Cog pickup stack changed for meta " + meta); return;
            }
        }

        /* SawbladeEntity: stored orientation 6..11 lowers by 6 while airborne; pickup is sawblade. */
        SawbladeEntity saw = new SawbladeEntity(level, x + 4D, y, z);
        saw.setOrientation(8);
        saw.tick();
        if (saw.getOrientation() != 2) {
            h.fail("Sawblade airborne orientation did not lower by 6: " + saw.getOrientation()); return;
        }
        Player sawPicker = h.makeMockPlayer();
        saw.interact(sawPicker, InteractionHand.MAIN_HAND);
        if (!saw.isRemoved() || !inventoryHas(sawPicker, SawmillRegistration.SAWBLADE.get())) {
            h.fail("Sawblade pickup stack changed"); return;
        }
        SawbladeEntity sawNbt = new SawbladeEntity(level, x, y, z);
        sawNbt.setOrientation(9);
        CompoundTag sawTag = new CompoundTag();
        sawNbt.addAdditionalSaveData(sawTag);
        SawbladeEntity sawCopy = new SawbladeEntity(level, x, y, z);
        sawCopy.readAdditionalSaveData(sawTag);
        if (sawCopy.getOrientation() != 9) { h.fail("Sawblade orientation NBT changed"); return; }

        /* Stray projectile entity impact: 1,000 rubble damage kills a zombie. */
        BlockPos hitPos = base.offset(24, 30, 0);
        Zombie strayTarget = zombie(level, hitPos.getX() + 1.5D, hitPos.getY() + 0.5D, hitPos.getZ() + 0.5D);
        CogEntity stray = new CogEntity(level, hitPos.getX() + 0.5D, hitPos.getY() + 0.5D, hitPos.getZ() + 0.5D);
        stray.setDeltaMovement(2D, 0D, 0D);
        stray.tick();
        if (strayTarget.isAlive()) { h.fail("Stray cog impact did not kill the target with rubble damage"); return; }
        strayTarget.discard();
        stray.discard();

        /* DisperserCanisterEntity: cold fluid -> duration 80, hot (>=100) -> duration 20, area 10x5. */
        Item emptyCanister = item("disperser_canister_empty");
        if (emptyCanister == Items.AIR) { h.fail("disperser_canister_empty item is missing"); return; }
        if (HbmFluids.CHLORINE.getTemperature() != HbmFluid.ROOM_TEMPERATURE
                || HbmFluids.STEAM.getTemperature() < 100 || HbmFluids.CHLORINE.getId() == HbmFluids.STEAM.getId()) {
            h.fail("Fluid temperature fixtures changed"); return;
        }
        DisperserCanisterEntity cold = new DisperserCanisterEntity(level, x + 32D, y, z);
        cold.setFluid(HbmFluids.CHLORINE.getId());
        cold.setType(BuiltInRegistries.ITEM.getId(emptyCanister));
        if (cold.getFluid() != HbmFluids.CHLORINE || cold.getItemType() != emptyCanister) {
            h.fail("Disperser synced fluid/item type changed"); return;
        }
        CompoundTag disperserTag = new CompoundTag();
        cold.addAdditionalSaveData(disperserTag);
        DisperserCanisterEntity coldCopy = new DisperserCanisterEntity(level, x + 32D, y, z);
        coldCopy.readAdditionalSaveData(disperserTag);
        if (coldCopy.getFluid() != HbmFluids.CHLORINE || coldCopy.getItemType() != emptyCanister
                || disperserTag.getInt("fluid") != HbmFluids.CHLORINE.getId()) {
            h.fail("Disperser NBT round trip changed"); return;
        }
        cold.explode();
        List<ChlorineMistEntity> coldMists = level.getEntitiesOfClass(ChlorineMistEntity.class,
                new AABB(cold.getX() - 1D, cold.getY() - 1D, cold.getZ() - 1D,
                        cold.getX() + 1D, cold.getY() + 1D, cold.getZ() + 1D));
        if (!cold.isRemoved() || coldMists.size() != 1 || coldMists.get(0).getWidth() != 10F
                || coldMists.get(0).getHeight() != 5F || coldMists.get(0).getDuration() != 80) {
            h.fail("Disperser cold mist changed: " + coldMists.size()); return;
        }
        coldMists.forEach(Entity::discard);

        DisperserCanisterEntity hot = new DisperserCanisterEntity(level, x + 36D, y, z);
        hot.setFluid(HbmFluids.STEAM.getId());
        hot.setType(BuiltInRegistries.ITEM.getId(emptyCanister));
        hot.explode();
        List<ChlorineMistEntity> hotMists = level.getEntitiesOfClass(ChlorineMistEntity.class,
                new AABB(hot.getX() - 1D, hot.getY() - 1D, hot.getZ() - 1D,
                        hot.getX() + 1D, hot.getY() + 1D, hot.getZ() + 1D));
        if (!hot.isRemoved() || hotMists.size() != 1 || hotMists.get(0).getDuration() != 20
                || hotMists.get(0).getWidth() != 10F || hotMists.get(0).getHeight() != 5F) {
            h.fail("Disperser hot mist changed: " + hotMists.size()); return;
        }
        hotMists.forEach(Entity::discard);
        h.succeed();
    }

    /* ------------------------------------------------------------------ 10. falling building and falling block NT */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void fallingBuildingAndFallingBlockNt(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = area(h, 7);
        ensureChunks(level, base, 48);

        /* FallingBuildingEntity: landing kills entities with 1,000 building damage and throws 250 rubble. */
        BlockPos buildPos = base;
        platform(level, buildPos, 3, Blocks.STONE);
        Zombie crushed = zombie(level, buildPos.getX() + 0.5D, buildPos.getY(), buildPos.getZ() + 0.5D);
        FallingBuildingEntity building = new FallingBuildingEntity(level);
        if (!building.fireImmune()) { h.fail("FallingBuildingEntity is not fire immune"); return; }
        building.setPos(buildPos.getX() + 0.5D, buildPos.getY() - 0.8D, buildPos.getZ() + 0.5D);
        building.tick();
        if (!building.isRemoved() || crushed.isAlive()) {
            h.fail("FallingBuildingEntity did not land/kill the target: alive=" + crushed.isAlive()); return;
        }
        crushed.discard();
        List<EntityRubble> rubble = level.getEntitiesOfClass(EntityRubble.class,
                new AABB(buildPos).inflate(12D));
        if (rubble.size() != 250) {
            h.fail("FallingBuildingEntity spawned " + rubble.size() + " rubble instead of 250"); return;
        }
        rubble.forEach(Entity::discard);

        /* FallingBlockNtEntity: constructor, replacement check, landing placement and timeout drop. */
        BlockPos landPos = base.offset(16, 0, 0);
        level.setBlockAndUpdate(landPos, Blocks.STONE.defaultBlockState());
        FallingBlockNtEntity sand = new FallingBlockNtEntity(level, landPos.getX() + 0.5D, landPos.getY() + 0.5D,
                landPos.getZ() + 0.5D, Blocks.SAND, 0);
        if (sand.getBlock() != Blocks.SAND || sand.getMeta() != 0 || !sand.canBeCollidedWith()
                || !sand.getBlockForRender().is(Blocks.SAND)) {
            h.fail("FallingBlockNtEntity constructor state changed"); return;
        }
        BlockPos airSpot = landPos.above(2);
        if (!sand.replacementCheck(airSpot)) { h.fail("FallingBlockNtEntity refuses a replaceable air spot"); return; }
        level.setBlockAndUpdate(airSpot, Blocks.STONE.defaultBlockState());
        if (sand.replacementCheck(airSpot)) { h.fail("FallingBlockNtEntity accepts a solid spot"); return; }
        level.setBlockAndUpdate(airSpot, Blocks.AIR.defaultBlockState());

        FallingBlockNtEntity lander = new FallingBlockNtEntity(level, landPos.getX() + 0.5D, landPos.getY() + 1D,
                landPos.getZ() + 0.5D, Blocks.SAND, 0);
        lander.fallingTicks = 10;
        lander.tick();
        if (!lander.isRemoved() || !level.getBlockState(landPos.above()).is(Blocks.SAND)) {
            h.fail("FallingBlockNtEntity did not land as sand: " + level.getBlockState(landPos.above())); return;
        }
        level.setBlockAndUpdate(landPos.above(), Blocks.AIR.defaultBlockState());

        BlockPos dropPos = base.offset(32, 40, 0);
        FallingBlockNtEntity timeout = new FallingBlockNtEntity(level, dropPos.getX() + 0.5D,
                dropPos.getY() + 0.5D, dropPos.getZ() + 0.5D, Blocks.SAND, 0);
        timeout.fallingTicks = 600;
        timeout.tick();
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(dropPos).inflate(3D));
        boolean sandDrop = drops.stream().anyMatch(itemEntity -> itemEntity.getItem().is(Blocks.SAND.asItem()));
        if (!timeout.isRemoved() || !sandDrop) {
            h.fail("FallingBlockNtEntity timeout did not drop the block item"); return;
        }
        drops.forEach(Entity::discard);

        /* causeFallDamage: anvil/falling block damage is ceil(fall) * damageAmount capped at 40. */
        BlockPos anvilPos = base.offset(48, 0, 0);
        FallingBlockNtEntity anvil = new FallingBlockNtEntity(level, anvilPos.getX() + 0.5D, anvilPos.getY() + 5D,
                anvilPos.getZ() + 0.5D, Blocks.ANVIL, 0);
        anvil.setHurtEntities(true);
        Zombie smashed = zombie(level, anvil.getX(), anvil.getY(), anvil.getZ());
        smashed.getAttribute(Attributes.ARMOR).setBaseValue(0D);
        boolean hurtResult = anvil.causeFallDamage(5F, 1F, level.damageSources().generic());
        if (hurtResult || Math.abs(smashed.getHealth() - 12F) > 0.01F) {
            h.fail("FallingBlockNtEntity fall damage changed: " + smashed.getHealth()); return;
        }
        smashed.discard();

        /* Legacy NBT keys: Tile/TileID/Data/Time/DropItem/HurtEntities + BlockState/TileEntityData. */
        FallingBlockNtEntity source = new FallingBlockNtEntity(level, anvilPos.getX() + 0.5D,
                anvilPos.getY() + 20D, anvilPos.getZ() + 0.5D, Blocks.OAK_PLANKS, 5);
        source.fallingTicks = 7;
        source.canDrop = false;
        source.setHurtEntities(true);
        CompoundTag tile = new CompoundTag();
        tile.putString("CustomName", "\"Test\"");
        source.tileNBT = tile.copy();
        CompoundTag fbTag = new CompoundTag();
        source.addAdditionalSaveData(fbTag);
        if (!fbTag.contains("Tile") || !fbTag.contains("TileID") || !fbTag.contains("Data") || !fbTag.contains("Time")
                || !fbTag.contains("DropItem") || !fbTag.contains("HurtEntities")
                || !fbTag.contains("FallHurtAmount") || !fbTag.contains("FallHurtMax")
                || !fbTag.contains("BlockState") || !fbTag.contains("TileEntityData")
                || fbTag.getInt("TileID") != BuiltInRegistries.BLOCK.getId(Blocks.OAK_PLANKS)
                || (fbTag.getByte("Data") & 255) != 5 || (fbTag.getByte("Time") & 255) != 7
                || fbTag.getBoolean("DropItem") || !fbTag.getBoolean("HurtEntities")) {
            h.fail("FallingBlockNtEntity legacy NBT keys changed"); return;
        }
        FallingBlockNtEntity restored = new FallingBlockNtEntity(level, anvilPos.getX() + 0.5D,
                anvilPos.getY() + 20D, anvilPos.getZ() + 0.5D, Blocks.STONE, 0);
        restored.readAdditionalSaveData(fbTag);
        if (restored.getBlock() != Blocks.OAK_PLANKS || restored.getMeta() != 5 || restored.fallingTicks != 7
                || restored.canDrop || restored.tileNBT == null
                || !"\"Test\"".equals(restored.tileNBT.getString("CustomName"))) {
            h.fail("FallingBlockNtEntity NBT round trip changed"); return;
        }
        CompoundTag legacyTileId = new CompoundTag();
        legacyTileId.putInt("TileID", BuiltInRegistries.BLOCK.getId(Blocks.STONE));
        FallingBlockNtEntity legacy = new FallingBlockNtEntity(level, anvilPos.getX() + 0.5D,
                anvilPos.getY() + 20D, anvilPos.getZ() + 0.5D, Blocks.SAND, 0);
        legacy.readAdditionalSaveData(legacyTileId);
        if (legacy.getBlock() != Blocks.STONE) {
            h.fail("FallingBlockNtEntity legacy TileID fallback changed"); return;
        }
        h.succeed();
    }

    /* ------------------------------------------------------------------ 11. EMP logic, damage types, tags */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void empLogicAndDamageTypes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = area(h, 8);
        ensureChunks(level, base, 8);
        if (EmpLogicEntity.RADIUS != 100 || EmpLogicEntity.LIFE != 10 * 60 * 20) {
            h.fail("EmpLogicEntity constants changed"); return;
        }
        /* Place a test energy receiver and verify the first tick collects it, later ticks zero it. */
        BlockPos receiverPos = base;
        level.setBlockAndUpdate(receiverPos, EnergyRegistration.POWER_TEST_RECEIVER.get().defaultBlockState());
        PowerTestContent.ReceiverEntity receiver =
                (PowerTestContent.ReceiverEntity) level.getBlockEntity(receiverPos);
        if (receiver == null) { h.fail("Power test receiver was not created"); return; }
        receiver.setPower(5000L);
        EmpLogicEntity emp = new EmpLogicEntity(FxEntityRegistration.EMP_LOGIC.get(), level);
        emp.setPos(receiverPos.getX() + 0.5D, receiverPos.getY() + 0.5D, receiverPos.getZ() + 0.5D);
        emp.tick();
        if (!emp.machines().contains(receiverPos) || receiver.power != 5000L) {
            h.fail("EmpLogic allocation did not collect the machine without shocking: "
                    + emp.machines().size() + " power=" + receiver.power); return;
        }
        emp.tick();
        if (receiver.power != 0L || receiver.getPower() != 0L) {
            h.fail("EmpLogic did not zero the collected machine: " + receiver.power); return;
        }
        receiver.setPower(777L);
        emp.tick();
        if (receiver.power != 0L) { h.fail("EmpLogic did not keep zeroing the machine"); return; }
        emp.discard();

        /* Data damage types: existing cloud/pc/rubble and the new blackhole/building/exhaust. */
        Object[][] types = {
                {FxDamage.BLACKHOLE, "blackhole", true, true},
                {FxDamage.BUILDING, "building", true, true},
                {FxDamage.EXHAUST, "exhaust", true, true},
                {FxDamage.CLOUD, "cloud", true, true},
                {FxDamage.PC, "pc", true, true},
                {FxDamage.RUBBLE, "rubble", false, false}};
        for (Object[] row : types) {
            @SuppressWarnings("unchecked")
            net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> key =
                    (net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType>) row[0];
            var source = FxDamage.source(level, key);
            ResourceLocation keyId = source.typeHolder().unwrapKey().orElseThrow().location();
            if (!keyId.equals(id((String) row[1]))) {
                h.fail("Damage source key changed: " + keyId); return;
            }
            var holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
            if (holder.is(DamageTypeTags.BYPASSES_ARMOR) != (Boolean) row[2]
                    || holder.is(DamageTypeTags.BYPASSES_EFFECTS) != (Boolean) row[3]) {
                h.fail("Damage type tag membership changed for " + row[1]); return;
            }
        }
        /* The three new data files exist on disk with the required fields. */
        for (String name : new String[]{"blackhole", "building", "exhaust"}) {
            String json = readResource("/data/hbm/damage_type/" + name + ".json");
            if (!json.contains("\"message_id\"") || !json.contains("\"exhaustion\"") || !json.contains("\"scaling\"")) {
                h.fail("Damage type json is missing standard fields: " + name); return;
            }
        }
        String armorTag = readResource("/data/minecraft/tags/damage_type/bypasses_armor.json");
        String effectTag = readResource("/data/minecraft/tags/damage_type/bypasses_effects.json");
        if (!armorTag.contains("hbm:blackhole") || !armorTag.contains("hbm:building") || !armorTag.contains("hbm:exhaust")
                || !effectTag.contains("hbm:blackhole") || !effectTag.contains("hbm:building") || !effectTag.contains("hbm:exhaust")) {
            h.fail("New damage types missing from the vanilla bypass tags"); return;
        }
        h.succeed();
    }

    /* ------------------------------------------------------------------ 12. call-site wiring */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void callSiteWiringGeysirSawmillEngine(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = area(h, 9);
        ensureChunks(level, base, 64);

        /* GeysirEntity.chlorine: three EntityOrangeFX puffs at +1.5 with timer*0.3 lift. */
        BlockPos geyserPos = base;
        level.setBlockAndUpdate(geyserPos, Legacy3Registration.GEYSIR_CHLORINE.get().defaultBlockState()
                .setValue(GeysirBlock.ACTIVE, true));
        GeysirEntity geyser = (GeysirEntity) level.getBlockEntity(geyserPos);
        if (geyser == null) { h.fail("Chlorine geysir block entity missing"); return; }
        geyser.setTimerForTest(101);
        geyser.tick();
        List<OrangeFxEntity> puffs = level.getEntitiesOfClass(OrangeFxEntity.class,
                new AABB(geyserPos).inflate(3D, 4D, 3D));
        if (geyser.getTimer() != 100 || puffs.size() != 3) {
            h.fail("Geysir chlorine did not spawn 3 OrangeFx clouds: " + puffs.size()); return;
        }
        for (OrangeFxEntity puff : puffs) {
            if (!isType(puff, "entity_agent_orange") || Math.abs(puff.getDeltaMovement().y - 30D) > 1E-9D
                    || Math.abs(puff.getX() - (geyserPos.getX() + 0.5D)) > 1E-9D
                    || Math.abs(puff.getY() - (geyserPos.getY() + 1.5D)) > 1E-9D
                    || Math.abs(puff.getZ() - (geyserPos.getZ() + 0.5D)) > 1E-9D) {
                h.fail("Geysir OrangeFx plume parameters changed: " + puff.getDeltaMovement()); return;
            }
            puff.discard();
        }

        /* SawmillEntity: 300 overspeed ticks survive, tick 301 breaks the blade and ejects it. */
        BlockPos sawPos = base.offset(12, 0, 0);
        level.setBlockAndUpdate(sawPos, SawmillRegistration.SAWMILL.get().defaultBlockState());
        SawmillEntity sawmill = (SawmillEntity) level.getBlockEntity(sawPos);
        if (sawmill == null || !sawmill.hasBlade) { h.fail("Sawmill block entity missing or bladeless"); return; }
        Direction sawFacing = level.getBlockState(sawPos).getValue(SawmillBlock.FACING);
        /* tryPullHeat decays the supplied heat by 1 per tick, so 400 arrives as 399 (> 300). */
        for (int i = 0; i < 300; i++) {
            sawmill.heat = 400;
            sawmill.tick();
        }
        List<SawbladeEntity> blades = level.getEntitiesOfClass(SawbladeEntity.class,
                new AABB(sawPos).inflate(4D));
        blades.removeIf(Entity::isRemoved);
        if (!sawmill.hasBlade || !blades.isEmpty()) {
            h.fail("Sawmill ejected its blade before tick 301: " + blades.size()); return;
        }
        sawmill.heat = 400;
        sawmill.tick();
        blades = level.getEntitiesOfClass(SawbladeEntity.class, new AABB(sawPos).inflate(4D));
        blades.removeIf(Entity::isRemoved);
        if (sawmill.hasBlade || blades.size() != 1) {
            h.fail("Sawmill did not break/eject its blade at overspeed 301: " + blades.size()); return;
        }
        SawbladeEntity blade = blades.get(0);
        Direction sawRot = sawFacing.getCounterClockWise();
        if (!isType(blade, "entity_stray_saw") || blade.getOrientation() != sawFacing.ordinal()
                || Math.abs(blade.getX() - (sawPos.getX() + 0.5D + sawFacing.getStepX())) > 1E-6D
                || Math.abs(blade.getY() - (sawPos.getY() + 1D)) > 1E-6D
                || Math.abs(blade.getZ() - (sawPos.getZ() + 0.5D + sawFacing.getStepZ())) > 1E-6D
                || Math.abs(blade.getDeltaMovement().x - sawRot.getStepX()) > 1E-6D
                || Math.abs(blade.getDeltaMovement().y - (1D + (399 - 100) * 1.0E-4D)) > 1E-6D
                || Math.abs(blade.getDeltaMovement().z - sawRot.getStepZ()) > 1E-6D) {
            h.fail("Ejected sawblade does not match the original motion/orientation: " + blade.getOrientation()
                    + " " + blade.getDeltaMovement()); return;
        }
        blade.discard();

        /* Stirling engine: 301 overspeed ticks drop a CogEntity with orientation/meta/velocity. */
        wiringStirling(h, level, base.offset(28, 0, 0), "machine_stirling", 4000, 300, 0, 1.01D);
        wiringStirling(h, level, base.offset(44, 0, 0), "machine_stirling_steel", 20000, 1500, 1, 1.05D);
        h.succeed();
    }

    private static void wiringStirling(GameTestHelper h, ServerLevel level, BlockPos enginePos,
            String machineId, int sourceHeat, int maxHeat, int expectedMeta, double expectedLift) {
        Block engineBlock = block(machineId);
        if (engineBlock == Blocks.AIR) { h.fail("Missing engine block " + machineId); return; }
        level.setBlockAndUpdate(enginePos.below(), FireboxRegistration.FIREBOX.get().defaultBlockState());
        level.setBlockAndUpdate(enginePos, engineBlock.defaultBlockState());
        FireboxEntity firebox = (FireboxEntity) level.getBlockEntity(enginePos.below());
        Object engine = level.getBlockEntity(enginePos);
        if (firebox == null || engine == null) {
            h.fail("Stirling/firebox block entity missing for " + machineId); return;
        }
        try {
            Method tick = engine.getClass().getDeclaredMethod("tick");
            tick.setAccessible(true);
            Field hasCog = engine.getClass().getDeclaredField("hasCog");
            hasCog.setAccessible(true);
            for (int i = 0; i < 300; i++) {
                firebox.heatEnergy = sourceHeat;
                tick.invoke(engine);
            }
            List<CogEntity> cogs = level.getEntitiesOfClass(CogEntity.class, new AABB(enginePos).inflate(4D));
            if (!hasCog.getBoolean(engine) || !cogs.isEmpty()) {
                h.fail(machineId + " ejected its cog before tick 301: " + cogs.size()); return;
            }
            firebox.heatEnergy = sourceHeat;
            tick.invoke(engine);
            cogs = level.getEntitiesOfClass(CogEntity.class, new AABB(enginePos).inflate(4D));
            Direction facing = level.getBlockState(enginePos).getValue(BlockStateProperties.HORIZONTAL_FACING);
            Direction turn = facing.getCounterClockWise();
            if (hasCog.getBoolean(engine) || cogs.size() != 1) {
                h.fail(machineId + " did not drop a single cog at overspeed 301: " + cogs.size()); return;
            }
            CogEntity cog = cogs.get(0);
            if (!isType(cog, "entity_stray_cog") || cog.getOrientation() != facing.ordinal()
                    || cog.getMeta() != expectedMeta
                    || Math.abs(cog.getX() - (enginePos.getX() + 0.5D + facing.getStepX())) > 1E-6D
                    || Math.abs(cog.getY() - (enginePos.getY() + 1D)) > 1E-6D
                    || Math.abs(cog.getZ() - (enginePos.getZ() + 0.5D + facing.getStepZ())) > 1E-6D
                    || Math.abs(cog.getDeltaMovement().x - turn.getStepX()) > 1E-6D
                    || Math.abs(cog.getDeltaMovement().y - expectedLift) > 1E-6D
                    || Math.abs(cog.getDeltaMovement().z - turn.getStepZ()) > 1E-6D) {
                h.fail(machineId + " cog does not match the original orientation/meta/motion: meta="
                        + cog.getMeta() + " motion=" + cog.getDeltaMovement()); return;
            }
            cog.discard();
        } catch (ReflectiveOperationException e) {
            h.fail(machineId + " tick reflection failed: " + e);
        }
    }

    /* ------------------------------------------------------------------ 13. FxEvents + satellite call sites */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void singularityEventsAndSatelliteCallSites(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = area(h, 10);
        ensureChunks(level, base, 48);

        /* Grounded singularity items are consumed by FxEvents.processSingularities. */
        Object[][] variants = {
                {"singularity_standard", VortexEntity.class, FxEntityRegistration.VORTEX.get(), 1.5F},
                {"singularity_bhole", BlackHoleEntity.class, FxEntityRegistration.BLACKHOLE.get(), 1.5F},
                {"singularity_spark", RagingVortexEntity.class, FxEntityRegistration.RAGING_VORTEX.get(), 3.5F}};
        for (int i = 0; i < variants.length; i++) {
            String itemId = (String) variants[i][0];
            Item singularity = item(itemId);
            if (!(singularity instanceof SingularityItem)) {
                h.fail("singularity item is missing or wrong class: " + itemId); return;
            }
            double sx = base.getX() + 4D + i * 8D, sy = base.getY() + 2D, sz = base.getZ() + 0.5D;
            ItemEntity stack = new ItemEntity(level, sx, sy, sz, new ItemStack(singularity));
            level.addFreshEntity(stack);
            stack.setOnGround(true);
            int processed = FxEvents.processSingularities(level);
            if (processed < 1 || !stack.isRemoved()) {
                h.fail("processSingularities did not consume " + itemId + ": " + processed); return;
            }
            List<? extends Entity> spawned = level.getEntitiesOfClass((Class<? extends Entity>) variants[i][1],
                    new AABB(sx - 2D, sy - 2D, sz - 2D, sx + 2D, sy + 2D, sz + 2D));
            Entity match = null;
            for (Entity entity : spawned) {
                if (entity.getType() == variants[i][2] && Math.abs(entity.getX() - sx) < 0.01D) match = entity;
            }
            if (match == null || !(match instanceof BlackHoleEntity hole)
                    || Math.abs(hole.getHoleSize() - (Float) variants[i][3]) > EPS) {
                h.fail("processSingularities spawned wrong entity for " + itemId + ": " + spawned.size()); return;
            }
            match.discard();
            clearEntities(level, new AABB(sx - 2D, sy - 2D, sz - 2D, sx + 2D, sy + 2D, sz + 2D), BlackHoleEntity.class);
        }

        /* PROTO: 5F weapon VNT with 250 smooth damage and no block allocator; stone stays. */
        BlockPos protoPos = base.offset(0, 6, 12);
        level.setBlockAndUpdate(protoPos, Blocks.STONE.defaultBlockState());
        Zombie protoTarget = zombie(level, protoPos.getX() + 0.5D, protoPos.getY() + 1D, protoPos.getZ() + 0.5D);
        ItemEntity protoItem = new ItemEntity(level, protoPos.getX() + 0.5D, protoPos.getY() + 1D,
                protoPos.getZ() + 0.5D, new ItemStack(item("singularity_proto")));
        FxEvents.applySingularity(level, protoItem, "singularity_proto");
        if (protoTarget.isAlive() || !level.getBlockState(protoPos).is(Blocks.STONE)) {
            h.fail("PROTO singularity did not deal 250 damage / touched blocks: alive="
                    + protoTarget.isAlive() + " block=" + level.getBlockState(protoPos)); return;
        }
        protoTarget.discard();

        /* SatelliteHorizons: onCoordAction spawns the Tom payload at (x+0.5, 600, z+0.5), once.
           The target chunk (30, 20) is inside the always-loaded spawn region, so the y=600 entity
           section is tracked and visible immediately (distinct from the SatelliteFx test target). */
        SatelliteHorizons horizons = new SatelliteHorizons();
        int targetX = 30, targetZ = 20;
        horizons.onCoordAction(level, null, targetX, 600, targetZ);
        List<TomEntity> tomPayloads = tomsNear(level, targetX + 0.5D, 600D, targetZ + 0.5D);
        if (!horizons.used || tomPayloads.size() != 1
                || Math.abs(tomPayloads.get(0).getX() - (targetX + 0.5D)) > 1E-9D
                || Math.abs(tomPayloads.get(0).getY() - 600D) > 1E-9D
                || Math.abs(tomPayloads.get(0).getZ() - (targetZ + 0.5D)) > 1E-9D) {
            h.fail("Horizons did not spawn the Tom payload at y=600: " + tomPayloads.size()); return;
        }
        tomPayloads.forEach(Entity::discard);
        horizons.onCoordAction(level, null, targetX + 1, 600, targetZ + 1);
        if (!tomsNear(level, targetX + 1.5D, 600D, targetZ + 1.5D).isEmpty()) {
            h.fail("A spent Horizons spawned a second payload"); return;
        }

        /* SatellitePrecisionLaser.deathBlast spawns the OrbitalLaserEntity and strikes immediately. */
        double lx = base.getX() + 40.5D, ly = base.getY() + 30D, lz = base.getZ() + 0.5D;
        SatellitePrecisionLaser laser = new SatellitePrecisionLaser();
        laser.lastShot = level.getGameTime() - 1000L;
        laser.deathBlast(level, lx, ly, lz);
        List<OrbitalLaserEntity> orbital = level.getEntitiesOfClass(OrbitalLaserEntity.class,
                new AABB(lx, ly, lz, lx, ly, lz).inflate(2D));
        if (orbital.size() != 1 || laser.lastShot != level.getGameTime()) {
            h.fail("Precision laser deathBlast did not spawn/record OrbitalLaserEntity: " + orbital.size()); return;
        }
        orbital.forEach(Entity::discard);
        h.succeed();
    }

    /* ------------------------------------------------------------------ 14. registries, blocks, sound catalog */

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void registriesBlocksAndSoundCatalog(GameTestHelper h) {
        /* Blocks/entries touched by the wiring are untouched or exist as expected. */
        for (String id : new String[]{"arc_welder/missile_anti_ballistic", "arc_welder/missile_emp_strong",
                "assembly/ass_stealthmissile", "assembly/ass_shuttlemissile"}) {
            if (h.getLevel().getRecipeManager().byKey(id(id)).isEmpty()) {
                h.fail("Restored recipe failed to load: " + id); return;
            }
        }
        if (!block("taint").equals(Rad2Registration.TAINT.get())
                || !block("pribris_digamma").equals(RbmkStage3Registration.PRIBRIS_DIGAMMA.get())
                || !block("tektite").equals(DecoRegistration.TEKTITE.get())
                || !block("ash_digamma").equals(DecoRegistration.ASH_DIGAMMA.get())
                || !block("fire_digamma").equals(Rad2Registration.FIRE_DIGAMMA.get())) {
            h.fail("Digamma/Tom block mappings changed"); return;
        }
        /* Every sound key triggered by the new effect/wiring code is in the catalog. */
        for (String key : new String[]{"weapon.mukeExplosion", "weapon.robin_explosion", "weapon.dFlash",
                "entity.oldExplosion", "block.warnOverspeed", "alarm.chime", "misc.nullMine"}) {
            if (com.hbm.port.sound.HbmSounds.get(key) == null) {
                h.fail("Sound catalog is missing " + key); return;
            }
        }
        /* Existing ids that must stay untouched: soyuz slice ids and the reused bombs2 wave entity. */
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id("entity_emp_blast"))) {
            h.fail("bombs2 entity_emp_blast disappeared"); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.containsKey(id("entity_soyuz"))
                || BuiltInRegistries.ENTITY_TYPE.containsKey(id("entity_lambda_rocket"))) {
            h.fail("Duplicate soyuz/lambda entity ids were registered"); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.getOptional(id("rocket_soyuz")).isEmpty()
                || BuiltInRegistries.ENTITY_TYPE.getOptional(id("rocket_lambda")).isEmpty()
                || BuiltInRegistries.ENTITY_TYPE.getOptional(id("entity_soyuz_capsule")).isEmpty()) {
            h.fail("Soyuz slice entities used as the soyuz/lambda/capsule boundary disappeared"); return;
        }
        /* No duplicate registration of the existing fleija/solinium/rainbow cloud ids. */
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id("entity_cloud_fleija"))
                || !BuiltInRegistries.ENTITY_TYPE.containsKey(id("entity_cloud_solinium"))
                || !BuiltInRegistries.ENTITY_TYPE.containsKey(id("entity_cloud_rainbow"))) {
            h.fail("Existing nuke cloud ids disappeared"); return;
        }
        /* Materials and components used by pickups exist under their original ids. */
        for (String id : new String[]{"gear_large", "gear_large_steel", "sawblade", "disperser_canister_empty",
                "debris_metal", "debris_element", "debris_shrapnel", "debris_graphite", "debris_concrete",
                "debris_exchanger", "missile_assembly", "thruster_small", "thruster_medium", "emp_bomb",
                "fuel_tank_medium", "ball_tnt", "ball_tatb", "ingot_semtex", "ingot_c4", "canister_full"}) {
            if (item(id) == Items.AIR) { h.fail("Required item missing: " + id); return; }
        }
        /* Block entities for the wired machines exist and the new payload entity types are distinct. */
        if (SawmillRegistration.SAWMILL_ENTITY.get() == null
                || FireboxRegistration.FIREBOX_ENTITY.get() == null
                || Legacy3Registration.GEYSIR_ENTITY.get() == null) {
            h.fail("Wired machine block entity types missing"); return;
        }
        List<EntityType<?>> fx = new ArrayList<>();
        fx.add(FxEntityRegistration.ABM.get());
        fx.add(FxEntityRegistration.TOM.get());
        for (EntityType<?> type : fx) {
            if (BuiltInRegistries.ENTITY_TYPE.getKey(type) == null
                    || !BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(HbmPort.MOD_ID)) {
                h.fail("Fx entity type lost its hbm namespace"); return;
            }
        }
        if (!"entity_missile_anti".equals(BuiltInRegistries.ENTITY_TYPE.getKey(FxEntityRegistration.ABM.get()).getPath())) {
            h.fail("ABM type id changed"); return;
        }
        if (!"impactData".equals(TomSaveData.KEY)) { h.fail("TomSaveData key changed"); return; }
        if (!RbmkStage3Registration.PRIBRIS_DIGAMMA.get().equals(block("pribris_digamma"))) {
            h.fail("pribris_digamma mapping changed"); return;
        }
        h.succeed();
    }
}
