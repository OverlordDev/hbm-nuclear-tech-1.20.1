package com.hbm.port.weapon.grenade;

import com.hbm.port.HbmPort;
import com.hbm.port.weapon.LingeringFireEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the universal grenade system: items, NBT, entity physics, fillings and recipes. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class GrenadeGameTests {
    private static final float EPSILON = 1.0E-4F;

    private record Case(String name, String[] pattern, Map<Character, ItemStack> keys, String result, int count) { }

    @GameTest(template = "empty")
    public static void grenadeItemsRegistered(GameTestHelper helper) {
        for (GrenadeShell shell : GrenadeShell.values()) {
            Item item = GrenadeRegistration.shellItem(shell);
            if (!check(helper, shell.id(), item, shell.stackLimit())) return;
            if (!(item instanceof ItemGrenadeShell component) || component.shell() != shell) {
                helper.fail("Shell item lost its subtype: " + shell.id()); return;
            }
            double expectedBounce = shell == GrenadeShell.FRAG || shell == GrenadeShell.TECH ? 0.5D : 0.25D;
            if (shell.bounce() != expectedBounce) {
                helper.fail("Shell bounce changed: " + shell.id()); return;
            }
        }
        for (GrenadeFilling filling : GrenadeFilling.values()) {
            Item item = GrenadeRegistration.fillingItem(filling);
            if (!check(helper, filling.id(), item, 64)) return;
            if (!(item instanceof ItemGrenadeFilling component) || component.filling() != filling) {
                helper.fail("Filling item lost its subtype: " + filling.id()); return;
            }
        }
        for (GrenadeFuze fuze : GrenadeFuze.values()) {
            Item item = GrenadeRegistration.fuzeItem(fuze);
            if (!check(helper, fuze.id(), item, 64)) return;
            if (!(item instanceof ItemGrenadeFuze component) || component.fuze() != fuze) {
                helper.fail("Fuze item lost its subtype: " + fuze.id()); return;
            }
        }
        for (GrenadeExtra extra : GrenadeExtra.values()) {
            Item item = GrenadeRegistration.extraItem(extra);
            if (!check(helper, extra.id(), item, 64)) return;
            if (!(item instanceof ItemGrenadeExtra component) || component.extra() != extra) {
                helper.fail("Extra item lost its subtype: " + extra.id()); return;
            }
        }

        if (BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "grenade_universal"))
                != GrenadeRegistration.GRENADE_UNIVERSAL.get()) {
            helper.fail("grenade_universal is not registered under its original id"); return;
        }
        if (new ItemStack(GrenadeRegistration.GRENADE_UNIVERSAL.get()).getMaxStackSize() != 4) {
            helper.fail("A default (FRAG) grenade must stack to the shell's limit of 4"); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(HbmPort.MOD_ID, "entity_grenade_universal"))
                != GrenadeRegistration.GRENADE_ENTITY.get()) {
            helper.fail("The thrown grenade entity type is not registered"); return;
        }
        if (GrenadeRegistration.GRENADE_ENTITY.get().getDimensions().width != 0.25F
                || GrenadeRegistration.GRENADE_ENTITY.get().getDimensions().height != 0.25F) {
            helper.fail("The thrown grenade lost its original 0.25 hitbox"); return;
        }
        if (EntityGrenadeUniversal.GRAVITY != 0.03D || EntityGrenadeUniversal.AIR_DRAG != 0.99D
                || EntityGrenadeUniversal.WATER_DRAG != 0.8D
                || EntityGrenadeUniversal.SELF_HIT_DELAY != 5) {
            helper.fail("Grenade flight constants changed"); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(HbmPort.MOD_ID, "grenade_pellet"))
                != GrenadeRegistration.GRENADE_PELLET.get()) {
            helper.fail("The submunition entity type is not registered"); return;
        }
        if (GrenadeRegistration.componentItems().size() != 26) {
            helper.fail("Expected 4 shells + 13 fillings + 5 fuzes + 4 extras, got "
                    + GrenadeRegistration.componentItems().size()); return;
        }
        if (GrenadeRegistration.universalVariants().size() != 475) {
            helper.fail("The creative assembly matrix must contain the original 475 combinations, got "
                    + GrenadeRegistration.universalVariants().size()); return;
        }
        helper.succeed();
    }

    private static boolean check(GameTestHelper helper, String id, Item item, int stackSize) {
        if (BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, id)) != item) {
            helper.fail("Item is not registered under " + id);
            return false;
        }
        if (!item.getDescriptionId().equals("item.hbm." + id)) {
            helper.fail("Item translation key changed: " + item.getDescriptionId());
            return false;
        }
        if (new ItemStack(item).getMaxStackSize() != stackSize) {
            helper.fail(id + " must stack to " + stackSize);
            return false;
        }
        return true;
    }

    @GameTest(template = "empty")
    public static void assemblyNbtMatchesOriginal(GameTestHelper helper) {
        ItemStack stack = ItemGrenadeUniversal.make(GrenadeShell.TECH, GrenadeFilling.LASER,
                GrenadeFuze.AIRBURST, GrenadeExtra.TRIPLEX, 2);
        CompoundTag tag = stack.getTag();
        if (tag == null || tag.getInt("shell") != 2 || tag.getInt("filling") != 8
                || tag.getInt("fuze") != 4 || tag.getInt("extra") != 3 || stack.getCount() != 2) {
            helper.fail("Assembly NBT does not use the original keys/ordinals"); return;
        }
        if (ItemGrenadeUniversal.getShell(stack) != GrenadeShell.TECH
                || ItemGrenadeUniversal.getFilling(stack) != GrenadeFilling.LASER
                || ItemGrenadeUniversal.getFuze(stack) != GrenadeFuze.AIRBURST
                || ItemGrenadeUniversal.getExtra(stack) != GrenadeExtra.TRIPLEX) {
            helper.fail("Assembly NBT does not read back"); return;
        }
        ItemStack roundTrip = ItemStack.of(stack.save(new CompoundTag()));
        if (!ItemStack.isSameItemSameTags(stack, roundTrip)) {
            helper.fail("Assembly NBT did not survive an item round-trip"); return;
        }
        ItemStack bare = new ItemStack(GrenadeRegistration.GRENADE_UNIVERSAL.get());
        if (ItemGrenadeUniversal.getShell(bare) != GrenadeShell.FRAG
                || ItemGrenadeUniversal.getFilling(bare) != GrenadeFilling.HE
                || ItemGrenadeUniversal.getFuze(bare) != GrenadeFuze.S3
                || ItemGrenadeUniversal.getExtra(bare) != null) {
            helper.fail("Missing NBT must fall back to FRAG/HE/S3/no extra"); return;
        }
        if (ItemGrenadeUniversal.getShell(stack).stackLimit() != 2
                || stack.getMaxStackSize() != 2) {
            helper.fail("TECH shell limit is not the original 2"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void componentRecipesExact(GameTestHelper helper) {
        for (Case testCase : componentCases()) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id(testCase.name())).orElse(null);
            if (!(recipe instanceof CraftingRecipe crafting)) {
                helper.fail("Missing grenade component recipe " + testCase.name()); return;
            }
            TransientCraftingContainer grid = grid(testCase);
            if (!crafting.matches(grid, helper.getLevel())) {
                helper.fail("Recipe does not match its original pattern: " + testCase.name()); return;
            }
            ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
            Item expected = BuiltInRegistries.ITEM.get(id(testCase.result()));
            if (result.getItem() != expected || result.getCount() != testCase.count()) {
                helper.fail(testCase.name() + " assembled " + result + " instead of " + testCase.count()
                        + "x " + testCase.result()); return;
            }
            var selected = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid,
                    helper.getLevel());
            if (selected.isEmpty() || selected.get().getResultItem(helper.getLevel().registryAccess())
                    .getItem() != expected) {
                helper.fail("Recipe manager does not select " + testCase.name()); return;
            }
        }
        helper.succeed();
    }

    private static List<Case> componentCases() {
        List<Case> cases = new ArrayList<>();
        cases.add(new Case("grenade_shell_frag", new String[]{"B", "P", "S"},
                Map.of('B', stack("bolt_steel"), 'P', stack("plate_aluminium"), 'S', stack("shell_steel")),
                "grenade_shell_frag", 4));
        cases.add(new Case("grenade_shell_stick", new String[]{"S", "B", "W"},
                Map.of('S', stack("shell_steel"), 'B', stack("bolt_steel"),
                        'W', new ItemStack(Items.OAK_PLANKS)), "grenade_shell_stick", 4));
        cases.add(new Case("grenade_filling_powder", new String[]{"F", "I", "F"},
                Map.of('F', new ItemStack(Items.GUNPOWDER), 'I', stack("plate_polymer")),
                "grenade_filling_powder", 4));
        cases.add(new Case("grenade_extra_glue", new String[]{" P ", "PSP", " P "},
                Map.of('P', new ItemStack(Items.PAPER), 'S', new ItemStack(Items.SLIME_BALL)),
                "grenade_extra_glue", 1));
        return cases;
    }

    @GameTest(template = "empty")
    public static void assemblyRecipeMatchesOriginal(GameTestHelper helper) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id("grenade_assembly")).orElse(null);
        if (!(recipe instanceof GrenadeAssemblyRecipe assembly) || recipe.getType() != RecipeType.CRAFTING
                || !recipe.isSpecial()) {
            helper.fail("The assembly recipe did not load as a special crafting recipe"); return;
        }
        CraftingContainer grid = grid(shell("grenade_shell_frag"), filling("grenade_filling_powder"),
                fuze("grenade_fuze_s3"));
        if (!assembly.matches(grid, helper.getLevel())) {
            helper.fail("Shell + filling + fuze does not match"); return;
        }
        ItemStack assembled = assembly.assemble(grid, helper.getLevel().registryAccess());
        if (assembled.getItem() != GrenadeRegistration.GRENADE_UNIVERSAL.get()
                || ItemGrenadeUniversal.getShell(assembled) != GrenadeShell.FRAG
                || ItemGrenadeUniversal.getFilling(assembled) != GrenadeFilling.POWDER
                || ItemGrenadeUniversal.getFuze(assembled) != GrenadeFuze.S3
                || ItemGrenadeUniversal.getExtra(assembled) != null) {
            helper.fail("Assembly did not write the original NBT"); return;
        }
        CraftingContainer withExtra = grid(shell("grenade_shell_frag"),
                filling("grenade_filling_powder"), fuze("grenade_fuze_s3"), extra("grenade_extra_glue"));
        if (!assembly.matches(withExtra, helper.getLevel())
                || ItemGrenadeUniversal.getExtra(assembly.assemble(withExtra,
                        helper.getLevel().registryAccess())) != GrenadeExtra.GLUE) {
            helper.fail("Optional extra was not assembled"); return;
        }
        CraftingContainer incompatible = grid(shell("grenade_shell_tech"),
                filling("grenade_filling_he"), fuze("grenade_fuze_s3"));
        if (assembly.matches(incompatible, helper.getLevel())) {
            helper.fail("TECH shell accepted an incompatible HE filling"); return;
        }
        CraftingContainer foreign = grid(new ItemStack(Items.DIRT), shell("grenade_shell_frag"),
                filling("grenade_filling_powder"), fuze("grenade_fuze_s3"));
        if (assembly.matches(foreign, helper.getLevel())) {
            helper.fail("Assembly accepted a foreign item"); return;
        }
        CraftingContainer duplicate = grid(shell("grenade_shell_frag"), shell("grenade_shell_frag"),
                filling("grenade_filling_powder"), fuze("grenade_fuze_s3"));
        if (assembly.matches(duplicate, helper.getLevel())) {
            helper.fail("Assembly accepted two shells"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void throwPhysicsAndFuseTicks(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.setYRot(0F);
        player.setXRot(0F);
        if (GrenadeFuze.S3.triggerTicks() != 60 || GrenadeFuze.S7.triggerTicks() != 140
                || GrenadeFuze.S15.triggerTicks() != 300 || GrenadeFuze.IMPACT.triggerTicks() != 10
                || GrenadeFuze.AIRBURST.triggerTicks() != 30) {
            helper.fail("Fuze timer constants changed"); return;
        }
        for (GrenadeShell shell : new GrenadeShell[]{GrenadeShell.FRAG, GrenadeShell.STICK}) {
            ItemStack stack = ItemGrenadeUniversal.make(shell, GrenadeFilling.POWDER, GrenadeFuze.S3);
            EntityGrenadeUniversal grenade = new EntityGrenadeUniversal(helper.getLevel(), player, stack);
            double speed = grenade.getDeltaMovement().length();
            if (Math.abs(speed - shell.yeetForce()) > EPSILON) {
                helper.fail(shell.id() + " throw speed is " + speed + " instead of " + shell.yeetForce());
                return;
            }
            double expectedY = player.getY() + player.getEyeHeight() - 0.25D;
            if (Math.abs(grenade.getY() - expectedY) > EPSILON) {
                helper.fail(shell.id() + " spawn offset is not the original eye - 0.25"); return;
            }
            if (grenade.getFuze() != GrenadeFuze.S3 || grenade.getTimer() != 0) {
                helper.fail(shell.id() + " lost its fuze or started with a non-zero timer"); return;
            }
        }
        ItemStack held = ItemGrenadeUniversal.make(GrenadeShell.FRAG, GrenadeFilling.POWDER, GrenadeFuze.S3, null, 2);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
        player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND)
                .use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        if (player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND).getCount() != 1) {
            helper.fail("Throwing did not consume exactly one grenade"); return;
        }
        if (helper.getLevel().getEntitiesOfClass(EntityGrenadeUniversal.class,
                player.getBoundingBox().inflate(2D)).size() != 1) {
            helper.fail("Throwing did not spawn one grenade entity"); return;
        }
        helper.getLevel().getEntitiesOfClass(EntityGrenadeUniversal.class,
                player.getBoundingBox().inflate(2D)).forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void timedFuzeExplodesAtSixtyTicks(GameTestHelper helper) {
        EntityGrenadeUniversal grenade = new EntityGrenadeUniversal(helper.getLevel(),
                ItemGrenadeUniversal.make(GrenadeShell.FRAG, GrenadeFilling.POWDER, GrenadeFuze.S3));
        grenade.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 20, 1))));
        for (int i = 0; i < 59; i++) grenade.tick();
        if (grenade.isRemoved()) {
            helper.fail("The 3s fuze exploded before 60 ticks"); return;
        }
        grenade.tick();
        if (!grenade.isRemoved()) {
            helper.fail("The 3s fuze did not explode at 60 ticks"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powderAndHeDealOriginalDamage(GameTestHelper helper) {
        Level level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        Villager near = new Villager(EntityType.VILLAGER, level);
        near.setNoAi(true);
        near.moveTo(center.x, center.y, center.z, 0F, 0F);
        Villager above = new Villager(EntityType.VILLAGER, level);
        above.setNoAi(true);
        above.moveTo(center.x, center.y + 12D, center.z, 0F, 0F);
        level.addFreshEntity(near);
        level.addFreshEntity(above);

        EntityGrenadeUniversal powder = new EntityGrenadeUniversal(level,
                ItemGrenadeUniversal.make(GrenadeShell.FRAG, GrenadeFilling.POWDER, GrenadeFuze.S3));
        powder.setPos(center);
        powder.explode();
        if (Math.abs(near.getHealth() - 10F) > EPSILON) {
            helper.fail("POWDER dealt " + near.getHealth() + " damage instead of the original 10"); return;
        }
        if (above.getHealth() != 20F) {
            helper.fail("POWDER damaged a target 12 blocks away (entity radius must be 10)"); return;
        }

        Villager heTarget = new Villager(EntityType.VILLAGER, level);
        heTarget.setNoAi(true);
        heTarget.moveTo(center.x + 2D, center.y, center.z, 0F, 0F);
        level.addFreshEntity(heTarget);
        EntityGrenadeUniversal he = new EntityGrenadeUniversal(level,
                ItemGrenadeUniversal.make(GrenadeShell.FRAG, GrenadeFilling.HE, GrenadeFuze.S3));
        he.setPos(center);
        he.explode();
        if (heTarget.getHealth() > 0F) {
            helper.fail("HE did not kill a target 2 blocks away with its original 25 damage formula"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void incendiarySetsFireAndSpawnsLingeringFire(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(0, 1, 0));
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) {
            level.setBlockAndUpdate(base.offset(x, 0, z), Blocks.OAK_PLANKS.defaultBlockState());
        }
        Vec3 center = new Vec3(base.getX() + 1.5D, base.getY() + 1.5D, base.getZ() + 1.5D);
        EntityGrenadeUniversal grenade = new EntityGrenadeUniversal(level,
                ItemGrenadeUniversal.make(GrenadeShell.FRAG, GrenadeFilling.INC, GrenadeFuze.S3));
        grenade.setPos(center);
        grenade.explode();

        int fireCount = 0;
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            if (level.getBlockState(BlockPos.containing(center).offset(x, y, z)).is(Blocks.FIRE)) fireCount++;
        }
        if (fireCount == 0) {
            helper.fail("Incendiary did not set any fire next to the flammable floor"); return;
        }
        List<LingeringFireEntity> fires = level.getEntitiesOfClass(LingeringFireEntity.class,
                new net.minecraft.world.phys.AABB(center, center).inflate(3D));
        if (fires.size() != 1 || fires.get(0).getFireType() != LingeringFireEntity.TYPE_DIESEL
                || fires.get(0).getDuration() != 200) {
            helper.fail("Incendiary did not spawn the original 6x2, 200 tick diesel fire"); return;
        }
        if (!level.getBlockState(base.offset(1, 0, 1)).is(Blocks.OAK_PLANKS)) {
            helper.fail("The non-demolition filling destroyed blocks"); return;
        }
        fires.forEach(lingering -> lingering.discard());
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            BlockPos pos = BlockPos.containing(center).offset(x, y, z);
            if (level.getBlockState(pos).is(Blocks.FIRE)) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clusterSpawnsOriginalPelletCounts(GameTestHelper helper) {
        Level level = helper.getLevel();
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        EntityGrenadeUniversal fragCluster = new EntityGrenadeUniversal(level,
                ItemGrenadeUniversal.make(GrenadeShell.FRAG, GrenadeFilling.CLUSTER, GrenadeFuze.S3));
        fragCluster.setPos(center);
        fragCluster.explode();
        List<GrenadePelletEntity> pellets = level.getEntitiesOfClass(GrenadePelletEntity.class,
                new net.minecraft.world.phys.AABB(center, center).inflate(8D));
        if (pellets.size() != 37) {
            helper.fail("FRAG cluster spawned " + pellets.size() + " pellets instead of 30 * 1.25 = 37");
            return;
        }
        if (Math.abs(pellets.get(0).getDamage() - 15F) > EPSILON
                || Math.abs(pellets.get(0).getExplosionRadius() - 1.5F) > EPSILON
                || pellets.get(0).getLife() != 100
                || Math.abs(pellets.get(0).getVelocity() - 1.5D) > EPSILON) {
            helper.fail("Cluster pellets lost their original 15 damage / 1.5 explosion / 1.5 speed / 100 life");
            return;
        }
        for (GrenadePelletEntity pellet : pellets) pellet.discard();

        Vec3 other = center.add(0D, 4D, 0D);
        EntityGrenadeUniversal sleeve = new EntityGrenadeUniversal(level,
                ItemGrenadeUniversal.make(GrenadeShell.FRAG, GrenadeFilling.CLUSTER, GrenadeFuze.S3,
                        GrenadeExtra.FRAG_SLEEVE));
        sleeve.setPos(other);
        sleeve.explode();
        int sleeved = level.getEntitiesOfClass(GrenadePelletEntity.class,
                new net.minecraft.world.phys.AABB(other, other).inflate(8D)).size();
        if (sleeved != 75) {
            helper.fail("Cluster + frag sleeve spawned " + sleeved + " pellets instead of 37 + 38");
            return;
        }
        level.getEntitiesOfClass(GrenadePelletEntity.class,
                new net.minecraft.world.phys.AABB(other, other).inflate(8D)).forEach(pellet -> pellet.discard());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void grenadeNbtRoundTrip(GameTestHelper helper) {
        EntityGrenadeUniversal grenade = new EntityGrenadeUniversal(helper.getLevel(),
                ItemGrenadeUniversal.make(GrenadeShell.TECH, GrenadeFilling.LASER, GrenadeFuze.AIRBURST,
                        GrenadeExtra.TRIPLEX));
        grenade.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        grenade.setTrail(EntityGrenadeUniversal.TRAIL_TRIPLET);
        grenade.ticksInAir = 17;
        grenade.ticksInGround = 3;
        CompoundTag tag = grenade.saveWithoutId(new CompoundTag());
        EntityGrenadeUniversal loaded = new EntityGrenadeUniversal(
                GrenadeRegistration.GRENADE_ENTITY.get(), helper.getLevel());
        loaded.load(tag);
        if (ItemGrenadeUniversal.getShell(loaded.getGrenadeItem()) != GrenadeShell.TECH
                || ItemGrenadeUniversal.getFilling(loaded.getGrenadeItem()) != GrenadeFilling.LASER
                || ItemGrenadeUniversal.getFuze(loaded.getGrenadeItem()) != GrenadeFuze.AIRBURST
                || ItemGrenadeUniversal.getExtra(loaded.getGrenadeItem()) != GrenadeExtra.TRIPLEX
                || loaded.getTrail() != EntityGrenadeUniversal.TRAIL_TRIPLET
                || loaded.ticksInAir != 17 || loaded.ticksInGround != 3
                || loaded.getTimer() != 20) {
            helper.fail("Entity NBT did not round-trip the assembly and timers"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void glueSticksAndUnsupportedFillingsAreDocumented(GameTestHelper helper) {
        EntityGrenadeUniversal grenade = new EntityGrenadeUniversal(helper.getLevel(),
                ItemGrenadeUniversal.make(GrenadeShell.STICK, GrenadeFilling.INC, GrenadeFuze.IMPACT,
                        GrenadeExtra.GLUE));
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        grenade.setPos(Vec3.atCenterOf(pos));
        grenade.stickTo(new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        if (!grenade.isStuck() || !pos.equals(grenade.getStuckPos())) {
            helper.fail("Glue did not stick the grenade to the block"); return;
        }
        for (GrenadeFilling filling : GrenadeFilling.values()) {
            boolean expected = filling != GrenadeFilling.NUCLEAR_DEMO && filling != GrenadeFilling.SCHRAB;
            if (filling.isImplemented() != expected) {
                helper.fail("Filling implementation flag changed: " + filling.id()); return;
            }
            if (!expected) {
                Recipe<?> recipe = helper.getLevel().getRecipeManager()
                        .byKey(id(filling.id())).orElse(null);
                if (recipe != null) {
                    helper.fail("Unsupported filling must stay creative-only: " + filling.id()); return;
                }
            }
        }
        if (GrenadeFilling.NUCLEAR.explode == null || GrenadeFilling.LASER.explode == null) {
            helper.fail("Ported high-tech fillings lost their effect"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ helpers */

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(id(id)));
    }

    private static ItemStack shell(String id) { return stack(id); }
    private static ItemStack filling(String id) { return stack(id); }
    private static ItemStack fuze(String id) { return stack(id); }
    private static ItemStack extra(String id) { return stack(id); }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static TransientCraftingContainer grid(Case testCase) {
        TransientCraftingContainer grid = emptyGrid();
        for (int row = 0; row < testCase.pattern().length; row++) {
            for (int column = 0; column < testCase.pattern()[row].length(); column++) {
                char key = testCase.pattern()[row].charAt(column);
                if (key == ' ') continue;
                grid.setItem(row * 3 + column, testCase.keys().get(key));
            }
        }
        return grid;
    }

    /** Places the given stacks into the first free slots, in order. */
    private static TransientCraftingContainer grid(ItemStack... stacks) {
        TransientCraftingContainer grid = emptyGrid();
        int slot = 0;
        for (ItemStack stack : stacks) {
            if (stack == null) continue;
            grid.setItem(slot++, stack);
        }
        return grid;
    }

    private static TransientCraftingContainer emptyGrid() {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        return new TransientCraftingContainer(menu, 3, 3);
    }
}
