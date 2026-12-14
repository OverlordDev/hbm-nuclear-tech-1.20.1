# HBM block registration audit · 1.7.10 → 1.20.1

**531 original block IDs missing** across 981 active registrations. The port declares **553 distinct block IDs**, including parts and test blocks.

|Original group|IDs|Direct ID|Renamed or split only|Missing|
|---|---:|---:|---:|---:|
|Single|916|423|9|484|
|Multi/meta|65|9|9|47|
|Total|981|432|18|531|

18 multi/meta IDs have coverage, including 9 partial and 9 with all subtype slots represented. Shared port IDs can cover several originals. Counts measure registration and variant presence only.

## Top 40 missing blocks

Estimated priority by common build use, progression dependencies and visibility. The inventory below gives classes and names.

|Rank|ID|Rank|ID|
|---:|---|---:|---|
|1|`machine_transformer`|21|`machine_controller`|
|2|`fluid_pump`|22|`rbmk_loader`|
|3|`fluid_valve`|23|`machine_conveyor_press`|
|4|`red_connector`|24|`machine_rockmill`|
|5|`red_pylon`|25|`machine_strand_caster`|
|6|`machine_steam_engine`|26|`heater_oilburner`|
|7|`machine_tower_large`|27|`machine_teleporter`|
|8|`machine_tower_small`|28|`machine_armor_table`|
|9|`machine_stirling`|29|`machine_weapon_table`|
|10|`heater_electric`|30|`vault_door`|
|11|`machine_well`|31|`silo_hatch`|
|12|`geiger`|32|`cargo_elevator`|
|13|`machine_siren`|33|`glass_lead`|
|14|`crate_steel`|34|`ore_bedrock_oil`|
|15|`watz`|35|`ore_rare`|
|16|`mass_storage`|36|`block_graphite`|
|17|`red_cable_paintable`|37|`dfc_core`|
|18|`substation`|38|`soyuz_launcher`|
|19|`machine_waste_drum`|39|`emp_bomb`|
|20|`rad_absorber`|40|`balefire`|

## Renamed and probable equivalents

|Original ID|Port ID|Evidence|
|---|---|---|
|`machine_rtg_grey`|`machine_rtg`|RtgBlock retains the grey translation key|
|`machine_furnace_brick_on`|`machine_furnace_brick_off`|BrickFurnaceBlock.LIT|
|`machine_electric_furnace_off`|`machine_electric_furnace`|ElectricFurnaceBlock and off model|
|`machine_electric_furnace_on`|`machine_electric_furnace`|ElectricFurnaceBlock and lit model|
|`dummy_block_blast`|`blast_door_part`|BlastDoorPartBlock cites DummyBlockBlast|
|`dummy_plate_launch_table`|`launch_table_part`|Shared part class documents both original dummies|
|`dummy_port_launch_table`|`launch_table_part`|Shared part class documents both original dummies|
|`dummy_plate_compact_launcher`|`compact_launcher_part`|Shared part class documents both original dummies|
|`dummy_port_compact_launcher`|`compact_launcher_part`|Shared part class documents both original dummies|

`reactor_research` and `reactor_zirnox` are Java fields. Their original names `machine_reactor_small` and `machine_zirnox` match directly. `NukeBomb2Kind.BALEFIRE` resolves to `nuke_fstbmb`. The separate fire block `balefire` is missing.

## Missing by subsystem

Each cell gives the original ID, constructor class and English name. A dash means no matching English key. An ellipsis marks a sample subtype name. Multi/meta misses also appear in the coverage table.

### Reactors and fusion (31)

|Block · class · name|Block · class · name|
|---|---|
|`block_graphite` · BlockGraphite · Block of Graphite|`block_graphite_detector` · BlockGraphiteNeutronDetector · Pile Neutron Detector (LEGACY)|
|`block_graphite_drilled` · BlockGraphiteDrilled · Drilled Graphite (LEGACY)|`block_graphite_fuel` · BlockGraphiteFuel · Pile Fuel (LEGACY)|
|`block_graphite_lithium` · BlockGraphiteBreedingFuel · Pile Lithium Fuel (LEGACY)|`block_graphite_plutonium` · BlockGraphiteSource · Pile Fuel (Bred) (LEGACY)|
|`block_graphite_rod` · BlockGraphiteRod · Pile Control Rod (LEGACY)|`block_graphite_source` · BlockGraphiteSource · Pile Neutron Source (LEGACY)|
|`block_graphite_tritium` · BlockGraphiteBreedingProduct · Pile Lithium Fuel (Bred) (LEGACY)|`dfc_core` · CoreCore · Dark Fusion Core|
|`dfc_emitter` · CoreComponent · DFC Emitter|`dfc_injector` · CoreComponent · DFC Fuel Injector|
|`dfc_receiver` · CoreComponent · DFC Receiver|`dfc_stabilizer` · CoreComponent · DFC Stabilizer|
|`fusion_heater` · BlockPillar · Plasma Heater Component|`machine_controller` · MachineReactorControl · Reactor Remote Control Block|
|`machine_rtg_furnace_off` · MachineRtgFurnace · RTG Furnace|`machine_rtg_furnace_on` · MachineRtgFurnace · RTG Furnace|
|`machine_uf6_tank` · MachineUF6Tank · Uranium Hexafluoride Tank|`pile_block` · BlockPile · Chicago Pile|
|`pile_brick` · BlockPileBrick · Chicago Pile Graphite Bricks|`pile_device` · BlockPileDevice · Chicago Pile Control Rod …|
|`rbmk_display_blank` · RBMKMiniPanelBase · Blank Redstone-over-Radio Panel|`rbmk_loader` · RBMKLoader · RBMK Steam Connector|
|`struct_watz_core` · BlockWatzStruct · Watz Powerplant Core Component|`watz` · Watz · Watz Powerplant|
|`watz_cooler` · BlockPillar · Watz Reactor Supercooler|`watz_element` · BlockPillar · Watz Reaction Chamber|
|`watz_end` · BlockToolConversion · Watz Reactor Stability Element|`watz_pump` · WatzPump · Watz Pressure Pump|
|`zirnox_destroyed` · ZirnoxDestroyed · Destroyed ZIRNOX||

### Power and wiring (35)

