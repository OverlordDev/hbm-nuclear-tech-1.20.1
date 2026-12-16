package com.hbm.port.world.world2.wiaj;

import static com.hbm.port.world.world2.wiaj.WiajActions.CreateActor;
import static com.hbm.port.world.world2.wiaj.WiajActions.RemoveActor;
import static com.hbm.port.world.world2.wiaj.WiajActions.SetBlock;
import static com.hbm.port.world.world2.wiaj.WiajActions.SetTile;
import static com.hbm.port.world.world2.wiaj.WiajActions.SetZoom;
import static com.hbm.port.world.world2.wiaj.WiajActions.UpdateActor;
import static com.hbm.port.world.world2.wiaj.WiajActions.Wait;

import com.hbm.port.world.world2.wiaj.PanelActor.Orientation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Headless port of {@code com.hbm.wiaj.cannery.CannerySILEX}. */
public final class CannerySILEX extends CanneryBase {
    @Override
    public ItemStack getIcon() {
        return WiajRefs.stack("hbm:machine_silex");
    }

    @Override
    public String getName() {
        return "cannery.silex";
    }

    private static CompoundTag machine(int x, int y, int z, int rotation) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", x);
        tag.putDouble("y", y);
        tag.putDouble("z", z);
        tag.putInt("rotation", rotation);
        return tag;
    }

    @Override
    public JarScript createScript() {
        WorldInAJar world = new WorldInAJar(17, 5, 5);
        JarScript script = new JarScript(world);

        JarScene scene0 = new JarScene(script);
        scene0.add(new SetZoom(2, 0));
        for (int x = world.sizeX - 1; x >= 0; x--) {
            for (int z = 0; z < world.sizeZ; z++) scene0.add(new SetBlock(x, 0, z, Blocks.BRICKS.defaultBlockState()));
            scene0.add(new Wait(1));
        }
        scene0.add(new Wait(9));

        CompoundTag fel = machine(11, 1, 2, 5);
        fel.putInt("length", 11);
        scene0.add(new CreateActor(0, new TileActor("fel", fel)));
        scene0.add(new CreateActor(3, new PanelActor(15, -5, new Object[][]{{"cannery.silex.0"}}, 100)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene0.add(new Wait(80));
        scene0.add(new RemoveActor(3));
        scene0.add(new Wait(10));

        scene0.add(new CreateActor(3, new PanelActor(-7, -15, new Object[][]{{WiajRefs.stack("hbm:laser_crystal_co2")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new UpdateActor(0, "mode", 1));
        scene0.add(new Wait(20));
        scene0.add(new CreateActor(3, new PanelActor(-7, -15, new Object[][]{{WiajRefs.stack("hbm:laser_crystal_bismuth")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new UpdateActor(0, "mode", 2));
        scene0.add(new Wait(20));
        scene0.add(new CreateActor(3, new PanelActor(-7, -15, new Object[][]{{WiajRefs.stack("hbm:laser_crystal_cmb")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new UpdateActor(0, "mode", 3));
        scene0.add(new Wait(20));
        scene0.add(new CreateActor(3, new PanelActor(-7, -15, new Object[][]{{WiajRefs.stack("hbm:laser_crystal_dnt")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new UpdateActor(0, "mode", 4));
        scene0.add(new Wait(20));
        scene0.add(new CreateActor(3, new PanelActor(-7, -15, new Object[][]{{WiajRefs.stack("hbm:laser_crystal_digamma")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new UpdateActor(0, "mode", 5));
        scene0.add(new Wait(20));

        scene0.add(new RemoveActor(3));
        scene0.add(new UpdateActor(0, "mode", 0));
        scene0.add(new Wait(20));
        for (int y = 1; y < 4; y++) {
            for (int z = 1; z < 4; z++) scene0.add(new SetBlock(5, y, z, Blocks.STONE.defaultBlockState()));
            scene0.add(new Wait(5));
        }

        scene0.add(new CreateActor(3, new PanelActor(-7, -15, new Object[][]{{"cannery.silex.1"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new UpdateActor(0, "mode", 3));
        scene0.add(new UpdateActor(0, "length", 4));
        scene0.add(new Wait(40));
        scene0.add(new UpdateActor(0, "length", 11));
        scene0.add(new SetBlock(5, 2, 2, Blocks.FIRE.defaultBlockState()));
        scene0.add(new Wait(10));
        scene0.add(new SetBlock(5, 2, 2, Blocks.AIR.defaultBlockState()));
        scene0.add(new Wait(40));

        for (int y = 1; y < 4; y++) {
            for (int z = 1; z < 4; z++) scene0.add(new SetBlock(5, y, z, WiajRefs.block("hbm:brick_concrete")));
            if (y == 2) scene0.add(new UpdateActor(0, "length", 4));
            scene0.add(new Wait(5));
        }

        scene0.add(new CreateActor(3, new PanelActor(-7, -15, new Object[][]{{"cannery.silex.2"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(40));
        scene0.add(new RemoveActor(3));

        for (int y = 3; y > 0; y--) {
            for (int z = 1; z < 4; z++) scene0.add(new SetBlock(5, y, z, Blocks.AIR.defaultBlockState()));
            if (y == 2) scene0.add(new UpdateActor(0, "length", 11));
            scene0.add(new Wait(5));
        }

        scene0.add(new UpdateActor(0, "mode", 0));

        JarScene scene1 = new JarScene(script);
        scene1.add(new CreateActor(1, new TileActor("silex", machine(5, 1, 2, 2))));
        scene1.add(new Wait(20));
        scene1.add(new CreateActor(3, new PanelActor(42, -18, new Object[][]{{"cannery.silex.3"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(80));
        scene1.add(new CreateActor(3, new PanelActor(60, 32, new Object[][]{{"cannery.silex.4"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene1.add(new Wait(60));
        scene1.add(new CreateActor(3, new PanelActor(12, 32, new Object[][]{{"cannery.silex.5"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(3));
        scene1.add(new Wait(10));

        Object duct = WiajRefs.Marker.of("duct:PEROXIDE");
        scene1.add(new SetTile(5, 2, 0, duct));
        scene1.add(new SetTile(5, 1, 0, duct));
        scene1.add(new SetTile(6, 1, 0, duct));
        scene1.add(new SetTile(7, 1, 0, new Dummies.JarDummyConnector()));
        scene1.add(new SetTile(5, 2, 1, new Dummies.JarDummyConnector()));
        scene1.add(new SetBlock(5, 2, 0, WiajRefs.block("hbm:fluid_duct_neo")));
        scene1.add(new SetBlock(5, 1, 0, WiajRefs.block("hbm:fluid_duct_neo")));
        scene1.add(new SetBlock(6, 1, 0, WiajRefs.block("hbm:fluid_duct_neo")));
        scene1.add(new SetBlock(7, 1, 0, WiajRefs.block("hbm:barrel_tcalloy")));
        scene1.add(new Wait(20));
        scene1.add(new UpdateActor(0, "mode", 3));
        scene1.add(new Wait(10));

        scene1.add(new CreateActor(3, new PanelActor(42, -18, new Object[][]{{"cannery.silex.6"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(80));
        scene1.add(new CreateActor(3, new PanelActor(42, -18, new Object[][]{{"cannery.silex.7"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(60));
        scene1.add(new CreateActor(3, new PanelActor(-7, -15, new Object[][]{{"cannery.silex.8"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(3));
        scene1.add(new Wait(10));

        scene1.add(new CreateActor(2, new TileActor("silex", machine(1, 1, 2, 2))));
        scene1.add(new Wait(10));
        for (int i = 1; i < 5; i++) {
            scene1.add(new SetTile(i, 1, 0, duct));
            scene1.add(new SetBlock(i, 1, 0, WiajRefs.block("hbm:fluid_duct_neo")));
        }
        scene1.add(new SetTile(1, 2, 0, duct));
        scene1.add(new SetBlock(1, 2, 0, WiajRefs.block("hbm:fluid_duct_neo")));
        scene1.add(new SetTile(1, 2, 1, new Dummies.JarDummyConnector()));
        scene1.add(new Wait(20));

        script.addScene(scene0).addScene(scene1);
        return script;
    }
}
