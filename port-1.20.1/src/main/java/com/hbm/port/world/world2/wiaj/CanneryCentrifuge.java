package com.hbm.port.world.world2.wiaj;

import static com.hbm.port.world.world2.wiaj.WiajActions.CreateActor;
import static com.hbm.port.world.world2.wiaj.WiajActions.RemoveActor;
import static com.hbm.port.world.world2.wiaj.WiajActions.SetBlock;
import static com.hbm.port.world.world2.wiaj.WiajActions.SetTile;
import static com.hbm.port.world.world2.wiaj.WiajActions.SetZoom;
import static com.hbm.port.world.world2.wiaj.WiajActions.Wait;

import com.hbm.port.world.world2.wiaj.PanelActor.Orientation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Headless port of {@code com.hbm.wiaj.cannery.CanneryCentrifuge}. */
public final class CanneryCentrifuge extends CanneryBase {
    @Override
    public ItemStack getIcon() {
        return WiajRefs.stack("hbm:machine_gascent");
    }

    @Override
    public String getName() {
        return "cannery.centrifuge";
    }

    @Override
    public JarScript createScript() {
        WorldInAJar world = new WorldInAJar(9, 5, 5);
        JarScript script = new JarScript(world);

        JarScene scene0 = new JarScene(script);
        scene0.add(new SetZoom(2, 0));
        for (int x = world.sizeX - 1; x >= 0; x--) {
            for (int z = 0; z < world.sizeZ; z++) scene0.add(new SetBlock(x, 0, z, Blocks.BRICKS.defaultBlockState()));
            if (x == 7) {
                scene0.add(new SetTile(7, 1, 2, new Dummies.JarDummyConnector()));
                scene0.add(new SetBlock(7, 1, 2, WiajRefs.block("hbm:barrel_tcalloy")));
            }
            if (x == 6) {
                scene0.add(new SetTile(6, 1, 2, WiajRefs.Marker.of("duct:UF6")));
                scene0.add(new SetBlock(6, 1, 2, WiajRefs.block("hbm:fluid_duct_neo")));
            }
            if (x == 5) {
                scene0.add(new SetTile(5, 1, 2, new Dummies.JarDummyConnector()));
                CompoundTag cent = new CompoundTag();
                cent.putDouble("x", 5);
                cent.putDouble("y", 1);
                cent.putDouble("z", 2);
                cent.putInt("rotation", 2);
                scene0.add(new CreateActor(0, new TileActor("gascent", cent)));
            }
            scene0.add(new Wait(2));
        }

        scene0.add(new CreateActor(1, new PanelActor(-15, -50, new Object[][]{{"cannery.centrifuge.0"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(60));
        scene0.add(new RemoveActor(1));

        JarScene scene1 = new JarScene(script);
        scene1.add(new CreateActor(1, new PanelActor(-15, 10, new Object[][]{{"cannery.centrifuge.1"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.CENTER)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(1));
        scene1.add(new SetZoom(4, 20));
        scene1.add(new CreateActor(1, new PanelActor(0, 40, new Object[][]{{"cannery.centrifuge.2"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(1));
        scene1.add(new SetZoom(-2, 20));
        scene1.add(new Wait(20));

        CompoundTag c2 = new CompoundTag();
        c2.putDouble("x", 4);
        c2.putDouble("y", 1);
        c2.putDouble("z", 2);
        c2.putInt("rotation", 2);
        scene1.add(new CreateActor(1, new TileActor("gascent", c2)));
        scene1.add(new Wait(10));
        scene1.add(new CreateActor(2, new PanelActor(0, 0, new Object[][]{{"cannery.centrifuge.3"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.CENTER)));
        scene1.add(new Wait(100));
        scene1.add(new RemoveActor(2));
        scene1.add(new SetZoom(-2, 20));
        scene1.add(new CreateActor(2, new PanelActor(0, 0, new Object[][]{{"cannery.centrifuge.4"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.CENTER)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(2));

        CompoundTag c3 = new CompoundTag();
        c3.putDouble("x", 3);
        c3.putDouble("y", 1);
        c3.putDouble("z", 2);
        c3.putInt("rotation", 2);
        scene1.add(new CreateActor(2, new TileActor("gascent", c3)));
        scene1.add(new Wait(10));
        CompoundTag c4 = new CompoundTag();
        c4.putDouble("x", 2);
        c4.putDouble("y", 1);
        c4.putDouble("z", 2);
        c4.putInt("rotation", 2);
        scene1.add(new CreateActor(3, new TileActor("gascent", c4)));
        scene1.add(new Wait(10));
        scene1.add(new CreateActor(4, new PanelActor(0, 0, new Object[][]{{"cannery.centrifuge.5"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.CENTER)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(4));
        scene1.add(new CreateActor(4, new PanelActor(28, -30, new Object[][]{{WiajRefs.stack("hbm:upgrade_gc_speed")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new CreateActor(5, new PanelActor(45, 35, new Object[][]{{" = ",
                WiajRefs.stack("hbm:nugget_u238", 11), WiajRefs.stack("hbm:nugget_u235")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));

        script.addScene(scene0).addScene(scene1);
        return script;
    }
}