|Block · class · name|Block · class · name|
|---|---|
|`cable_detector` · CableDetector · Redstone Power Switch|`cable_diode` · CableDiode · Red Copper Diode|
|`cable_switch` · CableSwitch · Power Switch|`capacitor_bus` · MachineCapacitorBus · Capacitor Bus (LEGACY)|
|`capacitor_copper` · MachineCapacitor · Old Capacitor|`capacitor_gold` · MachineCapacitor · Golden Capacitor (LEGACY)|
|`capacitor_niobium` · MachineCapacitor · Niobium Capacitor (LEGACY)|`capacitor_schrabidate` · MachineCapacitor · Schrabidate Capacitor (LEGACY)|
|`capacitor_tantalium` · MachineCapacitor · Tantalum Capacitor (LEGACY)|`charger` · Charger · Charging Station|
|`hev_battery` · HEVBattery · Suit Battery|`machine_steam_engine` · MachineSteamEngine · Steam Engine|
|`machine_stirling` · MachineStirling · Stirling Engine|`machine_stirling_creative` · MachineStirling · Creative Stirling Engine|
|`machine_stirling_steel` · MachineStirling · Heavy Stirling Engine|`machine_transformer` · MachineTransformer · 10k-20Hz Transformer|
|`machine_turbinegas` · MachineTurbineGas · Combined Cycle Gas Turbine|`meteor_battery` · BlockPillar · Starmetal Static Electricity Generator|
|`network_separator` · BlockNetworkSeparator · Network Separator|`red_cable_box` · PowerCableBox · Red Copper Boxcable|
|`red_cable_classic` · BlockCable · Red Copper Cable (Classic)|`red_cable_gauge` · BlockCableGauge · Power Gauge|
|`red_cable_paintable` · BlockCablePaintable · Paintable Red Copper Cable|`red_connector` · ConnectorRedWire · Electricity Connector|
|`red_connector_super` · ConnectorRedWireSuper · Heavy Duty Electricity Connector|`red_pylon` · PylonRedWire · Wooden Electricity Pylon|
|`red_pylon_large` · PylonLarge · Large Electricity Pylon|`red_pylon_medium_steel` · PylonMedium · Medium Steel Electricity Pylon|
|`red_pylon_medium_steel_transformer` · PylonMedium · Medium Steel Electricity Pylon with Transformer|`red_pylon_medium_wood` · PylonMedium · Medium Wooden Electricity Pylon|
|`red_pylon_medium_wood_transformer` · PylonMedium · Medium Wooden Electricity Pylon with Transformer|`red_pylon_steel` · PylonRedWire · Steel Electricity Pylon|
|`red_wire_coated` · WireCoated · Coated Red Copper Cable|`substation` · Substation · Substation|
|`tesla` · MachineTesla · Tesla Coil||

### Fluids, ducts and gases (40)

|Block · class · name|Block · class · name|
|---|---|
|`acid_block` · AcidBlock · Acid|`barrel_antimatter` · BlockFluidBarrel · Magnetic Antimatter Container|
|`barrel_corroded` · BlockFluidBarrel · Corroded Barrel|`barrel_plastic` · BlockFluidBarrel · Safe Barrel™|
|`barrel_tcalloy` · BlockFluidBarrel · Technetium Steel Barrel|`chlorine_gas` · BlockGasClorine · Chlorine Gas|
|`corium_block` · CoriumFinite · Corium|`flow_control_pump` · FlowControlPump · Flow Control Pump|
|`fluid_counter_valve` · FluidCounterValve · Fluid Valve with Counter|`fluid_duct_box` · FluidDuctBox · Universal Fluid Duct (Boxduct)|
|`fluid_duct_exhaust` · FluidDuctBoxExhaust · Exhaust Pipe|`fluid_duct_gauge` · FluidDuctGauge · Flow Gauge Pipe|
|`fluid_duct_paintable` · FluidDuctPaintable · Paintable Coated Universal Fluid Duct|`fluid_duct_paintable_block_exhaust` · FluidDuctPaintableBlockExhaust · Paintable Coated Exhaust Pipe|
|`fluid_pump` · FluidPump · Flow Control Pump|`fluid_switch` · FluidSwitch · Redstone Fluid Valve|
|`fluid_valve` · FluidValve · Fluid Valve|`gas_asbestos` · BlockGasAsbestos · Airborne Asbestos Particles|
|`gas_coal` · BlockGasCoal · Airborne Coal Dust|`gas_explosive` · BlockGasExplosive · Explosive Gas|
|`gas_flammable` · BlockGasFlammable · Flammable Gas|`gas_meltdown` · BlockGasMeltdown · Meltdown Gas|
|`gas_monoxide` · BlockGasMonoxide · Carbon Monoxide|`gas_radon` · BlockGasRadon · Radon Gas|
|`gas_radon_dense` · BlockGasRadonDense · Dense Radon Gas|`gas_radon_tomb` · BlockGasRadonTomb · Tomb Gas|
|`mud_block` · MudBlock · Poisonous Mud|`pipe_anchor` · FluidPipeAnchor · Pipe Anchor|
|`pipe_anchor_exhaust` · ExhaustPipeAnchor · Exhaust Pipe Anchor|`pipe_anchor_pneumatic` · PneumoPipeAnchor · Pneumatic Tube Anchor|
|`rad_lava_block` · RadBlock · Volcanic Lava|`refueler` · BlockRefueler · Refueling Station|
|`schrabidic_block` · SchrabidicBlock · Schrabidic Acid|`sulfuric_acid_block` · GenericFluidBlock · Sulfuric Acid|
|`toxic_block` · ToxicBlock · Stereotypical Green Ooze|`vent_chlorine` · BlockVent · Chlorine Vent|
|`vent_chlorine_seal` · BlockClorineSeal · Chlorine Seal|`vent_cloud` · BlockVent · Cloud Vent|
|`vent_pink_cloud` · BlockVent · Pink Cloud Vent|`volcanic_lava_block` · VolcanicBlock · Volcanic Lava|

### Radiation and contamination (20)

