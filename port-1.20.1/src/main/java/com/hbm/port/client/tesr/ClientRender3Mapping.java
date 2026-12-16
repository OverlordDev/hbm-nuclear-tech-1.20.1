package com.hbm.port.client.tesr;

import java.util.List;

/**
 * Common-safe (strings only) twin of the render3 client registration tables, so the dedicated
 * GameTests can assert every renderer class and registry id without loading client classes.
 * {@code ENTRIES} are the block-entity renderers (one entry per registered block entity type,
 * including both centrifuge machines covered by {@code RenderCentrifuge}) and
 * {@code ENTITIES} are the entity renderers ported in the same batch.
 */
public final class ClientRender3Mapping {
    /** original renderer class, port renderer class, block entity id, model, texture (null = none). */
    public record Entry(String originalRenderer, String portRenderer, String blockEntityId,
            String model, String texture) { }
    /** original renderer class, port renderer class, entity id, model, texture (null = none). */
    public record EntityEntry(String originalRenderer, String portRenderer, String entityId,
            String model, String texture) { }

    public static final List<Entry> ENTRIES = List.of(
            new Entry("RenderSILEX", "SilexRenderer", "machine_silex",
                    "models/machines/silex.obj", "textures/models/machines/silex.png"),
            new Entry("RenderCentrifuge", "CentrifugeRenderer", "machine_centrifuge",
                    "models/machines/centrifuge.obj", "textures/models/machines/centrifuge.png"),
            new Entry("RenderCentrifuge", "CentrifugeRenderer", "machine_gascent",
                    "models/machines/gascent.obj", "textures/models/machines/gascent.png"),
            new Entry("RenderElectrolyser", "ElectrolyserRenderer", "machine_electrolyser",
                    "models/machines/electrolyser.obj", "textures/models/machines/electrolyser.png"),
            new Entry("RenderArcWelder", "ArcWelderRenderer", "machine_arc_welder",
                    "models/machines/arc_welder.obj", "textures/models/machines/arc_welder.png"),
            new Entry("RenderMixer", "MixerRenderer", "machine_mixer",
                    "models/machines/mixer.obj", "textures/models/machines/mixer.png"),
            new Entry("RenderLiquefactor", "LiquefactorRenderer", "machine_liquefactor",
                    "models/machines/liquefactor.obj", "textures/models/machines/liquefactor.png"),
            new Entry("RenderSolidifier", "SolidifierRenderer", "machine_solidifier",
                    "models/machines/solidifier.obj", "textures/models/machines/solidifier.png"),
            new Entry("RenderChemicalPlant", "ChemicalPlantRenderer", "machine_chemical_plant",
                    "models/machines/chemical_plant.obj", "textures/models/machines/chemical_plant.png"),
            new Entry("RenderArcFurnace", "ArcFurnaceRenderer", "machine_arc_furnace",
                    "models/machines/arc_furnace.obj", "textures/models/machines/arc_furnace.png"),
            new Entry("RenderRefinery", "RefineryRenderer", "machine_refinery",
                    "models/refinery.obj", "textures/models/refinery.png"),
            new Entry("RenderCatalyticCracker", "CrackerRenderer", "machine_catalytic_cracker",
                    "models/machines/catalytic_cracker.obj", "textures/models/machines/catalytic_cracker.png"),
            new Entry("RenderFractionTower", "FractionTowerRenderer", "machine_fraction_tower",
                    "models/machines/fraction_tower.obj", "textures/models/machines/fraction_tower.png"),
            new Entry("RenderSawmill", "SawmillRenderer", "machine_sawmill",
                    "models/machines/sawmill.obj", "textures/models/machines/sawmill.png"));

    public static final List<EntityEntry> ENTITIES = List.of(
            new EntityEntry("RenderCloudFleija", "NukeCloudRenderer", "entity_cloud_fleija",
                    "models/sphere_new.obj", null),
            new EntityEntry("RenderCloudSolinium", "NukeCloudRenderer", "entity_cloud_solinium",
                    "models/sphere_new.obj", null),
            new EntityEntry("RenderCloudRainbow", "NukeCloudRenderer", "entity_cloud_rainbow",
                    "models/Sphere.obj", null),
            new EntityEntry("RenderFallingNuke", "FallingNukeRenderer", "entity_falling_bomb",
                    "models/LilBoy1.obj", "textures/models/CustomNuke.png"),
            new EntityEntry("RenderTNTPrimedBase", "PrimedTntRenderer", "entity_ntm_tnt_primed",
                    null, null));

    private ClientRender3Mapping() { }
}
