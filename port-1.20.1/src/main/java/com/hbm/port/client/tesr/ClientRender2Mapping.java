package com.hbm.port.client.tesr;

import java.util.List;

/**
 * Common (server-safe) record of the render2 renderer wiring: block entity type id, original
 * 1.7.10 renderer class, port renderer class and the primary model/texture assets (the full
 * per-renderer asset lists live in {@code merge/render2/NOTES.md} and the item spec table in
 * {@link Render2ItemSpecs}). Strings only, so the GameTests can verify it on the server.
 */
public final class ClientRender2Mapping {
    public record Entry(String blockEntityId, String originalRenderer, String portRenderer,
                        String model, String texture) { }

    public static final List<Entry> ENTRIES = List.of(
            // turrets (RenderTurretBase is the shared connector helper, ported as TurretRendererBase)
            new Entry("turret_chekhov", "RenderTurretChekhov", "TurretChekhovRenderer",
                    "models/turrets/turret_chekhov.obj", "textures/models/turrets/chekhov.png"),
            new Entry("turret_friendly", "RenderTurretFriendly", "TurretFriendlyRenderer",
                    "models/turrets/turret_chekhov.obj", "textures/models/turrets/base_friendly.png"),
            new Entry("turret_jeremy", "RenderTurretJeremy", "TurretJeremyRenderer",
                    "models/turrets/turret_jeremy.obj", "textures/models/turrets/jeremy.png"),
            new Entry("turret_richard", "RenderTurretRichard", "TurretRichardRenderer",
                    "models/turrets/turret_richard.obj", "textures/models/turrets/richard.png"),
            new Entry("turret_howard", "RenderTurretHoward", "TurretHowardRenderer",
                    "models/turrets/turret_howard.obj", "textures/models/turrets/howard.png"),
            new Entry("turret_howard_damaged", "RenderTurretHowardDamaged", "TurretHowardDamagedRenderer",
                    "models/turrets/turret_howard_damaged.obj", "textures/models/turrets/rusted/howard.png"),
            new Entry("turret_maxwell", "RenderTurretMaxwell", "TurretMaxwellRenderer",
                    "models/turrets/turret_microwave.obj", "textures/models/turrets/maxwell.png"),
            new Entry("turret_fritz", "RenderTurretFritz", "TurretFritzRenderer",
                    "models/turrets/turret_fritz.obj", "textures/models/turrets/fritz.png"),
            new Entry("turret_tauon", "RenderTurretTauon", "TurretTauonRenderer",
                    "models/turrets/turret_tauon.obj", "textures/models/turrets/tauon.png"),
            new Entry("turret_sentry", "RenderTurretSentry", "TurretSentryRenderer",
                    "models/turrets/turret_sentry.obj", "textures/models/turrets/sentry.png"),
            new Entry("turret_sentry_damaged", "RenderTurretSentry", "TurretSentryRenderer",
                    "models/turrets/turret_sentry.obj", "textures/models/turrets/sentry_damaged.png"),
            new Entry("turret_arty", "RenderTurretArty", "TurretArtyRenderer",
                    "models/turrets/turret_arty.obj", "textures/models/turrets/arty.png"),
            new Entry("turret_himars", "RenderTurretHIMARS", "TurretHimarsRenderer",
                    "models/turrets/turret_himars.obj", "textures/models/turrets/himars.png"),
            // nukes, generation 1
            new Entry("tileentity_nuke_gadget", "RenderNukeGadget", "NukeGadgetRenderer",
                    "models/bombs/gadget.obj", "textures/models/bombs/gadget.png"),
            new Entry("tileentity_nuke_boy", "RenderNukeBoy", "NukeBoyRenderer",
                    "models/lilboy1.obj", "textures/models/lilboy.png"),
            new Entry("tileentity_nuke_man", "RenderNukeMan", "NukeManRenderer",
                    "models/bombs/fat_man.obj", "textures/models/fatman.png"),
            new Entry("tileentity_nuke_mike", "RenderNukeMike", "NukeMikeRenderer",
                    "models/bombs/ivymike.obj", "textures/models/bombs/ivymike.png"),
            // nukes, generation 2
            new Entry("tileentity_nuke_custom", "RenderNukeCustom", "NukeCustomRenderer",
                    "models/lilboy1.obj", "textures/models/customnuke.png"),
            new Entry("tileentity_nuke_fleija", "RenderNukeFleija", "NukeFleijaRenderer",
                    "models/bombs/fleija.obj", "textures/models/bombs/fleija.png"),
            new Entry("tileentity_nuke_tsar", "RenderNukeTsar", "NukeTsarRenderer",
                    "models/bombs/tsar.obj", "textures/models/bombs/tsar.png"),
            new Entry("tileentity_nuke_prototype", "RenderNukePrototype", "NukePrototypeRenderer",
                    "models/bombs/prototype.obj", "textures/models/bombs/prototype.png"),
            new Entry("tileentity_nuke_solinium", "RenderNukeSolinium", "NukeSoliniumRenderer",
                    "models/bombs/ufp.obj", "textures/models/bombs/ufp.png"),
            new Entry("tileentity_nuke_n2", "RenderNukeN2", "NukeN2Renderer",
                    "models/bombs/n2.obj", "textures/models/bombs/n2.png"),
            new Entry("tileentity_nuke_fstbmb", "RenderNukeFstbmb", "NukeFstbmbRenderer",
                    "models/bombs/fstbmb.obj", "textures/models/bombs/fstbmb.png"),
            // precision assembler
            new Entry("machine_precass", "RenderPrecAss", "PrecAssRenderer",
                    "models/machines/assembly_machine.obj", "textures/models/machines/precass.png"),
            // ICF struct core ghost shell (struct_icf_core keeps its cube model; the
            // renderer only adds the translucent small-block guide around it)
            new Entry("struct_icf_core", "RenderICFMultiblock", "IcfMultiblockRenderer",
                    "models/block/icf_component.json", "textures/block/icf_component.png"));

    private ClientRender2Mapping() { }
}
