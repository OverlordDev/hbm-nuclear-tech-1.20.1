package com.hbm.port.client.items1;

import java.util.function.Consumer;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * The port's {@code boltgun} item class (the watz slice registered it as a plain item);
 * identical behaviour, plus the client renderer hook for {@code ItemRenderBoltgun}.
 */
public class BoltgunItem extends Item {
    public BoltgunItem(Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }
}