|Block · class · name|Block · class · name|
|---|---|
|`balefire` · Balefire · —|`block_corium` · BlockHazard · Corium|
|`block_corium_cobble` · BlockOutgas · Corebblestone|`block_fallout` · BlockHazardFalling · Block of Fallout|
|`block_trinitite` · BlockHazard · Block of Trinitite|`block_waste` · BlockNuclearWaste · Block of Nuclear Waste|
|`block_waste_painted` · BlockNuclearWaste · Painted Block of Nuclear Waste|`block_waste_vitrified` · BlockNuclearWaste · Vitrified Block of Nuclear Waste|
|`crystal_hardened` · BlockGeneric · Hardened Dark Crystal|`crystal_pulsar` · CrystalPulsar · Pulsating Crystal|
|`crystal_virus` · CrystalVirus · Dark Crystal|`digamma_matter` · DigammaMatter · —|
|`fire_digamma` · DigammaFlame · Lingering Digamma|`geiger` · GeigerCounter · Geiger Counter|
|`rad_absorber` · BlockAbsorber · Radiation Absorber …|`sellafield` · BlockSellafield · Sellafite …|
|`taint` · BlockTaint · Taint|`waste_leaves` · WasteLeaves · Dead Leaves|
|`waste_trinitite` · BlockTrinitite · Trinitite Ore|`waste_trinitite_red` · BlockTrinitite · Red Trinitite Ore|

### Bombs, launchers and space (30)

|Block · class · name|Block · class · name|
|---|---|
|`crashed_bomb` · BlockCrashedBomb · Dud|`det_charge` · ExplosiveCharge · Explosive Charge|
|`det_cord` · DetCord · Det Cord|`det_miner` · DetMiner · Mining Charge|
|`det_nuke` · ExplosiveCharge · Nuclear Charge|`emp_bomb` · BombFloat · EMP Device|
|`fireworks` · BlockFireworks · Firework Battery|`fissure_bomb` · BlockFissureBomb · Fissure Bomb|
|`flame_war` · BombFlameWar · Flame War in a Box|`float_bomb` · BombFloat · Levitation Bomb|
|`launchpad_lambda` · LaunchpadLambda · Lambda Launch Pad|`launchpad_soyuz` · LaunchpadSoyuz · Soyuz Launch Pad|
|`lox_barrel` · RedBarrel · LOX Barrel|`machine_satlink` · MachineSatLink · Satellite Ground Station|
|`machine_siren` · MachineSiren · Siren|`machine_tracking_radar` · MachineTrackingRadar · Satellite Tracking Radar|
|`pink_barrel` · RedBarrel · Kerosene Barrel|`red_barrel` · RedBarrel · Explosive Barrel|
|`soyuz_capsule` · SoyuzCapsule · Cargo Landing Capsule|`soyuz_launcher` · SoyuzLauncher · Soyuz Launch Platform|
|`struct_launcher` · BlockGeneric · Launch Pad Component Block|`struct_launcher_core` · BlockStruct · Compact Launcher Core Component|
|`struct_launcher_core_large` · BlockStruct · Launch Table Core Component|`struct_scaffold` · BlockGeneric · Launch Pad Scaffold Block|
|`struct_soyuz_core` · BlockSoyuzStruct · Soyuz Launcher Core Component|`taint_barrel` · RedBarrel · IMP Residue Barrel|
|`therm_endo` · BombThermo · Endothermic Bomb|`therm_exo` · BombThermo · Exothermic Bomb|
|`vitrified_barrel` · YellowBarrel · Vitrified Nuclear Waste Drum|`yellow_barrel` · YellowBarrel · Radioactive Barrel|

### Automation, storage and transport (50)

|Block · class · name|Block · class · name|
|---|---|
|`boat` · DecoBlock · Boat|`boxcar` · DecoBlock · Boxcar|
|`crate` · BlockCrate · Supply Crate|`crate_ammo` · BlockAmmoCrate · Starmetal Crate|
|`crate_can` · BlockCanCrate · Conserve Crate|`crate_desh` · BlockStorageCrate · Desh Crate|
|`crate_iron` · BlockStorageCrate · Iron Crate|`crate_jungle` · BlockJungleCrate · Enargite Crate|
|`crate_lead` · BlockCrate · Hazmat Crate|`crate_metal` · BlockCrate · Machine Crate|
|`crate_red` · BlockCrate · Red Crate|`crate_steel` · BlockStorageCrate · Steel Crate|
|`crate_supply` · BlockSupplyCrate · Supply Crate|`crate_tungsten` · BlockStorageCrate · Tungsten Crate|
|`crate_weapon` · BlockCrate · Weapon Crate|`drone_crate` · DroneCrate · Transport Drone Crate|
|`drone_crate_provider` · DroneDock · Logistics Provider Crate|`drone_crate_requester` · DroneDock · Logistics Requester Crate|
|`drone_dock` · DroneDock · Logistics Drone Dock|`drone_waypoint` · DroneWaypoint · Transport Drone Waypoint|
|`drone_waypoint_request` · DroneWaypointRequest · Logistics Drone Waypoint|`fan` · MachineFan · Fan|
|`machine_conveyor_press` · MachineConveyorPress · Conveyor Press|`machine_storage_drum` · StorageDrum · Nuclear Waste Disposal Drum|
|`machine_waste_drum` · WasteDrum · Spent Fuel Pool Drum|`mass_storage` · BlockMassStorage · Mass Storage Unit|
|`piston_inserter` · PistonInserter · Inserter|`pneumatic_storage_access` · PneumoStorageAccess · Pneumatic Storage Network - Access Terminal|
|`pneumatic_storage_clutter` · PneumoStorageClutter · Pneumatic Storage Network - Clutter Storage|`pneumatic_storage_exporter` · PneumoStorageExporter · Pneumatic Storage Network - Exporter|
|`pneumatic_storage_importer` · PneumoStorageImporter · Pneumatic Storage Network - Importer|`pneumatic_storage_mono` · PneumoStorageMono · Pneumatic Storage Network - Bulk Storage|
|`pneumatic_tube` · PneumoTube · Pneumatic Tube|`pneumatic_tube_paintable` · PneumoTubePaintableBlock · Paintable Pneumatic Tube|
|`rail_booster` · RailBooster · High Speed Booster Rail|`rail_highspeed` · RailGeneric · High Speed Rail|
|`rail_large_buffer` · RailStandardBuffer · Standard Gauge Buffer Stop Rail (5m)|`rail_large_curve` · RailStandardCurveBase · Standard Gauge Curve Rail (5m)|
|`rail_large_curve_7` · RailStandardCurveWide7 · Standard Gauge Curve Rail (7m)|`rail_large_curve_9` · RailStandardCurveWide9 · Standard Gauge Curve Rail (9m)|
|`rail_large_ramp` · RailStandardRamp · Standard Gauge Ramp Rail (5m)|`rail_large_straight` · RailStandardStraight · Standard Gauge Rail (5m)|
|`rail_large_straight_short` · RailStandardStraightShort · Standard Gauge Rail (1m)|`rail_large_switch` · RailStandardSwitch · Standard Gauge Switch Rail (15m, Left)|
|`rail_large_switch_flipped` · RailStandardSwitchFlipped · Standard Gauge Switch Rail (15m, Right)|`rail_narrow` · RailGeneric · Narrow Gauge Cart Rail|
|`rail_narrow_curve` · RailNarrowCurve · —|`rail_narrow_straight` · RailNarrowStraight · —|
|`rail_wood` · RailGeneric · Wooden Tracks|`safe` · BlockStorageCrate · Safe|

