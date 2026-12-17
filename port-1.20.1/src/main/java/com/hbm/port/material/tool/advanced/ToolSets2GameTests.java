package com.hbm.port.material.tool.advanced;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilSmithingHotRecipe;
import com.hbm.port.machine.anvil.AnvilSmithingRecipe;
import com.hbm.port.machine.shredder.ShredderRecipes;
import com.hbm.port.material.tool.ability.AvailableAbilities;
import com.hbm.port.material.tool.ability.IAbilityTool;
import com.hbm.port.material.tool.ability.IBaseAbility;
import com.hbm.port.material.tool.ability.IToolAreaAbility;
import com.hbm.port.material.tool.ability.IToolHarvestAbility;
import com.hbm.port.material.tool.ability.IWeaponAbility;
import com.hbm.port.radiation.EntityRadiation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the tool sets of {@code ModItems} lines 3857-3896 (schrabidium), 4025-4075 (decorated cobalt,
 * starmetal) and 4080 (smashing hammer, dwarven pickaxe): materials, ability lists, recipes and the three new
 * abilities RADIATION, BOBBLE and SHREDDER.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ToolSets2GameTests {
    private static final String[] KINDS = { "sword", "pickaxe", "axe", "shovel", "hoe" };

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name));
    }

    private static boolean has(Item item, IBaseAbility ability, int level) {
        AvailableAbilities available = ((IAbilityTool) item).abilities();
        return available.supportsAbility(ability) && available.maxLevel(ability) == level;
    }

    @GameTest(template = "empty")
    public static void materialsMatchTheOriginal(GameTestHelper helper) {
        Object[][] sets = {
                { "cobalt_decorated", 2500, 15.0F, 75, 3, "ingot_cobalt" },
                { "starmetal", 3000, 20.0F, 100, 3, "ingot_starmetal" },
                { "schrabidium", 10000, 50.0F, 200, 3, "ingot_schrabidium" } };
        for (Object[] set : sets) {
            for (String kind : KINDS) {
                String name = set[0] + "_" + kind;
                Item item = item(name);
                if (!(item instanceof net.minecraft.world.item.TieredItem tiered)) {
                    helper.fail(name + " is not registered as a tool"); return;
                }
                var tier = tiered.getTier();
                if (tier.getUses() != (int) set[1] || tier.getSpeed() != (float) set[2]
                        || tier.getEnchantmentValue() != (int) set[3] || tier.getLevel() != (int) set[4]) {
                    helper.fail(name + " material " + tier.getUses() + "/" + tier.getSpeed() + "/"
                            + tier.getEnchantmentValue() + "/" + tier.getLevel()); return;
                }
                if (!tier.getRepairIngredient().test(new ItemStack(item("" + set[5])))) {
                    helper.fail(name + " is not repaired with " + set[5]); return;
                }
                if (new ItemStack(item).getMaxStackSize() != 1) { helper.fail(name + " stacks"); return; }
            }
        }
        Item dwarven = item("dwarven_pickaxe");
        Item hammer = item("smashing_hammer");
        if (dwarven == null || new ItemStack(dwarven).getMaxDamage() != 250
                || ((net.minecraft.world.item.TieredItem) dwarven).getTier().getLevel() != 2) {
            helper.fail("The dwarven pickaxe is not level 2 with 250 uses"); return;
        }
        if (hammer == null || new ItemStack(hammer).getMaxDamage() != 2500) {
            helper.fail("The smashing hammer does not have 2500 uses"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void abilityListsMatchTheOriginal(GameTestHelper helper) {
        Object[][] rows = {
                { "cobalt_decorated_sword", IWeaponAbility.BOBBLE, 0 },
                { "cobalt_decorated_pickaxe", IToolAreaAbility.RECURSION, 1 },
                { "cobalt_decorated_pickaxe", IToolAreaAbility.HAMMER, 0 },
                { "cobalt_decorated_pickaxe", IToolHarvestAbility.LUCK, 2 },
                { "cobalt_decorated_axe", IWeaponAbility.BEHEADER, 0 },
                { "starmetal_sword", IWeaponAbility.STUN, 1 },
                { "starmetal_sword", IWeaponAbility.BOBBLE, 0 },
                { "starmetal_pickaxe", IToolAreaAbility.RECURSION, 3 },
                { "starmetal_pickaxe", IToolAreaAbility.HAMMER_FLAT, 1 },
                { "starmetal_pickaxe", IToolHarvestAbility.LUCK, 4 },
                { "starmetal_axe", IWeaponAbility.BEHEADER, 0 },
                { "schrabidium_sword", IWeaponAbility.RADIATION, 1 },
                { "schrabidium_sword", IWeaponAbility.VAMPIRE, 0 },
                { "schrabidium_pickaxe", IWeaponAbility.RADIATION, 0 },
                { "schrabidium_pickaxe", IToolAreaAbility.RECURSION, 6 },
                { "schrabidium_pickaxe", IToolHarvestAbility.SMELTER, 0 },
                { "schrabidium_pickaxe", IToolHarvestAbility.SHREDDER, 0 },
                { "schrabidium_axe", IWeaponAbility.BEHEADER, 0 },
                { "dwarven_pickaxe", IToolAreaAbility.HAMMER, 0 },
                { "dwarven_pickaxe", IToolAreaAbility.HAMMER_FLAT, 0 },
                { "smashing_hammer", IToolHarvestAbility.SHREDDER, 0 } };
        for (Object[] row : rows) {
            Item tool = item((String) row[0]);
            if (!(tool instanceof IAbilityTool)) { helper.fail(row[0] + " is not an ability tool"); return; }
            IBaseAbility ability = (IBaseAbility) row[1];
            AvailableAbilities available = ((IAbilityTool) tool).abilities();
            if (!available.supportsAbility(ability) || available.maxLevel(ability) != (int) row[2]) {
                helper.fail(row[0] + " lacks " + ability.getName() + " at level " + row[2] + ", has "
                        + available.get().keySet().stream().map(IBaseAbility::getName).toList() + " max="
                        + (available.supportsAbility(ability) ? available.maxLevel(ability) : -1));
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesAndAnvilUpgradesExist(GameTestHelper helper) {
        var manager = helper.getLevel().getRecipeManager();
        String[] crafted = { "starmetal_sword", "starmetal_pickaxe", "starmetal_axe", "starmetal_shovel",
                "starmetal_hoe", "schrabidium_sword", "schrabidium_pickaxe", "schrabidium_axe",
                "schrabidium_shovel", "schrabidium_hoe", "dwarven_pickaxe", "smashing_hammer", "blades_desh" };
        for (String name : crafted) {
            if (manager.byKey(new ResourceLocation(HbmPort.MOD_ID, name)).isEmpty()) {
                helper.fail("Missing crafting recipe " + name); return;
            }
        }
        int hot = 0;
        for (AnvilSmithingRecipe recipe : AnvilRecipes.getSmithing()) {
            String out = BuiltInRegistries.ITEM.getKey(recipe.getSimpleOutput().getItem()).getPath();
            if (out.startsWith("cobalt_decorated_")) {
                if (!(recipe instanceof AnvilSmithingHotRecipe) || recipe.tier != 3) {
                    helper.fail(out + " is not a hot tier 3 smithing recipe"); return;
                }
                hot++;
            }
        }
        if (hot != 5) { helper.fail("Expected 5 decorated cobalt anvil recipes, got " + hot); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radiationAbilityContaminatesTheVictim(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        Player player = helper.makeMockSurvivalPlayer();
        float before = EntityRadiation.getRadEnv(zombie);
        IWeaponAbility.RADIATION.onHit(1, helper.getLevel(), player, zombie, item("schrabidium_sword"));
        float gained = EntityRadiation.getRadEnv(zombie) - before;
        if (Math.abs(gained - 50F) > 0.01F) { helper.fail("Level 1 radiation added " + gained + ", expected 50"); return; }
        if (IWeaponAbility.RADIATION.levels() != 3) { helper.fail("RADIATION levels"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shredderAbilityDropsTheShredderResult(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, Blocks.COBBLESTONE);
        BlockPos abs = helper.absolutePos(pos);
        ItemStack expected = ShredderRecipes.getShredderResult(helper.getLevel(), new ItemStack(Blocks.COBBLESTONE));
        if (expected == null || expected.isEmpty()) { helper.fail("Cobblestone has no shredder result"); return; }
        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(item("smashing_hammer")));
        IToolHarvestAbility.SHREDDER.onHarvestBlock(0, helper.getLevel(), abs, player,
                helper.getLevel().getBlockState(abs), abs);
        if (!helper.getLevel().getBlockState(abs).isAir()) { helper.fail("The block was not broken"); return; }
        boolean dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new net.minecraft.world.phys.AABB(abs).inflate(2D)).stream()
                .anyMatch(e -> e.getItem().is(expected.getItem()) && e.getItem().getCount() == expected.getCount());
        if (!dropped) { helper.fail("The shredded drop " + expected + " did not appear"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bobbleheadsAndMinerBlocks(GameTestHelper helper) {
        for (String head : IWeaponAbility.BOBBLEHEADS) {
            if (item("bobblehead_" + head) == Items_AIR()) { helper.fail("Missing hbm:bobblehead_" + head); return; }
        }
        if (IWeaponAbility.BOBBLEHEADS.length != 25) { helper.fail("The original has 25 collectible heads"); return; }
        ItemStack dwarven = new ItemStack(item("dwarven_pickaxe"));
        var dirt = Blocks.DIRT.defaultBlockState();
        var stone = Blocks.STONE.defaultBlockState();
        var diamond = Blocks.OBSIDIAN.defaultBlockState();
        var planks = Blocks.OAK_PLANKS.defaultBlockState();
        Item pick = dwarven.getItem();
        if (!pick.isCorrectToolForDrops(dwarven, dirt) || !pick.isCorrectToolForDrops(dwarven, stone)) {
            helper.fail("The miner pickaxe must dig earth and stone"); return;
        }
        if (pick.isCorrectToolForDrops(dwarven, diamond)) { helper.fail("Level 2 must not harvest obsidian"); return; }
        if (pick.getDestroySpeed(dwarven, dirt) < 4F || pick.getDestroySpeed(dwarven, planks) > 1F) {
            helper.fail("The miner speed applies to earth only, got " + pick.getDestroySpeed(dwarven, dirt) + "/"
                    + pick.getDestroySpeed(dwarven, planks)); return;
        }
        helper.succeed();
    }

    private static Item Items_AIR() {
        return net.minecraft.world.item.Items.AIR;
    }
}
