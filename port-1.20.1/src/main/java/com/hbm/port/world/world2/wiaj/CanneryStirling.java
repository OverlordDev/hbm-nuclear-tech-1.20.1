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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Headless port of {@code com.hbm.wiaj.cannery.CanneryStirling}. */
public final class CanneryStirling extends CanneryBase {
    @Override
    public ItemStack getIcon() {
        return WiajRefs.stack("hbm:machine_stirling");
    }

    @Override
    public String getName() {
        return "cannery.stirling";
    }

    @Override
    public CanneryBase[] seeAlso() {
        return new CanneryBase[]{new CanneryFirebox()};
    }

    @Override
    public JarScript createScript() {
        WorldInAJar world = new WorldInAJar(5, 5, 5);
        JarScript script = new JarScript(world);

        JarScene scene0 = new JarScene(script);
        scene0.add(new SetZoom(3, 0));
        for (int x = world.sizeX - 1; x >= 0; x--) {
            for (int z = 0; z < world.sizeZ; z++) scene0.add(new SetBlock(x, 0, z, Blocks.BRICKS.defaultBlockState()));
            scene0.add(new Wait(2));
        }
        scene0.add(new Wait(8));

        CompoundTag firebox = new CompoundTag();
        firebox.putDouble("x", 2);
        firebox.putDouble("y", 1);
        firebox.putDouble("z", 2);
        firebox.putInt("rotation", 5);
        scene0.add(new CreateActor(0, new TileActor("firebox", firebox)));
        scene0.add(new Wait(10));

        CompoundTag stirling = new CompoundTag();
        stirling.putDouble("x", 2);
        stirling.putDouble("z", 2);
        stirling.putInt("rotation", 2);
        scene0.add(new CreateActor(1, new TileActor("stirling", stirling)));
        scene0.add(new UpdateActor(1, "speed", 0F));
        scene0.add(new UpdateActor(1, "y", 2D));
        scene0.add(new UpdateActor(1, "type", 0));
        scene0.add(new UpdateActor(1, "hasCog", true));
        scene0.add(new UpdateActor(1, "spin", 0F));
        scene0.add(new UpdateActor(1, "lastSpin", 0F));
        scene0.add(new Wait(10));

        scene0.add(new CreateActor(2, new PanelActor(0, -45, new Object[][]{{"cannery.stirling.0"}}, 250)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(60));
        scene0.add(new CreateActor(2, new PanelActor(0, 40, new Object[][]{{"cannery.stirling.1"}}, 250)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(60));
        scene0.add(new RemoveActor(2));
        scene0.add(new Wait(5));
        scene0.add(new UpdateActor(0, "open", true));
        scene0.add(new Wait(30));
        scene0.add(new UpdateActor(0, "isOn", true));
        scene0.add(new CreateActor(2, new PanelActor(-50, 40, new Object[][]{{new ItemStack(Items.COAL)}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene0.add(new Wait(20));
        scene0.add(new RemoveActor(2));
        scene0.add(new Wait(10));
        scene0.add(new UpdateActor(0, "open", false));
        scene0.add(new Wait(30));
        for (int i = 0; i < 60; i++) {
            scene0.add(new UpdateActor(1, "speed", i / 5F));
            scene0.add(new Wait(1));
        }
        scene0.add(new Wait(20));
        scene0.add(new SetTile(1, 2, 2, new Dummies.JarDummyConnector()));
        scene0.add(new SetTile(0, 2, 2, new Dummies.JarDummyConnector()));
        scene0.add(new SetTile(0, 1, 2, new Dummies.JarDummyConnector()));
        scene0.add(new SetTile(0, 1, 3, new Dummies.JarDummyConnector()));
        scene0.add(new SetBlock(0, 2, 2, WiajRefs.block("hbm:red_cable")));
        scene0.add(new SetBlock(0, 1, 2, WiajRefs.block("hbm:red_cable")));
        scene0.add(new SetBlock(0, 1, 3, WiajRefs.block("hbm:machine_detector", 0)));
        scene0.add(new Wait(10));
        scene0.add(new SetBlock(0, 1, 3, WiajRefs.block("hbm:machine_detector", 1)));
        scene0.add(new Wait(40));

        JarScene scene1 = new JarScene(script);
        scene1.add(new CreateActor(2, new PanelActor(0, -45, new Object[][]{{"cannery.stirling.2"}}, 250)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(2));

        CompoundTag burner = new CompoundTag();
        burner.putDouble("x", 2);
        burner.putDouble("y", 1);
        burner.putDouble("z", 2);
        burner.putInt("rotation", 5);
        scene1.add(new CreateActor(0, new TileActor("burner", burner)));
        scene1.add(new UpdateActor(1, "y", 3D));
        scene1.add(new SetTile(1, 2, 2, null));
        scene1.add(new SetTile(1, 3, 2, new Dummies.JarDummyConnector()));
        scene1.add(new SetTile(0, 3, 2, new Dummies.JarDummyConnector()));
        scene1.add(new SetBlock(0, 3, 2, WiajRefs.block("hbm:red_cable")));
        for (int i = 0; i < 100; i++) {
            scene1.add(new UpdateActor(1, "speed", (i + 60) / 5F));
            scene1.add(new Wait(1));
        }
        scene1.add(new Wait(20));
        scene1.add(new UpdateActor(1, "hasCog", false));
        scene1.add(new SetBlock(0, 1, 3, WiajRefs.block("hbm:machine_detector", 0)));
        for (int i = 0; i < 160; i += 10) {
            scene1.add(new UpdateActor(1, "speed", (160 - i) / 5F));
            scene1.add(new Wait(1));
        }
        scene1.add(new UpdateActor(1, "speed", 0F));
        scene1.add(new Wait(20));
        scene1.add(new CreateActor(2, new PanelActor(0, -45, new Object[][]{{"cannery.stirling.3"}}, 250)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(2));
        scene1.add(new Wait(20));
        scene1.add(new UpdateActor(1, "hasCog", true));
        scene1.add(new UpdateActor(1, "type", 1));
        scene1.add(new Wait(20));
        for (int i = 0; i < 60; i++) {
            scene1.add(new UpdateActor(1, "speed", i / 5F));
            scene1.add(new Wait(1));
        }
        scene1.add(new SetBlock(0, 1, 3, WiajRefs.block("hbm:machine_detector", 1)));
        scene1.add(new Wait(100));

        script.addScene(scene0).addScene(scene1);
        return script;
    }
}