### Signals and computing (16)

|Block · class · name|Block · class · name|
|---|---|
|`broadcaster_pc` · PinkCloudBroadcaster · Corrupted Broadcaster|`machine_supercomputer` · MachineSuperComputer · Supercomputer|
|`machine_tape_drive` · MachineTapeDrive · Drive Enclosure|`oc_cable_paintable` · BlockOpenComputersCablePaintable · Paintable Network Cable|
|`radio_autocal` · RadioAUTOCAL · AUTOCAL Automatic Calculator|`radio_telex` · RadioTelex · Telex Machine|
|`radio_torch_controller` · RadioTorchController · Redstone-over-Radio Controller|`radio_torch_counter` · RadioTorchCounter · Redstone-over-Radio Item Counter|
|`radio_torch_logic` · RadioTorchLogic · Redstone-over-Radio Logic Receiver|`radio_torch_reader` · RadioTorchReader · Redstone-over-Radio Reader|
|`radio_torch_receiver` · RadioTorchReceiver · Redstone-over-Radio Receiver|`radio_torch_relay` · RadioTorchRelay · Redstone-over-Radio Calculation Relay|
|`radio_torch_sender` · RadioTorchSender · Redstone-over-Radio Transmitter|`radiobox` · Radiobox · Rosenberg Pest Control Box|
|`radiorec` · RadioRec · FM Radio|`tape_recorder` · DecoTapeRecorder · Tape Recorder|

### Machines, processing and research (62)

|Block · class · name|Block · class · name|
|---|---|
|`anvil_arsenic_bronze` · NTMAnvil · Arsenic Bronze Anvil|`anvil_bismuth_bronze` · NTMAnvil · Bismuth Bronze Anvil|
|`anvil_desh` · NTMAnvil · Desh Anvil|`anvil_dnt` · NTMAnvil · Dineutronium Anvil|
|`anvil_ferrouranium` · NTMAnvil · Ferrouranium Anvil|`anvil_murky` · NTMAnvil · Murky Anvil|
|`anvil_osmiridium` · NTMAnvil · Osmiridium Anvil|`anvil_saturnite` · NTMAnvil · Saturnite Anvil|
|`anvil_schrabidate` · NTMAnvil · Ferric Schrabidate Anvil|`cm_block` · BlockCM · Bronze Machine Casing …|
|`cm_circuit` · BlockCM · Tier 1 Circuit Block …|`cm_engine` · BlockCM · Bismuth Motor Block …|
|`cm_flux` · BlockCMFlux · Neutron Flux Receiver|`cm_heat` · BlockCMHeat · Heat Receiver|
|`cm_port` · BlockCMPort · Bronze Port …|`cm_sheet` · BlockCM · Bronze Sheet …|
|`cm_tank` · BlockCMGlass · Bronze Tank …|`custom_machine` · BlockCustomMachine · —|
|`custom_machine_anchor` · BlockCMAnchor · Custom Machine Structure Positioning Anchor|`field_disturber` · MachineFieldDisturber · High Energy Field Jammer|
|`fraction_spacer` · FractionSpacer · Fractioning Tower Separator|`hadron_coil_alloy` · BlockHadronCoil · Dense Superconducting Coil|
|`hadron_coil_chlorophyte` · BlockHadronCoil · Dense Chlorophyte Coil|`hadron_coil_gold` · BlockHadronCoil · Dense Gold Coil|
|`hadron_coil_magtung` · BlockHadronCoil · Dense 4000K Superconductor Coil|`hadron_coil_mese` · BlockHadronCoil · Dense Mese Coil|
|`hadron_coil_neodymium` · BlockHadronCoil · Dense Neodymium Coil|`hadron_coil_schrabidate` · BlockHadronCoil · Dense Schrabidate Coil|
|`hadron_coil_schrabidium` · BlockHadronCoil · Dense Schrabidic Coil|`hadron_coil_starmetal` · BlockHadronCoil · Dense Starmetal Coil|
|`heater_electric` · HeaterElectric · Electric Heater|`heater_heatex` · HeaterHeatex · Heat Exchanging Heater|
|`heater_oilburner` · HeaterOilburner · Fluid Burner|`machine_armor_table` · BlockArmorTable · Armor Modification Table|
|`machine_boiler_off` · MachineBoiler · Old Boiler|`machine_chungus` · MachineChungus · Leviathan Steam Turbine|
|`machine_difurnace_extension` · MachineDiFurnaceExtension · Blast Furnace Extension (LEGACY)|`machine_difurnace_off` · MachineDiFurnace · Blast Furnace (LEGACY)|
|`machine_difurnace_on` · MachineDiFurnace · Blast Furnace (LEGACY)|`machine_difurnace_rtg_off` · MachineDiFurnaceRTG · Nuclear Blast Furnace (LEGACY)|
|`machine_difurnace_rtg_on` · MachineDiFurnaceRTG · Nuclear Blast Furnace (LEGACY)|`machine_hephaestus` · MachineHephaestus · Geothermal Heat Exchanger|
|`machine_intake` · MachineIntake · Air Intake|`machine_lpw2` · MachineLPW2 · —|
|`machine_rockmill` · MachineRockMill · Rock Mill|`machine_strand_caster` · MachineStrandCaster · Strand Caster|
|`machine_teleporter` · MachineTeleporter · Teleporter|`machine_thresher` · MachineThresher · Automatic Thresher|
|`machine_tower_large` · MachineTowerLarge · Cooling Tower|`machine_tower_small` · MachineTowerSmall · Auxiliary Cooling Tower|
|`machine_vacuum_distill` · MachineVacuumDistill · Vacuum Refinery|`machine_weapon_table` · BlockWeaponTable · Weapon Modification Table|
|`machine_well` · MachineOilWell · Oil Derrick|`pa_beamline` · BlockPABeamline · Beamline|
|`pa_detector` · BlockPADetector · Particle Detector|`pa_dipole` · BlockPADipole · Dipole Magnets|
|`pa_quadrupole` · BlockPAQuadrupole · Quadrupole Magnets|`pa_rfc` · BlockPARFC · RF Cavity|
|`pa_source` · BlockPASource · Particle Source|`press_preheater` · BlockBase · Burner Press Preheater|
|`teleanchor` · MachineTeleanchor · Teleportation Anchor|`vending_machine` · BlockVendingMachine · Vending Machine|

