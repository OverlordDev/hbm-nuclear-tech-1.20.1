package com.hbm.port.block.machines4;

import com.hbm.port.block.bomb.nuke.NukeMK3Explosion;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("hbm")
@PrefixGameTestTemplate(false)
public final class Machines4GameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static ItemStack item(String name) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", name)));
    }

    private static TeleporterEntity place(GameTestHelper h) {
        h.setBlock(POS, Machines4Registration.TELEPORTER.get());
        return (TeleporterEntity) h.getBlockEntity(POS);
    }

    private static void use(Player player, BlockPos pos) {
        player.getMainHandItem().getItem().useOn(new UseOnContext(player, HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    @GameTest(template = "empty", batch = "machines4") public static void machines4Values(GameTestHelper h) {
        for (var ref : List.of(Machines4Registration.ARMOR, Machines4Registration.WEAPON, Machines4Registration.TELEPORTER,
                Machines4Registration.ANCHOR, Machines4Registration.JAMMER)) {
            Block b = ref.get();
            var state = b.defaultBlockState();
            var pos = h.absolutePos(POS);
            h.assertTrue(item(ref.getId().getPath()).is(b.asItem()), "block item " + ref.getId());
            h.assertTrue(state.getDestroySpeed(h.getLevel(), pos) == 5 && b.getExplosionResistance() == (ref == Machines4Registration.JAMMER ? 200 : 10), "strength");
            h.assertTrue(state.getLightEmission() == 0 && state.getSoundType() == SoundType.STONE && state.isCollisionShapeFullBlock(h.getLevel(), pos), "physical properties");
            var drops = Block.getDrops(state, h.getLevel(), pos, null);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(b.asItem()) && drops.get(0).getCount() == 1, "self drop " + ref.getId());
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines4") public static void machines4Recipes(GameTestHelper h) {
        for (String name : List.of("machine_armor_table", "machine_weapon_table", "field_disturber", "teleanchor", "linker", "anchor_remote")) {
            var recipe = h.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElseThrow();
            var out = recipe.getResultItem(h.getLevel().registryAccess());
            h.assertTrue(out.is(item(name).getItem()) && !recipe.isIncomplete(), "recipe " + name);
            if (name.equals("anchor_remote")) h.assertTrue(out.hasTag() && out.getTag().contains("charge") && out.getTag().getLong("charge") == 0, "empty recall device");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines4") public static void machines4ArmorSlots(GameTestHelper h) {
        var p = h.makeMockPlayer();
        var menu = new TableMenu(1, p.getInventory(), true);
        h.assertTrue(menu.slots.size() == 50 && menu.getSlot(9).x == 66 && menu.getSlot(49).y == 198, "armor layout");
        menu.getSlot(9).set(new ItemStack(Items.IRON_CHESTPLATE));
        h.assertTrue(menu.getSlot(7).mayPlace(item("heart_piece")) && !menu.getSlot(7).mayPlace(item("scrumpy")) && !menu.getSlot(8).mayPlace(item("serum")), "special rules");
        menu.setCarried(item("heart_piece"));
        menu.clicked(7, 0, ClickType.PICKUP, p);
        menu.clicked(9, 0, ClickType.PICKUP, p);
        ItemStack result = menu.getCarried();
        h.assertTrue(!menu.getSlot(7).hasItem() && result.getTagElement("ntm_armor_mods").contains("mod_slot_7"), "absorb once");
        h.assertTrue(result.getAttributeModifiers(EquipmentSlot.CHEST).get(Attributes.MAX_HEALTH).stream().anyMatch(m -> m.getAmount() == 5), "heart health");
        menu.clicked(9, 0, ClickType.PICKUP, p);
        menu.clicked(7, 0, ClickType.PICKUP, p);
        h.assertTrue(menu.getCarried().is(item("heart_piece").getItem()) && menu.getSlot(9).getItem().getTagElement("ntm_armor_mods") == null, "remove upgrade");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines4") public static void machines4ArmorEffects(GameTestHelper h) {
        var p = h.makeMockPlayer();
        var legs = new ItemStack(Items.IRON_LEGGINGS);
        p.setItemSlot(EquipmentSlot.LEGS, legs);
        h.assertTrue(ArmorUpgrades.accepts(legs, item("serum"), 7) && ArmorUpgrades.accepts(legs, item("scrumpy"), 7), "leggings");
        ArmorUpgrades.write(legs, 7, item("serum"));
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 20));
        ArmorUpgrades.serum(new net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent(p));
        var strength = p.getEffect(MobEffects.DAMAGE_BOOST);
        h.assertTrue(!p.hasEffect(MobEffects.POISON) && strength != null && strength.getDuration() == 100 && strength.getAmplifier() == 4, "serum");
        ArmorUpgrades.write(legs, 7, item("scrumpy"));
        p.setHealth(1);
        var death = new net.minecraftforge.event.entity.living.LivingDeathEvent(p, p.damageSources().generic());
        ArmorUpgrades.revive(death);
        var resist = p.getEffect(MobEffects.DAMAGE_RESISTANCE);
        h.assertTrue(death.isCanceled() && p.getHealth() == p.getMaxHealth() && resist.getDuration() == 60 && resist.getAmplifier() == 99 && ArmorUpgrades.read(legs, 7).isEmpty(), "one revive");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines4") public static void machines4WeaponConfigs(GameTestHelper h) {
        var p = h.makeMockPlayer();
        var menu = new TableMenu(1, p.getInventory(), false);
        var gun = item("gun_maresleg_akimbo");
        h.assertTrue(menu.slots.size() == 44 && menu.getSlot(6).x == 152 && menu.getSlot(43).y == 216, "weapon layout");
        h.assertTrue(menu.getSlot(7).mayPlace(gun) && !menu.getSlot(7).mayPlace(new ItemStack(Items.BOW)), "host type");
        menu.getSlot(7).set(gun);
        h.assertTrue(!menu.getSlot(0).mayPlace(item("serum")) && menu.clickMenuButton(p, 1) && !menu.clickMenuButton(p, 2) && menu.config.get() == 1, "two configurations");
        menu.quickMoveStack(p, 7);
        h.assertTrue(menu.config.get() == 0 && !menu.getSlot(7).hasItem(), "reset on removal");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines4") public static void machines4TeleLink(GameTestHelper h) {
        var pad = place(h);
        var p = h.makeMockPlayer();
        p.setItemInHand(HAND, item("linker"));
        p.getMainHandItem().setHoverName(net.minecraft.network.chat.Component.literal("Named linker"));
        use(p, pad.getBlockPos());
        h.assertTrue(pad.target.getY() == -1, "unlinked pad");
        var exit = pad.getBlockPos().east(500);
        use(p, exit);
        use(p, pad.getBlockPos());
        h.assertTrue(pad.target.equals(exit) && pad.dimension == h.getLevel().dimension(), "unrestricted exit");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines4") public static void machines4PadPersistence(GameTestHelper h) {
        var pad = place(h);
        h.assertTrue(pad.transferPower(1_500_100) == 100, "capacity");
        pad.link(new BlockPos(-12, 66, 101), Level.NETHER);
        var tag = pad.saveWithoutMetadata();
        h.assertTrue(tag.getInt("x1") == -12 && tag.getInt("y1") == 66 && tag.getInt("z1") == 101 && tag.getInt("dim") == -1 && tag.getLong("power") == 1_500_000, "legacy tag");
        var copy = new TeleporterEntity(pad.getBlockPos(), pad.getBlockState());
        copy.load(tag);
        h.assertTrue(copy.target.equals(pad.target) && copy.dimension == Level.NETHER && copy.getPower() == pad.getPower(), "round trip");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines4") public static void machines4TeleportCost(GameTestHelper h) {
        var pad = place(h);
        var level = h.getLevel();
        BlockPos pos = pad.getBlockPos();
        pad.link(pos.east(), level.dimension());
        var entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, new ItemStack(Items.STONE));
        level.addFreshEntity(entity);
        pad.setPower(999_999);
        TeleporterEntity.tick(level, pos, pad.getBlockState(), pad);
        h.assertTrue(entity.blockPosition().equals(pos.above()) && pad.getPower() == 999_999, "insufficient HE");
        for (int i = 0; i < 2; i++) {
            entity.setPos(Vec3.atCenterOf(pos.above()));
            pad.setPower(1_500_000);
            TeleporterEntity.tick(level, pos, pad.getBlockState(), pad);
            h.assertTrue(entity.position().equals(Vec3.atCenterOf(pos.east().above())) && pad.getPower() == 500_000, "cost and no cooldown");
        }
        entity.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines4") public static void machines4AnchorRecall(GameTestHelper h) {
        var p = h.makeMockPlayer();
        var stack = item("anchor_remote");
        var remote = (AnchorRemote) stack.getItem();
        p.setItemInHand(HAND, stack);
        h.setBlock(POS, Machines4Registration.ANCHOR.get());
        var pos = h.absolutePos(POS);
        use(p, pos);
        h.assertTrue(TeleLink.read(stack.getTag()).equals(pos) && !stack.getTag().contains("dim") && remote.getChargeRate(stack) == 10_000 && remote.getDischargeRate(stack) == 0, "anchor link");
        h.assertTrue(remote.getCharge(stack) == 0, "linking without a charge tag grants no energy");
        remote.setCharge(stack, 9999);
        remote.use(h.getLevel(), p, HAND);
        h.assertTrue(remote.getCharge(stack) == 9999, "failed recall");
        remote.setCharge(stack, 1_000_000);
        remote.use(h.getLevel(), p, HAND);
        h.assertTrue(remote.getCharge(stack) == 990_000 && p.position().equals(Vec3.atBottomCenterOf(pos.above())) && p.fallDistance == 0, "recall");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines4") public static void machines4Jammer(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(POS);
        var center = Vec3.atLowerCornerOf(pos);
        h.setBlock(POS, Machines4Registration.JAMMER.get());
        long start = level.getGameTime();
        h.assertTrue(MachineFieldDisturber.covering(level, center, start) == null, "delayed field");
        h.runAfterDelay(11, () -> {
            h.assertTrue(pos.equals(MachineFieldDisturber.covering(level, center.add(299.99, 0, 0), level.getGameTime())), "inside field");
            h.assertTrue(MachineFieldDisturber.covering(level, center.add(300, 0, 0), level.getGameTime()) == null, "exclusive boundary");
            var effect = NukeMK3Explosion.fleija(level, center.x, center.y, center.z, 1);
            h.assertTrue(!level.addFreshEntity(effect) && effect.isRemoved(), "MK3 canceled");
            level.removeBlock(pos, false);
            h.assertTrue(pos.equals(MachineFieldDisturber.covering(level, center, start + 110)) && MachineFieldDisturber.covering(level, center, start + 111) == null, "100 tick expiry");
            h.succeed();
        });
    }
}
