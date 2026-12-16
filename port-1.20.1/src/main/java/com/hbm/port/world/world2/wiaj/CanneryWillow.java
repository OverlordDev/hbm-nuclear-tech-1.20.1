package com.hbm.port.world.world2.wiaj;

import static com.hbm.port.world.world2.wiaj.WiajActions.CreateActor;
import static com.hbm.port.world.world2.wiaj.WiajActions.RemoveActor;
import static com.hbm.port.world.world2.wiaj.WiajActions.SetBlock;
import static com.hbm.port.world.world2.wiaj.WiajActions.SetZoom;
import static com.hbm.port.world.world2.wiaj.WiajActions.Wait;

import com.hbm.port.world.world2.wiaj.PanelActor.Orientation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * Headless port of {@code com.hbm.wiaj.cannery.CanneryWillow}: the exact Mustard Willow
 * presentation script (world 5 x 5 x 5, two scenes, every block placement, wait, camera zoom,
 * panel position/orientation/width/colours and translation key in source order). The panel
 * texts are kept as translation keys; the {@code I18nUtil.resolveKey} calls of the original
 * client are represented by the keys themselves and {@code merge/world2/lang_*.json} carries
 * all ten original {@code cannery.willow.*} locale strings.
 */
public final class CanneryWillow extends CanneryBase {
    @Override
    public ItemStack getIcon() {
        return WiajRefs.stack("hbm:plant_item_mustardwillow");
    }

    @Override
    public String getName() {
        return "cannery.willow";
    }

    @Override
    public JarScript createScript() {
        WorldInAJar world = new WorldInAJar(5, 5, 5);
        JarScript script = new JarScript(world);

        JarScene scene0 = new JarScene(script);
        scene0.add(new SetZoom(3, 0));

        for (int x = world.sizeX - 1; x >= 0; x--) {
            for (int z = 0; z < world.sizeZ; z++) {
                scene0.add(new SetBlock(x, 1, z, Blocks.GRASS_BLOCK.defaultBlockState()));
                scene0.add(new SetBlock(x, 0, z, Blocks.DIRT.defaultBlockState()));
            }
            scene0.add(new Wait(2));
        }

        scene0.add(new Wait(8));
        scene0.add(new SetBlock(2, 2, 2, WiajRefs.block("hbm:plant_flower_cd0")));

        scene0.add(new Wait(10));

        scene0.add(new CreateActor(0, new PanelActor(0, -15, new Object[][]{{"cannery.willow.0"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));

        scene0.add(new Wait(80));

        scene0.add(new CreateActor(0, new PanelActor(0, -15, new Object[][]{{"cannery.willow.1"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));

        scene0.add(new Wait(80));
        scene0.add(new RemoveActor(0));

        scene0.add(new Wait(10));
        scene0.add(new SetBlock(2, 1, 1, Blocks.AIR.defaultBlockState()));
        scene0.add(new Wait(10));
        scene0.add(new SetBlock(2, 1, 1, Blocks.WATER.defaultBlockState()));

        scene0.add(new Wait(20));

        scene0.add(new CreateActor(0, new PanelActor(0, -15, new Object[][]{{"cannery.willow.2"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));

        scene0.add(new Wait(80));
        scene0.add(new RemoveActor(0));
        scene0.add(new Wait(20));
        scene0.add(new SetBlock(2, 2, 2, WiajRefs.block("hbm:plant_flower_cd1")));

        scene0.add(new Wait(20));

        scene0.add(new CreateActor(0, new PanelActor(0, -15, new Object[][]{{"cannery.willow.3"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));

        scene0.add(new Wait(80));
        scene0.add(new RemoveActor(0));
        scene0.add(new Wait(20));
        scene0.add(new SetBlock(2, 2, 2, WiajRefs.block("hbm:plant_tall_cd2", 0)));
        scene0.add(new SetBlock(2, 3, 2, WiajRefs.block("hbm:plant_tall_cd2", 1)));

        scene0.add(new Wait(20));
        scene0.add(new SetBlock(2, 2, 2, WiajRefs.block("hbm:plant_tall_cd3", 0)));
        scene0.add(new SetBlock(2, 3, 2, WiajRefs.block("hbm:plant_tall_cd3", 1)));
        scene0.add(new Wait(20));

        scene0.add(new CreateActor(0, new PanelActor(0, -35, new Object[][]{{"cannery.willow.4"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(80));
        scene0.add(new CreateActor(0, new PanelActor(0, -35, new Object[][]{{"cannery.willow.5"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));

        scene0.add(new Wait(100));
        scene0.add(new RemoveActor(0));
        scene0.add(new Wait(20));
        scene0.add(new SetBlock(2, 1, 2, WiajRefs.block("hbm:dirt_oily")));

        scene0.add(new Wait(20));
        scene0.add(new SetBlock(2, 2, 2, WiajRefs.block("hbm:plant_tall_cd4", 0)));
        scene0.add(new SetBlock(2, 3, 2, WiajRefs.block("hbm:plant_tall_cd4", 1)));
        scene0.add(new SetBlock(2, 1, 2, Blocks.DIRT.defaultBlockState()));
        scene0.add(new Wait(20));

        scene0.add(new CreateActor(0, new PanelActor(0, -35, new Object[][]{{"cannery.willow.6"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(100));
        scene0.add(new RemoveActor(0));

        JarScene scene1 = new JarScene(script);
        scene1.add(new CreateActor(0, new PanelActor(0, -35, new Object[][]{{"cannery.willow.7"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(100));
        scene1.add(new RemoveActor(0));

        scene1.add(new Wait(20));
        scene1.add(new CreateActor(0, new PanelActor(10, -25, new Object[][]{{"=",
                WiajRefs.stack("hbm:plant_flower_cd0", 1), "x1 + ",
                WiajRefs.stack("hbm:plant_item_mustardwillow", 1), "x3-6"}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene1.add(new SetBlock(2, 3, 2, Blocks.AIR.defaultBlockState()));
        scene1.add(new SetBlock(2, 2, 2, WiajRefs.block("hbm:plant_flower_cd0")));
        scene1.add(new Wait(60));

        scene1.add(new RemoveActor(0));
        scene1.add(new Wait(20));
        scene1.add(new CreateActor(0, new PanelActor(0, -15, new Object[][]{{"cannery.willow.8"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(100));

        scene1.add(new CreateActor(0, new PanelActor(0, -15, new Object[][]{{"cannery.willow.9"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(100));
        scene1.add(new RemoveActor(0));

        script.addScene(scene0).addScene(scene1);
        return script;
    }
}