### Doors and security (27)

|Block · class · name|Block · class · name|
|---|---|
|`barbed_wire` · BarbedWire · Barbed Wire|`barbed_wire_acid` · BarbedWire · Caustic Barbed Wire|
|`barbed_wire_fire` · BarbedWire · Flaming Barbed Wire|`barbed_wire_poison` · BarbedWire · Poisoned Barbed Wire|
|`barbed_wire_ultradeath` · BarbedWire · Radioactive Barbed Wire|`barbed_wire_wither` · BarbedWire · Withered Barbed Wire|
|`cargo_door` · BlockDoorGeneric · Cargo Door|`cargo_elevator` · BlockCargoElevator · Cargo Elevator|
|`fire_door` · BlockDoorGeneric · Fire Door|`large_vehicle_door` · BlockDoorGeneric · Large Vehicle Door|
|`qe_containment` · BlockDoorGeneric · QE Containment Door|`qe_sliding_door` · BlockDoorGeneric · QE Sliding Door|
|`round_airlock_door` · BlockDoorGeneric · Round Airlock Door|`sandbags` · BlockSandbags · Sandbags|
|`seal_controller` · BlockSeal · Silo Hatch Opener|`seal_frame` · BlockGeneric · Silo Hatch Frame|
|`seal_hatch` · BlockHatch · Silo Hatch|`secure_access_door` · BlockDoorGeneric · Secure Access Door|
|`silo_hatch` · BlockDoorGeneric · Silo Hatch|`silo_hatch_large` · BlockDoorGeneric · Large Silo Hatch|
|`sliding_blast_door` · BlockDoorGeneric · Sliding Blast Door|`sliding_seal_door` · BlockDoorGeneric · Sliding Seal Door|
|`spikes` · Spikes · Spikes|`transition_seal` · BlockDoorGeneric · Transition Seal|
|`vault_door` · BlockDoorGeneric · Vault-Tec Blast Door|`water_door` · BlockDoorGeneric · Water Door|
|`wood_barrier` · BlockBarrier · Wooden Barrier||

### Ores and geology (41)

|Block · class · name|Block · class · name|
|---|---|
|`block_meteor_molten` · BlockOre · Hot Meteorite Cobblestone|`block_meteor_treasure` · BlockMeteoriteTreasure · Meteorite Treasure Block|
|`cluster_aluminium` · BlockCluster · Aluminium Ore Cluster|`cluster_copper` · BlockCluster · Copper Ore Cluster|
|`cluster_depth_iron` · BlockDepthOre · Depth Iron Ore Cluster|`cluster_depth_titanium` · BlockDepthOre · Depth Titanium Ore Cluster|
|`cluster_depth_tungsten` · BlockDepthOre · Depth Tungsten Ore Cluster|`cluster_iron` · BlockCluster · Iron Ore Cluster|
|`cluster_titanium` · BlockCluster · Titanium Ore Cluster|`depth_brick` · BlockDepth · Depth Bricks|
|`depth_dnt` · BlockDepth · DNT-Reinforced Depth Bricks|`depth_nether_brick` · BlockDepth · Nether Depth Bricks|
|`depth_nether_tiles` · BlockDepth · Nether Depth Tiles|`depth_tiles` · BlockDepth · Depth Tiles|
|`geysir_chlorine` · BlockGeysir · —|`geysir_nether` · BlockGeysir · —|
|`meteor_spawner` · BlockCybercrab · Cyber Crab Assembler|`ore_alexandrite` · BlockDepthOre · Alexandrite Ore|
|`ore_bedrock` · BlockBedrockOreTE · Bedrock Ore|`ore_bedrock_oil` · BlockGeneric · Bedrock Oil Deposit|
|`ore_depth_zirconium` · BlockDepthOre · Depth Zirconium Ore|`ore_gneiss_rare` · BlockOre · Schist Rare Earth Ore|
|`ore_nether_coal` · BlockNetherCoal · Burning Nether Coal Ore|`ore_nether_fire` · BlockOre · Nether Phosphorus Ore|
|`ore_nether_smoldering` · BlockSmolder · Smoldering Netherrack|`ore_rare` · BlockOre · Rare Earth Ore|
|`ore_sellafield_diamond` · BlockSellafieldOre · Sellafite Diamond Ore|`ore_sellafield_emerald` · BlockSellafieldOre · Sellafite Emerald Ore|
|`ore_sellafield_radgem` · BlockSellafieldOre · Sellafite Radioactive Gem Ore|`ore_sellafield_schrabidium` · BlockSellafieldOre · Sellafite Schrabidium Ore|
|`ore_sellafield_uranium_scorched` · BlockSellafieldOre · Scorched Sellafite Uranium Ore|`ore_tikite` · BlockDragonProof · Trixite|
|`ore_volcano` · BlockFissure · Geothermal Vent|`sand_mix` · BlockNTMSand · —|
|`stalactite` · BlockStalagmite · Asbestos Stalactite …|`stalagmite` · BlockStalagmite · Asbestos Stalagmite …|
|`stone_biome` · BlockBiomeStone · —|`stone_keyhole` · BlockKeyhole · Strange Stone|
|`stone_keyhole_meta` · BlockRedBrickKeyhole · Strange Red Room Brick|`stone_porous` · BlockPorous · Porous Stone|
|`stone_resource` · BlockResourceStone · Chrysotile …||

