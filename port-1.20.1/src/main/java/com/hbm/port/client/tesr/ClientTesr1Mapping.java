package com.hbm.port.client.tesr;

import java.util.List;

/**
 * Common (server-safe) record of the clienttesr1 renderer wiring: block entity type id,
 * original 1.7.10 renderer class, port renderer class, OBJ and texture assets. It carries
 * strings only, so the GameTests can verify the mapping on the dedicated server, where the
 * client renderer classes themselves must never load. The actual client registration lives
 * in {@code ClientTesr1Client}; {@code merge/clienttesr1/NOTES.md} tabulates the same data
 * with the per-renderer fidelity notes.
 */
public final class ClientTesr1Mapping {
    public record Entry(String blockEntityId, String originalRenderer, String portRenderer,
                        String model, String texture) { }

    public static final List<Entry> ENTRIES = List.of(
            new Entry("machine_chemical_factory", "RenderChemicalFactory", "ChemFactoryRenderer",
                    "models/machines/chemical_factory.obj", "textures/models/machines/chemical_factory.png"),
            new Entry("ammo_press", "RenderAmmoPress", "AmmoPressRenderer",
                    "models/machines/ammo_press.obj", "textures/models/machines/ammo_press.png"),
            new Entry("machine_cyclotron", "RenderCyclotron", "CyclotronRenderer",
                    "models/machines/cyclotron.obj", "textures/models/machines/cyclotron.png"),
            new Entry("machine_purex", "RenderPUREX", "PurexRenderer",
                    "models/machines/purex.obj", "textures/models/machines/purex.png"),
            new Entry("machine_orbus", "RenderOrbus", "OrbusRenderer",
                    "models/machines/orbus.obj", "textures/models/machines/orbus.png"),
            new Entry("machine_mining_laser", "RenderLaserMiner", "MiningLaserRenderer",
                    "models/machines/mining_laser.obj", "textures/models/machines/mining_laser_base.png"),
            new Entry("icf", "RenderICF", "IcfRenderer",
                    "models/reactors/icf.obj", "textures/models/machines/icf.png"),
            new Entry("icf_controller", "RenderICFController", "IcfControllerRenderer",
                    null, null),
            new Entry("machine_autosaw", "RenderAutosaw", "AutosawRenderer",
                    "models/machines/autosaw.obj", "textures/models/machines/autosaw.png"),
            new Entry("epress", "RenderEPress", "EPressRenderer",
                    "models/epress_body.obj", "textures/models/epress_body.png"),
            new Entry("exposure_chamber", "RenderExposureChamber", "ExposureChamberRenderer",
                    "models/machines/exposure_chamber.obj", "textures/models/machines/exposure_chamber.png"),
            new Entry("machine_industrial_boiler", "RenderIndustrialBoiler", "IndustrialBoilerRenderer",
                    "models/machines/industrial_boiler.obj", "textures/models/machines/industrial_boiler.png"),
            new Entry("machine_hydrotreater", "RenderHydrotreater", "HydrotreaterRenderer",
                    "models/machines/hydrotreater.obj", "textures/models/machines/hydrotreater.png"),
            new Entry("machine_microwave", "RenderMicrowave", "MicrowaveRenderer",
                    "models/machines/microwave.obj", "textures/models/machines/microwave.png"),
            new Entry("machine_rtg", "RenderRTG", "RtgRenderer",
                    "models/machines/rtg.obj", "textures/models/machines/rtg.png"),
            new Entry("machine_combustion_engine", "RenderCombustionEngine", "CombustionEngineRenderer",
                    "models/machines/combustion_engine.obj", "textures/models/machines/combustion_engine.png"),
            new Entry("machine_turbofan", "RenderTurbofan", "TurbofanRenderer",
                    "models/machines/turbofan.obj", "textures/models/machines/turbofan.png"),
            new Entry("machine_pyrooven", "RenderPyroOven", "PyroOvenRenderer",
                    "models/machines/pyrooven.obj", "textures/models/machines/pyrooven.png"),
            new Entry("machine_coker", "RenderCoker", "CokerRenderer",
                    "models/machines/coker.obj", "textures/models/machines/coker.png"),
            new Entry("machine_ore_slopper", "RenderOreSlopper", "OreSlopperRenderer",
                    "models/machines/ore_slopper.obj", "textures/models/machines/ore_slopper.png"),
            new Entry("machine_radiolysis", "RenderRadiolysis", "RadiolysisRenderer",
                    "models/radiolysis.obj", "textures/models/radiolysis.png"),
            new Entry("furnace_combination", "RenderFurnaceCombination", "CombinationOvenRenderer",
                    "models/machines/combination_oven.obj", "textures/models/machines/combination_oven.png"),
            new Entry("machine_chungus", "RenderChungus", "ChungusRenderer",
                    "models/machines/chungus.obj", "textures/models/machines/chungus.png"),
            new Entry("machine_satlink", "RenderSatLink", "SatLinkRenderer",
                    "models/machines/satlink.obj", "textures/models/machines/satlink.png"),
            new Entry("machine_tracking_radar", "RenderTrackingRadar", "TrackingRadarRenderer",
                    "models/machines/tracking_radar.obj", "textures/models/machines/tracking_radar.png"),
            new Entry("machine_lpw2", "RenderLPW2", "Lpw2Renderer",
                    "models/machines/lpw2.obj", "textures/models/machines/lpw2.png"),
            new Entry("machine_battery_socket", "RenderBatterySocket", "BatterySocketRenderer",
                    "models/machines/battery.obj", "textures/models/machines/battery_socket.png"),
            new Entry("machine_bat9000", "RenderBAT9000", "Bat9000Renderer",
                    "models/machines/bat9000.obj", "textures/models/machines/bat9000.png"),
            new Entry("machine_battery_redd", "RenderBatteryREDD", "BatteryReddRenderer",
                    "models/machines/fensu2.obj", "textures/models/machines/fensu2.png"),
            new Entry("machine_drain", "RenderDrain", "DrainRenderer",
                    "models/machines/drain.obj", "textures/models/machines/drain.png"),
            new Entry("rbmk_crane_console", "RenderCraneConsole", "CraneConsoleRenderer",
                    "models/rbmk/crane_console.obj", "textures/models/machines/crane_console.png"),
            new Entry("tileentity_bombmulti", "RenderBombMulti", "BombMultiRenderer",
                    "models/BombGeneric.obj", "textures/models/BombGeneric.png"));

    private ClientTesr1Mapping() { }
}
