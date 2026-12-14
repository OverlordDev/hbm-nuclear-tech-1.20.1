package com.hbm.port.block.barbwire;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.deco.Deco2Registration;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.machine.oreproc.CrystallizerRecipes;
import com.hbm.port.machine.shredder.ShredderRecipes;
import com.hbm.port.radiation.RadiationRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BarbwireGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath("hbm", name);
    }

    private static BlockState state(String name) {
        return ForgeRegistries.BLOCKS.getValue(id(name)).defaultBlockState();
    }

    @GameTest(template = "empty")
    public static void registrationsStrengthShapesAndDrops(GameTestHelper h) {
        for (String name : new String[]{"barbed_wire", "barbed_wire_fire", "barbed_wire_poison", "barbed_wire_wither",
                "barbed_wire_ultradeath", "barbed_wire_acid", "sandbags", "rebar", "dungeon_chain"}) {
            BlockState s = state(name);
            BlockPos p = h.absolutePos(POS);
            boolean chain = name.equals("dungeon_chain"), bags = name.equals("sandbags"), rebar = name.equals("rebar");
            h.assertTrue(s.getBlock().asItem() == ForgeRegistries.ITEMS.getValue(id(name)) && !s.isAir(), name + " registration");
            h.assertTrue(s.getDestroySpeed(h.getLevel(), p) == (chain ? 0.25F : rebar ? 15 : 5), name + " hardness");
            h.assertTrue(s.getBlock().getExplosionResistance() == (chain ? 2 : rebar ? 20 : bags ? 30 : 10), name + " resistance");
            h.assertTrue(s.getSoundType() == SoundType.STONE && s.requiresCorrectToolForDrops() != bags, name + " sound/tool");
            h.assertTrue(s.is(bags ? BlockTags.MINEABLE_WITH_SHOVEL : BlockTags.MINEABLE_WITH_PICKAXE), name + " mining tag");
            h.assertTrue(s.getCollisionShape(h.getLevel(), p).isEmpty() == !(bags || rebar), name + " collision");
            if (!chain && !bags) h.assertTrue(Block.isShapeFullBlock(s.getShape(h.getLevel(), p)), name + " selection");
            if (rebar) h.assertTrue(Block.isShapeFullBlock(s.getCollisionShape(h.getLevel(), p)) && s.canSurvive(h.getLevel(), p), "rebar cube");
            var drops = Block.getDrops(s, h.getLevel(), p, null);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(s.getBlock().asItem()) && drops.get(0).getCount() == 1, name + " drop");
        }
        h.succeed();
    }

    private static LivingEntity contact(GameTestHelper h, String name, MobEffect effect, int amplifier) {
        LivingEntity mob = h.spawn(EntityType.COW, POS);
        mob.setDeltaMovement(1, 1, 1);
        if (name.endsWith("ultradeath")) {
            mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
        }
        float before = mob.getHealth();
        state(name).entityInside(h.getLevel(), h.absolutePos(POS), mob);
        var source = mob.getLastDamageSource();
        if (name.endsWith("ultradeath")) {
            h.assertTrue(before - mob.getHealth() == 5 && source.is(BarbedWire.PC) && source.is(DamageTypeTags.BYPASSES_ARMOR)
                    && source.is(DamageTypeTags.BYPASSES_EFFECTS), "absolute pc damage");
        } else h.assertTrue(before - mob.getHealth() == 2 && source.is(DamageTypes.CACTUS), name + " cactus damage");
        h.assertTrue(mob.getDeltaMovement().equals(new Vec3(0.15, 0.1, 0.15)), name + " velocity");
        if (effect != null) {
            var instance = mob.getEffect(effect);
            h.assertTrue(instance != null && instance.getDuration() == 100 && instance.getAmplifier() == amplifier, name + " effect");
        }
        return mob;
    }

    @GameTest(template = "empty")
    public static void plainWire(GameTestHelper h) {
        h.assertTrue(contact(h, "barbed_wire", null, 0).getActiveEffects().isEmpty(), "plain effects");
        Player player = h.makeMockPlayer();
        Block wire = BarbwireRegistration.BARBED_WIRE.get();
        BlockPos p = h.absolutePos(POS);
        for (int i = 0; i < 4; i++) {
            player.setYRot(i * 90);
            var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(wire),
                    new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false));
            Direction.Axis expected = i % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z;
            h.assertTrue(wire.getStateForPlacement(context).getValue(BarbedWire.AXIS) == expected, "wire yaw " + i * 90);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fireWire(GameTestHelper h) {
        h.assertTrue(contact(h, "barbed_wire_fire", null, 0).getRemainingFireTicks() == 20, "one second fire");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void poisonWire(GameTestHelper h) {
        contact(h, "barbed_wire_poison", MobEffects.POISON, 2);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void witherWire(GameTestHelper h) {
        contact(h, "barbed_wire_wither", MobEffects.WITHER, 4);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void radioactiveWire(GameTestHelper h) {
        contact(h, "barbed_wire_ultradeath", RadiationRegistration.RADIATION_EFFECT.get(), 9);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void acidOnlyCorrodesPlayers(GameTestHelper h) {
        LivingEntity mob = contact(h, "barbed_wire_acid", null, 0);
        Player player = h.makeMockPlayer();
        player.getAbilities().instabuild = false;
        for (LivingEntity target : new LivingEntity[]{player, mob}) {
            target.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            target.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            target.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            target.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            // Isolate the extra corrosion from normal armor wear on a successful cactus hit.
            target.setInvulnerable(true);
            state("barbed_wire_acid").entityInside(h.getLevel(), h.absolutePos(POS), target);
            for (ItemStack armor : target.getArmorSlots()) h.assertTrue(armor.getDamageValue() == (target == player ? 1 : 0), "acid wear");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sandbagBounds(GameTestHelper h) {
        BlockPos p = h.absolutePos(POS);
        BlockState s = state("sandbags");
        h.assertTrue(s.getShape(h.getLevel(), p).bounds().equals(Block.box(4, 0, 4, 12, 16, 12).bounds()), "isolated bags");
        h.setBlock(POS, s);
        h.setBlock(POS.west(), Blocks.STONE);
        h.setBlock(POS.south(), s);
        h.setBlock(POS.east(), Blocks.GLASS);
        s = h.getBlockState(POS);
        var bounds = Block.box(0, 0, 4, 12, 16, 16).bounds();
        h.assertTrue(s.getShape(h.getLevel(), p).bounds().equals(bounds) && s.getCollisionShape(h.getLevel(), p).bounds().equals(bounds), "connected rectangle");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void hangingChain(GameTestHelper h) {
        BlockChain chain = (BlockChain) BarbwireRegistration.DUNGEON_CHAIN.get();
        BlockPos p = h.absolutePos(POS);
        h.setBlock(POS.below(), Blocks.STONE);
        h.assertTrue(chain.placement(h.getLevel(), p, Direction.UP) == null, "floor alone");
        h.setBlock(POS.below(), Blocks.AIR);
        h.setBlock(POS.above(), Blocks.STONE);
        BlockState top = chain.placement(h.getLevel(), p, Direction.DOWN);
        h.assertTrue(top.getShape(h.getLevel(), p).bounds().equals(Block.box(6, 4, 6, 10, 16, 10).bounds()), "free end");
        h.assertTrue(top.isLadder(h.getLevel(), p, h.makeMockPlayer()), "climbable");
        h.setBlock(POS, top);
        h.setBlock(POS.below(), chain.placement(h.getLevel(), p.below(), Direction.DOWN));
        h.assertTrue(!h.getBlockState(POS).getValue(BlockChain.END), "continued chain");
        h.setBlock(POS.above(), Blocks.AIR);
        h.assertTrue(h.getBlockState(POS).isAir() && h.getBlockState(POS.below()).isAir(), "support loss");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void wallChain(GameTestHelper h) {
        BlockChain chain = (BlockChain) BarbwireRegistration.DUNGEON_CHAIN.get();
        BlockPos p = h.absolutePos(POS);
        h.setBlock(POS.west(), Blocks.STONE);
        h.setBlock(POS.above(), Blocks.STONE);
        BlockState wall = chain.placement(h.getLevel(), p, Direction.EAST);
        h.assertTrue(wall.getShape(h.getLevel(), p).bounds().equals(Block.box(0, 4, 6, 2, 16, 10).bounds()), "clicked wall first");
        h.setBlock(POS, wall);
        h.assertTrue(chain.placement(h.getLevel(), p.below(), Direction.DOWN).getValue(BlockChain.FACING) == Direction.EAST, "inherit wall");
        h.setBlock(POS.west(), Blocks.AIR);
        h.assertTrue(h.getBlockState(POS).isAir(), "ceiling cannot hold wall chain");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void rebarFillsLowestLayer(GameTestHelper h) {
        for (BlockPos pos : new BlockPos[]{POS, POS.below(), POS.below().east()}) h.setBlock(pos, state("rebar"));
        RebarEntity top = (RebarEntity) h.getBlockEntity(POS);
        h.assertTrue(top.canConnect(HbmFluids.CONCRETE, Direction.UP) && !top.canConnect(HbmFluids.CONCRETE, Direction.DOWN)
                && !top.canConnect(HbmFluids.PEROXIDE, Direction.UP) && top.getDemand(HbmFluids.CONCRETE, 0) == 10000, "top inlet");
        h.assertTrue(top.transferFluid(HbmFluids.PEROXIDE, 0, 100) == 100, "wrong fluid");
        for (int i = 0; i < 20; i++) h.assertTrue(top.transferFluid(HbmFluids.CONCRETE, 0, 101) == 1, "50 per link");
        h.assertTrue(top.saveWithoutMetadata().getInt("progress") == 0, "upper layer waits");
        h.succeedWhen(() -> {
            h.assertBlockPresent(Deco2Registration.CONCRETE_REBAR.get(), POS.below());
            h.assertBlockPresent(Deco2Registration.CONCRETE_REBAR.get(), POS.below().east());
            h.assertBlockPresent(BarbwireRegistration.REBAR.get(), POS);
        });
    }

    private static void craft(GameTestHelper h, String name, int count, String pattern, String... inputs) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < pattern.length(); i++) {
            if (pattern.charAt(i) == ' ') continue;
            String input = inputs[pattern.charAt(i) - 'A'];
            ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(input.contains(":") ? ResourceLocation.parse(input) : id(input)));
            if (input.equals("fluid_tank_full")) FluidContainerItem.setFluid(stack, HbmFluids.PEROXIDE);
            grid.setItem(i, stack);
        }
        CraftingRecipe recipe = (CraftingRecipe) h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();
        ItemStack output = recipe.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(recipe.matches(grid, h.getLevel()) && output.is(state(name).getBlock().asItem()) && output.getCount() == count, name + " recipe");
        if (name.equals("barbed_wire_acid")) {
            FluidContainerItem.setFluid(grid.getItem(4), HbmFluids.CONCRETE);
            h.assertTrue(!recipe.matches(grid, h.getLevel()), "peroxide required");
        }
    }

    @GameTest(template = "empty")
    public static void machineRecipes(GameTestHelper h) {
        var level = h.getLevel();
        var recipe = CrystallizerRecipes.getOutput(level, new ItemStack(BarbwireRegistration.REBAR.get()), HbmFluids.CONCRETE);
        h.assertTrue(recipe.input().test(new ItemStack(BarbwireRegistration.REBAR.get())) && recipe.itemAmount() == 1
                && recipe.acid() == HbmFluids.CONCRETE && recipe.acidAmount() == 1000 && recipe.duration() == 1
                && recipe.productivity() == 0 && recipe.output().is(Deco2Registration.CONCRETE_REBAR.get().asItem()), "crystallizer");
        var powder = ShredderRecipes.getShredderResult(level, new ItemStack(BarbwireRegistration.DUNGEON_CHAIN.get()));
        h.assertTrue(powder != null && powder.is(ForgeRegistries.ITEMS.getValue(id("powder_steel_tiny"))) && powder.getCount() == 1, "chain recycling");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void originalRecipes(GameTestHelper h) {
        craft(h, "barbed_wire", 16, "ABAB BABA", "wire_fine_steel", "minecraft:iron_ingot");
        craft(h, "barbed_wire_acid", 8, "AAAABAAAA", "barbed_wire", "fluid_tank_full");
        craft(h, "barbed_wire_fire", 8, "AAAABAAAA", "barbed_wire", "powder_fire");
        craft(h, "barbed_wire_poison", 8, "AAAABAAAA", "barbed_wire", "powder_poison");
        craft(h, "barbed_wire_wither", 8, "AAAABAAAA", "barbed_wire", "minecraft:wither_skeleton_skull");
        craft(h, "barbed_wire_ultradeath", 4, "ABABCBABA", "barbed_wire", "powder_yellowcake", "nuclear_waste");
        craft(h, "sandbags", 4, "ABBB", "plate_polymer", "minecraft:sand");
        craft(h, "rebar", 8, "AA AA", "bolt_steel");
        craft(h, "dungeon_chain", 8, "A  A  A", "steel_beam");
        h.succeed();
    }
}
