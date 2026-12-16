package com.hbm.port.machine.turret;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.block.bomb.multi.BombMultiRegistration;
import com.hbm.port.block.bomb.multi.ChlorineMistEntity;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.entity.mob.EntityPhosgeneMist;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.machine.satellite.RadarEntity;
import com.hbm.port.machine.satellite.RadarEntry;
import com.hbm.port.machine.satellite.RadarLinkerItem;
import com.hbm.port.machine.satellite.SatelliteRegistration;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.CasingEjector;
import com.hbm.port.weapon.Guns8Registration;
import com.hbm.port.weapon.LingeringFireEntity;
import com.hbm.port.weapon.SpentCasing;
import com.mojang.authlib.GameProfile;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the third turret slice (batch {@code turrets2}): the AI chip item and its
 * recipes, the assembly recipes unblocked by it, the biometry whitelist and RoR/OC controls, the
 * menu/quick-move/update-tag fields, radar designation for Howard, casing ejects, gas-shell mist
 * and pollution calls, phosphorus lingering fire and ignition, cargo shell stick/unload/crafting,
 * artillery chunk loading, battery-slot charging and the documented skipped items/recipes.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Turrets2GameTests {
    private static final BlockPos TURRET = new BlockPos(1, 1, 1);
    private static final BlockPos TARGET = new BlockPos(4, 1, 1);
    private static final double EPS = 1.0E-6D;

    private static ResourceLocation id(String path) {
        return new ResourceLocation("hbm", path);
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.get(id(path));
    }

    private static ItemStack stack(String path) {
        return new ItemStack(item(path));
    }

    private static <T extends TurretEntity> T place(GameTestHelper helper, Block block, Class<T> type) {
        helper.setBlock(TURRET, block);
        BlockEntity entity = helper.getBlockEntity(TURRET);
        return type.isInstance(entity) ? type.cast(entity) : null;
    }

    private static Zombie spawnZombie(GameTestHelper helper, BlockPos relative) {
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        BlockPos pos = helper.absolutePos(relative);
        zombie.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        zombie.setNoAi(true);
        helper.getLevel().addFreshEntity(zombie);
        return zombie;
    }

    private static AbstractContainerMenu dummyMenu() {
        return new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
    }

    private static TransientCraftingContainer shaped(String[] rows, Object... keys) {
        TransientCraftingContainer grid = new TransientCraftingContainer(dummyMenu(), 3, 3);
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                char key = rows[row].charAt(col);
                if (key == ' ') continue;
                ItemStack value = null;
                for (int i = 0; i < keys.length; i += 2) {
                    if ((Character) keys[i] == key) value = (ItemStack) keys[i + 1];
                }
                if (value == null) throw new IllegalStateException("No key " + key);
                grid.setItem(row * 3 + col, value.copy());
            }
        }
        return grid;
    }

    private static void checkShaped(GameTestHelper helper, Level level, String recipeId,
            String resultId, String[] rows, Object... keys) {
        CraftingRecipe recipe = (CraftingRecipe) level.getRecipeManager().byKey(id(recipeId)).orElse(null);
        if (recipe == null) { helper.fail("Missing recipe " + recipeId); return; }
        CraftingRecipe found = level.getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, shaped(rows, keys), level).orElse(null);
        Item expected = item(resultId);
        if (found == null || expected == Items.AIR || !found.getResultItem(level.registryAccess()).is(expected)) {
            helper.fail("Recipe " + recipeId + " does not craft " + resultId); return;
        }
        if (recipe.getResultItem(level.registryAccess()).getCount() != 1) {
            helper.fail("Recipe " + recipeId + " result count is not 1");
        }
    }

    /* ------------------------------------------------------------------ 1. items/assets/recipes */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void chipItemRegistrationAssetsAndRecipes(GameTestHelper helper) throws Exception {
        Level level = helper.getLevel();
        Item chip = TurretRegistration.TURRET_CHIP.get();
        if (!id("turret_chip").equals(ForgeRegistries.ITEMS.getKey(chip))) {
            helper.fail("turret_chip is not registered under its original id"); return;
        }
        if (!(chip instanceof ItemTurretChip) || !(chip instanceof ItemTurretBiometry)) {
            helper.fail("turret_chip must be an ItemTurretChip/ItemTurretBiometry"); return;
        }
        if (!chip.getDescriptionId().equals("item.hbm.turret_chip")) {
            helper.fail("turret_chip description id is " + chip.getDescriptionId()); return;
        }
        if (new ItemStack(chip).getMaxStackSize() != 1) {
            helper.fail("turret_chip must have stack size 1"); return;
        }
        if (!TurretRegistration.creativeItems().contains(chip) || TurretRegistration.creativeItems().size() != 13) {
            helper.fail("turret_chip is missing from the creative items (count "
                    + TurretRegistration.creativeItems().size() + ")"); return;
        }
        for (String skipped : new String[]{"turret_biometry", "turret_control", "turret_heavy_ammo",
                "turret_light_ammo", "turret_rocket_ammo", "turret_cwis_ammo", "turret_flamer_ammo",
                "turret_cheapo_ammo", "turret_spitfire_ammo", "turret_tau_ammo"}) {
            if (ForgeRegistries.ITEMS.containsKey(id(skipped))) {
                helper.fail(skipped + " must stay absent (never registered in the original ModItems)"); return;
            }
        }
        try (InputStream model = Turrets2GameTests.class.getResourceAsStream(
                "/assets/hbm/models/item/turret_chip.json")) {
            if (model == null) { helper.fail("turret_chip item model is missing"); return; }
            String json = new String(model.readAllBytes(), StandardCharsets.UTF_8);
            if (!json.contains("hbm:item/turret_chip")) {
                helper.fail("turret_chip item model does not use the original texture"); return;
            }
        }
        try (InputStream png = Turrets2GameTests.class.getResourceAsStream(
                "/assets/hbm/textures/item/turret_chip.png")) {
            if (png == null) { helper.fail("turret_chip texture is missing"); return; }
            byte[] head = png.readNBytes(8);
            if (head.length < 8 || (head[0] & 0xFF) != 0x89 || head[1] != 'P' || head[2] != 'N'
                    || head[3] != 'G') {
                helper.fail("turret_chip.png is not a PNG file"); return;
            }
        }

        ItemStack wire = stack("wire_fine_gold");
        ItemStack adv = stack("circuit_advanced");
        checkShaped(helper, level, "turret_chip", "turret_chip", new String[]{"WWW", "CPC", "WWW"},
                'W', wire, 'C', adv, 'P', stack("ingot_polymer"));
        checkShaped(helper, level, "turret_chip", "turret_chip", new String[]{"WWW", "CPC", "WWW"},
                'W', wire, 'C', adv, 'P', stack("ingot_bakelite"));
        checkShaped(helper, level, "turret_sentry", "turret_sentry", new String[]{"PPL", " MD", " SC"},
                'P', new ItemStack(HbmPort.PLATE_STEEL.get()), 'L', stack("gunmetal_mechanism"),
                'M', stack("motor"), 'D', stack("crt_display"), 'S', stack("steel_scaffold"),
                'C', stack("circuit_basic"));
        checkShaped(helper, level, "ammo_arty", "ammo_arty", new String[]{"CIC", "CSC", "CCC"},
                'C', stack("cordite"), 'I', new ItemStack(Items.IRON_BLOCK), 'S', stack("shell_copper"));
        checkShaped(helper, level, "ammo_arty_classic", "ammo_arty_classic", new String[]{" D ", "DSD", " D "},
                'D', stack("ball_dynamite"), 'S', stack("ammo_arty"));
        checkShaped(helper, level, "ammo_arty_he", "ammo_arty_he", new String[]{"TTT", "TST", "TTT"},
                'T', stack("ball_tnt"), 'S', stack("ammo_arty"));
        checkShaped(helper, level, "ammo_arty_phosphorus", "ammo_arty_phosphorus", new String[]{"D", "S", "D"},
                'D', stack("ingot_phosphorus"), 'S', stack("ammo_arty"));
        checkShaped(helper, level, "ammo_arty_mini_nuke", "ammo_arty_mini_nuke",
                new String[]{" P ", "NSN", " P "}, 'P', stack("nugget_pu239"),
                'N', stack("neutron_reflector"), 'S', stack("ammo_arty"));
        checkShaped(helper, level, "ammo_arty_cargo", "ammo_arty_cargo", new String[]{" I ", " S ", "CCC"},
                'I', stack("sphere_steel"), 'S', stack("shell_copper"), 'C', stack("cordite"));

        TransientCraftingContainer nukeGrid = new TransientCraftingContainer(dummyMenu(), 3, 3);
        nukeGrid.setItem(0, stack("ammo_arty_he"));
        nukeGrid.setItem(1, stack("boy_bullet"));
        nukeGrid.setItem(2, stack("boy_target"));
        nukeGrid.setItem(3, stack("boy_shielding"));
        nukeGrid.setItem(4, stack("circuit_controller"));
        nukeGrid.setItem(5, stack("ducttape"));
        CraftingRecipe nuke = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, nukeGrid, level).orElse(null);
        if (nuke == null || !nuke.getResultItem(level.registryAccess()).is(Turret2Registration.AMMO_ARTY_NUKE.get())) {
            helper.fail("ammo_arty_nuke shapeless recipe is missing"); return;
        }

        /* CargoShellCraftingHandler custom recipe + Empty/cargo tooltip. */
        ItemStack emptyShell = new ItemStack(Turret2Registration.AMMO_ARTY_CARGO.get());
        List<Component> emptyTip = new ArrayList<>();
        emptyShell.getItem().appendHoverText(emptyShell, level, emptyTip, TooltipFlag.Default.NORMAL);
        if (emptyTip.size() != 1 || !emptyTip.get(0).getString().equals("Empty")) {
            helper.fail("An empty cargo shell tooltip is not 'Empty': " + emptyTip); return;
        }
        CraftingRecipe cargoRecipe = (CraftingRecipe) level.getRecipeManager()
                .byKey(id("cargo_shell")).orElse(null);
        if (cargoRecipe == null) { helper.fail("CargoShellCraftingHandler recipe missing"); return; }
        TransientCraftingContainer cargoGrid = new TransientCraftingContainer(dummyMenu(), 3, 3);
        cargoGrid.setItem(4, emptyShell.copy());
        cargoGrid.setItem(0, new ItemStack(Items.DIAMOND, 5));
        if (!cargoRecipe.matches(cargoGrid, level)) {
            helper.fail("CargoShellCraftingHandler recipe does not match an empty shell and cargo"); return;
        }
        if (level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, cargoGrid, level).isEmpty()) {
            helper.fail("CargoShellCraftingHandler recipe is not found through the recipe manager"); return;
        }
        ItemStack crafted = cargoRecipe.assemble(cargoGrid, level.registryAccess());
        if (!crafted.is(Turret2Registration.AMMO_ARTY_CARGO.get()) || crafted.getCount() != 1
                || crafted.getTag() == null || !crafted.getTag().contains("cargo")) {
            helper.fail("CargoShellCraftingHandler did not write the cargo compound"); return;
        }
        ItemStack loadedCargo = ItemStack.of(crafted.getTag().getCompound("cargo"));
        if (!loadedCargo.is(Items.DIAMOND) || loadedCargo.getCount() != 1) {
            helper.fail("CargoShellCraftingHandler cargo must be a single copy of the input"); return;
        }
        List<Component> loadedTip = new ArrayList<>();
        crafted.getItem().appendHoverText(crafted, level, loadedTip, TooltipFlag.Default.NORMAL);
        if (loadedTip.size() != 1 || loadedTip.get(0).getString().equals("Empty")) {
            helper.fail("A loaded cargo shell tooltip does not show the cargo item"); return;
        }
        TransientCraftingContainer containerGrid = new TransientCraftingContainer(dummyMenu(), 3, 3);
        containerGrid.setItem(4, emptyShell.copy());
        containerGrid.setItem(0, new ItemStack(Items.WATER_BUCKET));
        if (cargoRecipe.matches(containerGrid, level)) {
            helper.fail("CargoShellCraftingHandler accepted an item with a crafting container remainder"); return;
        }
        TransientCraftingContainer twoShells = new TransientCraftingContainer(dummyMenu(), 3, 3);
        twoShells.setItem(0, emptyShell.copy());
        twoShells.setItem(1, emptyShell.copy());
        if (cargoRecipe.matches(twoShells, level)) {
            helper.fail("CargoShellCraftingHandler accepted two cargo shells"); return;
        }
        TransientCraftingContainer taggedShell = new TransientCraftingContainer(dummyMenu(), 3, 3);
        taggedShell.setItem(0, crafted.copy());
        taggedShell.setItem(1, new ItemStack(Items.DIRT));
        if (cargoRecipe.matches(taggedShell, level)) {
            helper.fail("CargoShellCraftingHandler accepted a cargo shell that already has NBT"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 2. assembly recipes */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void assemblyTurretRecipesAndNewCounts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (AssemblyRecipes.all(level).size() != 561) {
            helper.fail("Assembly recipe count is " + AssemblyRecipes.all(level).size() + " instead of 561"); return;
        }
        List<AssemblyRecipe> available = AssemblyRecipes.available(level, AssemblyRecipes.POOL_PLATES);
        if (available.size() != 558) {
            helper.fail("Plate-pool available assembly recipes are " + available.size() + " instead of 558"); return;
        }
        int copperIndex = -1;
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getId().toString().endsWith("assembly/plate_copper")) copperIndex = i;
        }
        if (copperIndex != 480) { helper.fail("plate_copper index is " + copperIndex + " instead of 480"); return; }

        String[] ids = {"turret_chekhov", "turret_friendly", "turret_jeremy", "turret_tauon",
                "turret_richard", "turret_howard", "turret_maxwell", "turret_fritz", "turret_arty",
                "turret_himars"};
        Block[] outputs = {TurretRegistration.TURRET_CHEKHOV.get(), TurretRegistration.TURRET_FRIENDLY.get(),
                TurretRegistration.TURRET_JEREMY.get(), Turret2Registration.TURRET_TAUON.get(),
                TurretRegistration.TURRET_RICHARD.get(), TurretRegistration.TURRET_HOWARD.get(),
                TurretRegistration.TURRET_MAXWELL.get(), Turret2Registration.TURRET_FRITZ.get(),
                Turret2Registration.TURRET_ARTY.get(), Turret2Registration.TURRET_HIMARS.get()};
        int[][] counts = {
                {1, 16, 3, 1, 3, 3, 1, 1},
                {1, 16, 3, 1, 3, 1, 1, 1},
                {1, 16, 2, 1, 1, 3, 3, 1, 1},
                {1, 16, 4, 2, 1, 1, 32, 3, 1},
                {1, 16, 2, 1, 2, 8, 3, 1, 1},
                {1, 24, 2, 2, 3, 10, 3, 1, 1},
                {1, 24, 2, 2, 4, 3, 16, 8, 1},
                {1, 16, 3, 1, 8, 3, 1},
                {1, 64, 64, 5, 3, 12, 16, 1, 1},
                {1, 64, 64, 64, 5, 8, 8, 1, 1}};
        int[] durations = {200, 200, 200, 200, 200, 200, 200, 200, 1200, 1200};
        for (int i = 0; i < ids.length; i++) {
            AssemblyRecipe recipe = (AssemblyRecipe) level.getRecipeManager()
                    .byKey(id("assembly/" + ids[i])).orElse(null);
            if (recipe == null) { helper.fail("Missing assembly recipe " + ids[i]); return; }
            if (recipe.duration() != durations[i] || recipe.power() != 100L
                    || recipe.pool() != null || recipe.group() != null
                    || recipe.inputCount() != counts[i].length) {
                helper.fail(ids[i] + " duration/power/pool/input count is wrong"); return;
            }
            for (int k = 0; k < counts[i].length; k++) {
                if (recipe.count(k) != counts[i][k]) {
                    helper.fail(ids[i] + " input " + k + " count is " + recipe.count(k)
                            + " instead of " + counts[i][k]); return;
                }
            }
            if (!recipe.output().is(outputs[i].asItem()) || recipe.output().getCount() != 1) {
                helper.fail(ids[i] + " output is wrong"); return;
            }
        }

        AssemblyRecipe chekhov = (AssemblyRecipe) level.getRecipeManager()
                .byKey(id("assembly/turret_chekhov")).orElseThrow();
        if (!chekhov.input(0).test(stack("battery_pack_battery_lead"))
                || !chekhov.input(1).test(new ItemStack(HbmPort.INGOT_STEEL.get()))
                || !chekhov.input(4).test(stack("pipes_steel"))
                || !chekhov.input(5).test(stack("gunmetal_mechanism"))
                || !chekhov.input(6).test(stack("crate_iron"))
                || !chekhov.input(7).test(stack("crt_display"))) {
            helper.fail("turret_chekhov inputs do not resolve to the original ingredients"); return;
        }
        AssemblyRecipe maxwell = (AssemblyRecipe) level.getRecipeManager()
                .byKey(id("assembly/turret_maxwell")).orElseThrow();
        if (!maxwell.input(0).test(stack("battery_pack_capacitor_niobium"))
                || !maxwell.input(5).test(stack("saturnite_mechanism"))
                || !maxwell.input(6).test(stack("magnetron"))
                || !maxwell.input(7).test(stack("ingot_tcalloy"))
                || !maxwell.input(7).test(stack("ingot_cdalloy"))
                || !maxwell.input(8).test(stack("crt_display"))) {
            helper.fail("turret_maxwell inputs/ANY-groups are wrong"); return;
        }
        AssemblyRecipe tauon = (AssemblyRecipe) level.getRecipeManager()
                .byKey(id("assembly/turret_tauon")).orElseThrow();
        if (!tauon.input(2).test(stack("ingot_polymer")) || !tauon.input(2).test(stack("ingot_bakelite"))
                || !tauon.input(6).test(stack("ingot_copper"))
                || !tauon.input(7).test(stack("saturnite_mechanism"))
                || !tauon.input(8).test(stack("crt_display"))) {
            helper.fail("turret_tauon inputs/ANY-groups are wrong"); return;
        }
        AssemblyRecipe himars = (AssemblyRecipe) level.getRecipeManager()
                .byKey(id("assembly/turret_himars")).orElseThrow();
        if (!himars.input(0).test(stack("battery_pack_battery_lithium"))
                || !himars.input(3).test(stack("ingot_polymer"))
                || !himars.input(3).test(stack("ingot_bakelite"))
                || !himars.input(6).test(stack("saturnite_mechanism"))
                || !himars.input(7).test(stack("machine_radar"))
                || !himars.input(8).test(stack("crt_display"))) {
            helper.fail("turret_himars inputs are wrong"); return;
        }
        if (level.getRecipeManager().byKey(id("assembly/ammo_himars_standard_tb")).isPresent()
                || level.getRecipeManager().byKey(id("assembly/ammo_himars_single_tb")).isPresent()) {
            helper.fail("The fluid-container TB HIMARS pod assemblies must stay skipped"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 3. chip / whitelist controls */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void chipWhitelistBiometryAndTargetFilter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TurretChekhovEntity turret = place(helper, TurretRegistration.TURRET_CHEKHOV.get(),
                TurretChekhovEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        if (turret.getWhitelist() != null) { helper.fail("Whitelist without a chip must be null"); return; }

        ItemStack chip = new ItemStack(TurretRegistration.TURRET_CHIP.get());
        turret.setItem(TurretEntity.SLOT_CHIP, chip);
        List<String> empty = turret.getWhitelist();
        if (empty == null || !empty.isEmpty()) { helper.fail("Chip with no names must give an empty list"); return; }

        CompoundTag aliceTag = new CompoundTag();
        aliceTag.putString("name", "Alice");
        turret.receiveControl(aliceTag);
        turret.receiveControl(aliceTag);
        if (!turret.getWhitelist().equals(List.of("Alice"))) {
            helper.fail("receiveControl add/duplicate gave " + turret.getWhitelist()); return;
        }
        String[] names = ItemTurretBiometry.getNames(chip);
        if (names == null || names.length != 1 || !"Alice".equals(names[0])
                || !chip.getTag().contains("player_0") || chip.getTag().getInt("playercount") != 1) {
            helper.fail("Chip NBT layout (playercount/player_0) is wrong"); return;
        }
        List<Component> tip = new ArrayList<>();
        chip.getItem().appendHoverText(chip, level, tip, TooltipFlag.Default.NORMAL);
        if (tip.size() != 1 || !tip.get(0).getString().equals("Alice")) {
            helper.fail("Chip tooltip does not list the stored name: " + tip); return;
        }
        CompoundTag delTag = new CompoundTag();
        delTag.putInt("del", 0);
        turret.receiveControl(delTag);
        if (turret.getWhitelist() == null || !turret.getWhitelist().isEmpty()) {
            helper.fail("receiveControl del did not clear the name"); return;
        }

        /* Item right click records the user's display name; chat message is client-only. */
        HbmSounds.startRecording();
        Player clicker = helper.makeMockPlayer();
        clicker.setItemInHand(InteractionHand.MAIN_HAND, chip);
        InteractionResultHolder<ItemStack> used = chip.getItem().use(level, clicker, InteractionHand.MAIN_HAND);
        List<HbmSounds.Played> sounds = HbmSounds.recorded();
        HbmSounds.stopRecording();
        if (used.getObject() != chip || !turret.getWhitelist().contains(clicker.getDisplayName().getString())
                || sounds.stream().noneMatch(played -> played.key().equals("item.techBleep"))) {
            helper.fail("ItemTurretBiometry right click did not add the display name / techBleep"); return;
        }
        int countBefore = turret.getWhitelist().size();
        chip.getItem().use(level, clicker, InteractionHand.MAIN_HAND);
        if (turret.getWhitelist().size() != countBefore) {
            helper.fail("ItemTurretBiometry right click duplicated an existing name"); return;
        }
        while (turret.getWhitelist() != null && !turret.getWhitelist().isEmpty()) turret.removeName(0);

        /* ROR functions now operate on the real chip. */
        turret.runRORFunction("FUN:addwhitelist", new String[]{"Cara"});
        if (!turret.getWhitelist().contains("Cara")) { helper.fail("FUN:addwhitelist did not add Cara"); return; }
        turret.runRORFunction("FUN:removewhitelist", new String[]{"Cara"});
        if (turret.getWhitelist().contains("Cara")) { helper.fail("FUN:removewhitelist did not remove Cara"); return; }

        /* OC peripheral surface. */
        if (!"ntm_turret".equals(turret.componentName()) || turret.methods().length != 12
                || !turret.methods()[0].equals("setActive") || !turret.methods()[11].equals("getPos")) {
            helper.fail("Turret OC component/methods changed"); return;
        }
        try {
            Object[] whitelisted = turret.invoke("getWhitelisted", new ComputerPeripheral.Arguments());
            Object[] added = turret.invoke("addWhitelist", new ComputerPeripheral.Arguments("Dana"));
            Object[] dup = turret.invoke("addWhitelist", new ComputerPeripheral.Arguments("Dana"));
            Object[] removed = turret.invoke("removeWhitelist", new ComputerPeripheral.Arguments("Dana"));
            Object[] absent = turret.invoke("removeWhitelist", new ComputerPeripheral.Arguments("Dana"));
            Object[] targeting = turret.invoke("getTargeting", new ComputerPeripheral.Arguments());
            turret.invoke("setTargeting", new ComputerPeripheral.Arguments(true, true, false, false));
            Object[] after = turret.invoke("getTargeting", new ComputerPeripheral.Arguments());
            Object[] pos = turret.invoke("getPos", new ComputerPeripheral.Arguments());
            Object listedNames = whitelisted.length == 1 ? whitelisted[0] : new String[]{"unexpected"};
            if (!(listedNames == null || listedNames instanceof String[] namesNow
                    && namesNow.length == 0)
                    || !Boolean.TRUE.equals(added[0]) || !Boolean.FALSE.equals(dup[0])
                    || !Boolean.TRUE.equals(removed[0]) || !Boolean.FALSE.equals(absent[0])
                    || targeting.length != 4 || after.length != 4 || !Boolean.TRUE.equals(after[0])
                    || !Boolean.TRUE.equals(after[1]) || !Boolean.FALSE.equals(after[2])
                    || pos.length != 3 || !pos[0].equals(turret.getBlockPos().getX())) {
                helper.fail("Turret OC callbacks returned unexpected values"); return;
            }
            turret.invoke("setTargeting", new ComputerPeripheral.Arguments(false, false, true, true));
            turret.invoke("setActive", new ComputerPeripheral.Arguments(true));
            Object[] active = turret.invoke("isActive", new ComputerPeripheral.Arguments());
            if (!Boolean.TRUE.equals(active[0]) || !turret.isOn) {
                helper.fail("Turret OC setActive/isActive is wrong"); return;
            }
            turret.isOn = false;
        } catch (Exception exception) {
            helper.fail("Turret OC invoke threw " + exception); return;
        }

        /* Whitelist excludes matching players and custom-named living entities. */
        turret.targetPlayers = true;
        turret.targetMobs = true;
        turret.targetAnimals = true;
        Player player = helper.makeMockPlayer();
        String playerName = player.getDisplayName().getString();
        if (turret.getWhitelist().contains(playerName)) {
            helper.fail("Test player unexpectedly already whitelisted"); return;
        }
        if (!turret.entityAcceptableTarget(player)) { helper.fail("Player accepted flag failed"); return; }
        turret.addName(playerName);
        if (turret.entityAcceptableTarget(player)) { helper.fail("Whitelisted player was still targeted"); return; }
        turret.removeName(0);
        FakePlayer fake = new FakePlayer(level, new GameProfile(
                UUID.fromString("00000000-0000-0000-0000-000000000002"), "FakeWhitelisted"));
        if (turret.entityAcceptableTarget(fake)) { helper.fail("Turret accepted a fake player"); return; }
        Zombie zombie = spawnZombie(helper, TARGET);
        turret.addName("Alice");
        zombie.setCustomName(Component.literal("Alice"));
        if (turret.entityAcceptableTarget(zombie)) {
            helper.fail("Whitelisted custom-named living entity was still targeted"); return;
        }
        zombie.setCustomName(Component.literal("Bob"));
        if (!turret.entityAcceptableTarget(zombie)) {
            helper.fail("Renamed living entity was not targetable again"); return;
        }
        zombie.discard();
        while (turret.getWhitelist() != null && !turret.getWhitelist().isEmpty()) turret.removeName(0);

        /* Removing the chip restores the null whitelist and RoR functions become no-ops. */
        turret.setItem(TurretEntity.SLOT_CHIP, ItemStack.EMPTY);
        if (turret.getWhitelist() != null) { helper.fail("Removing the chip did not clear the whitelist"); return; }
        turret.runRORFunction("FUN:addwhitelist", new String[]{"Nobody"});
        if (turret.getWhitelist() != null) { helper.fail("Whitelist without chip appeared after RoR"); return; }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 4. menu / quick move / sync */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void chipMenuButtonsQuickMoveAndSyncRoundTrip(GameTestHelper helper) {
        TurretChekhovEntity turret = place(helper, TurretRegistration.TURRET_CHEKHOV.get(),
                TurretChekhovEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        ItemStack chip = new ItemStack(TurretRegistration.TURRET_CHIP.get());
        ItemTurretBiometry.addName(chip, "Alice");
        turret.setItem(TurretEntity.SLOT_CHIP, chip);
        turret.stattrak = 7;
        Player player = helper.makeMockPlayer();
        TurretMenu menu = TurretMenu.server(0, player.getInventory(), turret);
        if (menu.pos() == null || !menu.pos().equals(turret.getBlockPos())
                || menu.whitelist() == null || !menu.whitelist().contains("Alice")
                || menu.stattrak() != 7) {
            helper.fail("Menu position/whitelist/stattrak sync is wrong"); return;
        }
        if (TurretMenu.DATA_COUNT != 14 || turret.containerData().getCount() != 14
                || turret.containerData().get(13) != 7) {
            helper.fail("ContainerData does not carry stattrak at index 13"); return;
        }
        if (!menu.clickMenuButton(player, TurretMenu.BUTTON_POWER) || !turret.isOn || !menu.isOn()
                || !menu.clickMenuButton(player, TurretMenu.BUTTON_PLAYERS) || !turret.targetPlayers
                || !menu.clickMenuButton(player, TurretMenu.BUTTON_ANIMALS) || !turret.targetAnimals
                || !menu.clickMenuButton(player, TurretMenu.BUTTON_MOBS) || turret.targetMobs
                || !menu.clickMenuButton(player, TurretMenu.BUTTON_MACHINES) || turret.targetMachines) {
            helper.fail("Menu button toggles did not match the original four flags + power"); return;
        }
        menu.clickMenuButton(player, TurretMenu.BUTTON_POWER);
        turret.targetMobs = true;
        turret.targetMachines = true;

        /* Shift-click: chip goes to slot 0, anything else goes to 1..10. */
        turret.setItem(TurretEntity.SLOT_CHIP, ItemStack.EMPTY);
        player.getInventory().setItem(0, new ItemStack(TurretRegistration.TURRET_CHIP.get()));
        if (!menu.quickMoveStack(player, 38).is(TurretRegistration.TURRET_CHIP.get())
                || !turret.getItem(TurretEntity.SLOT_CHIP).is(TurretRegistration.TURRET_CHIP.get())
                || !player.getInventory().getItem(0).isEmpty()) {
            helper.fail("Shift-clicking the chip did not move it to slot 0"); return;
        }
        player.getInventory().setItem(0, new ItemStack(Items.DIRT));
        ItemStack movedDirt = menu.quickMoveStack(player, 38);
        if (movedDirt.isEmpty() || !turret.getItem(TurretEntity.SLOT_AMMO_FIRST).is(Items.DIRT)
                || !turret.getItem(TurretEntity.SLOT_CHIP).is(TurretRegistration.TURRET_CHIP.get())
                || !player.getInventory().getItem(0).isEmpty()) {
            helper.fail("Shift-clicking a non-chip item must go to slot 1..10, not overwrite the chip"); return;
        }

        /* Update-tag round trip carries the chip names (the original client TE read the same NBT). */
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST, ItemStack.EMPTY);
        ItemStack namedChip = new ItemStack(TurretRegistration.TURRET_CHIP.get());
        ItemTurretBiometry.addName(namedChip, "Alice");
        ItemTurretBiometry.addName(namedChip, "Bob");
        turret.setItem(TurretEntity.SLOT_CHIP, namedChip);
        CompoundTag tag = turret.getUpdateTag();
        TurretChekhovEntity copy = (TurretChekhovEntity) TurretRegistration.TURRET_CHEKHOV_ENTITY.get()
                .create(turret.getBlockPos(), turret.getBlockState());
        if (copy == null) { helper.fail("Could not create a turret copy"); return; }
        copy.load(tag);
        if (copy.getWhitelist() == null || !copy.getWhitelist().contains("Alice")
                || !copy.getWhitelist().contains("Bob") || copy.stattrak != 7
                || !copy.getItem(TurretEntity.SLOT_CHIP).is(TurretRegistration.TURRET_CHIP.get())) {
            helper.fail("Whitelist/stattrak/chip did not survive the update-tag round trip"); return;
        }
        FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        new TurretNetwork.Control(turret.getBlockPos(), "Cara", -1).encode(buffer);
        TurretNetwork.Control decodedAdd = new TurretNetwork.Control(buffer);
        new TurretNetwork.Control(turret.getBlockPos(), "", 2).encode(buffer);
        TurretNetwork.Control decodedDel = new TurretNetwork.Control(buffer);
        if (!decodedAdd.pos().equals(turret.getBlockPos()) || !decodedAdd.name().equals("Cara")
                || decodedAdd.del() != -1 || decodedDel.del() != 2) {
            helper.fail("TurretNetwork control packet did not round-trip name/del"); return;
        }
        CompoundTag addTag = new CompoundTag();
        addTag.putString("name", "Cara");
        turret.receiveControl(addTag);
        if (!turret.getWhitelist().contains("Cara")) { helper.fail("Menu control add failed"); return; }
        CompoundTag deleteTag = new CompoundTag();
        deleteTag.putInt("del", turret.getWhitelist().indexOf("Cara"));
        turret.receiveControl(deleteTag);
        if (turret.getWhitelist().contains("Cara")) { helper.fail("Menu control delete failed"); return; }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 5. radar designation */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void radarDesignatesHowardAndLinkerTargetsReceivers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TurretHowardEntity howard = place(helper, TurretRegistration.TURRET_HOWARD.get(),
                TurretHowardEntity.class);
        if (howard == null) { helper.fail("Missing Howard"); return; }
        howard.isOn = true;
        howard.power = 50_000L;
        Zombie zombie = spawnZombie(helper, TARGET);

        if (!howard.sendCommandEntity(zombie) || howard.target != zombie || !howard.radarDesignatedTarget) {
            helper.fail("Howard sendCommandEntity did not accept the radar-designated entity"); return;
        }
        if (howard.sendCommandEntity(zombie)) {
            helper.fail("Howard sendCommandEntity accepted a second target while one is held"); return;
        }
        howard.target = null;
        howard.radarDesignatedTarget = false;

        /* Radar slots 0..7 accept linker items (slot 0 also a battery); linked Howard receives the entry. */
        BlockPos hpos = helper.absolutePos(TURRET);
        BlockPos radarPos = helper.absolutePos(new BlockPos(3, 2, 3));
        RadarEntity radar = new RadarEntity(radarPos, SatelliteRegistration.MACHINE_RADAR.get().defaultBlockState());
        radar.setLevel(level);
        ItemStack linker = new ItemStack(SatelliteRegistration.RADAR_LINKER.get());
        linker.getOrCreateTag().putInt("posX", hpos.getX());
        linker.getOrCreateTag().putInt("posY", hpos.getY());
        linker.getOrCreateTag().putInt("posZ", hpos.getZ());
        if (!radar.canPlaceItem(0, linker) || !radar.canPlaceItem(5, linker)
                || !radar.canPlaceItem(0, new ItemStack(BatteryRegistration.BATTERY_POTATO.get()))
                || radar.canPlaceItem(5, new ItemStack(BatteryRegistration.BATTERY_POTATO.get()))) {
            helper.fail("Radar linker slots do not accept radar_linker (slots 0..7) / battery slot 0"); return;
        }
        radar.setItem(5, linker);
        radar.entries.add(new RadarEntry("radar.target.tier0", 0, hpos.getX(), hpos.getY(),
                hpos.getZ(), 0, zombie.getId(), true));
        radar.commandLinkedTurrets();
        if (howard.target != zombie || !howard.radarDesignatedTarget) {
            helper.fail("Radar slot radar_linker did not designate Howard's target"); return;
        }

        /* Radar linker item saves a turret receiver's core position and rejects plain blocks. */
        howard.target = null;
        howard.radarDesignatedTarget = false;
        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SatelliteRegistration.RADAR_LINKER.get()));
        ItemStack held = player.getMainHandItem();
        InteractionResult result = held.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(hpos), Direction.UP, hpos, false)));
        if (!result.consumesAction() || !hpos.equals(RadarLinkerItem.getPosition(held))) {
            helper.fail("Radar linker did not link to Howard's block entity"); return;
        }
        ItemStack plainLinker = new ItemStack(SatelliteRegistration.RADAR_LINKER.get());
        BlockPos airPos = hpos.offset(2, 3, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, plainLinker);
        InteractionResult plain = plainLinker.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(airPos), Direction.UP, airPos, false)));
        if (plain.consumesAction() || RadarLinkerItem.getPosition(plainLinker) != null) {
            helper.fail("Radar linker linked to a plain block position"); return;
        }
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void artilleryRadarCommandsEnqueueTargets(GameTestHelper helper) {
        TurretArtyEntity arty = place(helper, Turret2Registration.TURRET_ARTY.get(), TurretArtyEntity.class);
        if (arty == null) { helper.fail("Missing artillery"); return; }
        Zombie zombie = spawnZombie(helper, TARGET);
        if (!arty.sendCommandEntity(zombie) || arty.targetQueue.size() != 1) {
            helper.fail("Artillery sendCommandEntity did not enqueue the entity position"); return;
        }
        Vec3 first = arty.targetQueue.get(0);
        if (Math.abs(first.x - zombie.getX()) > EPS || Math.abs(first.y - zombie.getY()) > EPS
                || Math.abs(first.z - zombie.getZ()) > EPS) {
            helper.fail("Artillery entity command queued the wrong position " + first); return;
        }
        if (!arty.sendCommandPosition(5, 10, 6) || arty.targetQueue.size() != 2
                || Math.abs(arty.targetQueue.get(1).x - 5.5D) > EPS
                || Math.abs(arty.targetQueue.get(1).y - 10D) > EPS
                || Math.abs(arty.targetQueue.get(1).z - 6.5D) > EPS) {
            helper.fail("Artillery position command did not enqueue the block centre at y"); return;
        }
        if (!"ntm_artillery".equals(arty.componentName()) || arty.methods().length != 14
                || !arty.methods()[11].equals("getCurrentTarget")) {
            helper.fail("Artillery OC component/method list changed"); return;
        }
        try {
            Object[] current = arty.invoke("getCurrentTarget", new ComputerPeripheral.Arguments());
            BlockPos bp = arty.getBlockPos();
            Object[] dist = arty.invoke("getTargetDistance", new ComputerPeripheral.Arguments(
                    (double) bp.getX() + 3D, (double) bp.getY() + 4D, (double) bp.getZ()));
            Object[] add = arty.invoke("addCoords", new ComputerPeripheral.Arguments(5.0D, 10.0D, 6.0D));
            Object[] tooFar = arty.invoke("addCoords", new ComputerPeripheral.Arguments(5000.0D, 10.0D, 6.0D));
            if (current.length != 3 || Math.abs((double) current[0] - zombie.getX()) > EPS
                    || Math.abs((double) dist[0] - 5D) > EPS || !Boolean.TRUE.equals(add[0])
                    || !Boolean.FALSE.equals(tooFar[0]) || arty.mode != TurretArtilleryEntity.MODE_MANUAL) {
                helper.fail("Artillery OC target callbacks returned wrong values"); return;
            }
        } catch (Exception exception) {
            helper.fail("Artillery OC invoke threw " + exception); return;
        }
        TurretHowardEntity howard = (TurretHowardEntity) TurretRegistration.TURRET_HOWARD_ENTITY.get()
                .create(arty.getBlockPos(), TurretRegistration.TURRET_HOWARD.get().defaultBlockState());
        if (howard == null) { helper.fail("Could not create Howard instance"); return; }
        howard.rotationYaw = 0D;
        if (howard.sendCommandPosition(10, 5, 0)) {
            helper.fail("Howard accepted a position command while off"); return;
        }
        howard.isOn = true;
        if (!howard.sendCommandPosition(10, 5, 0) || howard.rotationYaw == 0D) {
            helper.fail("Howard position command did not turn the turret"); return;
        }
        zombie.discard();
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 6. casing ejects */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void casingEjectsFollowOriginalPayloadsAndTiming(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TurretChekhovEntity chekhov = place(helper, TurretRegistration.TURRET_CHEKHOV.get(),
                TurretChekhovEntity.class);
        if (chekhov == null) { helper.fail("Missing Chekhov"); return; }
        checkVec(helper, "Chekhov ejector motion", -0.8D, 0.8D, 0D, chekhov.getEjector().getMotion());
        if (Math.abs(chekhov.getEjector().getYawFactor() - 0.1F) > EPS
                || Math.abs(chekhov.getEjector().getPitchFactor() - 0.1F) > EPS
                || CasingEjector.fromId(chekhov.getEjector().getId()) != chekhov.getEjector()) {
            helper.fail("Chekhov ejector id/angle range is wrong"); return;
        }
        chekhov.rotationYaw = 1.25D;
        chekhov.rotationPitch = -0.5D;
        chekhov.cachedCasingConfig = TurretAmmo.BMG50_SP.casing;
        if (chekhov.cachedCasingConfig == null) { helper.fail("BMG50 casing config is missing"); return; }
        Vec3 expectedSpawn = chekhov.getCasingSpawnPos();
        TurretCasings.startRecording();
        chekhov.spawnCasing();
        List<TurretCasings.Spawn> recorded = new ArrayList<>(TurretCasings.recorded());
        TurretCasings.stopRecording();
        if (recorded.size() != 1 || recorded.get(0).kind() != TurretCasings.KIND_CASING
                || !recorded.get(0).name().equals("bmg50") || chekhov.cachedCasingConfig != null
                || Math.abs(recorded.get(0).x() - expectedSpawn.x) > EPS
                || Math.abs(recorded.get(0).y() - expectedSpawn.y) > EPS
                || Math.abs(recorded.get(0).z() - expectedSpawn.z) > EPS
                || recorded.get(0).ejectorId() != chekhov.getEjector().getId()
                || Math.abs(recorded.get(0).yaw() - 1.25F) > EPS
                || Math.abs(recorded.get(0).pitch() - 0.5F) > EPS || recorded.get(0).crouched()) {
            helper.fail("Base spawnCasing payload does not match the original"); return;
        }

        TurretFriendlyEntity friendly = new TurretFriendlyEntity(chekhov.getBlockPos(), chekhov.getBlockState());
        checkVec(helper, "Friendly ejector motion", -0.3D, 0.6D, 0D, friendly.getEjector().getMotion());
        if (Math.abs(friendly.getEjector().getYawFactor() - 0.02F) > EPS
                || Math.abs(friendly.getEjector().getPitchFactor() - 0.05F) > EPS) {
            helper.fail("Friendly ejector angle range is wrong"); return;
        }

        /* SentryDamaged: the cosmetic half spawns the casing and does not fire. */
        TurretSentryDamagedEntity damaged = place(helper, Turret2Registration.TURRET_SENTRY_DAMAGED.get(),
                TurretSentryDamagedEntity.class);
        if (damaged == null) { helper.fail("Missing damaged sentry"); return; }
        damaged.timer = 9;
        damaged.shotSide = false;
        damaged.cachedCasingConfig = null;
        TurretCasings.startRecording();
        damaged.updateFiringTick();
        List<TurretCasings.Spawn> damagedCasings = new ArrayList<>(TurretCasings.recorded());
        TurretCasings.stopRecording();
        if (damagedCasings.size() != 1 || !damagedCasings.get(0).name().equals("p9fmj")
                || !level.getEntitiesOfClass(BulletMK4Entity.class,
                        new AABB(damaged.getBlockPos()).inflate(8D)).isEmpty()) {
            helper.fail("Damaged sentry cosmetic half must eject one casing and no bullet"); return;
        }
        checkVec(helper, "Sentry ejector motion", 0.2D, 0.2D, 0D, damaged.getEjector().getMotion());
        if (Math.abs(damaged.getEjector().getYawFactor() - 0.01F) > EPS
                || Math.abs(damaged.getEjector().getPitchFactor() - 0.01F) > EPS) {
            helper.fail("Sentry ejector angle range is wrong"); return;
        }

        /* Howard: two DGK casings every firing tick while loaded; loaded decrements every second tick. */
        TurretHowardEntity howard = place(helper, TurretRegistration.TURRET_HOWARD.get(),
                TurretHowardEntity.class);
        if (howard == null) { helper.fail("Missing Howard"); return; }
        howard.loaded = 100;
        howard.tPos = howard.getTurretPos();
        howard.timer = 0;
        checkVec(helper, "Howard ejector motion", 0.4D, 0D, 0D, howard.getEjector().getMotion());
        if (Math.abs(howard.getEjector().getYawFactor() - 0.02F) > EPS
                || Math.abs(howard.getEjector().getPitchFactor() - 0.03F) > EPS) {
            helper.fail("Howard ejector angle range is wrong"); return;
        }
        TurretCasings.startRecording();
        howard.updateFiringTick();
        List<TurretCasings.Spawn> howardCasings = new ArrayList<>(TurretCasings.recorded());
        TurretCasings.stopRecording();
        if (howardCasings.size() != 2 || howard.loaded != 100
                || !howardCasings.get(0).name().equals("DGK")
                || !howardCasings.get(1).name().equals("DGK")
                || howardCasings.get(0).ejectorId() != howard.getEjector().getId()) {
            helper.fail("Howard must eject two DGK casings per firing tick without consuming on odd ticks"); return;
        }
        howard.timer = 1;
        TurretCasings.startRecording();
        howard.updateFiringTick();
        List<TurretCasings.Spawn> howardCasings2 = new ArrayList<>(TurretCasings.recorded());
        TurretCasings.stopRecording();
        if (howardCasings2.size() != 2 || howard.loaded != 99) {
            helper.fail("Howard even firing tick did not decrement the burst: casings="
                    + howardCasings2.size() + " loaded=" + howard.loaded); return;
        }

        /* Jeremy: 22 tick casingDelay, then CasingCreator.composeEffect payload. */
        TurretJeremyEntity jeremy = place(helper, TurretRegistration.TURRET_JEREMY.get(),
                TurretJeremyEntity.class);
        if (jeremy == null) { helper.fail("Missing Jeremy"); return; }
        jeremy.setItem(TurretEntity.SLOT_AMMO_FIRST, new ItemStack(Guns8Registration.AMMO_SHELL.get(), 2));
        jeremy.timer = 39;
        TurretCasings.startRecording();
        jeremy.updateFiringTick();
        if (jeremy.casingDelay != 22 || jeremy.cachedCasingConfig == null
                || !TurretCasings.recorded().isEmpty()) {
            TurretCasings.stopRecording();
            helper.fail("Jeremy did not arm the 22 tick casing delay"); return;
        }
        for (int i = 0; i < 22; i++) jeremy.tick();
        if (jeremy.casingDelay != 0 || !TurretCasings.recorded().isEmpty()) {
            TurretCasings.stopRecording();
            helper.fail("Jeremy casing fired before the 22 tick delay"); return;
        }
        jeremy.tick();
        List<TurretCasings.Spawn> jeremyCasings = new ArrayList<>(TurretCasings.recorded());
        TurretCasings.stopRecording();
        if (jeremyCasings.size() != 1 || jeremyCasings.get(0).kind() != TurretCasings.KIND_COMPOSE
                || !jeremyCasings.get(0).name().equals("240standard")
                || Math.abs(jeremyCasings.get(0).frontMotion() + 0.2D) > EPS
                || Math.abs(jeremyCasings.get(0).heightMotion() + 0.2D) > EPS
                || Math.abs(jeremyCasings.get(0).sideMotion()) > EPS
                || Math.abs(jeremyCasings.get(0).motionVariance() - 0.01D) > EPS
                || Math.abs(jeremyCasings.get(0).multPitch() + 5F) > EPS
                || Math.abs(jeremyCasings.get(0).multYaw()) > EPS
                || !jeremyCasings.get(0).smoking() || jeremyCasings.get(0).smokeLife() != 100
                || Math.abs(jeremyCasings.get(0).smokeLift() - 0.5D) > EPS
                || jeremyCasings.get(0).nodeLife() != 20 || jeremy.cachedCasingConfig != null) {
            helper.fail("Jeremy composeEffect casing payload is wrong"); return;
        }

        /* Arty: spawnShell arms casingDelay 7; the tail emits composeEffect after the delay. */
        TurretArtyEntity arty = place(helper, Turret2Registration.TURRET_ARTY.get(), TurretArtyEntity.class);
        if (arty == null) { helper.fail("Missing artillery"); return; }
        arty.mode = TurretArtilleryEntity.MODE_ARTILLERY;
        arty.rotationYaw = 0.5D;
        arty.rotationPitch = 0.1D;
        arty.cachedCasingConfig = Turret2Ammo.SHELLS[Turret2Ammo.SHELL_NORMAL].casing;
        ArtilleryShellEntity projectile = arty.spawnShell(new ItemStack(Turret2Registration.AMMO_ARTY.get()));
        if (projectile == null || projectile.getTypeId() != Turret2Ammo.SHELL_NORMAL
                || arty.casingDelay != 7 || !arty.didJustShoot || !projectile.getWhistle()) {
            helper.fail("Artillery spawnShell did not set the shell type/casingDelay 7/whistle"); return;
        }
        projectile.discard();
        TurretCasings.startRecording();
        for (int i = 0; i < 7; i++) arty.tick();
        if (!TurretCasings.recorded().isEmpty()) {
            TurretCasings.stopRecording();
            helper.fail("Artillery casing fired before the 7 tick delay"); return;
        }
        arty.tick();
        List<TurretCasings.Spawn> artyCasings = new ArrayList<>(TurretCasings.recorded());
        TurretCasings.stopRecording();
        if (artyCasings.size() != 1 || artyCasings.get(0).kind() != TurretCasings.KIND_COMPOSE
                || !artyCasings.get(0).name().equals("ammo_arty")
                || Math.abs(artyCasings.get(0).frontMotion() + 0.6D) > EPS
                || Math.abs(artyCasings.get(0).heightMotion() - 0.3D) > EPS
                || Math.abs(artyCasings.get(0).sideMotion()) > EPS
                || Math.abs(artyCasings.get(0).motionVariance() - 0.01D) > EPS
                || Math.abs(artyCasings.get(0).multPitch()) > 10F
                || Math.abs(artyCasings.get(0).multYaw()) > EPS
                || !artyCasings.get(0).smoking() || artyCasings.get(0).smokeLife() != 200
                || Math.abs(artyCasings.get(0).smokeLift() - 1D) > EPS
                || artyCasings.get(0).nodeLife() != 20 || arty.cachedCasingConfig != null
                || Math.abs(artyCasings.get(0).yaw() - (float) Math.toDegrees(0.5D)) > 1.0E-3F
                || Math.abs(artyCasings.get(0).pitch() + (float) Math.toDegrees(0.1D)) > 1.0E-3F) {
            helper.fail("Artillery composeEffect casing payload is wrong"); return;
        }

        /* Casing data table checks. */
        if (TurretAmmo.CASING_DGK.getType() != SpentCasing.CasingType.STRAIGHT
                || TurretAmmo.CASING_DGK.getMaxAge() != 60
                || TurretAmmo.CASING_DGK.getColors()[0] != SpentCasing.COLOR_CASE_BRASS
                || SpentCasing.fromName("DGK") != TurretAmmo.CASING_DGK
                || Turret2Ammo.SHELLS[Turret2Ammo.SHELL_PHOSPHORUS].casing.getColors()[0]
                        != SpentCasing.COLOR_CASE_16INCH_PHOS
                || Turret2Ammo.SHELLS[Turret2Ammo.SHELL_NUKE].casing.getColors()[0]
                        != SpentCasing.COLOR_CASE_16INCH_NUKE
                || Turret2Ammo.SHELLS[Turret2Ammo.SHELL_NORMAL].casing.getColors()[0]
                        != SpentCasing.COLOR_CASE_16INCH
                || !Turret2Ammo.SHELLS[Turret2Ammo.SHELL_NORMAL].casing.getName().equals("ammo_arty")) {
            helper.fail("Casing table values changed"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 7. gas shell mists */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void gasShellsSpawnOriginalMistsAndPollution(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(TURRET);
        double hitX = base.getX() + 0.5D;
        double hitY = base.getY() + 8.0D;
        double hitZ = base.getZ() + 0.5D;
        Vec3 dir = new Vec3(0.6D, 0.8D, 0D);
        BlockPos pollutionPos = new BlockPos(70_000, 80, 70_000);
        // Pre-load nearby chunks so Gaussian-offset clouds always spawn into loaded chunks.
        int chunkX = Math.floorDiv((int) Math.floor(hitX), 16);
        int chunkZ = Math.floorDiv((int) Math.floor(hitZ), 16);
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) level.getChunk(chunkX + dx, chunkZ + dz);
        }
        // Wide search: random Gaussian cloud offsets must all be counted and stale mists cleared.
        AABB search = new AABB(hitX - 10_000D, hitY - 10_000D, hitZ - 10_000D, hitX + 10_000D, hitY + 10_000D, hitZ + 10_000D);
        float mult = HbmConfig.enablePollution() ? (float) HbmConfig.pollutionMult() : 0F;

        for (ChlorineMistEntity old : level.getEntitiesOfClass(ChlorineMistEntity.class, search)) old.discard();
        for (EntityPhosgeneMist old : level.getEntitiesOfClass(EntityPhosgeneMist.class, search)) old.discard();
        for (MustardGasMistEntity old : level.getEntitiesOfClass(MustardGasMistEntity.class, search)) old.discard();

        /* Chlorine: one 15 x 7.5 cloud at (hit-vec, y-3, z), HEAVYMETAL 5. */
        float hmBefore = PollutionHandler.getPollution(level, pollutionPos.getX(), pollutionPos.getY(),
                pollutionPos.getZ(), PollutionType.HEAVYMETAL);
        Turret2Impacts.gasShell(level, hitX, hitY, hitZ, dir, Turret2Ammo.Impact.CHLORINE, pollutionPos);
        List<ChlorineMistEntity> chlorine = level.getEntitiesOfClass(ChlorineMistEntity.class, search);
        float hmAfter = PollutionHandler.getPollution(level, pollutionPos.getX(), pollutionPos.getY(),
                pollutionPos.getZ(), PollutionType.HEAVYMETAL);
        if (chlorine.size() != 1) { helper.fail("Chlorine shell spawned " + chlorine.size() + " mists"); return; }
        ChlorineMistEntity c = chlorine.get(0);
        if (Math.abs(c.getWidth() - 15F) > EPS || Math.abs(c.getHeight() - 7.5F) > EPS
                || c.getDuration() != 150
                || Math.abs(c.getX() - (hitX - 0.6D)) > EPS
                || Math.abs(c.getY() - (hitY - 0.8D - 3D)) > EPS
                || Math.abs(c.getZ() - hitZ) > EPS) {
            helper.fail("Chlorine mist position/area/duration is wrong: " + c.getX() + ","
                    + c.getY() + "," + c.getZ() + " " + c.getWidth() + "x" + c.getHeight()); return;
        }
        if (Math.abs((hmAfter - hmBefore) - 5F * mult) > 0.01F) {
            helper.fail("Chlorine pollution delta is " + (hmAfter - hmBefore)); return;
        }
        c.discard();

        /* Phosgene: three 15 x 10 clouds, first exact at y-5, HEAVYMETAL 10 + POISON 15. */
        float poBefore = PollutionHandler.getPollution(level, pollutionPos.getX(), pollutionPos.getY(),
                pollutionPos.getZ(), PollutionType.POISON);
        float hmBefore2 = PollutionHandler.getPollution(level, pollutionPos.getX(), pollutionPos.getY(),
                pollutionPos.getZ(), PollutionType.HEAVYMETAL);
        Turret2Impacts.gasShell(level, hitX, hitY, hitZ, dir, Turret2Ammo.Impact.PHOSGENE, pollutionPos);
        List<EntityPhosgeneMist> phosgene = level.getEntitiesOfClass(EntityPhosgeneMist.class, search);
        float poAfter = PollutionHandler.getPollution(level, pollutionPos.getX(), pollutionPos.getY(),
                pollutionPos.getZ(), PollutionType.POISON);
        float hmAfter2 = PollutionHandler.getPollution(level, pollutionPos.getX(), pollutionPos.getY(),
                pollutionPos.getZ(), PollutionType.HEAVYMETAL);
        if (phosgene.size() != 3) { helper.fail("Phosgene shell spawned " + phosgene.size() + " mists"); return; }
        boolean exactPhosgene = false;
        for (EntityPhosgeneMist m : phosgene) {
            if (m.getDuration() != 150
                    || Math.abs(m.getDimensions(m.getPose()).width - 15F) > EPS
                    || Math.abs(m.getDimensions(m.getPose()).height - 10F) > EPS) {
                helper.fail("Phosgene mist area/duration is wrong"); return;
            }
            if (Math.abs(m.getX() - (hitX - 0.6D)) < EPS && Math.abs(m.getY() - (hitY - 0.8D - 5D)) < EPS
                    && Math.abs(m.getZ() - hitZ) < EPS) exactPhosgene = true;
            m.discard();
        }
        if (!exactPhosgene) { helper.fail("Phosgene first mist is not at the exact original position"); return; }
        if (Math.abs((poAfter - poBefore) - 15F * mult) > 0.01F
                || Math.abs((hmAfter2 - hmBefore2) - 10F * mult) > 0.01F) {
            helper.fail("Phosgene pollution deltas are wrong"); return;
        }

        /* Mustard: five 20 x 10 clouds, first exact at y-5, HEAVYMETAL 15 + POISON 30. */
        float poBefore2 = PollutionHandler.getPollution(level, pollutionPos.getX(), pollutionPos.getY(),
                pollutionPos.getZ(), PollutionType.POISON);
        float hmBefore3 = PollutionHandler.getPollution(level, pollutionPos.getX(), pollutionPos.getY(),
                pollutionPos.getZ(), PollutionType.HEAVYMETAL);
        Turret2Impacts.gasShell(level, hitX, hitY, hitZ, dir, Turret2Ammo.Impact.MUSTARD, pollutionPos);
        List<MustardGasMistEntity> mustard = level.getEntitiesOfClass(MustardGasMistEntity.class, search);
        if (mustard.size() != 5) { helper.fail("Mustard shell spawned " + mustard.size() + " mists"); return; }
        boolean exactMustard = false;
        for (MustardGasMistEntity m : mustard) {
            if (m.getDuration() != 150 || Math.abs(m.getWidth() - 20F) > EPS
                    || Math.abs(m.getHeight() - 10F) > EPS) {
                helper.fail("Mustard mist area/duration is wrong"); return;
            }
            if (Math.abs(m.getX() - (hitX - 0.6D)) < EPS && Math.abs(m.getY() - (hitY - 0.8D - 5D)) < EPS
                    && Math.abs(m.getZ() - hitZ) < EPS) exactMustard = true;
            m.discard();
        }
        if (!exactMustard) { helper.fail("Mustard first mist is not at the exact original position"); return; }
        float poAfter2 = PollutionHandler.getPollution(level, pollutionPos.getX(), pollutionPos.getY(),
                pollutionPos.getZ(), PollutionType.POISON);
        float hmAfter3 = PollutionHandler.getPollution(level, pollutionPos.getX(), pollutionPos.getY(),
                pollutionPos.getZ(), PollutionType.HEAVYMETAL);
        if (Math.abs((poAfter2 - poBefore2) - 30F * mult) > 0.01F
                || Math.abs((hmAfter3 - hmBefore3) - 15F * mult) > 0.01F) {
            helper.fail("Mustard pollution deltas are wrong"); return;
        }

        /* Mustard cloud toxin effects (wither/confusion) on a cow inside the scanned quadrant. */
        MustardGasMistEntity probe = new MustardGasMistEntity(Turret2Registration.MUSTARD_MIST.get(), level);
        probe.setArea(5F, 5F);
        probe.setDuration(100);
        double px = hitX + 20D;
        double py = base.getY() + 4D;
        double pz = hitZ + 20D;
        probe.setPos(px, py, pz);
        Cow cow = EntityType.COW.create(level);
        cow.setPos(px - 1D, py + 0.1D, pz - 1D);
        cow.setNoAi(true);
        level.addFreshEntity(cow);
        probe.tick();
        if (!cow.hasEffect(MobEffects.WITHER) || !cow.hasEffect(MobEffects.CONFUSION)) {
            helper.fail("Mustard mist did not apply wither/confusion"); return;
        }
        cow.discard();
        probe.discard();

        /* Shell impact path: a chlorine shell falling onto stone spawns the cloud at the hit. */
        BlockPos stoneRel = new BlockPos(2, 1, 2);
        helper.setBlock(stoneRel, Blocks.STONE);
        BlockPos stone = helper.absolutePos(stoneRel);
        ArtilleryShellEntity shell = new ArtilleryShellEntity(level).setType(Turret2Ammo.SHELL_CHLORINE);
        shell.setPos(stone.getX() + 0.5D, stone.getY() + 2.1D, stone.getZ() + 0.5D);
        shell.setDeltaMovement(0D, -1D, 0D);
        level.addFreshEntity(shell);
        for (int i = 0; i < 10 && !shell.isRemoved(); i++) shell.tick();
        List<ChlorineMistEntity> shellMists = level.getEntitiesOfClass(ChlorineMistEntity.class,
                new AABB(base).inflate(32D));
        if (!shell.isRemoved() || shellMists.size() != 1) {
            helper.fail("Chlorine shell impact did not spawn one mist (found " + shellMists.size() + ")"); return;
        }
        shellMists.forEach(ChlorineMistEntity::discard);
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 8. phosphorus / fire */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void phosphorusImpactLingersIgnitesAndBurns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(TURRET);
        double hitX = base.getX() + 0.5D;
        double hitY = base.getY() + 1D;
        double hitZ = base.getZ() + 0.5D;
        // Wide search: random Gaussian cloud offsets must all be counted and stale mists cleared.
        AABB search = new AABB(hitX - 10_000D, hitY - 10_000D, hitZ - 10_000D, hitX + 10_000D, hitY + 10_000D, hitZ + 10_000D);
        for (LingeringFireEntity old : level.getEntitiesOfClass(LingeringFireEntity.class, search)) {
            if (Math.hypot(old.getX() - hitX, old.getZ() - hitZ) < 8D) old.discard();
        }

        Cow cow = EntityType.COW.create(level);
        cow.setPos(hitX + 1D, hitY, hitZ + 1D);
        cow.setNoAi(true);
        level.addFreshEntity(cow);
        /* Explosion centre 100 blocks away so the blast does not interfere with the fire probe. */
        Turret2Impacts.phosphorus(level, hitX + 100D, hitY, hitZ, hitX, hitY, hitZ, 0.01F, 0.01F,
                3, 4D, null);
        List<LingeringFireEntity> fires = level.getEntitiesOfClass(LingeringFireEntity.class, search);
        LingeringFireEntity fire = fires.stream().filter(f -> Math.abs(f.getX() - hitX) < EPS
                && Math.abs(f.getY() - hitY) < EPS && Math.abs(f.getZ() - hitZ) < EPS).findFirst().orElse(null);
        if (fire == null || fire.getFireType() != LingeringFireEntity.TYPE_PHOSPHORUS
                || Math.abs(fire.getWidth() - 6F) > EPS || Math.abs(fire.getHeight() - 2F) > EPS
                || fire.getDuration() != 600) {
            helper.fail("Phosphorus lingering fire payload is wrong"); return;
        }
        fire.discard();
        if (cow.getRemainingFireTicks() <= 0 && !cow.isOnFire()) {
            helper.fail("Phosphorus fire radius did not ignite the cow"); return;
        }
        cow.discard();

        /* ExplosionChaos.igniteAllBlocks exact loop: fire above a non-air block when above is air. */
        BlockPos stoneRel = new BlockPos(2, 1, 2);
        helper.setBlock(stoneRel, Blocks.STONE);
        helper.setBlock(stoneRel.above(), Blocks.AIR);
        BlockPos stone = helper.absolutePos(stoneRel);
        Turret2Impacts.igniteAllBlocks(level, stone.getX(), stone.getY(), stone.getZ(), 3);
        if (!level.getBlockState(stone.above()).is(Blocks.FIRE)) {
            helper.fail("igniteAllBlocks did not set fire above the stone block"); return;
        }
        helper.setBlock(stoneRel.above(), Blocks.STONE);
        Turret2Impacts.igniteAllBlocks(level, stone.getX(), stone.getY(), stone.getZ(), 3);
        if (!level.getBlockState(stone.above()).is(Blocks.STONE)) {
            helper.fail("igniteAllBlocks replaced a non-air block above"); return;
        }
        helper.setBlock(stoneRel.above(), Blocks.AIR);
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 9. cargo shell */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void cargoShellSticksUnloadsAndDespawns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos stoneRel = new BlockPos(2, 1, 2);
        helper.setBlock(stoneRel, Blocks.STONE);
        BlockPos stone = helper.absolutePos(stoneRel);
        double x = stone.getX() + 0.5D;
        double y = stone.getY() + 1.25D;
        double z = stone.getZ() + 0.5D;

        ArtilleryShellEntity cargo = new ArtilleryShellEntity(level).setType(Turret2Ammo.SHELL_CARGO);
        cargo.setCargo(new ItemStack(Items.DIAMOND, 3));
        cargo.setPos(x, y, z);
        cargo.setDeltaMovement(0D, -1D, 0D);
        level.addFreshEntity(cargo);
        cargo.tick();
        if (!cargo.isInGround() || cargo.isRemoved() || cargo.getStuckBlockX() != stone.getX()
                || cargo.getStuckBlockY() != stone.getY() || cargo.getStuckBlockZ() != stone.getZ()
                || cargo.getStuckSide() != Direction.UP.get3DDataValue()
                || cargo.getDeltaMovement().lengthSqr() != 0D
                || !cargo.getCargo().is(Items.DIAMOND) || cargo.getCargo().getCount() != 3) {
            helper.fail("Cargo shell did not stick to the block with its cargo intact"); return;
        }
        if (cargo.getTicksInAir() != 1 || cargo.getTicksInGround() != 0) {
            helper.fail("Cargo shell stuck tick counters are wrong"); return;
        }

        CompoundTag saved = cargo.saveWithoutId(new CompoundTag());
        if (!saved.contains("xTile") || !saved.contains("yTile") || !saved.contains("zTile")
                || !saved.contains("inTile") || !saved.contains("shake") || !saved.contains("inGround")
                || saved.getByte("inGround") != 1 || !saved.contains("ticksInGround")
                || !saved.contains("ticksInAir") || !saved.contains("cargo")) {
            helper.fail("Cargo shell NBT lacks an original EntityThrowableNT key"); return;
        }
        ArtilleryShellEntity copy = Turret2Registration.ARTILLERY_SHELL.get().create(level);
        if (copy == null) { helper.fail("Could not create a shell copy"); return; }
        copy.load(saved);
        if (!copy.isInGround() || copy.getStuckBlockX() != stone.getX()
                || copy.getStuckBlockY() != stone.getY() || copy.getStuckBlockZ() != stone.getZ()
                || copy.getTypeId() != Turret2Ammo.SHELL_CARGO || !copy.getCargo().is(Items.DIAMOND)
                || copy.getCargo().getCount() != 3) {
            helper.fail("Cargo shell stuck/cargo NBT did not round-trip"); return;
        }

        for (int i = 0; i < 1200; i++) cargo.tick();
        if (cargo.isRemoved() || !cargo.isInGround()) {
            helper.fail("A loaded cargo shell must never ground-despawn"); return;
        }
        Player player = helper.makeMockPlayer();
        int diamondsBefore = player.getInventory().countItem(Items.DIAMOND);
        InteractionResult unload = cargo.interact(player, InteractionHand.MAIN_HAND);
        if (!unload.consumesAction() || !cargo.isRemoved()
                || player.getInventory().countItem(Items.DIAMOND) != diamondsBefore + 3) {
            helper.fail("Right-clicking a cargo shell did not unload the cargo and remove the shell"); return;
        }

        /* Empty cargo shell despawns at exactly 1200 ground ticks. */
        ArtilleryShellEntity empty = new ArtilleryShellEntity(level).setType(Turret2Ammo.SHELL_CARGO);
        empty.setPos(x, y, z);
        empty.setDeltaMovement(0D, -1D, 0D);
        level.addFreshEntity(empty);
        empty.tick();
        if (!empty.isInGround() || empty.isRemoved()) { helper.fail("Empty cargo shell did not stick"); return; }
        for (int i = 0; i < 1199; i++) empty.tick();
        if (empty.isRemoved() || empty.getTicksInGround() != 1199) {
            helper.fail("Empty cargo shell despawned early or lost its ground tick count: "
                    + empty.getTicksInGround()); return;
        }
        empty.tick();
        if (!empty.isRemoved()) { helper.fail("Empty cargo shell did not despawn at 1200 ground ticks"); return; }

        /* Breaking the supporting block unsticks and resets the counters. */
        ArtilleryShellEntity restuck = new ArtilleryShellEntity(level).setType(Turret2Ammo.SHELL_CARGO);
        restuck.setCargo(new ItemStack(Items.GOLD_INGOT, 1));
        restuck.setPos(x, y, z);
        restuck.setDeltaMovement(0D, -1D, 0D);
        level.addFreshEntity(restuck);
        restuck.tick();
        if (!restuck.isInGround()) { helper.fail("Third cargo shell did not stick"); return; }
        helper.setBlock(stoneRel, Blocks.AIR);
        restuck.tick();
        if (restuck.isInGround() || restuck.getTicksInGround() != 0 || restuck.getTicksInAir() != 0) {
            helper.fail("Broken support block did not unstick/reset the cargo shell"); return;
        }
        restuck.discard();
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 10. chunk loading */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void artilleryAndRocketLoadTheirChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(TURRET);
        int sx = base.getX();
        int sy = base.getY() + 12;
        int sz = base.getZ();
        ArtilleryShellEntity shell = new ArtilleryShellEntity(level).setType(Turret2Ammo.SHELL_NORMAL);
        shell.setPos(sx + 0.5D, sy, sz + 0.5D);
        level.addFreshEntity(shell);
        int cx = (int) Math.floor((sx + 0.5D) / 16D);
        int cz = (int) Math.floor((sz + 0.5D) / 16D);
        long key = ChunkPos.asLong(cx, cz);
        shell.tick();
        if (!level.getForcedChunks().contains(key)) {
            helper.fail("Artillery shell did not force its current chunk"); return;
        }
        shell.setPos(sx + 48.5D, sy, sz + 0.5D);
        int nx = (int) Math.floor((sx + 48.5D) / 16D);
        long newKey = ChunkPos.asLong(nx, cz);
        shell.tick();
        if (!level.getForcedChunks().contains(newKey)) {
            helper.fail("Artillery shell did not move its forced chunk while flying"); return;
        }
        if (level.getForcedChunks().contains(key)) {
            helper.fail("Artillery shell did not release its previous forced chunk"); return;
        }
        shell.discard();
        if (level.getForcedChunks().contains(newKey)) {
            helper.fail("Removing the artillery shell did not release its forced chunk"); return;
        }

        ArtilleryRocketEntity rocket = new ArtilleryRocketEntity(level);
        int rx = sx + 16;
        int rcx = (int) Math.floor(rx / 16D);
        long rocketKey = ChunkPos.asLong(rcx, cz);
        rocket.setPos(rx, sy, sz);
        rocket.loadNeighboringChunks(rcx, cz);
        if (!level.getForcedChunks().contains(rocketKey)) {
            helper.fail("Artillery rocket did not force its chunk"); return;
        }
        rocket.clearChunkLoader();
        if (level.getForcedChunks().contains(rocketKey)) {
            helper.fail("Artillery rocket clearChunkLoader did not release the chunk"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 11. battery charging */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void batterySlotChargesAllTurretFamilies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TurretChekhovEntity chekhov = place(helper, TurretRegistration.TURRET_CHEKHOV.get(),
                TurretChekhovEntity.class);
        if (chekhov == null) { helper.fail("Missing Chekhov"); return; }
        chekhov.isOn = false;
        chekhov.power = 0L;
        ItemStack battery = new ItemStack(BatteryRegistration.BATTERY_POTATO.get());
        chekhov.setItem(TurretEntity.SLOT_BATTERY, battery);
        TurretEntity.serverTick(level, chekhov.getBlockPos(), chekhov.getBlockState(), chekhov);
        if (chekhov.power != 100L || ((IBatteryItem) battery.getItem()).getCharge(battery) != 900L) {
            helper.fail("Chekhov battery slot did not discharge 100 HE into the buffer: power="
                    + chekhov.power); return;
        }
        /* The charge step runs after the firing-pass drain: 100 - 100 + 100 = 100. */
        chekhov.isOn = true;
        chekhov.power = 100L;
        ItemStack battery2 = new ItemStack(BatteryRegistration.BATTERY_POTATO.get());
        chekhov.setItem(TurretEntity.SLOT_BATTERY, battery2);
        TurretEntity.serverTick(level, chekhov.getBlockPos(), chekhov.getBlockState(), chekhov);
        if (chekhov.power != 100L || ((IBatteryItem) battery2.getItem()).getCharge(battery2) != 900L) {
            helper.fail("Chekhov charge order after firing pass is wrong: power=" + chekhov.power); return;
        }

        TurretArtyEntity arty = place(helper, Turret2Registration.TURRET_ARTY.get(), TurretArtyEntity.class);
        if (arty == null) { helper.fail("Missing artillery"); return; }
        arty.isOn = false;
        arty.power = 0L;
        ItemStack artyBattery = new ItemStack(BatteryRegistration.BATTERY_POTATO.get());
        arty.setItem(TurretEntity.SLOT_BATTERY, artyBattery);
        arty.tick();
        if (arty.power != 100L || ((IBatteryItem) artyBattery.getItem()).getCharge(artyBattery) != 900L) {
            helper.fail("Artillery battery slot did not charge: " + arty.power); return;
        }

        TurretHimarsEntity himars = place(helper, Turret2Registration.TURRET_HIMARS.get(), TurretHimarsEntity.class);
        if (himars == null) { helper.fail("Missing HIMARS"); return; }
        himars.isOn = false;
        himars.power = 0L;
        ItemStack himarsBattery = new ItemStack(BatteryRegistration.BATTERY_POTATO.get());
        himars.setItem(TurretEntity.SLOT_BATTERY, himarsBattery);
        himars.tick();
        if (himars.power != 100L || ((IBatteryItem) himarsBattery.getItem()).getCharge(himarsBattery) != 900L) {
            helper.fail("HIMARS battery slot did not charge: " + himars.power); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ 12. documented absences */

    @GameTest(template = "blast_layout", batch = "turrets2")
    public static void skippedAbsencesRemainAbsent(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (TurretRegistration.TURRET_CHIP.get() == null) { helper.fail("turret_chip missing"); return; }
        for (String absent : new String[]{"turret_biometry", "turret_control"}) {
            if (ForgeRegistries.ITEMS.containsKey(id(absent))) {
                helper.fail(absent + " must remain absent (commented out in the original ModItems)"); return;
            }
        }
        for (String skippedAssembly : new String[]{"ammo_himars_standard_tb", "ammo_himars_single_tb"}) {
            if (level.getRecipeManager().byKey(id("assembly/" + skippedAssembly)).isPresent()) {
                helper.fail("Skipped assembly " + skippedAssembly + " unexpectedly exists"); return;
            }
        }
        if (level.getRecipeManager().byKey(id("battery_potatos")).isEmpty()) {
            helper.fail("battery_potatos recipe must be present after armorfood1 (output item ported)"); return;
        }
        helper.succeed();
    }

    private static void checkVec(GameTestHelper helper, String name, double x, double y, double z, Vec3 vec) {
        if (Math.abs(vec.x - x) > EPS || Math.abs(vec.y - y) > EPS || Math.abs(vec.z - z) > EPS) {
            helper.fail(name + " is " + vec + " instead of (" + x + ", " + y + ", " + z + ")");
        }
    }
}
