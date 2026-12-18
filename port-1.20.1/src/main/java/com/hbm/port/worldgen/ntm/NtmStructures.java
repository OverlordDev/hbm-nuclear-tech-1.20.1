package com.hbm.port.worldgen.ntm;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Registration of the NTM template structure type and its piece type. */
public final class NtmStructures {
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, HbmPort.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, HbmPort.MOD_ID);

    public static final RegistryObject<StructureType<NtmTemplateStructure>> TEMPLATE_TYPE =
            TYPES.register("ntm_template", () -> () -> NtmTemplateStructure.CODEC);
    public static final RegistryObject<StructurePieceType> TEMPLATE_PIECE =
            PIECES.register("ntm_template_piece",
                    () -> (StructurePieceType.StructureTemplateType) NtmTemplatePiece::new);

    public static final RegistryObject<StructureType<AncientTombStructure>> TOMB_TYPE =
            TYPES.register("ntm_tomb", () -> () -> AncientTombStructure.CODEC);
    public static final RegistryObject<StructurePieceType> TOMB_PIECE =
            PIECES.register("ntm_tomb_piece", () -> (StructurePieceType) AncientTombPiece::new);

    private NtmStructures() { }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        PIECES.register(modBus);
    }
}
