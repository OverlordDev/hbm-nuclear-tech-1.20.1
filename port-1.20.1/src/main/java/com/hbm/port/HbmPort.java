package com.hbm.port;

import com.hbm.port.block.deco.Deco2Registration;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import com.hbm.port.block.bomb.multi.BombMultiRegistration;
import com.hbm.port.block.bomb.nuke.NukeBombRegistration;
import com.hbm.port.block.conveyor.ConveyorRegistration;
import com.hbm.port.block.crate.CrateRegistration;
import com.hbm.port.block.stairs1.Stairs1Registration;
import com.hbm.port.block.matblocks2.MatBlocks2Registration;
import com.hbm.port.block.decopipes.DecoPipesRegistration;
import com.hbm.port.block.signals.SignalsRegistration;
import com.hbm.port.block.lighting.LightingRegistration;
import com.hbm.port.block.radiation.RadiationBlocksRegistration;
import com.hbm.port.block.materials.MaterialBlocksRegistration;
import com.hbm.port.block.geology.GeologyRegistration;
import com.hbm.port.block.utility.UtilityRegistration;
import com.hbm.port.block.depth.DepthRegistration;
import com.hbm.port.block.crane.CraneRegistration;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.door2.Door2Registration;
import com.hbm.port.block.door.DoorRegistration;
import com.hbm.port.entity.glyphid.GlyphidRegistration;
import com.hbm.port.block.deco.SlabRegistration;
import com.hbm.port.block.deco.StairsRegistration;
import com.hbm.port.block.colored.ColoredConcreteRegistration;
import com.hbm.port.energy.wiring.WiringRegistration;
import com.hbm.port.sound.SoundRegistration;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.HbmFluids;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.item.HbmStamps;
import com.hbm.port.item.food.FoodRegistration;
import com.hbm.port.material.CobaltMaterials;
import com.hbm.port.material.Components;
import com.hbm.port.material.ExtraMaterialsRegistration;
import com.hbm.port.material.MiscMaterials;
import com.hbm.port.material.NetherOres;
import com.hbm.port.material.NuclearMaterials;
import com.hbm.port.material.armor.ArmorRegistration;
import com.hbm.port.material.circuit.CircuitRegistration;
import com.hbm.port.material.coltan.ColtanRegistration;
import com.hbm.port.material.armor.mask.MaskRegistration;
import com.hbm.port.item.med.MedRegistration;
import com.hbm.port.material.hazmat.HazmatRegistration;
import com.hbm.port.material.medical.MedicalRegistration;
import com.hbm.port.material.pwr.PwrFuelRegistration;
import com.hbm.port.material.uf6.Uf6Registration;
import com.hbm.port.material.waste.WasteRegistration;
import com.hbm.port.radiation.RadiationRegistration;
import com.hbm.port.material.parts.PartsRegistration;
import com.hbm.port.item.plain3.Plain3Registration;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.ore.OreRegistration;
import com.hbm.port.material.parts2.Parts2Registration;
import com.hbm.port.material.zirnox.ZirnoxRodRegistration;
import com.hbm.port.weapon.GunRegistration;
import com.hbm.port.worldgen.hive.HiveWorldgen;
import com.hbm.port.weapon.Guns2Registration;
import com.hbm.port.weapon.Guns3Registration;
import com.hbm.port.weapon.Guns4Registration;
import com.hbm.port.weapon.Guns5Registration;
import com.hbm.port.weapon.Guns6Registration;
import com.hbm.port.weapon.Guns7Registration;
import com.hbm.port.weapon.Guns8Registration;
import com.hbm.port.weapon.RocketsRegistration;
import com.hbm.port.weapon.grenade.GrenadeRegistration;
import com.hbm.port.material.zirc.ZirconiumRegistration;
import com.hbm.port.material.tool.ToolRegistration;
import com.hbm.port.material.tool.advanced.AdvancedToolRegistration;
import com.hbm.port.material.tool.ability.AbilityRegistration;
import com.hbm.port.machine.BlastFurnaceBlock;
import com.hbm.port.machine.BlastFurnacePartBlock;
import com.hbm.port.machine.BlastFurnaceItem;
import com.hbm.port.machine.BlastFurnaceEntity;
import com.hbm.port.machine.BlastFurnacePortEntity;
import com.hbm.port.machine.BlastFurnaceMenu;
import com.hbm.port.machine.BrickFurnaceBlock;
import com.hbm.port.machine.BrickFurnaceEntity;
import com.hbm.port.machine.BrickFurnaceMenu;
import com.hbm.port.machine.anvil.AnvilRegistration;
import com.hbm.port.machine.ammopress.AmmoPressRegistration;
import com.hbm.port.machine.annihilator.AnnihilatorRegistration;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.assemblyfactory.AssemblyFactoryRegistration;
import com.hbm.port.machine.autosawicf.AutosawIcfRegistration;
import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.machine.boiler.BoilerRegistration;
import com.hbm.port.machine.centrifuge.CentrifugeRegistration;
import com.hbm.port.machine.chemical.ChemicalPlantRegistration;
import com.hbm.port.machine.condenser.CondenserPoweredRegistration;
import com.hbm.port.machine.condenser.CondenserRegistration;
import com.hbm.port.machine.chemfactory.ChemFactoryRegistration;
import com.hbm.port.machine.cyclotron.CyclotronRegistration;
import com.hbm.port.machine.converters.ConverterRegistration;
import com.hbm.port.machine.deuterium.DeuteriumRegistration;
import com.hbm.port.machine.diesel.DieselRegistration;
import com.hbm.port.machine.electricfurnace.ElectricFurnaceRegistration;
import com.hbm.port.machine.electrolyser.ElectrolyserRegistration;
import com.hbm.port.machine.excavator.ExcavatorRegistration;
import com.hbm.port.machine.epresschamber.EPressChamberRegistration;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.gascent.GasCentRegistration;
import com.hbm.port.machine.flare.FlareRegistration;
import com.hbm.port.machine.ironfurnace.IronFurnaceRegistration;
import com.hbm.port.machine.mixer.MixerRegistration;
import com.hbm.port.machine.anvil.AnvilRegistration;
import com.hbm.port.machine.oven.OvenRegistration;
import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.machine.oil.FractionRegistration;
import com.hbm.port.machine.oil.CrackerRegistration;
import com.hbm.port.machine.oil.LiquefactorRegistration;
import com.hbm.port.machine.oil.RefineryRegistration;
import com.hbm.port.machine.fluidutil.FluidUtilRegistration;
import com.hbm.port.machine.foundry.FoundryRegistration;
import com.hbm.port.machine.fusion.FusionRegistration;
import com.hbm.port.machine.icf.IcfRegistration;
import com.hbm.port.machine.industrial.IndustrialRegistration;
import com.hbm.port.machine.keyforgemisc.KeyForgeMiscRegistration;
import com.hbm.port.machine.mininglaser.MiningLaserRegistration;
import com.hbm.port.machine.orbusprecass.OrbusPrecassRegistration;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import com.hbm.port.machine.powergen.PowerGenRegistration;
import com.hbm.port.machine.pyrocoker.PyroCokerRegistration;
import com.hbm.port.machine.pwr.PwrRegistration;
import com.hbm.port.machine.radutil.RadUtilRegistration;
import com.hbm.port.machine.reactorlegacy.ReactorLegacyRegistration;
import com.hbm.port.machine.satellite.SatelliteRegistration;
import com.hbm.port.machine.silex.SilexRegistration;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import com.hbm.port.machine.turret.TurretRegistration;
import com.hbm.port.machine.turbinereformer.TurbineReformerRegistration;
import com.hbm.port.machine.utilmachines.UtilMachinesRegistration;
import com.hbm.port.machine.workshop.WorkshopRegistration;
import com.hbm.port.pollution.PollutionRegistration;
import com.hbm.port.missile.MissileRegistration;
import com.hbm.port.missile.assembly.MissileAssemblyRegistration;
import com.hbm.port.machine.rbmk.RbmkRegistration;
import com.hbm.port.machine.press.PressRegistration;
import com.hbm.port.machine.sawmill.SawmillRegistration;
import com.hbm.port.machine.shredder.ShredderRegistration;
import com.hbm.port.machine.solar.SolarRegistration;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.TankRegistration;
import com.hbm.port.machine.steelfurnace.SteelFurnaceRegistration;
import com.hbm.port.machine.turbine.TurbineRegistration;
import com.hbm.port.machine.welder.WelderRegistration;
import com.hbm.port.machine.woodburner.WoodBurnerRegistration;
import com.hbm.port.machine.zirnox.ZirnoxRegistration;
import com.hbm.port.recipe.BlastFurnaceRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(HbmPort.MOD_ID)
public class HbmPort {
    public static final String MOD_ID = "hbm";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final RegistryObject<Item> INGOT_COPPER = ITEMS.register("ingot_copper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_COPPER = ITEMS.register("powder_copper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_RED_COPPER = ITEMS.register("ingot_red_copper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_RED_COPPER = ITEMS.register("powder_red_copper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_STEEL = ITEMS.register("ingot_steel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_STEEL = ITEMS.register("powder_steel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_LEAD = ITEMS.register("ingot_lead", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_LEAD = ITEMS.register("powder_lead", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_ALUMINIUM = ITEMS.register("ingot_aluminium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_ALUMINIUM = ITEMS.register("powder_aluminium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CHUNK_CRYOLITE = ITEMS.register("chunk_cryolite", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_TITANIUM = ITEMS.register("ingot_titanium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_TITANIUM = ITEMS.register("powder_titanium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_TUNGSTEN = ITEMS.register("ingot_tungsten", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_TUNGSTEN = ITEMS.register("powder_tungsten", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Block> BLOCK_COPPER = registerMetalBlock("copper", 20.0F);
    public static final RegistryObject<Block> BLOCK_RED_COPPER = registerMetalBlock("red_copper", 25.0F);
    public static final RegistryObject<Block> BLOCK_STEEL = registerMetalBlock("steel", 50.0F);
    public static final RegistryObject<Block> BLOCK_LEAD = registerMetalBlock("lead", 50.0F);
    public static final RegistryObject<Block> BLOCK_ALUMINIUM = registerMetalBlock("aluminium", 20.0F);
    public static final RegistryObject<Block> BLOCK_TITANIUM = registerMetalBlock("titanium", 50.0F);
    public static final RegistryObject<Block> BLOCK_TUNGSTEN = registerMetalBlock("tungsten", 20.0F);


    public static final RegistryObject<Block> ORE_COPPER = registerOre("copper");
    public static final RegistryObject<Block> ORE_TITANIUM = registerOre("titanium");
    public static final RegistryObject<Block> ORE_TUNGSTEN = registerOre("tungsten");
    public static final RegistryObject<Block> ORE_LEAD = registerOre("lead");

    public static final RegistryObject<Block> ORE_ALUMINIUM = registerOre("aluminium");

    private static RegistryObject<Block> registerOre(String metal) {
        return registerOre(metal, 10.0F);
    }

    private static RegistryObject<Block> registerOre(String metal, float resistance) {
        String name = "ore_" + metal;
        RegistryObject<Block> block = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of()
                .strength(5.0F, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops()));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static RegistryObject<Block> registerMetalBlock(String metal, float resistance) {
        String name = "block_" + metal;
        RegistryObject<Block> block = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of()
                .strength(5.0F, resistance).sound(SoundType.METAL).requiresCorrectToolForDrops()));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    public static final RegistryObject<Item> SULFUR = ITEMS.register("sulfur", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Block> ORE_SULFUR = registerOre("sulfur");
    public static final RegistryObject<Block> BLOCK_SULFUR = registerMetalBlock("sulfur", 10.0F);
    public static final RegistryObject<Item> NITER = ITEMS.register("niter", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Block> ORE_NITER = registerOre("niter");
    public static final RegistryObject<Block> BLOCK_NITER = registerMetalBlock("niter", 10.0F);
    public static final RegistryObject<Item> FLUORITE = ITEMS.register("fluorite", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Block> ORE_FLUORITE = registerOre("fluorite");
    public static final RegistryObject<Block> BLOCK_FLUORITE = registerMetalBlock("fluorite", 10.0F);

    public static final RegistryObject<Item> LIGNITE = ITEMS.register("lignite", LigniteItem::new);
    public static final RegistryObject<Item> POWDER_LIGNITE = ITEMS.register("powder_lignite", LigniteItem::new);
    public static final RegistryObject<Block> ORE_LIGNITE = registerOre("lignite", 15.0F);

    public static final RegistryObject<Block> BRICK_FURNACE = BLOCKS.register("machine_furnace_brick_off", () -> new BrickFurnaceBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).requiresCorrectToolForDrops().lightLevel(state -> state.getValue(BrickFurnaceBlock.LIT) ? 15 : 0)));
    public static final RegistryObject<Item> BRICK_FURNACE_ITEM = ITEMS.register("machine_furnace_brick_off", () -> new BlockItem(BRICK_FURNACE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<BrickFurnaceEntity>> BRICK_FURNACE_ENTITY = BLOCK_ENTITIES.register("brick_furnace", () -> BlockEntityType.Builder.of(BrickFurnaceEntity::new, BRICK_FURNACE.get()).build(null));
    public static final RegistryObject<MenuType<BrickFurnaceMenu>> BRICK_FURNACE_MENU = MENUS.register("brick_furnace", () -> new MenuType<>(BrickFurnaceMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<Item> ASH_WOOD = ITEMS.register("ash_wood", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ASH_COAL = ITEMS.register("ash_coal", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ASH_MISC = ITEMS.register("ash_misc", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> BALL_FIRECLAY = ITEMS.register("ball_fireclay", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_FIREBRICK = ITEMS.register("ingot_firebrick", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Block> BRICK_FIRE = BLOCKS.register("brick_fire", () -> new Block(BlockBehaviour.Properties.of().strength(5.0F, 35.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> BRICK_FIRE_ITEM = ITEMS.register("brick_fire", () -> new BlockItem(BRICK_FIRE.get(), new Item.Properties()));

    public static final RegistryObject<Item> POWDER_COAL = ITEMS.register("powder_coal", () -> new Item(new Item.Properties()) {
        @Override public int getBurnTime(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.crafting.RecipeType<?> type) { return 1600; }
    });
    public static final RegistryObject<Item> POWDER_COAL_TINY = ITEMS.register("powder_coal_tiny", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_FLUX = ITEMS.register("powder_flux", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> INGOT_BERYLLIUM = ITEMS.register("ingot_beryllium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_BERYLLIUM = ITEMS.register("powder_beryllium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> NUGGET_BERYLLIUM = ITEMS.register("nugget_beryllium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BILLET_BERYLLIUM = ITEMS.register("billet_beryllium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Block> ORE_BERYLLIUM = registerOre("beryllium", 15.0F);
    public static final RegistryObject<Block> BLOCK_BERYLLIUM = registerMetalBlock("beryllium", 20.0F);

    public static final RegistryObject<Item> INGOT_SLAG = ITEMS.register("ingot_slag", () -> new Item(new Item.Properties()));
    public static final RegistryObject<RecipeSerializer<BlastFurnaceRecipe>> BLAST_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register("blast_furnace", BlastFurnaceRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<BlastFurnaceRecipe>> BLAST_RECIPE_TYPE = RECIPE_TYPES.register("blast_furnace", () -> new RecipeType<>() {
        @Override public String toString() { return "hbm:blast_furnace"; }
    });

    public static final RegistryObject<Item> NUGGET_LEAD = ITEMS.register("nugget_lead", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PLATE_LEAD = ITEMS.register("plate_lead", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PLATE_COPPER = ITEMS.register("plate_copper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PLATE_STEEL = ITEMS.register("plate_steel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PLATE_TITANIUM = ITEMS.register("plate_titanium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PLATE_ALUMINIUM = ITEMS.register("plate_aluminium", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Block> BLAST_FURNACE = BLOCKS.register("machine_blast_furnace", () -> new BlastFurnaceBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion().requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> BLAST_FURNACE_PART = BLOCKS.register("blast_furnace_part", () -> new BlastFurnacePartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> BLAST_FURNACE_ITEM = ITEMS.register("machine_blast_furnace", () -> new BlastFurnaceItem(BLAST_FURNACE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<BlastFurnaceEntity>> BLAST_FURNACE_ENTITY = BLOCK_ENTITIES.register("blast_furnace", () -> BlockEntityType.Builder.of(BlastFurnaceEntity::new, BLAST_FURNACE.get()).build(null));
    public static final RegistryObject<BlockEntityType<BlastFurnacePortEntity>> BLAST_FURNACE_PORT_ENTITY = BLOCK_ENTITIES.register("blast_furnace_port", () -> BlockEntityType.Builder.of(BlastFurnacePortEntity::new, BLAST_FURNACE_PART.get()).build(null));
    public static final RegistryObject<MenuType<BlastFurnaceMenu>> BLAST_FURNACE_MENU = MENUS.register("blast_furnace", () -> new MenuType<>(BlastFurnaceMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public HbmPort() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        HbmFluids.register(modBus);
        FluidRegistration.register(modBus);
        ContainerRegistration.register(modBus);
        EnergyRegistration.register(modBus);
        SoundRegistration.register(modBus);
        WiringRegistration.register(modBus);
        HbmStamps.register(modBus);
        NuclearMaterials.register(modBus);
        NetherOres.register(modBus);
        CobaltMaterials.register(modBus);
        Components.register(modBus);
        PartsRegistration.register(modBus);
        Parts2Registration.register(modBus);
        MissingItemsRegistration.register(modBus);
        Plain3Registration.register(modBus);
        OreRegistration.register(modBus);
        DepthRegistration.register(modBus);
        UtilityRegistration.register(modBus);
        GeologyRegistration.register(modBus);
        MaterialBlocksRegistration.register(modBus);
        RadiationBlocksRegistration.register(modBus);
        LightingRegistration.register(modBus);
        SignalsRegistration.register(modBus);
        DecoPipesRegistration.register(modBus);
        MatBlocks2Registration.register(modBus);
        Stairs1Registration.register(modBus);
        CrateRegistration.register(modBus);
        FoodRegistration.register(modBus);
        CircuitRegistration.register(modBus);
        ExtraMaterialsRegistration.register(modBus);
        ColtanRegistration.register(modBus);
        ZirnoxRodRegistration.register(modBus);
        ZirconiumRegistration.register(modBus);
        GunRegistration.register(modBus);
        HiveWorldgen.register(modBus);
        Guns2Registration.register(modBus);
        Guns3Registration.register(modBus);
        Guns4Registration.register(modBus);
        Guns5Registration.register(modBus);
        Guns6Registration.register(modBus);
        Guns7Registration.register(modBus);
        Guns8Registration.register(modBus);
        GrenadeRegistration.register(modBus);
        RocketsRegistration.register(modBus);
        ArmorRegistration.register(modBus);
        HazmatRegistration.register(modBus);
        MaskRegistration.register(modBus);
        RadiationRegistration.register(modBus);
        MedicalRegistration.register(modBus);
        MedRegistration.register(modBus);
        PwrFuelRegistration.register(modBus);
        WasteRegistration.register(modBus);
        Uf6Registration.register(modBus);
        ToolRegistration.register(modBus);
        AdvancedToolRegistration.register(modBus);
        AbilityRegistration.register(modBus);
        MiscMaterials.register(modBus);
        PressRegistration.register(modBus);
        IronFurnaceRegistration.register(modBus);
        AnvilRegistration.register(modBus);
        ExplosivesRegistration.register(modBus);
        NukeBombRegistration.register(modBus);
        BombMultiRegistration.register(modBus);
        GlyphidRegistration.register(modBus);
        ConveyorRegistration.register(modBus);
        CraneRegistration.register(modBus);
        DecoRegistration.register(modBus);
        DoorRegistration.register(modBus);
        Door2Registration.register(modBus);
        Deco2Registration.register(modBus);
        SlabRegistration.register(modBus);
        StairsRegistration.register(modBus);
        ColoredConcreteRegistration.register(modBus);
        ExcavatorRegistration.register(modBus);
        EPressChamberRegistration.register(modBus);
        FireboxRegistration.register(modBus);
        ElectricFurnaceRegistration.register(modBus);
        CentrifugeRegistration.register(modBus);
        SteelFurnaceRegistration.register(modBus);
        AssemblyFactoryRegistration.register(modBus);
        AutosawIcfRegistration.register(modBus);
        BatteryRegistration.register(modBus);
        BoilerRegistration.register(modBus);
        AmmoPressRegistration.register(modBus);
        AnnihilatorRegistration.register(modBus);
        AssemblyRegistration.register(modBus);
        ShredderRegistration.register(modBus);
        TankRegistration.register(modBus);
        TurbineRegistration.register(modBus);
        ZirnoxRegistration.register(modBus);
        CondenserRegistration.register(modBus);
        CondenserPoweredRegistration.register(modBus);
        SolarRegistration.register(modBus);
        OilRegistration.register(modBus);
        LiquefactorRegistration.register(modBus);
        RefineryRegistration.register(modBus);
        FluidUtilRegistration.register(modBus);
        FoundryRegistration.register(modBus);
        FusionRegistration.register(modBus);
        IcfRegistration.register(modBus);
        IndustrialRegistration.register(modBus);
        KeyForgeMiscRegistration.register(modBus);
        MiningLaserRegistration.register(modBus);
        OrbusPrecassRegistration.register(modBus);
        OreProcRegistration.register(modBus);
        PowerGenRegistration.register(modBus);
        PyroCokerRegistration.register(modBus);
        PwrRegistration.register(modBus);
        ReactorLegacyRegistration.register(modBus);
        RadUtilRegistration.register(modBus);
        SatelliteRegistration.register(modBus);
        SilexRegistration.register(modBus);
        SlopperRadiolysisRegistration.register(modBus);
        TurretRegistration.register(modBus);
        TurbineReformerRegistration.register(modBus);
        UtilMachinesRegistration.register(modBus);
        WorkshopRegistration.register(modBus);
        PollutionRegistration.register(modBus);
        MissileRegistration.register(modBus);
        MissileAssemblyRegistration.register(modBus);
        RbmkRegistration.register(modBus);
        FractionRegistration.register(modBus);
        CrackerRegistration.register(modBus);
        ElectrolyserRegistration.register(modBus);
        ChemicalPlantRegistration.register(modBus);
        MixerRegistration.register(modBus);
        WelderRegistration.register(modBus);
        FlareRegistration.register(modBus);
        GasCentRegistration.register(modBus);
        ChemFactoryRegistration.register(modBus);
        CyclotronRegistration.register(modBus);
        ConverterRegistration.register(modBus);
        DeuteriumRegistration.register(modBus);
        DieselRegistration.register(modBus);
        BarrelRegistration.register(modBus);
        WoodBurnerRegistration.register(modBus);
        OvenRegistration.register(modBus);
        SawmillRegistration.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        RECIPE_TYPES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(this::addCreativeItems);
    }

    private void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(BLOCK_BERYLLIUM);
            event.accept(BLOCK_SULFUR);
            event.accept(BLOCK_NITER);
            event.accept(BLOCK_FLUORITE);

            event.accept(BLOCK_COPPER);
            event.accept(BLOCK_RED_COPPER);
            event.accept(BLOCK_STEEL);
            event.accept(BLOCK_LEAD);
            event.accept(BLOCK_ALUMINIUM);
            event.accept(BLOCK_TITANIUM);
            event.accept(BLOCK_TUNGSTEN);
        }
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(ORE_BERYLLIUM);
            event.accept(ORE_SULFUR);
            event.accept(ORE_NITER);
            event.accept(ORE_FLUORITE);

            event.accept(ORE_ALUMINIUM);
            event.accept(ORE_LIGNITE);
            event.accept(ORE_COPPER);
            event.accept(ORE_TITANIUM);
            event.accept(ORE_TUNGSTEN);
            event.accept(ORE_LEAD);
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(BRICK_FURNACE_ITEM);
            event.accept(BLAST_FURNACE_ITEM);
            event.accept(BRICK_FIRE_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(INGOT_BERYLLIUM);
            event.accept(POWDER_BERYLLIUM);
            event.accept(NUGGET_BERYLLIUM);
            event.accept(BILLET_BERYLLIUM);

            event.accept(BALL_FIRECLAY);
            event.accept(INGOT_FIREBRICK);
            event.accept(NUGGET_LEAD);
            event.accept(PLATE_LEAD);
            event.accept(PLATE_COPPER);
            event.accept(PLATE_STEEL);
            event.accept(PLATE_TITANIUM);
            event.accept(PLATE_ALUMINIUM);
            event.accept(INGOT_SLAG);
            event.accept(POWDER_COAL);
            event.accept(POWDER_COAL_TINY);
            event.accept(POWDER_FLUX);
            event.accept(ASH_WOOD);
            event.accept(ASH_COAL);
            event.accept(ASH_MISC);
            event.accept(LIGNITE);
            event.accept(POWDER_LIGNITE);
            event.accept(SULFUR);
            event.accept(NITER);
            event.accept(FLUORITE);

            event.accept(INGOT_COPPER);
            event.accept(POWDER_COPPER);
            event.accept(INGOT_RED_COPPER);
            event.accept(POWDER_RED_COPPER);
            event.accept(INGOT_STEEL);
            event.accept(POWDER_STEEL);
            event.accept(INGOT_LEAD);
            event.accept(POWDER_LEAD);
            event.accept(INGOT_ALUMINIUM);
            event.accept(POWDER_ALUMINIUM);
            event.accept(CHUNK_CRYOLITE);
            event.accept(INGOT_TITANIUM);
            event.accept(POWDER_TITANIUM);
            event.accept(INGOT_TUNGSTEN);
            event.accept(POWDER_TUNGSTEN);
        }
    }
}
