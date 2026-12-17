package com.hbm.port.item.tools6;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.fx.BombletZetaEntity;
import com.hbm.port.entity.mob2.EntityBomber;
import com.hbm.port.entity.mob2.EntityBoxcar;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Contract tests for the airstrike designator and the bomber it calls in. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Tools6GameTests {
    private static List<Entity> of(ServerLevel level, Class<?> type) {
        List<Entity> found = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) if (type.isInstance(entity) && !entity.isRemoved()) found.add(entity);
        return found;
    }

    /** Tests of this class run in the same tick, so each one only removes what it made near its own plot. */
    private static List<Entity> near(ServerLevel level, GameTestHelper helper, Class<?> type) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        List<Entity> found = new ArrayList<>();
        for (Entity entity : of(level, type)) if (entity.blockPosition().closerThan(origin, 40D)) found.add(entity);
        return found;
    }

    private static void clear(ServerLevel level, GameTestHelper helper) {
        for (Class<?> type : new Class<?>[]{EntityBomber.class, BombletZetaEntity.class, EntityBoxcar.class}) {
            for (Entity entity : near(level, helper, type)) entity.discard();
        }
    }

    @GameTest(template = "empty")
    public static void callerItemsAndRecipesExist(GameTestHelper helper) {
        for (String id : Tools6.CALLER_IDS) {
            if (Tools6.item(id) == null) { helper.fail("Missing item " + id); return; }
        }
        for (String id : new String[]{"bomb_caller", "bomb_caller_napalm", "bomb_caller_gas", "bomb_caller_atomic"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id)).isEmpty()) {
                helper.fail("Missing recipe " + id); return;
            }
        }
        if (Tools6.item("bomb_caller_atomic").isFoil(new ItemStack(Tools6.item("bomb_caller_atomic")))
                == Tools6.item("bomb_caller").isFoil(new ItemStack(Tools6.item("bomb_caller")))) {
            helper.fail("Only the atomic and later designators glow"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bomberFactoriesMatchTheOriginalTable(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int[][] expected = {
                // type: start, stop, rate
                {0, 50, 100, 2}, {1, 50, 100, 5}, {2, 50, 100, 4}, {3, 75, 125, 1},
                {4, 60, 70, 65}, {5, 50, 150, 10}, {6, 50, 150, 10}, {7, 75, 125, 1}};
        BlockPos target = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int[] row : expected) {
            EntityBomber bomber = EntityBomber.statFac(level, row[0], target.getX(), target.getY(), target.getZ());
            if (bomber.type != row[0] || bomber.bombStart != row[1] || bomber.bombStop != row[2]
                    || bomber.bombRate != row[3] || bomber.timer != 200) {
                helper.fail("Bomber type " + row[0] + " has the wrong schedule"); return;
            }
            double dx = bomber.getX() - target.getX();
            double dz = bomber.getZ() - target.getZ();
            if (Math.abs(Math.sqrt(dx * dx + dz * dz) - 200D) > 0.01D || Math.abs(bomber.getY() - (target.getY() + 50D)) > 1.0E-6D) {
                helper.fail("Bomber type " + row[0] + " does not start 200 blocks out and 50 up"); return;
            }
            double speed = bomber.getDeltaMovement().horizontalDistance();
            if (Math.abs(speed - 2D) > 1.0E-6D || bomber.getDeltaMovement().y != 0D) {
                helper.fail("Bomber type " + row[0] + " does not fly level at two blocks per tick"); return;
            }
            // Heading: it flies towards the target.
            if (bomber.getDeltaMovement().x * -dx + bomber.getDeltaMovement().z * -dz <= 0D) {
                helper.fail("Bomber type " + row[0] + " flies away from the target"); return;
            }
            int style = bomber.getStyle();
            boolean ok = switch (row[0]) {
                case 4 -> style >= 5 && style <= 8;
                case 5 -> style == 4;
                case 6, 7 -> style == 6;
                default -> style >= 0 && style <= 8;
            };
            if (!ok) { helper.fail("Bomber type " + row[0] + " got style " + style); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void carpetBomberDropsOneBombletEveryOtherTickInItsWindow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        clear(level, helper);
        BlockPos above = helper.absolutePos(new BlockPos(1, 12, 1));
        EntityBomber bomber = EntityBomber.statFac(level, 0, above.getX(), above.getY(), above.getZ());
        bomber.setPos(above.getX() + 0.5D, above.getY(), above.getZ() + 0.5D);
        bomber.setDeltaMovement(0D, 0D, 0D);
        level.addFreshEntity(bomber);
        bomber.tickCount = 40;
        int expected = 0;
        for (int i = 0; i < 70; i++) {
            bomber.tickCount++;
            if (bomber.tickCount > 50 && bomber.tickCount < 100 && bomber.tickCount % 2 == 0) expected++;
            bomber.tick();
        }
        int bomblets = near(level, helper, BombletZetaEntity.class).size();
        clear(level, helper);
        if (expected != 24 || bomblets != expected) {
            helper.fail("Expected 24 bomblets from the carpet bomber, saw " + bomblets + " (computed " + expected + ")");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void otherPayloadsFollowTheirOwnRules(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        clear(level, helper);
        BlockPos above = helper.absolutePos(new BlockPos(1, 12, 1));
        // type -> {entity class kind, count}: atomic one bomblet of type 4, stinger none, boxcar 9 (ticks 60..140), clouds none.
        for (int type : new int[]{3, 4, 5, 6, 7}) {
            EntityBomber bomber = EntityBomber.statFac(level, type, above.getX(), above.getY(), above.getZ());
            bomber.setPos(above.getX() + 0.5D, above.getY(), above.getZ() + 0.5D);
            bomber.setDeltaMovement(0D, 0D, 0D);
            level.addFreshEntity(bomber);
            bomber.tickCount = 40;
            for (int i = 0; i < 120; i++) {
                bomber.tickCount++;
                bomber.tick();
            }
            int zeta = near(level, helper, BombletZetaEntity.class).size();
            int boxcars = near(level, helper, EntityBoxcar.class).size();
            clear(level, helper);
            int wantZeta = type == 4 ? 1 : 0;
            int wantBoxcars = type == 6 ? 9 : 0;
            if (zeta != wantZeta || boxcars != wantBoxcars) {
                helper.fail("Type " + type + " dropped " + zeta + " bomblets and " + boxcars + " boxcars"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aShotDownBomberStopsBombingAndFalls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        clear(level, helper);
        BlockPos above = helper.absolutePos(new BlockPos(1, 12, 1));
        EntityBomber bomber = EntityBomber.statFac(level, 0, above.getX(), above.getY(), above.getZ());
        bomber.setPos(above.getX() + 0.5D, above.getY(), above.getZ() + 0.5D);
        bomber.setDeltaMovement(0D, 0D, 0D);
        level.addFreshEntity(bomber);
        if (!bomber.hurt(level.damageSources().generic(), 10F) || bomber.getHealth() != 40F || !bomber.isPickable()) {
            helper.fail("Ten damage should leave forty health"); return;
        }
        bomber.hurt(level.damageSources().generic(), 100F);
        if (bomber.getHealth() > 0F || bomber.isPickable()) { helper.fail("The bomber should be down"); return; }
        bomber.tickCount = 60;
        double y = bomber.getY();
        bomber.tick();
        if (Math.abs(bomber.getDeltaMovement().y + 0.025D) > 1.0E-9D || bomber.getY() > y + 1.0E-9D) {
            helper.fail("A downed bomber falls with 0.025 of gravity"); return;
        }
        if (!near(level, helper, BombletZetaEntity.class).isEmpty()) { helper.fail("A downed bomber drops no bombs"); return; }
        clear(level, helper);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void bomberSavesAndLoads(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        clear(level, helper);
        BlockPos above = helper.absolutePos(new BlockPos(1, 12, 1));
        EntityBomber bomber = EntityBomber.statFac(level, 2, above.getX(), above.getY(), above.getZ());
        bomber.tickCount = 77;
        var tag = new net.minecraft.nbt.CompoundTag();
        bomber.saveWithoutId(tag);
        EntityBomber copy = new EntityBomber(com.hbm.port.entity.mob2.Mob2Registration.BOMBER.get(), level);
        copy.load(tag);
        if (copy.type != 2 || copy.bombStart != 50 || copy.bombStop != 100 || copy.bombRate != 4 || copy.tickCount != 77
                || copy.getStyle() != bomber.getStyle() || copy.getHealth() != 50F) {
            helper.fail("Bomber state did not survive save and load"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void designatorCallsInABomberAndSpendsItself(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        net.minecraft.world.entity.player.Player player = helper.makeMockSurvivalPlayer();
        BlockPos floor = helper.absolutePos(new BlockPos(1, 0, 1));
        level.setBlockAndUpdate(floor, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        player.moveTo(floor.getX() + 0.5D, floor.getY() + 3D, floor.getZ() + 0.5D, 0F, 90F);
        ItemStack stack = new ItemStack(Tools6.item("bomb_caller_napalm"));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var outcome = stack.getItem().use(level, player, InteractionHand.MAIN_HAND);
        if (!outcome.getResult().consumesAction() || !stack.isEmpty()) {
            helper.fail("The designator should be used up: " + outcome.getResult() + " " + stack); return;
        }
        // The plane starts 200 blocks out, in a chunk that only becomes accessible a few ticks after the ticket.
        helper.runAfterDelay(15, () -> {
            EntityBomber last = Tools6.lastBomber;
            int type = last == null ? -1 : last.type;
            boolean alive = last != null && !last.isRemoved();
            String state = last == null ? "none" : last.position() + " removed=" + last.getRemovalReason() + " ticks=" + last.tickCount
                    + " chunkLoaded=" + level.hasChunk(last.chunkPosition().x, last.chunkPosition().z);
            if (last != null) last.discard();
            if (!alive || type != 1) {
                helper.fail("The napalm designator should call in one living type 1 bomber: type=" + type + " last=" + state);
                return;
            }
            helper.succeed();
        });
    }
}
