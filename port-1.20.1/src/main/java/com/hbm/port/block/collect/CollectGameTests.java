package com.hbm.port.block.collect;

import com.hbm.port.HbmPort;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CollectGameTests {
    private static final BlockPos POS = new BlockPos(2, 2, 2);
    private static final String BOBBLES = "none strength perception endurance charisma intelligence agility luck bob frizzle pu238 vt "
            + "doc bluehat pheo adam29 uffr vaer nos drillgon cirno microwave peep mellow abel wolf";

    private static CollectBlock block(CollectType type) {
        return (CollectBlock) ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, type.id));
    }

    private static void variants(GameTestHelper h, String base, String names) {
        int meta = 0;
        for (String name : names.split(" ")) {
            var id = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, meta == 0 ? base : base + "_" + name);
            var b = ForgeRegistries.BLOCKS.getValue(id);
            h.assertTrue(b instanceof CollectBlock c && c.type.meta == meta && c.type.id.equals(id.getPath())
                    && ForgeRegistries.ITEMS.getValue(id) instanceof BlockItem item && item.getBlock() == b && b.asItem() == item,
                    id + " metadata " + meta);
            meta++;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "collect1")
    public static void bobbleRegistry(GameTestHelper h) { variants(h, "bobblehead", BOBBLES); }

    @GameTest(template = "empty", batch = "collect1")
    public static void plushieRegistry(GameTestHelper h) { variants(h, "plushie", "none yomi numbernine hundun derg"); }

    @GameTest(template = "empty", batch = "collect1")
    public static void collectibleValuesAndBounds(GameTestHelper h) {
        var pos = h.absolutePos(POS);
        for (var type : CollectType.values()) {
            var b = block(type);
            var s = b.defaultBlockState();
            var bounds = type.plushie() ? new AABB(BlockPos.ZERO) : new AABB(5.5 / 16, 0, 5.5 / 16, 10.5 / 16, .625, 10.5 / 16);
            h.assertTrue(s.getDestroySpeed(h.getLevel(), pos) == 0 && b.getExplosionResistance() == 0 && !s.canOcclude()
                    && s.getSoundType() == (type.plushie() ? SoundType.WOOL : SoundType.STONE), type.id + " properties");
            h.assertTrue(s.getShape(h.getLevel(), pos).bounds().equals(bounds)
                    && s.getCollisionShape(h.getLevel(), pos).bounds().equals(bounds), type.id + " bounds");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "collect1")
    public static void collectibleYawAndRotation(GameTestHelper h) {
        var player = h.makeMockPlayer();
        var pos = h.absolutePos(POS);
        for (var type : List.of(CollectType.WOLF, CollectType.DERG)) {
            var b = block(type);
            for (int i = 0; i < 16; i++) {
                player.setYRot(i * 22.5F - 180);
                var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
                var s = b.getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(b), hit));
                h.assertTrue(s.getValue(CollectBlock.ROTATION) == i
                        && s.rotate(Rotation.CLOCKWISE_90).getValue(CollectBlock.ROTATION) == (i + 4) % 16, type.id + " angle " + i);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "collect1")
    public static void collectibleInteractionAndPick(GameTestHelper h) {
        var pos = h.absolutePos(POS);
        var player = h.makeMockPlayer();
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        for (var type : CollectType.values()) {
            var b = block(type);
            h.setBlock(POS, b);
            var s = h.getLevel().getBlockState(pos);
            h.assertTrue(h.getLevel().getBlockEntity(pos) instanceof CollectBlock.Display
                    && s.getCloneItemStack(hit, h.getLevel(), pos, player).is(b.asItem()), type.id + " pick");
            h.assertTrue(s.use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction(), type.id + " use");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "collect1")
    public static void plushieInscriptions(GameTestHelper h) {
        var texts = List.of("Hi! Can I be your rabbit friend?", "None of y'all deserve coal.", "混沌", "Squeeze him.");
        for (var type : List.of(CollectType.YOMI, CollectType.NUMBERNINE, CollectType.HUNDUN, CollectType.DERG)) {
            var lines = new ItemStack(block(type)).getTooltipLines(h.makeMockPlayer(), TooltipFlag.Default.NORMAL);
            h.assertTrue(lines.stream().anyMatch(line -> line.getString().equals(texts.get(type.meta - 1))), type.id + " tooltip");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "collect1")
    public static void collectibleHarvest(GameTestHelper h) { harvest(h, false); }

    @GameTest(template = "empty", batch = "collect1")
    public static void collectibleCreativeBreak(GameTestHelper h) { harvest(h, true); }

    private static void harvest(GameTestHelper h, boolean creative) {
        var level = h.getLevel();
        var pos = h.absolutePos(POS);
        Player player = new Player(level, pos, 0, new GameProfile(UUID.randomUUID(), "collect")) {
            @Override public boolean isCreative() { return creative; }
            @Override public boolean isSpectator() { return false; }
        };
        for (var type : CollectType.values()) {
            var b = block(type);
            h.setBlock(POS, b);
            var state = level.getBlockState(pos);
            var entity = level.getBlockEntity(pos);
            h.assertTrue(Block.getDrops(state, level, pos, entity).isEmpty(), type.id + " ordinary loot");
            b.playerWillDestroy(level, pos, state, player);
            level.removeBlock(pos, false);
            if (!creative) b.playerDestroy(level, player, pos, state, entity, ItemStack.EMPTY);
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos), item -> item.isAlive());
            h.assertTrue(drops.size() == (creative ? 0 : 1), type.id + " harvest count " + drops.size());
            for (var item : drops) {
                h.assertTrue(item.getItem().is(b.asItem()) && item.getItem().getCount() == 1
                        && item.position().equals(Vec3.atBottomCenterOf(pos)) && item.getDeltaMovement().equals(Vec3.ZERO), type.id + " drop");
                item.discard();
            }
        }
        h.succeed();
    }
}