### Materials (38)

|Block · class · name|Block · class · name|
|---|---|
|`ancient_scrap` · BlockOutgas · Ancient Scrap Metal|`block_actinium` · BlockHazard · Block of Actinium|
|`block_australium` · BlockBeaconable · Block of Australium|`block_bakelite` · BlockBeaconable · Block of Bakelite|
|`block_boron` · BlockBeaconable · Block of Boron|`block_cadmium` · BlockBeaconable · Block of Cadmium|
|`block_cap` · BlockCap · —|`block_cdalloy` · BlockBeaconable · Block of Cadmium Steel|
|`block_coke` · BlockCoke · Block of Coal Coke …|`block_combine_steel` · BlockBeaconable · Block of CMB Steel|
|`block_desh` · BlockBeaconable · Reinforced Block of Desh|`block_dineutronium` · BlockBeaconable · Block of Dineutronium|
|`block_dura_steel` · BlockBeaconable · Reinforced Block of High-Speed Steel|`block_electrical_scrap` · BlockFalling · Block of Electrical Scrap|
|`block_euphemium` · BlockBeaconable · Block of Euphemium|`block_euphemium_cluster` · BlockRotatablePillar · Euphemium-Etched Schrabidium Cluster|
|`block_fiberglass` · BlockRotatablePillar · Roll of Fiberglass|`block_foam` · BlockGeneric · Foam|
|`block_insulator` · BlockRotatablePillar · Roll of Insulation|`block_lanthanium` · BlockBeaconable · Block of Lanthanium|
|`block_lithium` · BlockLithium · Block of Lithium|`block_magnetized_tungsten` · BlockBeaconable · Block of Magnetized Tungsten|
|`block_polymer` · BlockBeaconable · Block of Polymer|`block_red_phosphorus` · BlockHazardFalling · Block of Red Phosphorus|
|`block_rubber` · BlockBeaconable · Block of Rubber|`block_schrabidate` · BlockHazard · Block of Ferric Schrabidate|
|`block_schrabidium` · BlockHazard · Block of Schrabidium|`block_schrabidium_cluster` · BlockRotatablePillar · Schrabidium Cluster|
|`block_schrabidium_fuel` · BlockHazard · Block of Schrabidium Fuel|`block_schraranium` · BlockHazard · Block of Schraranium|
|`block_scrap` · BlockFalling · Block of Scrap|`block_slag` · BlockSlag · Block of Slag|
|`block_solinium` · BlockHazard · Block of Solinium|`block_starmetal` · BlockBeaconable · §9Block of Starmetal§r|
|`block_tcalloy` · BlockBeaconable · Block of Technetium Steel|`block_tritium` · BlockRotatablePillar · Block of Tritium Cells|
|`block_white_phosphorus` · BlockHazard · Block of White Phosphorus|`block_yellowcake` · BlockHazardFalling · Block of Yellowcake|

### Plants and terrain (17)

|Block · class · name|Block · class · name|
|---|---|
|`foam_layer` · BlockLayering · Foam layer|`leaves_layer` · BlockLayering · Fallen Leaves|
|`mush` · BlockMush · Glowing Mushroom|`mush_block` · BlockMushHuge · —|
|`mush_block_stem` · BlockMushHuge · —|`ntm_dirt` · BlockNTMDirt · Dirt|
|`pink_double_slab` · BlockPinkSlab · —|`pink_log` · BlockPinkLog · Pink Log|
|`pink_planks` · BlockGeneric · Pink Wood Planks|`pink_slab` · BlockPinkSlab · Pink Wood Slab|
|`pink_stairs` · BlockGenericStairs · Pink Wood Stairs|`plant_dead` · BlockDeadPlant · Dead Plant|
|`plant_flower` · BlockNTMFlower · Mustard Willow …|`plant_reeds` · BlockReeds · Reeds|
|`plant_tall` · BlockTallPlant · Mustard Willow …|`sand_boron_layer` · BlockLayering · Boron Sand Layer|
|`vine_phosphor` · BlockHangingVine · Phosphor Vines||

### Lighting (16)

|Block · class · name|Block · class · name|
|---|---|
|`floodlight` · Floodlight · Powered Floodlight|`floodlight_beam` · FloodlightBeam · —|
|`lamp_demon` · DemonLamp · Demon Core Lamp|`lamp_tritium_blue_off` · TritiumLamp · Blue Tritium Lamp|
|`lamp_tritium_blue_on` · TritiumLamp · Blue Tritium Lamp|`lamp_tritium_green_off` · TritiumLamp · Green Tritium Lamp|
|`lamp_tritium_green_on` · TritiumLamp · Green Tritium Lamp|`lantern` · BlockLantern · Lantern|
|`lantern_behemoth` · BlockLanternBehemoth · Old Lantern|`spotlight_beam` · SpotlightBeam · —|
|`spotlight_fluoro` · SpotlightModular · Fluorescent Light|`spotlight_fluoro_off` · SpotlightModular · —|
|`spotlight_halogen` · Spotlight · Halogen Floodlight|`spotlight_halogen_off` · Spotlight · —|
|`spotlight_incandescent` · Spotlight · Cage Lamp|`spotlight_incandescent_off` · Spotlight · —|

### Structure tools and internal blocks (13)

|Block · class · name|Block · class · name|
|---|---|
|`#undef` · DecoBlockAlt · —|`dungeon_spawner` · DungeonSpawner · —|
|`event_tester` · TestEventTester · —|`logic_block` · LogicBlock · Dungeon Action Block|
|`logic_block_invis` · LogicBlockInvis · —|`obj_tester` · TestObjTester · —|
|`structure_anchor` · BlockGeneric · —|`wand_air` · BlockWand · Structure Wand Block (Air)|
|`wand_jigsaw` · BlockWandJigsaw · Structure Wand Block (Jigsaw)|`wand_logic` · BlockWandLogic · Structure Wand Block (Logic)|
|`wand_loot` · BlockWandLoot · Structure Wand Block (Lootable)|`wand_structure` · BlockWandStructure · Structure Loading Block …|
|`wand_tandem` · BlockWandTandem · —||

### Construction and decoration (95)

