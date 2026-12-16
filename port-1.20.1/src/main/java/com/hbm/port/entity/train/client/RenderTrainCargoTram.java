package com.hbm.port.entity.train.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.train.TrainCargoTram;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Port of {@code com.hbm.render.entity.item.RenderTrainCargoTram}: {@code tram.obj} with {@code tram.png}. */
public class RenderTrainCargoTram extends TrainRenderer<TrainCargoTram> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HbmPort.MOD_ID, "textures/models/trains/tram.png");

    public RenderTrainCargoTram(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override protected String meshFile() { return "vehicles/tram"; }
    @Override protected ResourceLocation texture() { return TEXTURE; }
}
