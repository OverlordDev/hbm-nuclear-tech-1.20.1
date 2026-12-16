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

/** Headless port of {@code com.hbm.wiaj.cannery.CanneryFirebox}. */
public final class CanneryFirebox extends CanneryBase {
    @Override
    public ItemStack getIcon() {
        return WiajRefs.stack("hbm:heater_firebox");
    }

    @Override
    public String getName() {
        return "cannery.firebox";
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

        scene0.add(new CreateActor(1, new PanelActor(0, -10, new Object[][]{{"cannery.firebox.0"}}, 150)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(60));
        scene0.add(new CreateActor(1, new PanelActor(0, -10, new Object[][]{{"cannery.firebox.1"}}, 250)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(60));
        scene0.add(new RemoveActor(1));
        scene0.add(new Wait(5));
        scene0.add(new UpdateActor(0, "open", true));
        scene0.add(new Wait(30));
        scene0.add(new UpdateActor(0, "isOn", true));

        scene0.add(new CreateActor(1, new PanelActor(-50, 40, new Object[][]{{new ItemStack(Items.COAL)}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene0.add(new Wait(10));
        scene0.add(new CreateActor(1, new PanelActor(-50, 40, new Object[][]{{WiajRefs.stack("hbm:coke")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene0.add(new Wait(10));
        scene0.add(new CreateActor(1, new PanelActor(-50, 40, new Object[][]{{WiajRefs.stack("hbm:solid_fuel")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene0.add(new Wait(10));
        scene0.add(new CreateActor(1, new PanelActor(-50, 40, new Object[][]{{WiajRefs.stack("hbm:rocket_fuel")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene0.add(new Wait(10));
        scene0.add(new CreateActor(1, new PanelActor(-50, 40, new Object[][]{{WiajRefs.stack("hbm:solid_fuel_bf")}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene0.add(new Wait(10));
        scene0.add(new RemoveActor(1));
        scene0.add(new Wait(10));
        scene0.add(new UpdateActor(0, "open", false));
        scene0.add(new Wait(30));

        scene0.add(new CreateActor(1, new PanelActor(0, -10, new Object[][]{{"cannery.firebox.2"}}, 250)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(80));
        scene0.add(new CreateActor(1, new PanelActor(0, -10, new Object[][]{{"cannery.firebox.3"}}, 250)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(60));
        scene0.add(new RemoveActor(1));
        scene0.add(new Wait(10));

        JarScene scene1 = new JarScene(script);
        CompoundTag stirling = new CompoundTag();
        stirling.putDouble("x", 2);
        stirling.putDouble("y", 2);
        stirling.putDouble("z", 2);
        stirling.putInt("rotation", 2);
        stirling.putBoolean("hasCog", true);
        scene1.add(new CreateActor(1, new TileActor("stirling", stirling)));
        scene1.add(new UpdateActor(1, "speed", 0F));
        scene1.add(new Wait(10));
        scene1.add(new CreateActor(2, new PanelActor(0, -45, new Object[][]{{"cannery.firebox.4"}}, 250)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(2));
        scene1.add(new Wait(10));
        for (int i = 0; i < 60; i++) {
            scene1.add(new UpdateActor(1, "speed", i / 5F));
            scene1.add(new Wait(1));
        }

        scene1.add(new SetTile(1, 2, 2, new Dummies.JarDummyConnector()));
        scene1.add(new SetTile(0, 2, 2, new Dummies.JarDummyConnector()));
        scene1.add(new SetTile(0, 1, 2, new Dummies.JarDummyConnector()));
        scene1.add(new SetTile(0, 1, 3, new Dummies.JarDummyConnector()));
        scene1.add(new SetBlock(0, 2, 2, WiajRefs.block("hbm:red_cable")));
        scene1.add(new SetBlock(0, 1, 2, WiajRefs.block("hbm:red_cable")));
        scene1.add(new SetBlock(0, 1, 3, WiajRefs.block("hbm:machine_detector", 0)));
        scene1.add(new Wait(10));
        scene1.add(new SetBlock(0, 1, 3, WiajRefs.block("hbm:machine_detector", 1)));
        scene1.add(new Wait(100));

        script.addScene(scene0).addScene(scene1);
        return script;
    }
}