|Block · class · name|Block · class · name|
|---|---|
|`asphalt_stairs` · BlockSpeedyStairs · Asphalt Stairs|`bobblehead` · BlockBobble · Bobblehead|
|`book_guide` · Guide · Hbm's Nuclear Tech Mod Manual [LEGACY]|`brick_asbestos` · BlockOutgas · Asbestos Bricks|
|`brick_asbestos_stairs` · BlockGenericStairs · Asbestos Brick Stairs|`brick_compound_stairs` · BlockGenericStairs · Compound Mesh Stairs|
|`brick_ducrete_stairs` · BlockGenericStairs · Ducrete Brick Stairs|`brick_fire_stairs` · BlockGenericStairs · Firebrick Stairs|
|`brick_forgotten` · BlockForgottenBrick · Block|`brick_forgotten_lock` · BlockForgottenLock · —|
|`brick_jungle_circle` · BlockBallsSpawner · Mechanist's Circle|`brick_jungle_fragile` · FragileBrick · Brittle Enargite Bricks|
|`brick_jungle_glyph` · BlockGlyph · Enargite Glyph Bricks|`brick_jungle_mystic` · BlockOre · Arcane Enargite Bricks|
|`brick_jungle_ooze` · BlockOre · Radioactive Enargite Bricks|`brick_jungle_trap` · TrappedBrick · Trapped Enargite Bricks|
|`brick_light_stairs` · BlockGenericStairs · Light Bricks Stairs|`brick_obsidian_stairs` · BlockGenericStairs · Obsidian Brick Stairs|
|`brick_red` · BlockRedBrick · Red Room Brick|`concrete_asbestos_stairs` · BlockGenericStairs · Asbestos Concrete Stairs|
|`concrete_colored_ext` · BlockConcreteColoredExt · Builder's Choice Concrete - Bronze Plating …|`deco_asbestos` · BlockOutgas · Asbestos Roof|
|`deco_computer` · BlockDecoModel · IBM Personal Computer 300PL …|`deco_crt` · BlockDecoCRT · Old CRT Screen|
|`deco_emitter` · BlockEmitter · Deco Light Emitter|`deco_loot` · BlockLoot · Loot Pile|
|`deco_pipe` · BlockPipe · Steel Pipe|`deco_pipe_framed` · BlockPipe · Steel Pipe (Framed)|
|`deco_pipe_framed_green` · BlockPipe · Green Steel Pipe (Framed)|`deco_pipe_framed_green_rusted` · BlockPipe · Rusty Green Steel Pipe (Framed)|
|`deco_pipe_framed_marked` · BlockPipe · Gas Pipe (Framed)|`deco_pipe_framed_red` · BlockPipe · Red Steel Pipe (Framed)|
|`deco_pipe_framed_rusted` · BlockPipe · Rusty Steel Pipe (Framed)|`deco_pipe_green` · BlockPipe · Green Steel Pipe|
|`deco_pipe_green_rusted` · BlockPipe · Rusty Green Steel Pipe|`deco_pipe_marked` · BlockPipe · Gas Pipe|
|`deco_pipe_quad` · BlockPipe · Steel Pipes|`deco_pipe_quad_green` · BlockPipe · Green Steel Pipes|
|`deco_pipe_quad_green_rusted` · BlockPipe · Rusty Green Steel Pipes|`deco_pipe_quad_marked` · BlockPipe · Gas Pipes|
|`deco_pipe_quad_red` · BlockPipe · Red Steel Pipes|`deco_pipe_quad_rusted` · BlockPipe · Rusty Steel Pipes|
|`deco_pipe_red` · BlockPipe · Red Steel Pipe|`deco_pipe_rim` · BlockPipe · Steel Pipe (Rimmed)|
|`deco_pipe_rim_green` · BlockPipe · Green Steel Pipe (Rimmed)|`deco_pipe_rim_green_rusted` · BlockPipe · Rusty Green Steel Pipe (Rimmed)|
|`deco_pipe_rim_marked` · BlockPipe · Gas Pipe (Rimmed)|`deco_pipe_rim_red` · BlockPipe · Red Steel Pipe (Rimmed)|
|`deco_pipe_rim_rusted` · BlockPipe · Rusty Steel Pipe (Rimmed)|`deco_pipe_rusted` · BlockPipe · Rusty Steel Pipe|
|`deco_toaster` · BlockDecoToaster · Broken Toaster|`ducrete_smooth_stairs` · BlockGenericStairs · Ducrete Stairs|
|`ducrete_stairs` · BlockGenericStairs · Ducrete Tile Stairs|`dungeon_chain` · BlockChain · Metal Chain|
|`fence_metal` · BlockMetalFence · Chainlink Fence|`filing_cabinet` · BlockDecoContainer · Dusty Filing Cabinet …|
|`glass_ash` · BlockNTMGlassCT · Ash Glass|`glass_boron` · BlockNTMGlassCT · Boron Glass|
|`glass_lead` · BlockNTMGlassCT · Lead Glass|`glass_polarized` · BlockNTMGlassCT · Polarized Glass|
|`glass_polonium` · BlockNTMGlassCT · Polonium Glass|`glass_quartz` · BlockNTMGlassCT · Quartz Glass|
|`glass_trinitite` · BlockNTMGlassCT · Trinity Glass|`glass_uranium` · BlockNTMGlassCT · Uranium Glass|
|`ladder_copper` · BlockNTMLadder · Copper Ladder|`ladder_gold` · BlockNTMLadder · Golden Ladder|
|`ladder_steel` · BlockNTMLadder · Steel Ladder|`ladder_sturdy` · BlockNTMLadder · Sturdy Wooden Ladder|
|`ladder_titanium` · BlockNTMLadder · Titanium Ladder|`lightstone` · BlockLightstone · Raw Lightstone …|
|`lightstone_bricks_stairs` · BlockGenericStairs · Lightstone Brick Stairs|`lightstone_tile_stairs` · BlockGenericStairs · Lightstone Tile Stairs|
|`part_emitter` · PartEmitter · Deco Particle Emitter|`pedestal` · BlockPedestal · Pedestal|
|`platemetal` · BlockEnumMultiCT · Platemetal Block …|`plushie` · BlockPlushie · %s Plushie|
|`pole_satellite_receiver` · DecoPoleSatelliteReceiver · Satellite Dish|`pole_top` · DecoPoleTop · Antenna Top|
|`rebar` · BlockRebar · Rebar|`reinforced_brick_stairs` · BlockGenericStairs · Reinforced Stone Stairs|
|`skeleton_holder` · BlockSkeletonHolder · Oh, that's a dead guy|`snowglobe` · BlockSnowglobe · Snowglobe|
|`steel_corner` · DecoBlock · Steel Wall Corner|`steel_grate_wide` · BlockGrate · Item Grate|
|`steel_poles` · DecoSteelPoles · Steel Pole|`steel_roof` · DecoBlock · Flat Steel Roof|
|`steel_scaffold` · BlockScaffold · Steel Scaffold|`steel_wall` · DecoBlock · Steel Wall|
|`stones_double_slab` · BlockMultiSlabMeta · —|`stones_slab` · BlockMultiSlabMeta · Lightstone Tile Slab …|
|`tile_lab` · BlockOutgas · Laboratory Tiles|`tile_lab_broken` · BlockOutgas · Broken Laboratory Tiles|
|`tile_lab_cracked` · BlockOutgas · Cracked Laboratory Tiles|`vinyl_tile` · BlockEnumMulti · Large Vinyl Tile …|
|`wood_structure` · BlockWoodStructure · Wooden Ceiling …||

