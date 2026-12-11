package com.hbm.port.machine.press;

import com.hbm.port.HbmPort;
import com.hbm.port.item.HbmStamps;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PressGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void pressPlacementAndBreakDropsOnce(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        BlockPos floor = core.below();
        helper.getLevel().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        Player player = helper.makeMockPlayer();
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(PressRegistration.PRESS_ITEM.get()),
                new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false));
        if (!((BlockItem) PressRegistration.PRESS_ITEM.get()).place(context).consumesAction()) {
            helper.fail("Press item did not place");
            return;
        }
        if (!helper.getLevel().getBlockState(core).is(PressRegistration.PRESS.get())
                || !helper.getLevel().getBlockState(core.above()).is(PressRegistration.PRESS_PART.get())
                || !helper.getLevel().getBlockState(core.above(2)).is(PressRegistration.PRESS_PART.get())) {
            helper.fail("Press placement did not create the core and two parts");
            return;
        }
        BlockEntity blockEntity = helper.getLevel().getBlockEntity(core);
        if (!(blockEntity instanceof PressEntity press)) {
            helper.fail("Press core has no block entity");
            return;
        }
        BlockEntity partEntity = helper.getLevel().getBlockEntity(core.above());
        if (partEntity == null || !partEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH).isPresent()) {
            helper.fail("Press part does not proxy the core inventory");
            return;
        }
        press.setItem(4, new ItemStack(Items.DIAMOND));
        helper.getLevel().destroyBlock(core.above(2), true);
        if (helper.getLevel().getBlockState(core).is(PressRegistration.PRESS.get())
                || helper.getLevel().getBlockState(core.above()).is(PressRegistration.PRESS_PART.get())
                || helper.getLevel().getBlockState(core.above(2)).is(PressRegistration.PRESS_PART.get())) {
            helper.fail("Breaking one press part left the structure behind");
            return;
        }
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4));
        long pressDrops = drops.stream().filter(entity -> entity.getItem().is(PressRegistration.PRESS_ITEM.get())).count();
        boolean diamond = drops.stream().anyMatch(entity -> entity.getItem().is(Items.DIAMOND));
        if (pressDrops != 1 || !diamond) {
            helper.fail("Press break dropped " + pressDrops + " machines, diamond=" + diamond);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressMenuLayoutAndSlotRules(GameTestHelper helper) {
        SimpleContainer container = new SimpleContainer(13);
        container.setItem(1, new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()));
        PressMenu menu = new PressMenu(0, helper.makeMockPlayer().getInventory(), container, new SimpleContainerData(3));
        if (menu.slots.size() != 49) {
            helper.fail("Press menu has " + menu.slots.size() + " slots instead of 49");
            return;
        }
        int[][] machineSlots = {{26, 53}, {80, 17}, {80, 53}, {140, 35}};
        for (int i = 0; i < machineSlots.length; i++) {
            if (menu.slots.get(i).x != machineSlots[i][0] || menu.slots.get(i).y != machineSlots[i][1]) {
                helper.fail("Press machine slot " + i + " is at the wrong position");
                return;
            }
        }
        for (int i = 0; i < 9; i++) {
            if (menu.slots.get(4 + i).x != 8 + i * 18 || menu.slots.get(4 + i).y != 84) {
                helper.fail("Press storage slot " + i + " is at the wrong position");
                return;
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                int index = 13 + row * 9 + column;
                if (menu.slots.get(index).x != 8 + column * 18 || menu.slots.get(index).y != 132 + row * 18) {
                    helper.fail("Press player slot " + index + " is at the wrong position");
                    return;
                }
            }
        }
        for (int column = 0; column < 9; column++) {
            if (menu.slots.get(40 + column).x != 8 + column * 18 || menu.slots.get(40 + column).y != 190) {
                helper.fail("Press hotbar slot " + column + " is at the wrong position");
                return;
            }
        }
        if (menu.slots.get(0).mayPlace(new ItemStack(Items.DIRT))
                || !menu.slots.get(0).mayPlace(new ItemStack(Items.COAL))
                || menu.slots.get(1).mayPlace(new ItemStack(Items.DIRT))
                || !menu.slots.get(1).mayPlace(new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()))
                || menu.slots.get(3).mayPlace(new ItemStack(HbmPort.PLATE_COPPER.get()))
                || menu.slots.get(2).mayPlace(new ItemStack(Items.COBBLESTONE))
                || !menu.slots.get(2).mayPlace(new ItemStack(HbmPort.INGOT_COPPER.get()))) {
            helper.fail("Press menu slot placement rules are incorrect");
            return;
        }
        container.setItem(1, ItemStack.EMPTY);
        if (menu.slots.get(2).mayPlace(new ItemStack(HbmPort.INGOT_COPPER.get()))) {
            helper.fail("Press input slot accepted an item without a stamp");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressPlateRecipesForAllMaterials(GameTestHelper helper) {
        ItemStack stamp = new ItemStack(HbmStamps.STAMP_IRON_PLATE.get());
        Object[][] recipes = {
                {HbmPort.INGOT_COPPER.get(), HbmPort.PLATE_COPPER.get()},
                {HbmPort.INGOT_STEEL.get(), HbmPort.PLATE_STEEL.get()},
                {HbmPort.INGOT_LEAD.get(), HbmPort.PLATE_LEAD.get()},
                {HbmPort.INGOT_ALUMINIUM.get(), HbmPort.PLATE_ALUMINIUM.get()},
                {HbmPort.INGOT_TITANIUM.get(), HbmPort.PLATE_TITANIUM.get()},
        };
        for (Object[] recipe : recipes) {
            ItemStack output = PressRecipes.getOutput(new ItemStack((Item) recipe[0]), stamp);
            if (!output.is((Item) recipe[1]) || output.getCount() != 1) {
                helper.fail("Missing or incorrect plate press recipe for " + recipe[1]);
                return;
            }
        }
        if (!PressRecipes.getOutput(new ItemStack(HbmPort.INGOT_COPPER.get()), new ItemStack(HbmStamps.STAMP_IRON_FLAT.get())).isEmpty()
                || !PressRecipes.getOutput(new ItemStack(Items.COBBLESTONE), stamp).isEmpty()
                || !PressRecipes.getOutput(ItemStack.EMPTY, stamp).isEmpty()
                || !PressRecipes.getOutput(new ItemStack(HbmPort.INGOT_COPPER.get()), ItemStack.EMPTY).isEmpty()) {
            helper.fail("Press recipe matcher accepted an invalid input");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void pressOperationConsumesFuelAndDamagesStamp(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, PressRegistration.PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof PressEntity press)) {
            helper.fail("Missing press block entity");
            return;
        }
        ItemStack stamp = new ItemStack(HbmStamps.STAMP_IRON_PLATE.get());
        press.setItem(0, new ItemStack(Items.COAL));
        press.setItem(1, stamp);
        press.setItem(2, new ItemStack(HbmPort.INGOT_COPPER.get()));
        int ticks = 0;
        while (press.getItem(3).isEmpty() && ticks++ < 500) PressEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), press);
        if (!press.getItem(3).is(HbmPort.PLATE_COPPER.get()) || press.getItem(3).getCount() != 1) {
            helper.fail("Press did not produce a copper plate");
            return;
        }
        if (!press.getItem(2).isEmpty() || press.getItem(1).getDamageValue() != 1 || press.burnTime != 1400) {
            helper.fail("Press operation consumed the wrong input, stamp damage or fuel");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void pressStampBreaksAtMaxDamage(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, PressRegistration.PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof PressEntity press)) {
            helper.fail("Missing press block entity");
            return;
        }
        ItemStack stamp = new ItemStack(HbmStamps.STAMP_STONE_PLATE.get());
        stamp.setDamageValue(stamp.getMaxDamage() - 1);
        press.setItem(0, new ItemStack(Items.COAL));
        press.setItem(1, stamp);
        press.setItem(2, new ItemStack(HbmPort.INGOT_COPPER.get()));
        int ticks = 0;
        while (press.getItem(3).isEmpty() && ticks++ < 500) PressEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), press);
        if (!press.getItem(3).is(HbmPort.PLATE_COPPER.get()) || !press.getItem(1).isEmpty()) {
            helper.fail("Press did not break the stamp at max damage");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void pressStopsWhenOutputIsBlocked(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, PressRegistration.PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof PressEntity press)) {
            helper.fail("Missing press block entity");
            return;
        }
        press.setItem(0, new ItemStack(Items.COAL));
        press.setItem(1, new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()));
        press.setItem(2, new ItemStack(HbmPort.INGOT_COPPER.get()));
        press.setItem(3, new ItemStack(Items.DIRT));
        for (int tick = 0; tick < 300; tick++) PressEntity.tick(helper.getLevel(), core, helper.getLevel().getBlockState(core), press);
        if (press.getItem(2).getCount() != 1 || !press.getItem(3).is(Items.DIRT) || press.burnTime != 1600 || press.press != 0) {
            helper.fail("Press processed while the output slot was blocked");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressInputRejectsUnknownRecipes(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, PressRegistration.PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof PressEntity press)) {
            helper.fail("Missing press block entity");
            return;
        }
        if (press.canPlaceItem(2, new ItemStack(HbmPort.INGOT_COPPER.get()))) {
            helper.fail("Press input accepted an item without a stamp");
            return;
        }
        press.setItem(1, new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()));
        if (!press.canPlaceItem(2, new ItemStack(HbmPort.INGOT_COPPER.get()))
                || press.canPlaceItem(2, new ItemStack(Items.COBBLESTONE))
                || press.canPlaceItem(1, new ItemStack(Items.COBBLESTONE))) {
            helper.fail("Press input or stamp slot did not validate its items");
            return;
        }
        press.setItem(1, new ItemStack(HbmStamps.STAMP_IRON_FLAT.get()));
        if (press.canPlaceItem(2, new ItemStack(HbmPort.INGOT_COPPER.get()))) {
            helper.fail("Press accepted a plate input for a flat stamp");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressSavesAndLoadsState(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(CORE);
        helper.setBlock(CORE, PressRegistration.PRESS.get());
        if (!(helper.getBlockEntity(CORE) instanceof PressEntity press)) {
            helper.fail("Missing press block entity");
            return;
        }
        press.setItem(1, new ItemStack(HbmStamps.STAMP_STEEL_PLATE.get()));
        press.setItem(2, new ItemStack(HbmPort.INGOT_TITANIUM.get(), 3));
        press.speed = 123;
        press.burnTime = 456;
        press.press = 78;
        press.isRetracting = true;
        var saved = press.saveWithFullMetadata();
        PressEntity restored = new PressEntity(core, helper.getLevel().getBlockState(core));
        restored.load(saved);
        if (restored.speed != 123 || restored.burnTime != 456 || restored.press != 78 || !restored.isRetracting
                || !restored.getItem(1).is(HbmStamps.STAMP_STEEL_PLATE.get())
                || !restored.getItem(2).is(HbmPort.INGOT_TITANIUM.get()) || restored.getItem(2).getCount() != 3) {
            helper.fail("Press state did not survive save and load");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressCraftingRecipe(GameTestHelper helper) {
        var menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        var grid = new TransientCraftingContainer(menu, 3, 3);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack[] pattern = {
                iron, null, iron,
                iron, new ItemStack(Items.PISTON), iron,
                iron, new ItemStack(Items.IRON_BLOCK), iron
        };
        for (int i = 0; i < pattern.length; i++) if (pattern[i] != null) grid.setItem(i, pattern[i]);
        grid.setItem(1, new ItemStack(Items.FURNACE));
        var recipe = (CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "machine_press")).orElseThrow();
        if (!recipe.matches(grid, helper.getLevel())
                || !recipe.assemble(grid, helper.getLevel().registryAccess()).is(PressRegistration.PRESS_ITEM.get())) {
            helper.fail("Machine press crafting recipe is incorrect");
            return;
        }
        helper.succeed();
    }
}
