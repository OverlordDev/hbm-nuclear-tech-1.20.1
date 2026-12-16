package com.hbm.port.client.gui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.powergen2.StartupDigits;
import com.hbm.port.block.wands.WandControlNetwork;
import com.hbm.port.block.wands.WandJigsawEntity;
import com.hbm.port.block.wands.WandStructureBlock;
import com.hbm.port.block.wands.WandStructureEntity;
import com.hbm.port.block.wands.WandTandemEntity;
import com.hbm.port.block.wands.WandsRegistration;
import com.hbm.port.machine.chemfactory.ChemFactoryEntity;
import com.hbm.port.machine.chemfactory.ChemFactoryMenu;
import com.hbm.port.machine.chemfactory.ChemFactoryRegistration;
import com.hbm.port.machine.chemfactory.GhostItems;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.machine.icf.IcfControllerEntity;
import com.hbm.port.machine.icf.IcfControllerMenu;
import com.hbm.port.machine.icf.IcfRegistration;
import com.hbm.port.machine.satellite.SatChip;
import com.hbm.port.machine.satellite.SatDockEntity;
import com.hbm.port.machine.satellite.SatelliteBase;
import com.hbm.port.machine.satellite.SatelliteMiner;
import com.hbm.port.machine.satellite.SatelliteNetwork;
import com.hbm.port.machine.satellite.SatelliteRegistration;
import com.hbm.port.machine.satellite.SatelliteSavedData;
import com.hbm.port.machine.satellite.SatelliteScanner;
import com.hbm.port.machine.satellite.SatelliteTerminalMessage;
import com.hbm.port.machine.slopperradiolysis.RadiolysisBlock;
import com.hbm.port.machine.slopperradiolysis.RadiolysisEntity;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the clientgui1 slice: the fluid atlas data and tile math, the powergen2
 * startup digits, the ICF controller menu sync, the satellite terminal packet validation, the
 * chemfactory ghost data, the radiolysis info/EC lines, the wand editor control gate and the
 * hover-hint lang fragments. Live rendering cannot run on the dedicated server, so screens are
 * pinned through their class bytes and menus through their synced data.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClientGui1GameTests {
    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    // --- Fluid atlas ---

    @GameTest(template = "empty", batch = "clientgui1")
    public static void fluidAtlasAssetsAreTheOriginalTiles(GameTestHelper helper) throws IOException {
        Path dir = ROOT.resolve("src/main/resources/assets/hbm/textures/gui/fluids");
        long count = Files.list(dir).filter(p -> p.getFileName().toString().endsWith(".png")).count();
        if (count != 165) {
            helper.fail("Expected the 165 original fluid tiles, found " + count);
            return;
        }
        for (HbmFluid fluid : HbmFluids.all()) {
            if (!Files.isRegularFile(dir.resolve(fluid.getName().toLowerCase(Locale.ROOT) + ".png"))) {
                helper.fail("No atlas tile for fluid " + fluid.getName());
                return;
            }
        }
        for (String name : new String[]{"water", "steam", "hydrogen", "plasma_dt", "sodium_hot", "none", "uf6", "perfluoromethyl_cold"}) {
            byte[] bytes;
            try (InputStream stream = ClientGui1GameTests.class.getResourceAsStream(
                    "/assets/hbm/textures/gui/fluids/" + name + ".png")) {
                if (stream == null) {
                    helper.fail("Fluid tile missing on the classpath: " + name);
                    return;
                }
                bytes = stream.readAllBytes();
            }
            if (bytes.length < 8 || bytes[0] != (byte) 0x89 || bytes[1] != 'P' || bytes[2] != 'N' || bytes[3] != 'G') {
                helper.fail("Fluid tile is not a PNG: " + name);
                return;
            }
        }
        if (!FluidAtlas.texture(HbmFluids.WATER).toString().equals("hbm:textures/gui/fluids/water.png")
                || !FluidAtlas.texture(HbmFluids.PLASMA_DT).toString().equals("hbm:textures/gui/fluids/plasma_dt.png")) {
            helper.fail("Fluid texture locations differ from FluidType.getTexture()");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui1")
    public static void fluidAtlasTileMathMatchesRenderTank(GameTestHelper helper) {
        if (FluidAtlas.fillPixels(1000, 24000, 52) != 2 || FluidAtlas.fillPixels(24000, 24000, 52) != 52
                || FluidAtlas.fillPixels(0, 24000, 52) != 0 || FluidAtlas.fillPixels(48000, 24000, 52) != 52
                || FluidAtlas.fillPixels(5, 0, 52) != 0) {
            helper.fail("fillPixels does not match (fluid * extent) / maxFluid");
            return;
        }
        List<FluidAtlas.Tile> vertical = FluidAtlas.verticalTiles(16, 52, 20);
        int sum = vertical.stream().mapToInt(FluidAtlas.Tile::height).sum();
        if (sum != 20 || vertical.size() != 2
                || vertical.get(0).srcV() != 0 || vertical.get(0).height() != 16
                || vertical.get(1).srcV() != 12 || vertical.get(1).height() != 4 || vertical.get(1).dstY() != 32) {
            helper.fail("Vertical tiles for a 20px fill differ from the original repeated quad: " + vertical);
            return;
        }
        List<FluidAtlas.Tile> narrow = FluidAtlas.verticalTiles(3, 16, 16);
        if (narrow.size() != 1 || narrow.get(0).width() != 3 || narrow.get(0).srcU() != 0) {
            helper.fail("A 3px chemfactory gauge must draw the tile's left 3px column: " + narrow);
            return;
        }
        List<FluidAtlas.Tile> wide = FluidAtlas.verticalTiles(34, 52, 52);
        if (wide.stream().mapToInt(FluidAtlas.Tile::width).sum() != 34 * 4) {
            helper.fail("A 34px barrel gauge must tile horizontally: " + wide);
            return;
        }
        List<FluidAtlas.Tile> horizontal = FluidAtlas.horizontalTiles(52, 16, 20);
        if (horizontal.size() != 2 || horizontal.get(0).srcU() != 0 || horizontal.get(0).width() != 16
                || horizontal.get(1).srcU() != 12 || horizontal.get(1).width() != 4 || horizontal.get(1).dstX() != 16) {
            helper.fail("Horizontal tiles must mirror the original reversed U: " + horizontal);
            return;
        }
        for (HbmFluid fluid : HbmFluids.all()) {
            if (FluidAtlas.tint(fluid) != 0xFFFFFF) {
                helper.fail("Built-in fluid tint is not the original white: " + fluid.getName());
                return;
            }
        }
        if (!FluidAtlas.isGas(HbmFluids.STEAM) || !FluidAtlas.isGas(HbmFluids.SPENTSTEAM)
                || !FluidAtlas.isPlasma(HbmFluids.PLASMA_DT) || FluidAtlas.isPlasma(HbmFluids.WATER)) {
            helper.fail("Gas/plasma atlas classification differs from the fluid traits");
            return;
        }
        helper.succeed();
    }

    // --- Powergen2 startup digits ---

    @GameTest(template = "empty", batch = "clientgui1")
    public static void turbineStartupDigitsFollowTheOriginalCounter(GameTestHelper helper) {
        StartupDigits digits = new StartupDigits();
        for (int i = 1; i <= 8; i++) {
            if (digits.advance(0) != i) {
                helper.fail("Startup display step " + i + " differs: " + digits.numberToDisplay());
                return;
            }
        }
        if (digits.advance(0) != 18 || digits.exponent() != 1) {
            helper.fail("The ninth startup step must roll over to tens: " + digits.numberToDisplay());
            return;
        }
        if (digits.advance(55) != 0) {
            helper.fail("Startup display must reset above counter 50");
            return;
        }
        if (!Arrays.equals(StartupDigits.digits(1234567), new int[]{1, 2, 3, 4, 5, 6, 7})
                || StartupDigits.uselessZeros(StartupDigits.digits(57)) != 5
                || StartupDigits.uselessZeros(StartupDigits.digits(8888888)) != 0) {
            helper.fail("Digit extraction differs from drawPowerMeterDisplay");
            return;
        }
        helper.succeed();
    }

    // --- ICF controller menu ---

    @GameTest(template = "empty", batch = "clientgui1")
    public static void icfControllerMenuSyncsOriginalValues(GameTestHelper helper) {
        helper.setBlock(POS, IcfRegistration.ICF_CONTROLLER.get());
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(POS)) instanceof IcfControllerEntity controller)) {
            helper.fail("The ICF controller block entity was not created");
            return;
        }
        controller.assembled = true;
        controller.cellCount = 16;
        controller.emitterCount = 2;
        controller.capacitorCount = 4;
        controller.turbochargerCount = 1;
        controller.laserLength = 17;
        controller.ports = List.of(BlockPos.ZERO, new BlockPos(1, 1, 1), new BlockPos(3, 4, 5));
        long expectedMax = (long) (Math.sqrt(4) * IcfControllerEntity.CAPACITOR_POWER
                + Math.sqrt(1) * IcfControllerEntity.TURBO_POWER);
        if (controller.getMaxPower() != expectedMax) {
            helper.fail("Controller capacity formula changed: " + controller.getMaxPower());
            return;
        }
        controller.setPower(9_876_543L);
        var player = helper.makeMockPlayer();
        IcfControllerMenu menu = new IcfControllerMenu(0, player.getInventory(), controller.data(), helper.absolutePos(POS));
        if (!menu.assembled() || menu.power() != 9_876_543L || menu.maxPower() != expectedMax
                || menu.cellCount() != 16 || menu.emitterCount() != 2 || menu.capacitorCount() != 4
                || menu.turbochargerCount() != 1 || menu.laserLength() != 17 || menu.portCount() != 3) {
            helper.fail("Controller menu data does not round-trip: power=" + menu.power() + " max=" + menu.maxPower()
                    + " cells=" + menu.cellCount() + " caps=" + menu.capacitorCount() + " ports=" + menu.portCount());
            return;
        }
        if (!menu.stillValid(player)) {
            player.setPos(helper.absolutePos(POS).getX() + 0.5D, helper.absolutePos(POS).getY() + 1D, helper.absolutePos(POS).getZ() + 0.5D);
            if (!menu.stillValid(player)) {
                helper.fail("Controller menu rejects a player standing at the block");
                return;
            }
        }
        helper.succeed();
    }

    // --- Satellite terminal ---

    @GameTest(template = "empty", batch = "clientgui1")
    public static void satelliteTerminalPacketRoundTripsAndValidates(GameTestHelper helper) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        SatelliteTerminalMessage message = new SatelliteTerminalMessage(new BlockPos(1, 2, 3), "settarget 10 20");
        message.encode(buffer);
        SatelliteTerminalMessage decoded = new SatelliteTerminalMessage(buffer);
        if (!decoded.pos().equals(new BlockPos(1, 2, 3)) || !decoded.command().equals("settarget 10 20")) {
            helper.fail("Terminal message round-trip changed the payload");
            return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos core = helper.absolutePos(BlockPos.ZERO).offset(2, 1, 2);
        level.setBlockAndUpdate(core, SatelliteRegistration.SAT_DOCK.get().defaultBlockState()
                .setValue(com.hbm.port.machine.satellite.SatelliteMultiblockBlock.FACING, Direction.NORTH));
        com.hbm.port.machine.satellite.SatelliteMultiblockBlock.createParts(level, core, Direction.NORTH,
                com.hbm.port.machine.satellite.SatelliteMultiblockBlock.Shape.DOCK);
        if (!(level.getBlockEntity(core) instanceof SatDockEntity dock)) {
            helper.fail("The satellite dock was not created");
            return;
        }
        var player = helper.makeMockPlayer();
        player.setPos(core.getX() + 0.5D, core.getY() + 1D, core.getZ() + 0.5D);
        if (SatelliteTerminalMessage.handleOnServer(level, player, core, "gettargetx")) {
            helper.fail("Terminal accepted a command with no linked satellite");
            return;
        }
        SatelliteBase satellite = new SatelliteBase(2, "LEO_RADAR");
        int freq = 993_001;
        SatelliteSavedData data = SatelliteSavedData.get(level);
        data.put(freq, satellite);
        ItemStack chip = new ItemStack(SatelliteRegistration.SAT_CHIP.get());
        SatChip.setFrequency(chip, freq);
        dock.setItem(SatDockEntity.SLOT_CHIP, chip);
        if (!SatelliteTerminalMessage.handleOnServer(level, player, core, "settarget 10 20")
                || satellite.targetX != 10 || satellite.targetZ != 20) {
            helper.fail("Terminal settarget did not reach the linked satellite");
            return;
        }
        if (!SatelliteTerminalMessage.handleOnServer(level, player, core, "gettargetx")
                || !"10".equals(satellite.tx)) {
            helper.fail("Terminal gettargetx reply differs: " + satellite.tx);
            return;
        }
        if (SatelliteTerminalMessage.handleOnServer(level, player, core, "   ")
                || SatelliteTerminalMessage.handleOnServer(level, player, core, "x".repeat(300))
                || SatelliteTerminalMessage.handleOnServer(level, player, core.offset(5, 0, 0), "gettargetx")) {
            helper.fail("Terminal accepted a blank, overlong or misdirected command");
            return;
        }
        player.setPos(core.getX() + 100D, core.getY() + 1D, core.getZ() + 0.5D);
        if (SatelliteTerminalMessage.handleOnServer(level, player, core, "gettargetx")) {
            helper.fail("Terminal accepted a command from 100 blocks away");
            return;
        }
        player.setPos(core.getX() + 0.5D, core.getY() + 1D, core.getZ() + 0.5D);

        SatelliteScanner scanner = new SatelliteScanner();
        int scannerFreq = 993_002;
        data.put(scannerFreq, scanner);
        SatChip.setFrequency(chip, scannerFreq);
        if (!SatelliteTerminalMessage.handleOnServer(level, player, core, "gettargetx")) {
            helper.fail("Terminal did not reach the scanner satellite");
            return;
        }
        SatelliteMiner miner = new SatelliteMiner();
        int minerFreq = 993_003;
        data.put(minerFreq, miner);
        SatChip.setFrequency(chip, minerFreq);
        if (!SatelliteTerminalMessage.handleOnServer(level, player, core, "getpositiondata")) {
            helper.fail("Terminal did not reach the miner satellite");
            return;
        }
        data.remove(freq);
        data.remove(scannerFreq);
        data.remove(minerFreq);
        helper.succeed();
    }

    // --- Chemfactory ghosts ---

    @GameTest(template = "oil_layout", batch = "clientgui1")
    public static void chemfactoryGhostDataComesFromSyncedRecipe(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ChemFactoryRegistration.machineChemicalFactory());
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ChemFactoryEntity factory)) {
            helper.fail("The chemical factory entity was not created");
            return;
        }
        ChemicalPlantRecipe selected = null;
        for (ChemicalPlantRecipe recipe : ChemicalPlantRecipes.available(helper.getLevel(), null)) {
            if (recipe.itemInputCount() > 0) {
                selected = recipe;
                break;
            }
        }
        if (selected == null) {
            helper.fail("No ported chemical recipe has an item input to ghost");
            return;
        }
        factory.setRecipe(0, selected.getId().toString(), false);
        var player = helper.makeMockPlayer();
        ChemFactoryMenu menu = new ChemFactoryMenu(0, player.getInventory(), factory, factory.data());
        int index = menu.recipeIndex(0);
        List<ChemicalPlantRecipe> available = ChemicalPlantRecipes.available(helper.getLevel(), null);
        if (index < 0 || index >= available.size() || !available.get(index).getId().equals(selected.getId())) {
            helper.fail("Synced recipe index does not resolve to the selected recipe: " + index);
            return;
        }
        var input = selected.itemInput(0);
        ItemStack ghost = GhostItems.cyclingStack(input.ingredient(), input.count(), 0L);
        if (ghost.isEmpty() || ghost.getCount() != input.count()
                || !input.ingredient().test(ghost)) {
            helper.fail("Ghost stack does not match the selected recipe input: " + ghost);
            return;
        }
        ItemStack twoItems = GhostItems.cyclingStack(
                net.minecraft.world.item.crafting.Ingredient.of(Items.IRON_INGOT, Items.GOLD_INGOT), 3, 1500L);
        if (!twoItems.is(Items.GOLD_INGOT) || twoItems.getCount() != 3) {
            helper.fail("Cycling display does not advance every 1000ms: " + twoItems);
            return;
        }
        helper.succeed();
    }

    // --- Radiolysis info + EC ---

    @GameTest(template = "oil_layout", batch = "clientgui1")
    public static void radiolysisProvidesInfoLinesAndECOutput(GameTestHelper helper) {
        BlockPos core = new BlockPos(8, 6, 8);
        var state = SlopperRadiolysisRegistration.RADIOLYSIS.get().defaultBlockState()
                .setValue(RadiolysisBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(core), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(core));
        ((RadiolysisBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(core), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof RadiolysisEntity radiolysis)) {
            helper.fail("The radiolysis entity was not created");
            return;
        }
        radiolysis.heat = 60;
        CompoundTag tag = new CompoundTag();
        radiolysis.provideExtraInfo(tag);
        if (tag.getDouble(RadiolysisEntity.INFO_OUTPUT_HE) != 600D) {
            helper.fail("IInfoProviderEC output differs from heat * 10: " + tag);
            return;
        }
        List<Component> lines = RadiolysisEntity.pelletInfoLines();
        if (lines.size() != 11
                || !lines.get(0).getContents().equals(Component.translatable("desc.gui.rtg.pellets").getContents())) {
            helper.fail("Pellet info header differs from GUIRadiolysis");
            return;
        }
        if (!(lines.get(1).getContents() instanceof TranslatableContents translatable)
                || !translatable.getKey().equals("desc.gui.rtg.pelletPower")
                || !String.valueOf(translatable.getArgs()[1]).equals("30")) {
            helper.fail("First pellet line must carry heat * 10 (3 * 10): " + lines.get(1));
            return;
        }
        if (!(lines.get(10).getContents() instanceof TranslatableContents lead)
                || !String.valueOf(lead.getArgs()[1]).equals("6000")) {
            helper.fail("Lead pellet line must carry heat * 10 (600 * 10): " + lines.get(10));
            return;
        }
        helper.succeed();
    }

    // --- Wand editor control gate ---

    @GameTest(template = "empty", batch = "clientgui1")
    public static void wandControlRequiresCreativePlayerInRange(GameTestHelper helper) {
        helper.setBlock(POS, WandsRegistration.WAND_JIGSAW.get());
        helper.setBlock(POS.offset(1, 0, 0), WandsRegistration.WAND_TANDEM.get());
        helper.setBlock(POS.offset(2, 0, 0), WandsRegistration.WAND_STRUCTURE.get());
        ServerLevel level = helper.getLevel();
        if (!(level.getBlockEntity(helper.absolutePos(POS)) instanceof WandJigsawEntity jigsaw)
                || !(level.getBlockEntity(helper.absolutePos(POS.offset(1, 0, 0))) instanceof WandTandemEntity tandem)
                || !(level.getBlockEntity(helper.absolutePos(POS.offset(2, 0, 0))) instanceof WandStructureEntity structure)) {
            helper.fail("A wand editor block entity was not created");
            return;
        }
        // GameTestHelper's mock player overrides isCreative() to true, so use a real FakePlayer
        // whose game mode gates WandControlNetwork.hasPermission like a signed-in player.
        net.minecraftforge.common.util.FakePlayer player = new net.minecraftforge.common.util.FakePlayer(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.fromString("00000000-0000-0000-0000-0000000000c1"), "WandEditor"));
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        player.setPos(helper.absolutePos(POS).getX() + 0.5D, helper.absolutePos(POS).getY() + 1D, helper.absolutePos(POS).getZ() + 0.5D);
        CompoundTag jigsawTag = new CompoundTag();
        jigsawTag.putString("pool", "changed");
        jigsawTag.putString("name", "changed");
        jigsawTag.putString("target", "changed");
        jigsawTag.putInt("selection", 7);
        jigsawTag.putInt("placement", 9);
        jigsawTag.putBoolean("roll", false);
        if (WandControlNetwork.handleOnServer(level, player, helper.absolutePos(POS), jigsawTag)
                || jigsaw.selectionPriority != 0 || jigsaw.pool.equals("changed")) {
            helper.fail("A survival player edited the jigsaw editor");
            return;
        }
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        if (!WandControlNetwork.handleOnServer(level, player, helper.absolutePos(POS), jigsawTag)
                || jigsaw.selectionPriority != 7 || jigsaw.placementPriority != 9
                || !jigsaw.pool.equals("changed") || jigsaw.isRollable) {
            helper.fail("A creative player could not edit the jigsaw editor");
            return;
        }
        CompoundTag tandemTag = new CompoundTag();
        tandemTag.putString("pool", "tandempool");
        tandemTag.putString("target", "tandemtarget");
        tandemTag.putString("block", "minecraft:air");
        tandemTag.putInt("meta", 0);
        tandemTag.putBoolean("roll", false);
        if (!WandControlNetwork.handleOnServer(level, player, helper.absolutePos(POS.offset(1, 0, 0)), tandemTag)
                || !tandem.pool.equals("tandempool") || tandem.isRollable) {
            helper.fail("A creative player could not edit the tandem editor");
            return;
        }
        CompoundTag structureTag = new CompoundTag();
        structureTag.putString("name", "teststruct");
        structureTag.putInt("sizeX", 3);
        structureTag.putInt("sizeY", 4);
        structureTag.putInt("sizeZ", 5);
        if (!WandControlNetwork.handleOnServer(level, player, helper.absolutePos(POS.offset(2, 0, 0)), structureTag)
                || !structure.name.equals("teststruct") || structure.sizeX != 3 || structure.sizeY != 4 || structure.sizeZ != 5) {
            helper.fail("A creative player could not edit the structure editor");
            return;
        }
        player.setPos(helper.absolutePos(POS).getX() + 100D, helper.absolutePos(POS).getY() + 1D, helper.absolutePos(POS).getZ() + 0.5D);
        if (WandControlNetwork.handleOnServer(level, player, helper.absolutePos(POS), jigsawTag)) {
            helper.fail("A creative player 100 blocks away edited the jigsaw editor");
            return;
        }
        helper.succeed();
    }

    // --- Lang fragments + screen class bytes ---

    @GameTest(template = "empty", batch = "clientgui1")
    public static void hoverHintLangFragmentsAndScreenBytes(GameTestHelper helper) throws IOException {
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        String[] invented = {
                "gui.hbm.clientgui1.rtty.polling", "gui.hbm.clientgui1.rtty.state_change",
                "gui.hbm.clientgui1.rtty.apply", "gui.hbm.clientgui1.rtty.custom_mapping",
                "gui.hbm.clientgui1.rtty.redstone_passthrough", "gui.hbm.clientgui1.rtty.descending_order",
                "gui.hbm.clientgui1.rtty.ascending_order", "gui.hbm.clientgui1.rtty.concatenate",
                "gui.hbm.clientgui1.rtty.calculate", "gui.hbm.clientgui1.rtty.readable_values",
                "gui.hbm.clientgui1.rtty.controller_terminal", "gui.hbm.clientgui1.rtty.controller_rods",
                "gui.hbm.clientgui1.rtty.right_click_change",
                "gui.hbm.clientgui1.pneumatic.whitelist", "gui.hbm.clientgui1.pneumatic.blacklist",
                "gui.hbm.clientgui1.pneumatic.on_redstone", "gui.hbm.clientgui1.pneumatic.off_redstone",
                "gui.hbm.clientgui1.pneumatic.first_to_last", "gui.hbm.clientgui1.pneumatic.last_to_first",
                "gui.hbm.clientgui1.pneumatic.random", "gui.hbm.clientgui1.pneumatic.round_robin",
                "gui.hbm.clientgui1.pneumatic.by_request", "gui.hbm.clientgui1.pneumatic.continuous",
                "gui.hbm.clientgui1.pneumatic.as_much_as_possible", "gui.hbm.clientgui1.pneumatic.full_stack",
                "gui.hbm.clientgui1.pneumatic.full_request", "gui.hbm.clientgui1.pneumatic.pressure_range",
                "gui.hbm.clientgui1.pneumatic.air", "gui.hbm.clientgui1.pneumatic.sorting_amount",
                "gui.hbm.clientgui1.pneumatic.sorting_item_id", "gui.hbm.clientgui1.pneumatic.sorting_name",
                "gui.hbm.clientgui1.pneumatic.sorting_internal_name", "gui.hbm.clientgui1.pneumatic.focus_search",
                "gui.hbm.clientgui1.pneumatic.include_tooltips", "gui.hbm.clientgui1.pneumatic.match_item_bedrock",
                "gui.hbm.clientgui1.pneumatic.match_item", "gui.hbm.clientgui1.pneumatic.match_meta",
                "gui.hbm.clientgui1.sat_terminal.label", "gui.hbm.clientgui1.sat_terminal.send",
                "gui.hbm.clientgui1.wand_structure.unsupported",
                "gui.hbm.icf_controller.assembled", "gui.hbm.icf_controller.not_assembled",
                "gui.hbm.icf_controller.power", "gui.hbm.icf_controller.counts",
                "gui.hbm.icf_controller.ports", "gui.hbm.icf_controller.laser_length",
                "container.hbm.icf_controller"};
        String[] original = {
                "desc.gui.radiolysis.desc", "desc.gui.rtg.pelletPower",
                "desc.gui.turbinegas.automode", "desc.gui.turbinegas.fuels", "desc.gui.turbinegas.warning",
                "desc.gui.rttyLogic.cond0", "desc.gui.rttyLogic.cond9"};
        JsonObject en = null;
        for (String code : codes) {
            Path file = ROOT.resolve("merge/clientgui1/lang_" + code + ".json");
            if (!Files.isRegularFile(file)) {
                helper.fail("Missing lang fragment for " + code);
                return;
            }
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            if (code.equals("en_us")) en = json;
            for (String key : invented) {
                if (!json.has(key)) {
                    helper.fail("Lang fragment " + code + " lacks new key " + key);
                    return;
                }
            }
            for (String key : original) {
                if (!json.has(key)) {
                    helper.fail("Lang fragment " + code + " lacks original key " + key);
                    return;
                }
            }
        }
        if (!en.get("gui.hbm.clientgui1.rtty.polling").getAsString().equals("Polling")
                || !en.get("gui.hbm.clientgui1.pneumatic.whitelist").getAsString().equals("Whitelist")
                || !en.get("desc.gui.rtg.pelletPower").getAsString().equals("%s (%s HE/tick)")
                || !en.get("desc.gui.radiolysis.desc").getAsString().contains("radiolysis chamber")
                || !en.get("desc.gui.rttyLogic.cond0").getAsString().contains("LESS THAN")) {
            helper.fail("English lang fragment values differ from the originals");
            return;
        }
        if (!classBytesContain("/com/hbm/port/block/signals/RadioScreen.class", "gui.hbm.clientgui1.rtty.polling")
                || !classBytesContain("/com/hbm/port/block/signals/RadioScreen.class", "desc.gui.rttyLogic.cond")
                || !classBytesContain("/com/hbm/port/block/pneumatic/PneumaticScreen.class", "gui.hbm.clientgui1.pneumatic.whitelist")
                || !classBytesContain("/com/hbm/port/machine/icf/IcfControllerScreen.class", "gui.hbm.icf_controller.power")
                || !classBytesContain("/com/hbm/port/machine/satellite/SatDockScreen.class", "gui.hbm.clientgui1.sat_terminal.send")
                || !classBytesContain("/com/hbm/port/block/wands/WandJigsawScreen.class", "Target pool:")
                || !classBytesContain("/com/hbm/port/machine/chemfactory/ChemFactoryScreen.class", "com/hbm/port/client/gui/FluidGuiRenderer")
                || !classBytesContain("/com/hbm/port/machine/slopperradiolysis/RadiolysisScreen.class", "desc.gui.radiolysis.desc")) {
            helper.fail("A ported screen does not reference its expected lang keys / atlas renderer");
            return;
        }
        helper.succeed();
    }

    private static boolean classBytesContain(String resource, String needle) throws IOException {
        try (InputStream stream = ClientGui1GameTests.class.getResourceAsStream(resource)) {
            if (stream == null) return false;
            return new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1).contains(needle);
        }
    }

    // --- Count pins: this slice adds no recipes or items ---

    @GameTest(template = "empty", batch = "clientgui1")
    public static void sliceAddsNoRecipesOrItems(GameTestHelper helper) {
        if (ChemicalPlantRecipes.all(helper.getLevel()).size() != 82) {
            helper.fail("Chemical plant recipe count changed from 82");
            return;
        }
        if (!SatelliteNetwork.class.getName().equals("com.hbm.port.machine.satellite.SatelliteNetwork")) {
            helper.fail("Satellite network class moved");
            return;
        }
        helper.succeed();
    }
}