## Multi/meta coverage

Counts use enum values, material lists, conversion variants or exposed metadata stacks. Collectibles exclude `NONE`. Single-value enum families stay here. Facing, ordinary state changes and arbitrary NBT are excluded. Braces list alternatives, with a leading comma for the base ID. Double slabs use the same port IDs with the double state.

|Original ID|Subtypes|Port ID or family|Covered|
|---|---:|---|---:|
|`block_cap`|6|Missing|0|
|`block_coke`|3|Missing|0|
|`bobblehead`|25|Missing|0|
|`brick_double_slab`|7|`reinforced_stone_slab (double)`|1|
|`brick_forgotten`|7|Missing|0|
|`brick_forgotten_lock`|3|Missing|0|
|`brick_jungle_glyph`|16|Missing|0|
|`brick_jungle_trap`|15|Missing|0|
|`brick_slab`|7|`reinforced_stone_slab`|1|
|`cm_block`|4|Missing|0|
|`cm_circuit`|5|Missing|0|
|`cm_engine`|3|Missing|0|
|`cm_port`|4|Missing|0|
|`cm_sheet`|4|Missing|0|
|`cm_tank`|4|Missing|0|
|`concrete_brick_double_slab`|5|`brick_concrete{,_mossy,_cracked,_broken}_slab (double)`|4|
|`concrete_brick_slab`|5|`brick_concrete{,_mossy,_cracked,_broken}_slab`|4|
|`concrete_colored`|16|`concrete_colored_*`|16|
|`concrete_colored_ext`|8|Missing|0|
|`concrete_double_slab`|6|`concrete_{smooth,tile}_slab (double)`|2|
|`concrete_slab`|6|`concrete_{smooth,tile}_slab`|2|
|`crashed_bomb`|4|Missing|0|
|`deco_computer`|1|Missing|0|
|`deco_crt`|4|Missing|0|
|`deco_toaster`|3|Missing|0|
|`dirt`|1|`dirt`|1|
|`fence_metal`|2|Missing|0|
|`filing_cabinet`|2|Missing|0|
|`fluid_duct_box`|15|Missing|0|
|`fluid_duct_exhaust`|5|Missing|0|
|`fluid_duct_neo`|3|`fluid_duct_neo`|1|
|`fusion_component`|4|`fusion_component`|4|
|`glyphid_base`|3|`glyphid_base{,_infested,_rad}`|3|
|`glyphid_spawner`|3|`glyphid_spawner{,_infested,_rad}`|3|
|`icf_component`|5|`icf_component`|5|
|`icf_laser_component`|6|`icf_laser_component`|6|
|`lightstone`|5|Missing|0|
|`mass_storage`|4|Missing|0|
|`ore_basalt`|5|`ore_basalt_{sulfur,fluorite,asbestos,gem,molysite}`|5|
|`ore_meteor`|5|`ore_meteor_{iron,copper,aluminium,rareearth,cobalt}`|5|
|`pile_device`|3|Missing|0|
|`plant_dead`|5|Missing|0|
|`plant_flower`|6|Missing|0|
|`plant_tall`|4|Missing|0|
|`platemetal`|15|Missing|0|
|`plushie`|4|Missing|0|
|`rad_absorber`|4|Missing|0|
|`red_cable_box`|5|Missing|0|
|`sand_mix`|5|Missing|0|
|`sellafield`|6|Missing|0|
|`snowglobe`|5|Missing|0|
|`stalactite`|7|Missing|0|
|`stalagmite`|7|Missing|0|
|`steel_scaffold`|4|Missing|0|
|`stone_biome`|2|Missing|0|
|`stone_resource`|6|Missing|0|
|`stones_double_slab`|2|Missing|0|
|`stones_slab`|2|Missing|0|
|`vending_machine`|2|Missing|0|
|`vinyl_tile`|2|Missing|0|
|`volcano_core`|5|`volcano_core`|1|
|`volcano_rad_core`|5|`volcano_rad_core`|1|
|`wand_structure`|2|Missing|0|
|`watz_end`|2|Missing|0|
|`wood_structure`|3|Missing|0|

## Source checks

• `src/main/java/com/hbm/blocks/ModBlocks.java` declares 982 block fields. The `concrete_liquid` call is commented out. Both `register` helpers and direct `GameRegistry.registerBlock` calls use unlocalized names. IDs omit `tile.` and namespace. `#undef` is the literal name of `statue_elb_f`.

• `port-1.20.1/src/main/java/com/hbm/port` includes deferred registers, generated material and color names, enum IDs, and direct `RegisterEvent` calls in Foundry, Industrial and ChemFactory. `ore_depth_nether_neodymium_high` is a deposit definition only.

• All 545 port blockstate filenames resolve to source IDs. The 8 additional registrations are `conveyor_test_enterable`, `fluid_test_provider`, `fluid_test_receiver`, `machine_electrolyser_part`, `machine_oven_part`, `machine_solar_boiler_part`, `special_tool_test_drillable`, `special_tool_test_repairable`.

• English labels come from `src/main/resources/assets/hbm/lang/en_US.lang`. Static source audit only. No runtime registry dump or gameplay testing.
