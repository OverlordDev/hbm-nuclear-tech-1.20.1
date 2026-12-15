package com.hbm.port.block.radio;

import com.hbm.port.HbmPort;
import com.hbm.port.block.bomb.ChargeBlockEntity;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import com.hbm.port.block.bomb.nuke.NukeBomb2Registration;
import com.hbm.port.machine.rbmk.RbmkRtty;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RadioGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static BlockPos pos(GameTestHelper h) { return h.absolutePos(POS); }
    private static BlockHitResult hit(BlockPos p) { return new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false); }
    private static ResourceLocation id(String name) { return new ResourceLocation("hbm", name); }

    private static double cx(BlockPos p) { return p.getX() + 0.5; }
    private static double cy(BlockPos p) { return p.getY() + 0.5; }
    private static double cz(BlockPos p) { return p.getZ() + 0.5; }

    private static Zombie zombie(GameTestHelper h, double x, double y, double zv) {
        Zombie z = EntityType.ZOMBIE.create(h.getLevel());
        h.assertTrue(z != null, "zombie type");
        z.setPos(x, y, zv);
        z.setNoAi(true);
        h.getLevel().addFreshEntity(z);
        return z;
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void registrationValuesLootAndRecipes(GameTestHelper h) {
        String[] ids = {"broadcaster_pc", "radio_autocal", "radio_telex", "radiobox", "radiorec", "tape_recorder",
                "oc_cable_paintable", "logic_block", "logic_block_invis"};
        float[][] strength = {{5, 15}, {3, 10}, {3, 10}, {5, 10}, {5, 10}, {5, 15}, {5, 10}, {5, 10}, {5, 10}};
        boolean[] tool = {true, true, false, true, true, true, true, true, true};
        boolean[] drops = {true, true, true, true, true, true, true, false, false};
        BlockPos p = pos(h);
        for (int i = 0; i < ids.length; i++) {
            ResourceLocation rl = id(ids[i]);
            Block block = ForgeRegistries.BLOCKS.getValue(rl);
            h.assertTrue(block != null && block == BuiltInRegistries.BLOCK.get(rl), ids[i] + " block");
            h.assertTrue(ForgeRegistries.ITEMS.getValue(rl) == block.asItem(), ids[i] + " item");
            BlockState state = block.defaultBlockState();
            h.assertTrue(state.getDestroySpeed(h.getLevel(), p) == strength[i][0]
                    && block.getExplosionResistance() == strength[i][1], ids[i] + " strength");
            h.assertTrue(state.getSoundType() == SoundType.STONE && state.requiresCorrectToolForDrops() == tool[i], ids[i] + " sound/tool");
            h.assertTrue(state.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, id("radio1_mineable"))), ids[i] + " tag");
            if (drops[i]) {
                h.assertTrue(block.getLootTable().equals(id("blocks/" + ids[i])), ids[i] + " loot id");
                var dropped = Block.getDrops(state, h.getLevel(), p, null);
                h.assertTrue(dropped.size() == 1 && dropped.get(0).is(block.asItem()) && dropped.get(0).getCount() == 1, ids[i] + " drop");
            } else {
                h.assertTrue(block.getLootTable().equals(net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY), ids[i] + " no loot");
            }
        }
        for (String part : new String[]{"radio_autocal_part", "radio_telex_part"}) {
            ResourceLocation rl = id(part);
            Block block = ForgeRegistries.BLOCKS.getValue(rl);
            h.assertTrue(block != null && block == (part.equals("radio_autocal_part") ? RadioRegistration.AUTOCAL_PART.get() : RadioRegistration.TELEX_PART.get()),
                    part + " hidden block");
            h.assertTrue(!ForgeRegistries.ITEMS.containsKey(rl), part + " has no item");
            h.assertTrue(block.getLootTable().equals(net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY), part + " no loot");
        }
        h.assertTrue(RadioRegistration.AUTOCAL_ENTITY.get().isValid(RadioRegistration.AUTOCAL.get().defaultBlockState()), "autocal BE");
        h.assertTrue(RadioRegistration.TELEX_ENTITY.get().isValid(RadioRegistration.TELEX.get().defaultBlockState()), "telex BE");
        h.assertTrue(RadioRegistration.LOGIC_ENTITY.get().isValid(RadioRegistration.LOGIC.get().defaultBlockState())
                && RadioRegistration.LOGIC_ENTITY.get().isValid(RadioRegistration.LOGIC_INVIS.get().defaultBlockState()), "logic BE");
        h.assertTrue(RadioRegistration.TAPE_RECORDER_ENTITY.get().isValid(RadioRegistration.TAPE_RECORDER.get().defaultBlockState()), "tape BE");
        var recipes = h.getLevel().getRecipeManager();
        Object[][] recipeTable = {{"radio_telex", 2}, {"radio_autocal", 1}, {"oc_cable_paintable", 16}, {"tape_recorder", 4},
                {"radiobox", 1}, {"radiorec", 1}};
        for (Object[] entry : recipeTable) {
            ItemStack out = recipes.byKey(id((String) entry[0])).orElseThrow().getResultItem(h.getLevel().registryAccess());
            h.assertTrue(out.is(ForgeRegistries.ITEMS.getValue(id((String) entry[0]))) && out.getCount() == (int) entry[1], "recipe " + entry[0]);
        }
        for (String noRecipe : new String[]{"broadcaster_pc", "logic_block", "logic_block_invis"}) {
            h.assertTrue(recipes.byKey(id(noRecipe)).isEmpty(), noRecipe + " has no recipe");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void broadcasterEffectsShapeAndDamage(GameTestHelper h) {
        BlockPos p = pos(h);
        BlockState north = RadioRegistration.BROADCASTER.get().defaultBlockState().setValue(BroadcasterBlock.FACING, Direction.NORTH);
        AABB ns = north.getShape(h.getLevel(), p).bounds();
        h.assertTrue(ns.minX == 1 / 16D && ns.minY == 0 && ns.minZ == 4 / 16D && ns.maxX == 15 / 16D && ns.maxY == 10 / 16D && ns.maxZ == 12 / 16D, "NS shape");
        BlockState east = north.setValue(BroadcasterBlock.FACING, Direction.EAST);
        AABB ew = east.getCollisionShape(h.getLevel(), p).bounds();
        h.assertTrue(ew.minX == 4 / 16D && ew.minZ == 1 / 16D && ew.maxX == 12 / 16D && ew.maxZ == 15 / 16D && ew.maxY == 10 / 16D, "EW shape");
        h.setBlock(POS, north);
        BroadcasterEntity broadcaster = (BroadcasterEntity) h.getBlockEntity(POS);
        Zombie near = zombie(h, cx(p) + 5, cy(p), cz(p));
        Zombie far = zombie(h, cx(p) + 20, cy(p), cz(p));
        Zombie outside = zombie(h, cx(p) + 26, cy(p), cz(p));
        float before = near.getHealth();
        broadcaster.tick();
        h.assertTrue(Math.abs((before - near.getHealth()) - (15 - 5) / 15F * 10F) < 0.01F, "broadcast damage " + (before - near.getHealth()));
        var source = near.getLastDamageSource();
        h.assertTrue(source != null && source.is(RadioDamage.BROADCAST) && source.is(DamageTypeTags.BYPASSES_ARMOR)
                && source.is(DamageTypeTags.BYPASSES_EFFECTS), "broadcast damage type");
        MobEffectInstance nausea = near.getEffect(MobEffects.CONFUSION);
        h.assertTrue(nausea != null && nausea.getDuration() == 300 && nausea.getAmplifier() == 0, "near confusion");
        h.assertTrue(far.getHealth() == far.getMaxHealth() && far.getEffect(MobEffects.CONFUSION) != null, "far confusion only");
        h.assertTrue(outside.getActiveEffects().isEmpty() && outside.getHealth() == outside.getMaxHealth(), "outside radius");
        near.removeEffect(MobEffects.CONFUSION);
        near.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 50, 0));
        broadcaster.tick();
        h.assertTrue(near.getEffect(MobEffects.CONFUSION).getDuration() > 50, "short confusion refreshed");
        far.removeEffect(MobEffects.CONFUSION);
        far.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 150, 0));
        broadcaster.tick();
        h.assertTrue(far.getEffect(MobEffects.CONFUSION).getDuration() <= 150, "long confusion not refreshed");
        near.discard();
        far.discard();
        outside.discard();
        h.getLevel().removeBlock(p, false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void radioboxShapesToggleBatteryAndEnergy(GameTestHelper h) {
        BlockPos p = pos(h);
        Block block = RadioRegistration.RADIOBOX.get();
        BlockState base = block.defaultBlockState();
        AABB north = base.setValue(RadioboxBlock.FACING, Direction.NORTH).getShape(h.getLevel(), p).bounds();
        h.assertTrue(north.minX == 4 / 16D && north.minY == 1 / 16D && north.minZ == 11 / 16D && north.maxX == 12 / 16D
                && north.maxY == 15 / 16D && north.maxZ == 16 / 16D, "north shape");
        AABB south = base.setValue(RadioboxBlock.FACING, Direction.SOUTH).getShape(h.getLevel(), p).bounds();
        h.assertTrue(south.minZ == 0 && south.maxZ == 5 / 16D, "south shape");
        AABB west = base.setValue(RadioboxBlock.FACING, Direction.WEST).getShape(h.getLevel(), p).bounds();
        h.assertTrue(west.minX == 11 / 16D && west.maxX == 1 && west.minZ == 4 / 16D && west.maxZ == 12 / 16D, "west shape");
        AABB east = base.setValue(RadioboxBlock.FACING, Direction.EAST).getShape(h.getLevel(), p).bounds();
        h.assertTrue(east.minX == 0 && east.maxX == 5 / 16D, "east shape");
        h.setBlock(POS, base.setValue(RadioboxBlock.FACING, Direction.NORTH).setValue(RadioboxBlock.ON, false));
        RadioboxEntity box = (RadioboxEntity) h.getBlockEntity(POS);
        Player player = h.makeMockPlayer();
        player.setItemInHand(HAND, new ItemStack(NukeBomb2Registration.BATTERY_SPARK.get()));
        InteractionResult used = box.getBlockState().use(h.getLevel(), player, HAND, hit(p));
        h.assertTrue(used.consumesAction() && player.getItemInHand(HAND).isEmpty() && box.infinite, "battery install");
        h.assertTrue(box.getMaxPower() == 500000 && box.isLoaded() && box.getPower() == 0, "energy receiver basics");
        h.getLevel().removeBlock(p, false);
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(2));
        h.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(NukeBomb2Registration.BATTERY_SPARK.get())), "battery dropped on break");

        h.setBlock(POS, base.setValue(RadioboxBlock.FACING, Direction.NORTH).setValue(RadioboxBlock.ON, false));
        RadioboxEntity box2 = (RadioboxEntity) h.getBlockEntity(POS);
        player.setItemInHand(HAND, ItemStack.EMPTY);
        box2.setPower(50000);
        box2.getBlockState().use(h.getLevel(), player, HAND, hit(p));
        h.assertTrue(h.getLevel().getBlockState(p).getValue(RadioboxBlock.ON), "toggled on");
        Zombie target = zombie(h, cx(p) + 2, cy(p), cz(p));
        target.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
        Zombie outside = zombie(h, cx(p) + 17, cy(p), cz(p));
        box2.tick();
        h.assertTrue(box2.getPower() == 25000, "drains 25000 HE");
        h.assertTrue(target.isDeadOrDying() || target.getHealth() <= 0, "enervation ignores armor and resistance");
        var source = target.getLastDamageSource();
        h.assertTrue(source != null && source.is(RadioDamage.ENERVATION) && source.is(DamageTypeTags.BYPASSES_ARMOR)
                && source.is(DamageTypeTags.BYPASSES_EFFECTS), "enervation damage type");
        h.assertTrue(outside.getHealth() == outside.getMaxHealth(), "outside range");
        box2.tick();
        h.assertTrue(box2.getPower() == 0, "second tick drains rest");
        Zombie noPower = zombie(h, cx(p) + 2, cy(p), cz(p) + 2);
        box2.tick();
        h.assertTrue(noPower.getHealth() == noPower.getMaxHealth(), "no damage without power");
        box2.infinite = true;
        box2.tick();
        h.assertTrue(noPower.isDeadOrDying() || noPower.getHealth() <= 0, "infinite mode fires without power");
        box2.getBlockState().use(h.getLevel(), player, HAND, hit(p));
        h.assertTrue(!h.getLevel().getBlockState(p).getValue(RadioboxBlock.ON), "toggled off");
        box2.infinite = false;
        box2.setPower(25000);
        Zombie offMob = zombie(h, cx(p) + 2, cy(p), cz(p));
        box2.tick();
        h.assertTrue(box2.getPower() == 25000 && offMob.getHealth() == offMob.getMaxHealth(), "off does nothing");
        player.setShiftKeyDown(true);
        h.assertTrue(box2.getBlockState().use(h.getLevel(), player, HAND, hit(p)) == InteractionResult.PASS, "sneak passes");
        target.discard();
        outside.discard();
        noPower.discard();
        offMob.discard();
        h.getLevel().removeBlock(p, false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void radiorecNotesControlAndNbt(GameTestHelper h) {
        BlockPos p = pos(h);
        BlockState state = RadioRegistration.RADIOREC.get().defaultBlockState().setValue(RadioRecBlock.FACING, Direction.NORTH);
        h.assertTrue(state.getShape(h.getLevel(), p).bounds().minX == 1 / 16D && state.getShape(h.getLevel(), p).bounds().maxZ == 12 / 16D, "rec NS shape");
        h.setBlock(POS, state);
        RadioRecEntity rec = (RadioRecEntity) h.getBlockEntity(POS);
        CompoundTag edit = new CompoundTag();
        edit.putString("channel", "music.one");
        edit.putBoolean("isOn", true);
        rec.applyControl(edit);
        h.assertTrue("music.one".equals(rec.channel) && rec.isOn, "control edit");
        CompoundTag saved = rec.saveWithoutMetadata();
        h.assertTrue("music.one".equals(saved.getString("channel")) && saved.getBoolean("isOn"), "rec nbt keys");
        RadioRecEntity copy = new RadioRecEntity(p, state);
        copy.load(saved);
        h.assertTrue("music.one".equals(copy.channel) && copy.isOn, "rec nbt roundtrip");

        List<RadioNotes.Beat> beats = RadioNotes.translate("0:6:1-4:1:0-2:2:2-3:3:0-1:11:2");
        h.assertTrue(beats.size() == 5, "five beats");
        h.assertTrue(beats.get(0).instrument() == RadioNotes.Instrument.PIANO && beats.get(0).note() == RadioNotes.Note.C
                && beats.get(0).octave() == RadioNotes.Octave.MID, "first beat");
        h.assertTrue(beats.get(1).instrument() == RadioNotes.Instrument.BASSGUITAR && beats.get(1).note() == RadioNotes.Note.G, "second beat");
        h.assertTrue(Math.abs(RadioNotes.pitch(RadioNotes.Note.C, RadioNotes.Octave.MID) - (float) Math.pow(2.0, 0.5)) < 1e-6F, "C mid pitch");
        h.assertTrue(Math.abs(RadioNotes.pitch(RadioNotes.Note.C, RadioNotes.Octave.LOW) - (float) Math.pow(2.0, -0.5)) < 1e-6F, "C low pitch");
        h.assertTrue(RadioNotes.sound(RadioNotes.Instrument.PIANO) == net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HARP.value()
                && RadioNotes.sound(RadioNotes.Instrument.BASSDRUM) == net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASEDRUM.value()
                && RadioNotes.sound(RadioNotes.Instrument.SNARE) == net.minecraft.sounds.SoundEvents.NOTE_BLOCK_SNARE.value()
                && RadioNotes.sound(RadioNotes.Instrument.CLICKS) == net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value()
                && RadioNotes.sound(RadioNotes.Instrument.BASSGUITAR) == net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), "instrument sounds");
        h.assertTrue(RadioNotes.translate("not:a:beat").isEmpty() && RadioNotes.translate("9:0:0").isEmpty(), "invalid beats");

        RbmkRtty.broadcast(h.getLevel(), "music.one", "0:6:1");
        RbmkRtty.publish(h.getLevel());
        rec.tick();
        h.assertTrue(rec.getLevel().getBlockEntity(p) == rec, "tick with a fresh queued message");
        h.getLevel().removeBlock(p, false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void tapeRecorderRotationAndShape(GameTestHelper h) {
        BlockPos p = pos(h);
        BlockState state = RadioRegistration.TAPE_RECORDER.get().defaultBlockState().setValue(TapeRecorderBlock.FACING, Direction.NORTH);
        h.setBlock(POS, state);
        h.assertTrue(Block.isShapeFullBlock(state.getShape(h.getLevel(), p)), "tape full block shape");
        TapeRecorderEntity tape = (TapeRecorderEntity) h.getBlockEntity(POS);
        h.assertTrue(tape != null && tape.getRotation() == 0, "unpowered rotation");
        h.getLevel().setBlock(p.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        h.assertTrue(tape.getRotation() == 3 && tape.getRotation() == 6, "powered increments by 3");
        int last = 6;
        for (int i = 0; i < 118; i++) last = tape.getRotation();
        h.assertTrue(last == 360 - 360, "wrap at 360");
        h.getLevel().setBlock(p.east(), Blocks.AIR.defaultBlockState(), 3);
        h.assertTrue(tape.getRotation() == 0, "resets unpowered");
        h.getLevel().setBlock(p.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        h.assertTrue(tape.getRotation() == 3, "restarts at 3");
        h.getLevel().removeBlock(p.east(), false);
        h.getLevel().removeBlock(p, false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void ocCablePaintDyeToolsAndNbt(GameTestHelper h) {
        BlockPos p = pos(h);
        BlockState state = RadioRegistration.OC_CABLE.get().defaultBlockState();
        h.setBlock(POS, state);
        OcCableEntity cable = (OcCableEntity) h.getBlockEntity(POS);
        Player player = h.makeMockPlayer();
        player.setItemInHand(HAND, new ItemStack(Items.STONE));
        h.assertTrue(state.use(h.getLevel(), player, HAND, hit(p)).consumesAction(), "paint click");
        h.assertTrue(cable.block == Blocks.STONE && cable.meta == 0, "painted with stone");
        CompoundTag painted = cable.saveWithoutMetadata();
        h.assertTrue(painted.getInt("block") == BuiltInRegistries.BLOCK.getId(Blocks.STONE) && painted.contains("meta")
                && painted.getInt("dyeColor") == OcCableEntity.OCColors.LIGHTGRAY.getColor(), "painted nbt");
        player.setItemInHand(HAND, new ItemStack(Items.DIRT));
        h.assertTrue(state.use(h.getLevel(), player, HAND, hit(p)) == InteractionResult.PASS && cable.block == Blocks.STONE, "no repaint");
        OcCableBlock cableBlock = (OcCableBlock) RadioRegistration.OC_CABLE.get();
        h.assertTrue(cableBlock.onToolUse(h.getLevel(), player, p, Direction.UP, 0.5F, 0.5F, 0.5F,
                com.hbm.port.material.tool.special.SpecialToolType.SCREWDRIVER), "screwdriver clears");
        h.assertTrue(cable.block == null && !cable.saveWithoutMetadata().contains("block") && cable.saveWithoutMetadata().contains("meta"), "cleared nbt");
        player.setItemInHand(HAND, new ItemStack(Items.RED_DYE));
        h.assertTrue(state.use(h.getLevel(), player, HAND, hit(p)) == InteractionResult.PASS, "dye falls through to pass");
        h.assertTrue(cable.getColor() == 0xB3312C, "red dye color");
        player.setItemInHand(HAND, new ItemStack(Items.LIGHT_GRAY_DYE));
        state.use(h.getLevel(), player, HAND, hit(p));
        h.assertTrue(cable.getColor() == 0xABABAB, "light gray dye color");
        player.setItemInHand(HAND, new ItemStack(Items.STICK));
        state.use(h.getLevel(), player, HAND, hit(p));
        h.assertTrue(cable.getColor() == 0xABABAB, "non dye ignored");
        boolean hidden = h.getLevel().getBlockState(p).getValue(OcCableBlock.HIDDEN);
        h.assertTrue(cableBlock.onToolUse(h.getLevel(), player, p, Direction.UP, 0.5F, 0.5F, 0.5F,
                com.hbm.port.material.tool.special.SpecialToolType.DEFUSER), "defuser");
        h.assertTrue(h.getLevel().getBlockState(p).getValue(OcCableBlock.HIDDEN) != hidden, "hidden toggled");
        cableBlock.onToolUse(h.getLevel(), player, p, Direction.UP, 0.5F, 0.5F, 0.5F,
                com.hbm.port.material.tool.special.SpecialToolType.DEFUSER);
        h.assertTrue(h.getLevel().getBlockState(p).getValue(OcCableBlock.HIDDEN) == hidden, "hidden toggles back");
        player.setItemInHand(HAND, new ItemStack(Items.DIRT));
        state.use(h.getLevel(), player, HAND, hit(p));
        CompoundTag settings = cable.getSettings();
        h.assertTrue(settings.getInt("paintblock") == BuiltInRegistries.BLOCK.getId(Blocks.DIRT) && settings.contains("paintmeta"), "settings");
        CompoundTag paste = new CompoundTag();
        paste.putInt("paintblock", BuiltInRegistries.BLOCK.getId(Blocks.COBBLESTONE));
        paste.putInt("paintmeta", 0);
        paste.putInt("dyeColor", OcCableEntity.OCColors.PURPLE.getColor());
        cable.pasteSettings(paste, 0, h.getLevel(), player, p.getX(), p.getY(), p.getZ());
        h.assertTrue(cable.block == Blocks.COBBLESTONE && cable.getColor() == 0x7B2FBE, "paste settings");
        CompoundTag onlyColor = new CompoundTag();
        onlyColor.putInt("dyeColor", OcCableEntity.OCColors.CYAN.getColor());
        cable.pasteSettings(onlyColor, 0, h.getLevel(), player, p.getX(), p.getY(), p.getZ());
        h.assertTrue(cable.block == Blocks.COBBLESTONE && cable.getColor() == 0x7B2FBE, "paste needs paintblock");
        CompoundTag reload = new CompoundTag();
        reload.putInt("block", BuiltInRegistries.BLOCK.getId(Blocks.GOLD_BLOCK));
        reload.putInt("meta", 7);
        reload.putInt("dyeColor", OcCableEntity.OCColors.BLUE.getColor());
        OcCableEntity loaded = new OcCableEntity(p, state);
        loaded.load(reload);
        h.assertTrue(loaded.block == Blocks.GOLD_BLOCK && loaded.meta == 7 && loaded.getColor() == 0x6666FF, "cable nbt load");
        h.assertTrue(OcCableEntity.OCColors.fromInt(123456) == OcCableEntity.OCColors.NONE, "unknown color maps to none");
        h.getLevel().removeBlock(p, false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void logicBlockApiOrderingInteractionAndNbt(GameTestHelper h) {
        BlockPos p = pos(h);
        BlockState state = RadioRegistration.LOGIC.get().defaultBlockState();
        h.setBlock(POS, state);
        LogicBlock.TileEntityLogicBlock logic = (LogicBlock.TileEntityLogicBlock) h.getBlockEntity(POS);
        h.assertTrue(logic != null && logic.phase == 0 && logic.timer == 0 && "PLAYER_CUBE_5".equals(logic.conditionID)
                && "FODDER_WAVE".equals(logic.actionID) && logic.interactionID == null && logic.direction == null, "defaults");
        List<String> order = new ArrayList<>();
        int[] seenPhase = new int[]{-1};
        logic.action = tile -> {
            order.add("action");
            seenPhase[0] = tile.phase;
        };
        logic.condition = tile -> {
            order.add("condition");
            return tile.phase == 0 || tile.phase == 2;
        };
        logic.tick();
        h.assertTrue(order.equals(List.of("action", "condition")) && seenPhase[0] == 0, "action before condition");
        h.assertTrue(logic.phase == 1 && logic.timer == 0, "phase increments on true");
        logic.tick();
        h.assertTrue(logic.phase == 1 && logic.timer == 1, "timer increments on false");
        logic.phase = 2;
        logic.tick();
        h.assertTrue(logic.phase == 3 && logic.timer == 0, "phase increments and timer resets");

        logic.interaction = null;
        logic.interactionID = "TEST";
        logic.action = tile -> { };
        logic.condition = LogicBlockConditions.EMPTY;
        logic.phase = 0;
        logic.timer = 0;
        logic.tick();
        h.assertTrue(logic.interaction == LogicBlockInteractions.TEST, "interaction resolved from ID");
        Player player = h.makeMockPlayer();
        player.setItemInHand(HAND, new ItemStack(Items.STONE, 2));
        BlockHitResult hit = new BlockHitResult(new Vec3(p.getX() + 0.25, p.getY() + 0.5, p.getZ() + 0.75), Direction.EAST, p, false);
        h.assertTrue(state.use(h.getLevel(), player, HAND, hit).consumesAction(), "interaction use");
        h.assertTrue(logic.phase == 1 && player.getMainHandItem().getCount() == 1, "TEST interaction");
        state.use(h.getLevel(), player, HAND, hit);
        h.assertTrue(logic.phase == 2 && player.getMainHandItem().isEmpty(), "TEST second click");
        state.use(h.getLevel(), player, HAND, hit);
        h.assertTrue(logic.phase == 2, "TEST capped at phase 2");

        Object[] captured = new Object[10];
        logic.interaction = args -> System.arraycopy(args, 0, captured, 0, 10);
        state.use(h.getLevel(), player, HAND, hit);
        h.assertTrue(captured[0] == h.getLevel() && captured[1] == logic && (int) captured[2] == p.getX()
                && (int) captured[3] == p.getY() && (int) captured[4] == p.getZ() && captured[5] == player
                && (int) captured[6] == Direction.EAST.get3DDataValue() && Math.abs((float) captured[7] - 0.25F) < 1e-5F
                && Math.abs((float) captured[8] - 0.5F) < 1e-5F && Math.abs((float) captured[9] - 0.75F) < 1e-5F, "use argument order");

        logic.phase = 7;
        logic.timer = 9;
        logic.actionID = "A";
        logic.conditionID = "C";
        logic.interactionID = "I";
        logic.direction = Direction.WEST;
        logic.disguise = Blocks.STONE;
        logic.disguiseMeta = 3;
        CompoundTag tag = logic.saveWithoutMetadata();
        h.assertTrue(tag.getInt("phase") == 7 && "A".equals(tag.getString("actionID")) && "C".equals(tag.getString("conditionID"))
                && "I".equals(tag.getString("interactionID")) && tag.getInt("direction") == 4
                && "minecraft:stone".equals(tag.getString("disguise")) && tag.getInt("disguiseMeta") == 3
                && !tag.contains("timer"), "logic nbt keys");
        LogicBlock.TileEntityLogicBlock copy = new LogicBlock.TileEntityLogicBlock(p, state);
        copy.load(tag);
        h.assertTrue(copy.phase == 7 && copy.timer == 0 && "A".equals(copy.actionID) && "C".equals(copy.conditionID)
                && "I".equals(copy.interactionID) && copy.direction == Direction.WEST && copy.disguise == Blocks.STONE
                && copy.disguiseMeta == 3, "logic nbt roundtrip");
        copy.direction = null;
        h.assertTrue(copy.saveWithoutMetadata().getInt("direction") == 6, "unknown direction ordinal");

        h.setBlock(new BlockPos(2, 2, 0), state);
        LogicBlock.TileEntityLogicBlock bad = (LogicBlock.TileEntityLogicBlock) h.getBlockEntity(new BlockPos(2, 2, 0));
        bad.actionID = "NOPE";
        bad.tick();
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(new BlockPos(2, 2, 0))).isAir(), "missing action deletes block");
        h.getLevel().removeBlock(p, false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void logicConditionsActionsAndInvis(GameTestHelper h) {
        BlockPos p = pos(h);
        BlockState state = RadioRegistration.LOGIC.get().defaultBlockState();
        h.setBlock(POS, state);
        LogicBlock.TileEntityLogicBlock logic = (LogicBlock.TileEntityLogicBlock) h.getBlockEntity(POS);
        h.assertTrue(LogicBlockConditions.EMPTY.apply(logic) == false, "EMPTY condition");
        h.assertTrue(!LogicBlockConditions.REDSTONE.apply(logic), "redstone unpowered");
        h.getLevel().setBlock(p.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        h.assertTrue(LogicBlockConditions.REDSTONE.apply(logic), "redstone powered");
        h.getLevel().setBlock(p.east(), Blocks.AIR.defaultBlockState(), 3);
        AABB cube5 = LogicBlockConditions.tileBox(p, 5);
        h.assertTrue(cube5.minX == p.getX() - 5 && cube5.maxX == p.getX() + 6 && cube5.minY == p.getY() - 5
                && cube5.maxY == p.getY() + 3 && cube5.minZ == p.getZ() - 5 && cube5.maxZ == p.getZ() + 6, "original inverted Y cube");
        AABB cube3 = LogicBlockConditions.tileBox(p, 3);
        h.assertTrue(cube3.maxY == p.getY() + 1 && cube3.minY == p.getY() - 3, "cube 3 bounds");
        AABB cube25 = LogicBlockConditions.tileBox(p, 25);
        h.assertTrue(cube25.maxY == p.getY() + 23 && cube25.maxX == p.getX() + 26, "cube 25 bounds");

        AABB tall = new AABB(p.getX() - 8, h.getLevel().getMinBuildHeight(), p.getZ() - 8,
                p.getX() + 9, h.getLevel().getMaxBuildHeight(), p.getZ() + 9);
        var beforeIds = new java.util.HashSet<java.util.UUID>();
        for (Zombie z : h.getLevel().getEntitiesOfClass(Zombie.class, tall)) beforeIds.add(z.getUUID());
        logic.actionID = "FODDER_WAVE";
        logic.action = null;
        logic.condition = LogicBlockConditions.EMPTY;
        logic.phase = 1;
        logic.tick();
        List<Zombie> spawnedZombies = new ArrayList<>();
        for (Zombie z : h.getLevel().getEntitiesOfClass(Zombie.class, tall)) {
            if (beforeIds.contains(z.getUUID())) continue;
            if (Math.abs(z.getX() - (p.getX() + 0.5)) <= 5.5 && Math.abs(z.getZ() - (p.getZ() + 0.5)) <= 5.5) spawnedZombies.add(z);
        }
        h.assertTrue(spawnedZombies.size() == 10, "FODDER_WAVE spawned 10 zombies around the block: " + spawnedZombies.size());
        h.assertTrue(h.getLevel().getBlockState(p).is(HbmPort.BLOCK_STEEL.get()), "FODDER_WAVE replaced with block_steel");
        spawnedZombies.forEach(Zombie::discard);

        BlockPos p2 = h.absolutePos(new BlockPos(2, 1, 1));
        h.getLevel().setBlock(p2, state, 3);
        LogicBlock.TileEntityLogicBlock crane = (LogicBlock.TileEntityLogicBlock) h.getLevel().getBlockEntity(p2);
        crane.actionID = "BOMB_CRANE";
        crane.condition = LogicBlockConditions.EMPTY;
        crane.tick();
        h.assertTrue(h.getLevel().getBlockState(p2.above()).is(ExplosivesRegistration.CHARGE_C4.get()), "BOMB_CRANE placed c4");
        BlockEntity charge = h.getLevel().getBlockEntity(p2.above());
        h.assertTrue(charge instanceof ChargeBlockEntity c4 && c4.timer == 1200 && !c4.started, "BOMB_CRANE timer 1200");
        crane.phase = 1;
        crane.tick();
        h.assertTrue(h.getLevel().getBlockState(p2).is(HbmPort.BLOCK_STEEL.get()) && ((ChargeBlockEntity) h.getLevel().getBlockEntity(p2.above())).started,
                "BOMB_CRANE phase 1 starts charge and replaces block");
        h.getLevel().removeBlock(p2.above(), false);
        h.getLevel().removeBlock(p2, false);
        h.getLevel().removeBlock(p, false);

        BlockState invis = RadioRegistration.LOGIC_INVIS.get().defaultBlockState();
        BlockPos p3 = h.absolutePos(new BlockPos(0, 2, 0));
        h.getLevel().setBlock(p3, invis, 3);
        h.assertTrue(state.getRenderShape() == RenderShape.MODEL && invis.getRenderShape() == RenderShape.INVISIBLE, "logic render shapes");
        h.assertTrue(Block.isShapeFullBlock(invis.getCollisionShape(h.getLevel(), p3))
                && Block.isShapeFullBlock(invis.getShape(h.getLevel(), p3)), "invis full cube collision");
        h.assertTrue(Block.getDrops(state, h.getLevel(), p3, null).isEmpty() && Block.getDrops(invis, h.getLevel(), p3, null).isEmpty(), "logic drops nothing");
        h.getLevel().removeBlock(p3, false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void autocalScriptRunControlsAndNbt(GameTestHelper h) {
        BlockPos rel = new BlockPos(1, 1, 1);
        BlockPos p = h.absolutePos(rel);
        BlockState state = RadioRegistration.AUTOCAL.get().defaultBlockState().setValue(RadioAutocalBlock.FACING, Direction.NORTH);
        h.setBlock(rel, state);
        h.getLevel().setBlock(p.above(), RadioRegistration.AUTOCAL_PART.get().defaultBlockState(), 3);
        RadioAutocalEntity autocal = (RadioAutocalEntity) h.getBlockEntity(rel);
        CompoundTag load = new CompoundTag();
        load.putString("payload", "clockspeed 20\nbuffer 5\nsave a\nevalr $a$ * 3 + 1\nsend chan1\nendtick\nbuffer hello\nsend chan2\nshutdown");
        autocal.applyControl(load);
        CompoundTag on = new CompoundTag();
        on.putBoolean("on", true);
        autocal.applyControl(on);
        h.assertTrue(autocal.isOn && autocal.script.length == 9, "script loaded and switched on");
        autocal.tick();
        h.assertTrue(autocal.isOn && autocal.ctx.clockSpeed == 20 && autocal.ctx.current == 6, "endtick stops at line 6");
        h.assertTrue("5".equals(autocal.ctx.variables.getString("a")), "variable saved");
        h.assertTrue("Buffer: 16".equals(autocal.history[0]), "buffer history " + autocal.history[0]);
        h.assertTrue("5: endtick".equals(autocal.history[5]), "last history line " + autocal.history[5]);
        RbmkRtty.publish(h.getLevel());
        h.assertTrue("16".equals(RbmkRtty.listen(h.getLevel(), "chan1").signal.toString()), "chan1 signal");
        autocal.tick();
        h.assertTrue(!autocal.isOn && autocal.ctx.current == 0 && autocal.ctx.clockSpeed == 1, "shutdown stops and resets");
        h.assertTrue("Program requested shutdown".equals(autocal.history[5]), "shutdown history");
        RbmkRtty.publish(h.getLevel());
        h.assertTrue("hello".equals(RbmkRtty.listen(h.getLevel(), "chan2").signal.toString()), "chan2 signal");
        h.assertTrue(RbmkRtty.listen(h.getLevel(), "chan1").signal.toString().equals("16"), "chan1 untouched by shutdown buffer clear");

        CompoundTag on2 = new CompoundTag();
        on2.putBoolean("on", true);
        autocal.applyControl(on2);
        h.assertTrue(autocal.isOn, "on toggles on");
        CompoundTag ignore = new CompoundTag();
        ignore.putBoolean("ignore", true);
        autocal.applyControl(ignore);
        h.assertTrue(autocal.ignoreError, "ignore toggles");
        CompoundTag auto = new CompoundTag();
        auto.putBoolean("auto", true);
        autocal.applyControl(auto);
        h.assertTrue(autocal.autoReboot, "auto toggles");
        CompoundTag bad = new CompoundTag();
        bad.putString("payload", "bogus");
        autocal.applyControl(bad);
        h.assertTrue(!autocal.isOn && "Script has changed".equals(autocal.history[5]), "payload while on stops");
        autocal.applyControl(on);
        autocal.tick();
        h.assertTrue(autocal.isOn && "unrecognized_command".equals(autocal.ctx.variables.getString("last_error")), "ignore error writes last_error");
        autocal.ignoreError = false;
        autocal.applyControl(bad);
        autocal.applyControl(on);
        autocal.tick();
        h.assertTrue(!autocal.isOn && "Unrecognized command".equals(autocal.history[5]), "error stops without ignore");
        autocal.runRORFunction("FUN:enable", new String[0]);
        h.assertTrue(autocal.isOn, "RoR enable");
        autocal.runRORFunction("FUN:suspend", new String[0]);
        h.assertTrue(autocal.suspended && "Suspended".equals(autocal.history[5]), "RoR suspend");
        autocal.runRORFunction("FUN:resume", new String[0]);
        h.assertTrue(!autocal.suspended, "RoR resume");
        autocal.runRORFunction("FUN:disable", new String[0]);
        h.assertTrue(!autocal.isOn && "RoR requested shutdown".equals(autocal.history[5]), "RoR disable");
        CompoundTag loopScript = new CompoundTag();
        loopScript.putString("payload", "dest a\njmp a");
        autocal.applyControl(loopScript);
        autocal.autoReboot = true;
        autocal.tick();
        h.assertTrue(autocal.isOn, "auto reboot");
        autocal.autoReboot = false;
        autocal.script = new String[]{"bogus"};
        autocal.ctx.jmp.clear();
        autocal.ctx.variables.putString("k", "v");
        autocal.ctx.splitString = ",";
        autocal.ctx.writeBuffer("buf");
        autocal.ctx.clockSpeed = 7;
        autocal.ctx.current = 2;
        CompoundTag saved = autocal.saveWithoutMetadata();
        h.assertTrue(saved.getBoolean("isOn") && saved.contains("script", Tag.TAG_LIST) && saved.getString("buffer").equals("buf")
                && saved.getString("splitString").equals(",") && saved.getInt("clockSpeed") == 7 && saved.getInt("current") == 2
                && "v".equals(saved.getCompound("variables").getString("k")) && saved.contains("stackSize") && saved.contains("st0"), "autocal nbt keys");
        RadioAutocalEntity copy = new RadioAutocalEntity(p, state);
        copy.load(saved);
        h.assertTrue(copy.isOn && copy.script.length == 1 && "bogus".equals(copy.script[0]) && copy.ctx.current == 2
                && copy.ctx.clockSpeed == 7 && "buf".equals(copy.ctx.readBuffer()) && ",".equals(copy.ctx.splitString)
                && "v".equals(copy.ctx.variables.getString("k")) && copy.ctx.jmp.isEmpty(), "autocal nbt roundtrip");
        h.assertTrue(copy.getFunctionInfo().length == 4, "function info");
        h.getLevel().removeBlock(p, false);
        h.getLevel().removeBlock(p.above(), false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void autocalParserInstructionSet(GameTestHelper h) {
        AutocalParser.Context ctx = new AutocalParser.Context(h.getLevel());
        h.assertTrue(AutocalParser.eval(ctx, "# comment") == AutocalParser.StatementReturn.SKIP, "comment");
        h.assertTrue(AutocalParser.eval(ctx, "dest loop") == AutocalParser.StatementReturn.SKIP, "dest eval");
        AutocalParser.generateJumpPoints(ctx, "dest loop", 0);
        h.assertTrue(ctx.jmp.get("loop").intValue() == 0, "dest jump point");
        h.assertTrue(AutocalParser.eval(ctx, "clockspeed 20") == AutocalParser.StatementReturn.SKIP && ctx.clockSpeed == 20, "clockspeed");
        h.assertTrue(AutocalParser.eval(ctx, "clockspeed 21") == AutocalParser.StatementReturn.PARAMETER_OOB, "clockspeed max");
        h.assertTrue(AutocalParser.eval(ctx, "clockspeed 0") == AutocalParser.StatementReturn.PARAMETER_OOB, "clockspeed min");
        h.assertTrue(AutocalParser.eval(ctx, "clockspeed x") == AutocalParser.StatementReturn.PARAMETER_PARSE_ERROR, "clockspeed parse");
        h.assertTrue(AutocalParser.eval(ctx, "nop") == AutocalParser.StatementReturn.OK, "nop");
        AutoParserOk(h, ctx, "buffer 5", "5");
        AutoParserOk(h, ctx, "save a", "5");
        AutoParserOk(h, ctx, "buffer 7", "7");
        AutoParserOk(h, ctx, "eval $a$ * 6", "30.0");
        AutoParserOk(h, ctx, "evalr 7 / 2", "4");
        AutoParserOk(h, ctx, "buffer 4.2", "4.2");
        AutoParserOk(h, ctx, "floor", "4");
        AutoParserOk(h, ctx, "buffer 4.2", "4.2");
        AutoParserOk(h, ctx, "ceil", "5");
        AutoParserOk(h, ctx, "buffer 4.6", "4.6");
        AutoParserOk(h, ctx, "nearest", "5");
        AutoParserOk(h, ctx, "buffer abc", "abc");
        AutoParserOk(h, ctx, "concat $a$-x", "5-x");
        AutoParserOk(h, ctx, "eq 5-x", "true");
        AutoParserOk(h, ctx, "eq nope", "false");
        AutoParserOk(h, ctx, "buffer 5", "5");
        AutoParserOk(h, ctx, "gtb 6", "true");
        AutoParserOk(h, ctx, "buffer 5", "5");
        AutoParserOk(h, ctx, "gtb 5", "false");
        AutoParserOk(h, ctx, "buffer 5", "5");
        AutoParserOk(h, ctx, "ltb 4", "true");
        AutoParserOk(h, ctx, "buffer 5", "5");
        AutoParserOk(h, ctx, "geb 5", "true");
        AutoParserOk(h, ctx, "buffer 5", "5");
        AutoParserOk(h, ctx, "leb 5", "true");
        ctx.writeBuffer("5");
        h.assertTrue(AutocalParser.eval(ctx, "eval 5+") == AutocalParser.StatementReturn.ARITHMETIC_EXCEPTION, "eval parse error");
        ctx.writeBuffer("x".repeat(300));
        h.assertTrue(ctx.readBuffer().length() == 256, "buffer truncation");
        ctx.writeBuffer("cats;and;dogs");
        AutoParserOk(h, ctx, "split 2", "and");
        ctx.writeBuffer("cats;and;dogs");
        AutoParserOk(h, ctx, "splitcount", "3");
        AutoParserOk(h, ctx, "splitter |", "3");
        ctx.writeBuffer("a|b|c");
        AutoParserOk(h, ctx, "split 3", "c");
        h.assertTrue(AutocalParser.eval(ctx, "split 4") == AutocalParser.StatementReturn.PARAMETER_OOB, "split oob");
        ctx.writeBuffer("hello");
        AutoParserOk(h, ctx, "length", "5");
        ctx.writeBuffer("hello");
        AutoParserOk(h, ctx, "first 2", "he");
        ctx.writeBuffer("hello");
        AutoParserOk(h, ctx, "last 3", "llo");
        AutoParserOk(h, ctx, "push world", "llo");
        ctx.writeBuffer("hi");
        h.assertTrue(AutocalParser.eval(ctx, "push") == AutocalParser.StatementReturn.OK, "push buffer");
        h.assertTrue(ctx.peek().equals("hi"), "peek");
        AutoParserOk(h, ctx, "pop", "hi");
        h.assertTrue(AutocalParser.eval(ctx, "pop").error == false && ctx.readBuffer().equals("world"), "pop next");
        h.assertTrue(AutocalParser.eval(ctx, "pop") == AutocalParser.StatementReturn.UNDEFINED, "pop empty");
        h.assertTrue(AutocalParser.eval(ctx, "peek") == AutocalParser.StatementReturn.UNDEFINED, "peek empty");
        for (int i = 0; i < 256; i++) ctx.push("x");
        h.assertTrue(AutocalParser.eval(ctx, "push y") == AutocalParser.StatementReturn.STACK_EXCEEDED, "stack limit 256");
        AutocalParser.Context ctx2 = new AutocalParser.Context(h.getLevel());
        AutoParserOk(h, ctx2, "buffer abc", "abc");
        h.assertTrue(AutocalParser.eval(ctx2, "jmp loop") == AutocalParser.StatementReturn.NO_DESTINATION, "missing jump");
        AutocalParser.generateJumpPoints(ctx2, "dest loop", 3);
        h.assertTrue(AutocalParser.eval(ctx2, "jmp loop") == AutocalParser.StatementReturn.OK && ctx2.current == 3, "jmp");
        AutoParserOk(h, ctx2, "buffer true", "true");
        h.assertTrue(AutocalParser.eval(ctx2, "jmpif loop") == AutocalParser.StatementReturn.OK && ctx2.current == 3, "jmpif true");
        ctx2.current = 0;
        h.assertTrue(AutocalParser.eval(ctx2, "jmpnot loop") == AutocalParser.StatementReturn.OK && ctx2.current == 0, "jmpnot skips when true");
        ctx2.writeBuffer("false");
        h.assertTrue(AutocalParser.eval(ctx2, "jmpnot loop") == AutocalParser.StatementReturn.OK && ctx2.current == 3, "jmpnot false");
        h.assertTrue(AutocalParser.eval(ctx2, "badcommand") == AutocalParser.StatementReturn.UNRECOGNIZED_COMMAND, "unknown command");
        ctx2.writeBuffer("");
        h.assertTrue(AutocalParser.eval(ctx2, "save x") == AutocalParser.StatementReturn.BUFFER_EMPTY, "buffer empty");
        h.assertTrue(AutocalParser.eval(ctx2, "eval 5+") == AutocalParser.StatementReturn.ARITHMETIC_EXCEPTION, "arithmetic exception");
        h.assertTrue(AutocalParser.eval(ctx2, "shutdown") == AutocalParser.StatementReturn.SHUTDOWN, "shutdown");
        h.assertTrue(AutocalParser.eval(ctx2, "endtick") == AutocalParser.StatementReturn.END_TICK, "endtick");
        ctx2.variables.putString("v", "9");
        h.assertTrue(AutocalParser.substitute(ctx2, "$v$-$missing$", false).equals("9-"), "substitute");
        h.assertTrue(AutocalParser.substitute(ctx2, "$missing$", true).equals("0"), "substitute number");
        ctx2.writeBuffer("ab");
        h.assertTrue(AutocalParser.substitute(ctx2, "x$buffer$x", false).equals("xabx"), "substitute buffer");
        RbmkRtty.broadcast(h.getLevel(), "macro.chan", "42");
        RbmkRtty.publish(h.getLevel());
        AutoParserOk(h, ctx2, "listen macro.chan", "42");
        AutoParserOk(h, ctx2, "poll macro.chan", "42");
        AutoParserOk(h, ctx2, "worldtime", Long.toString(h.getLevel().getGameTime()));
        ctx2.writeBuffer("7");
        h.assertTrue(AutocalParser.eval(ctx2, "send macro.out") == AutocalParser.StatementReturn.OK, "send");
        RbmkRtty.publish(h.getLevel());
        h.assertTrue("7".equals(RbmkRtty.listen(h.getLevel(), "macro.out").signal.toString()), "send published");
        h.succeed();
    }

    private static void AutoParserOk(GameTestHelper h, AutocalParser.Context ctx, String line, String expected) {
        AutocalParser.StatementReturn ret = AutocalParser.eval(ctx, line);
        if (!expected.equals("overflow")) {
            h.assertTrue(ret == AutocalParser.StatementReturn.OK && expected.equals(ctx.readBuffer()),
                    "parser '" + line + "' expected " + expected + " got " + ctx.readBuffer() + " ret " + ret);
        }
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void telexTransmitReceivePrintAndNbt(GameTestHelper h) {
        BlockPos p = pos(h);
        Block block = RadioRegistration.TELEX.get();
        BlockState state = block.defaultBlockState().setValue(RadioTelexBlock.FACING, Direction.NORTH);
        h.setBlock(POS, state);
        block.setPlacedBy(h.getLevel(), p, state, null, ItemStack.EMPTY);
        h.assertTrue(h.getLevel().getBlockState(p.east()).is(RadioRegistration.TELEX_PART.get()), "telex dummy placed");
        RadioTelexEntity telex = (RadioTelexEntity) h.getBlockEntity(POS);
        CompoundTag sve = new CompoundTag();
        sve.putString("cmd", "sve");
        sve.putString("txChan", "tx.line");
        sve.putString("rxChan", "rx.line");
        telex.applyControl(sve);
        h.assertTrue("tx.line".equals(telex.txChannel) && "rx.line".equals(telex.rxChannel), "channels saved");
        CompoundTag snd = new CompoundTag();
        snd.putString("cmd", "snd");
        snd.putString("tx0", "hi");
        telex.applyControl(snd);
        h.assertTrue(telex.isSending && telex.sendingLine == 0 && telex.sendingIndex == 0, "send armed");
        StringBuilder sent = new StringBuilder();
        for (int i = 0; i < 20 && (telex.isSending || sent.length() == 0); i++) {
            telex.tick();
            RbmkRtty.publish(h.getLevel());
            RbmkRtty.Channel c = RbmkRtty.listen(h.getLevel(), "tx.line");
            if (c != null && c.signal != null) sent.append(c.signal);
        }
        h.assertTrue(sent.toString().equals("hi\n\n\n\n\u0004"), "tx stream " + sent.toString().replace("\n", "\\n").replace("\u0004", "<EOT>"));
        h.assertTrue(!telex.isSending && telex.sendingLine == 0 && telex.sendingIndex == 0, "send finished");

        CompoundTag pauseTag = new CompoundTag();
        pauseTag.putString("cmd", "snd");
        pauseTag.putString("tx0", "a" + RadioTelexEntity.pause + "b");
        telex.applyControl(pauseTag);
        telex.tick();
        RbmkRtty.publish(h.getLevel());
        h.assertTrue("a".equals(RbmkRtty.listen(h.getLevel(), "tx.line").signal.toString()), "first char sent");
        telex.tick();
        h.assertTrue(telex.sendingWait == 20 && telex.sendingChar == ' ', "pause sets 20 ticks wait");
        int ticksToB = 0;
        Object last = null;
        for (int i = 0; i < 25 && !(last instanceof Character ch && ch == 'b'); i++) {
            telex.tick();
            ticksToB++;
            RbmkRtty.publish(h.getLevel());
            last = RbmkRtty.listen(h.getLevel(), "tx.line").signal;
        }
        h.assertTrue(last instanceof Character ch && ch == 'b' && ticksToB == 21, "pause delayed b by 21 ticks, was " + ticksToB);
        h.getLevel().removeBlock(p, false);
        h.assertTrue(h.getLevel().getBlockState(p).isAir() && h.getLevel().getBlockState(p.east()).isAir(), "breaking core removes dummy");

        h.setBlock(POS, state);
        block.setPlacedBy(h.getLevel(), p, state, null, ItemStack.EMPTY);
        RadioTelexEntity rx = (RadioTelexEntity) h.getBlockEntity(POS);
        rx.applyControl(sve);
        receiveChar(h, rx, 'A');
        h.assertTrue("A".equals(rx.rxBuffer[0]) && !rx.deleteOnReceive, "first char clears and writes");
        receiveChar(h, rx, 'B');
        h.assertTrue("AB".equals(rx.rxBuffer[0]), "append same line");
        receiveChar(h, rx, RadioTelexEntity.eol);
        h.assertTrue(rx.writingLine == 1, "eol advances line");
        receiveChar(h, rx, 'C');
        h.assertTrue("C".equals(rx.rxBuffer[1]), "second line");
        receiveChar(h, rx, RadioTelexEntity.clear);
        h.assertTrue(rx.rxBuffer[0].isEmpty() && rx.rxBuffer[1].isEmpty() && rx.writingLine == 0, "clear code");
        receiveChar(h, rx, 'D');
        receiveChar(h, rx, RadioTelexEntity.bell);
        receiveChar(h, rx, RadioTelexEntity.print);
        h.assertTrue(rx.printAfterRx && "D".equals(rx.rxBuffer[0]), "print armed");
        receiveChar(h, rx, RadioTelexEntity.eot);
        h.assertTrue(!rx.printAfterRx && rx.deleteOnReceive, "eot prints and ends frame");
        List<ItemEntity> papers = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(3),
                e -> e.getItem().is(Items.PAPER));
        h.assertTrue(papers.size() == 1, "one printed paper");
        ItemStack paper = papers.get(0).getItem();
        h.assertTrue(paper.getHoverName().getString().equals("Message"), "paper display name");
        ListTag lore = paper.getTag().getCompound("display").getList("Lore", Tag.TAG_STRING);
        h.assertTrue(lore.size() == 1 && "\u00a7r\u00a77D".equals(lore.getString(0)), "paper lore");
        receiveChar(h, rx, 'E');
        h.assertTrue("E".equals(rx.rxBuffer[0]), "deleteOnReceive clears next frame");

        CompoundTag cls = new CompoundTag();
        cls.putString("cmd", "rxcls");
        rx.applyControl(cls);
        h.assertTrue(rx.rxBuffer[0].isEmpty() && rx.writingLine == 0, "rxcls control");
        rx.rxBuffer[0] = "one";
        rx.rxBuffer[2] = "two";
        rx.print();
        papers = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(3), e -> e.getItem().is(Items.PAPER));
        h.assertTrue(papers.size() == 2, "second paper");
        ItemStack multi = papers.stream().filter(e -> e.getItem().getTag().getCompound("display").getList("Lore", Tag.TAG_STRING).size() == 2)
                .findFirst().orElseThrow().getItem();
        ListTag multiLore = multi.getTag().getCompound("display").getList("Lore", Tag.TAG_STRING);
        h.assertTrue("\u00a7r\u00a77one".equals(multiLore.getString(0)) && "\u00a7r\u00a77two".equals(multiLore.getString(1)), "multi lore order");

        rx.rxBuffer[3] = "line";
        rx.rxBuffer[4] = "four";
        rx.txBuffer[1] = "t1";
        rx.sendingChar = 'q';
        CompoundTag saved = rx.saveWithoutMetadata();
        h.assertTrue("tx.line".equals(saved.getString("txChan")) && "rx.line".equals(saved.getString("rxChan"))
                && "t1".equals(saved.getString("tx1")) && "line".equals(saved.getString("rx3"))
                && "four".equals(saved.getString("rx4")), "telex nbt keys");
        RadioTelexEntity copy = new RadioTelexEntity(p, state);
        copy.load(saved);
        h.assertTrue("t1".equals(copy.txBuffer[1]) && "four".equals(copy.rxBuffer[4]) && "tx.line".equals(copy.txChannel)
                && "rx.line".equals(copy.rxChannel) && !copy.isSending && copy.sendingChar == ' ', "telex nbt roundtrip excludes sending state");
        CompoundTag sync = rx.getUpdateTag();
        RadioTelexEntity clientCopy = new RadioTelexEntity(p, state);
        clientCopy.load(sync);
        h.assertTrue("line".equals(clientCopy.rxBuffer[3]) && "t1".equals(clientCopy.txBuffer[1]) && clientCopy.sendingChar == 'q', "telex client sync tag");
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(3)).forEach(ItemEntity::discard);
        h.getLevel().removeBlock(p, false);
        h.succeed();
    }

    private static void receiveChar(GameTestHelper h, RadioTelexEntity telex, char c) {
        RbmkRtty.broadcast(h.getLevel(), telex.rxChannel, c);
        RbmkRtty.publish(h.getLevel());
        telex.tick();
    }

    @GameTest(template = "empty", batch = "radio1")
    public static void dummyBlocksAndBusPing(GameTestHelper h) {
        BlockPos autocalRel = new BlockPos(1, 1, 1);
        BlockPos p = h.absolutePos(autocalRel);
        BlockState autocalState = RadioRegistration.AUTOCAL.get().defaultBlockState().setValue(RadioAutocalBlock.FACING, Direction.EAST);
        h.setBlock(autocalRel, autocalState);
        RadioRegistration.AUTOCAL.get().setPlacedBy(h.getLevel(), p, autocalState, null, ItemStack.EMPTY);
        h.assertTrue(h.getLevel().getBlockState(p.above()).is(RadioRegistration.AUTOCAL_PART.get()), "autocal dummy above");
        h.assertTrue(Block.isShapeFullBlock(autocalState.getShape(h.getLevel(), p))
                && Block.isShapeFullBlock(RadioRegistration.AUTOCAL_PART.get().defaultBlockState().getShape(h.getLevel(), p.above())), "autocal full cubes");
        h.getLevel().removeBlock(p, false);
        h.assertTrue(h.getLevel().getBlockState(p).isAir() && h.getLevel().getBlockState(p.above()).isAir(), "core break removes autocal dummy");

        h.setBlock(autocalRel, autocalState);
        RadioRegistration.AUTOCAL.get().setPlacedBy(h.getLevel(), p, autocalState, null, ItemStack.EMPTY);
        Player survival = h.makeMockSurvivalPlayer();
        BlockPos partPos = p.above();
        BlockState partState = h.getLevel().getBlockState(partPos);
        partState.getBlock().playerDestroy(h.getLevel(), survival, partPos, partState, null, ItemStack.EMPTY);
        h.getLevel().removeBlock(partPos, false);
        h.assertTrue(h.getLevel().getBlockState(p).isAir() && h.getLevel().getBlockState(partPos).isAir(), "dummy break removes autocal core");
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(2),
                e -> e.getItem().is(RadioRegistration.AUTOCAL_ITEM.get())).size() == 1, "dummy break drops one autocal");

        BlockState telexState = RadioRegistration.TELEX.get().defaultBlockState().setValue(RadioTelexBlock.FACING, Direction.EAST);
        BlockPos p2 = h.absolutePos(new BlockPos(0, 1, 0));
        BlockPos telexDummy = RadioTelexBlock.dummyPos(p2, telexState);
        h.assertTrue(telexDummy.equals(p2.south()), "telex EAST dummy south");
        h.assertTrue(RadioTelexBlock.dummyPos(p2, telexState.setValue(RadioTelexBlock.FACING, Direction.NORTH)).equals(p2.east()), "telex NORTH dummy east");
        h.getLevel().setBlock(p2, telexState, 3);
        RadioRegistration.TELEX.get().setPlacedBy(h.getLevel(), p2, telexState, null, ItemStack.EMPTY);
        h.assertTrue(h.getLevel().getBlockState(telexDummy).is(RadioRegistration.TELEX_PART.get()), "telex dummy placed");
        h.getLevel().removeBlock(telexDummy, false);
        h.assertTrue(h.getLevel().getBlockState(p2).isAir() && h.getLevel().getBlockState(telexDummy).isAir(), "telex dummy break removes core");

        RbmkRtty.broadcast(h.getLevel(), "bus.ping", "ping");
        RbmkRtty.publish(h.getLevel());
        RbmkRtty.Channel chan = RadioBus.listen(h.getLevel(), "bus.ping");
        h.assertTrue(chan != null && "ping".equals(chan.signal.toString()), "listen sees ping");
        RbmkRtty.publish(h.getLevel());
        RbmkRtty.Channel reply = RbmkRtty.listen(h.getLevel(), "bus.ping");
        h.assertTrue("pong".equals(reply.signal.toString()), "fresh ping queues pong");
        RbmkRtty.broadcast(h.getLevel(), "bus.ping", "ping");
        RbmkRtty.publish(h.getLevel());
        RbmkRtty.Channel stale = RbmkRtty.listen(h.getLevel(), "bus.ping");
        stale.timeStamp = h.getLevel().getGameTime() - 2;
        RadioBus.listen(h.getLevel(), "bus.ping");
        RbmkRtty.publish(h.getLevel());
        h.assertTrue(stale.timeStamp == h.getLevel().getGameTime() - 2 && "ping".equals(stale.signal.toString()), "stale ping no reply");
        h.succeed();
    }
}
