package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The cover panels ({@code rbmk_lid}, {@code rbmk_lid_glass}) and what they do to a column. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RbmkLidGameTests {
    private static final BlockPos AT = new BlockPos(2, 2, 2);

    private static InteractionResult useOn(GameTestHelper helper, Player player, Item item, BlockPos pos, int count) {
        ItemStack stack = new ItemStack(item, count);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    private static List<ItemEntity> items(ServerLevel level, BlockPos pos, Item item) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3D), e -> e.getItem().is(item));
    }

    @GameTest(template = "empty")
    public static void aPanelCoversAnUncoveredColumnAndIsSpent(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        helper.setBlock(AT, RbmkRegistration.RBMK_BLANK.get());
        BlockPos pos = helper.absolutePos(AT);
        RbmkColumnEntity column = (RbmkColumnEntity) helper.getLevel().getBlockEntity(pos);
        if (column == null || column.hasLid() || column.lid != RbmkColumnEntity.LID_NONE) {
            helper.fail("A fresh column has no lid"); return;
        }
        Item standard = RbmkItems.RBMK_LID.get();
        ItemStack held = new ItemStack(standard, 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        InteractionResult result = held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        if (!result.consumesAction() || column.lid != RbmkColumnEntity.LID_STANDARD || !column.hasLid() || held.getCount() != 3) {
            helper.fail("The panel should sit on the column and cost one item, lid=" + column.lid + " count=" + held.getCount()); return;
        }
        // A second panel (of the other kind) must not replace it.
        InteractionResult second = useOn(helper, player, RbmkItems.RBMK_LID_GLASS.get(), pos, 4);
        if (second.consumesAction() || column.lid != RbmkColumnEntity.LID_STANDARD) {
            helper.fail("A covered column takes no second panel"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyLidCapableColumnTakesAPanelAndControlColumnsDoNot(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        var blocks = List.of(RbmkRegistration.RBMK_BLANK.get(), RbmkRegistration.RBMK_MODERATOR.get(),
                RbmkRegistration.RBMK_ABSORBER.get(), RbmkRegistration.RBMK_REFLECTOR.get(), RbmkRegistration.RBMK_ROD.get(),
                RbmkRegistration.RBMK_ROD_MOD.get(), RbmkAuxRegistration.RBMK_BOILER.get(), RbmkAuxRegistration.RBMK_COOLER.get(),
                RbmkAuxRegistration.RBMK_HEATER.get(), RbmkAuxRegistration.RBMK_OUTGASSER.get(), RbmkAuxRegistration.RBMK_STORAGE.get());
        for (var block : blocks) {
            helper.setBlock(AT, block);
            BlockPos pos = helper.absolutePos(AT);
            if (!(helper.getLevel().getBlockEntity(pos) instanceof RbmkColumnEntity column)) {
                helper.fail(block + " has no column entity"); return;
            }
            useOn(helper, player, RbmkItems.RBMK_LID_GLASS.get(), pos, 1);
            if (column.lid != RbmkColumnEntity.LID_GLASS) { helper.fail(block + " refused the glass panel"); return; }
        }
        helper.setBlock(AT, RbmkRegistration.RBMK_CONTROL.get());
        BlockPos pos = helper.absolutePos(AT);
        RbmkColumnEntity control = (RbmkColumnEntity) helper.getLevel().getBlockEntity(pos);
        InteractionResult result = useOn(helper, player, RbmkItems.RBMK_LID.get(), pos, 1);
        if (result.consumesAction() || control.lid != RbmkColumnEntity.LID_NONE || !control.hasLid() || control.isLidRemovable()) {
            helper.fail("A control column keeps its own fixed cover and takes no panel"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aScrewdriverPriesThePanelOffAndHandsItBack(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        helper.setBlock(AT, RbmkRegistration.RBMK_MODERATOR.get());
        BlockPos pos = helper.absolutePos(AT);
        ServerLevel level = helper.getLevel();
        RbmkColumnEntity column = (RbmkColumnEntity) level.getBlockEntity(pos);
        ISpecialToolable block = (ISpecialToolable) level.getBlockState(pos).getBlock();
        if (block.onToolUse(level, player, pos, Direction.UP, 0F, 0F, 0F, SpecialToolType.SCREWDRIVER)) {
            helper.fail("There is nothing to pry off an uncovered column"); return;
        }
        column.setLid(RbmkColumnEntity.LID_GLASS);
        if (block.onToolUse(level, player, pos, Direction.UP, 0F, 0F, 0F, SpecialToolType.DEFUSER)) {
            helper.fail("Only the screwdriver removes a panel"); return;
        }
        if (!block.onToolUse(level, player, pos, Direction.UP, 0F, 0F, 0F, SpecialToolType.SCREWDRIVER)
                || column.lid != RbmkColumnEntity.LID_NONE || column.hasLid()) {
            helper.fail("The screwdriver should take the panel off"); return;
        }
        if (items(level, pos, RbmkItems.RBMK_LID_GLASS.get()).size() != 1) { helper.fail("The glass panel should drop"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingACoveredColumnDropsThePanel(GameTestHelper helper) {
        helper.setBlock(AT, RbmkRegistration.RBMK_BLANK.get());
        BlockPos pos = helper.absolutePos(AT);
        ServerLevel level = helper.getLevel();
        ((RbmkColumnEntity) level.getBlockEntity(pos)).setLid(RbmkColumnEntity.LID_STANDARD);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        if (items(level, pos, RbmkItems.RBMK_LID.get()).size() != 1) { helper.fail("The standard panel should drop"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theLidSurvivesSaveAndLoad(GameTestHelper helper) {
        helper.setBlock(AT, RbmkRegistration.RBMK_ROD.get());
        BlockPos pos = helper.absolutePos(AT);
        RbmkColumnEntity column = (RbmkColumnEntity) helper.getLevel().getBlockEntity(pos);
        column.setLid(RbmkColumnEntity.LID_GLASS);
        CompoundTag saved = column.saveWithoutMetadata();
        RbmkColumnEntity copy = new RbmkRodEntity(pos, helper.getLevel().getBlockState(pos));
        copy.load(saved);
        if (copy.lid != RbmkColumnEntity.LID_GLASS || !copy.hasLid()) { helper.fail("The panel was lost on reload"); return; }
        if (column.getUpdateTag().getByte("lid") != RbmkColumnEntity.LID_GLASS || column.getUpdatePacket() == null) {
            helper.fail("The panel is not sent to the clients"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aMeltdownThrowsTheStandardPanelAsDebrisAndLosesTheGlassOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int kind : new int[]{RbmkColumnEntity.LID_STANDARD, RbmkColumnEntity.LID_GLASS}) {
            helper.setBlock(AT, RbmkRegistration.RBMK_BLANK.get());
            BlockPos pos = helper.absolutePos(AT);
            RbmkColumnEntity column = (RbmkColumnEntity) level.getBlockEntity(pos);
            column.setLid(kind);
            int before = debris(level, pos);
            column.meltdown();
            int thrown = debris(level, pos) - before;
            boolean dropped = !items(level, pos, RbmkItems.RBMK_LID.get()).isEmpty()
                    || !items(level, pos, RbmkItems.RBMK_LID_GLASS.get()).isEmpty();
            for (var entity : level.getEntitiesOfClass(RbmkDebrisEntity.class, new AABB(pos).inflate(8D))) entity.discard();
            for (var entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(8D))) entity.discard();
            if (dropped) { helper.fail("No panel drops as an item while the reactor melts"); return; }
            int want = kind == RbmkColumnEntity.LID_STANDARD ? 1 : 0;
            if (thrown != want) { helper.fail("Lid kind " + kind + " threw " + thrown + " debris, wanted " + want); return; }
            if (!RbmkColumnEntity.dropLids) { helper.fail("dropLids must be restored after the meltdown"); return; }
        }
        helper.succeed();
    }

    private static int debris(ServerLevel level, BlockPos pos) {
        int n = 0;
        for (RbmkDebrisEntity entity : level.getEntitiesOfClass(RbmkDebrisEntity.class, new AABB(pos).inflate(8D))) {
            if (entity.getDebrisType() == RbmkDebrisType.LID) n++;
        }
        return n;
    }

    @GameTest(template = "empty")
    public static void lidDebrisCanBePickedUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos pos = helper.absolutePos(AT);
        RbmkDebrisEntity debris = new RbmkDebrisEntity(level, pos.getX() + 0.5D, pos.getY() + 1D, pos.getZ() + 0.5D, RbmkDebrisType.LID);
        level.addFreshEntity(debris);
        debris.interact(player, InteractionHand.MAIN_HAND);
        boolean got = player.getInventory().contains(new ItemStack(RbmkItems.RBMK_LID.get()));
        boolean gone = debris.isRemoved();
        if (!got || !gone) { helper.fail("The panel debris should end up in the inventory"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void panelRecipesExist(GameTestHelper helper) {
        var manager = helper.getLevel().getRecipeManager();
        for (String id : new String[]{"rbmk_lid", "rbmk_lid_glass", "rbmk_lid_glass_flipped"}) {
            var recipe = manager.byKey(new ResourceLocation(HbmPort.MOD_ID, id));
            if (recipe.isEmpty() || recipe.get().getResultItem(helper.getLevel().registryAccess()).getCount() != 4) {
                helper.fail("Recipe " + id + " should make four panels"); return;
            }
        }
        helper.succeed();
    }
}
