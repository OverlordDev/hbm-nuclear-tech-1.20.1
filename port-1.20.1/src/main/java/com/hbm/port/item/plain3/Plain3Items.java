package com.hbm.port.item.plain3;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class Plain3Items {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    static {
        ITEMS.register("coal_eternal", () -> new Item(new Item.Properties().stacksTo(1)));
        for (String id : new String[]{"debris_element", "debris_shrapnel", "disperser_canister_empty",
                "glyphid_gland_empty", "holotape_damaged", "nothing", "part_lithium", "stick_c4",
                "stick_semtex", "stick_tnt", "template_folder"}) {
            ITEMS.register(id, () -> new Item(new Item.Properties()));
        }
    }

    private Plain3Items() { }
}
