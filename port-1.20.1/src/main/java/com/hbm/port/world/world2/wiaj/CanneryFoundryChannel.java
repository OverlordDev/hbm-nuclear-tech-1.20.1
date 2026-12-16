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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Headless port of {@code com.hbm.wiaj.cannery.CanneryFoundryChannel}. */
public final class CanneryFoundryChannel extends CanneryBase {
    @Override
    public ItemStack getIcon() {
        return WiajRefs.stack("hbm:foundry_channel");
    }

    @Override
    public String getName() {
        return "cannery.foundryChannel";
    }

    @Override
    public CanneryBase[] seeAlso() {
        return new CanneryBase[]{new CanneryCrucible()};
    }

    private static Object basin(float goldBlocks, int out) {
        return WiajRefs.Marker.of("foundry_basin:mold=12:gold=" + goldBlocks + ":out=" + out);
    }

    private static Object mold(int moldMeta, float goldIngots, int out) {
        return WiajRefs.Marker.of("foundry_mold:mold=" + moldMeta + ":gold=" + goldIngots + ":out=" + out);
    }

    private static Object channel(float gold) {
        return WiajRefs.Marker.of("foundry_channel:gold=" + gold);
    }

    private static Object tank(float goldBlocks) {
        return WiajRefs.Marker.of("foundry_tank:gold=" + goldBlocks);
    }

    private static Object outlet() {
        return WiajRefs.Marker.of("foundry_outlet");
    }

    @Override
    public JarScript createScript() {
        WorldInAJar world = new WorldInAJar(5, 4, 4);
        JarScript script = new JarScript(world);

        JarScene scene0 = new JarScene(script);
        scene0.add(new SetZoom(3, 0));
        for (int x = world.sizeX - 1; x >= 0; x--) {
            for (int z = 0; z < world.sizeZ; z++) scene0.add(new SetBlock(x, 0, z, Blocks.BRICKS.defaultBlockState()));
        }
        scene0.add(new Wait(5));
        scene0.add(new SetBlock(1, 1, 2, Blocks.BRICKS.defaultBlockState()));
        scene0.add(new SetBlock(2, 1, 2, Blocks.BRICKS.defaultBlockState()));
        scene0.add(new SetBlock(3, 1, 2, Blocks.BRICKS.defaultBlockState()));
        scene0.add(new SetBlock(3, 1, 3, Blocks.BRICKS.defaultBlockState()));

        scene0.add(new SetTile(3, 1, 1, basin(0F, 0)));
        scene0.add(new CreateActor(1, new TileActor("foundry", coords(3, 1, 1))));
        scene0.add(new SetBlock(3, 1, 1, WiajRefs.block("hbm:foundry_basin")));
        scene0.add(new SetTile(2, 1, 1, mold(2, 0F, 0)));
        scene0.add(new CreateActor(2, new TileActor("foundry", coords(2, 1, 1))));
        scene0.add(new SetBlock(2, 1, 1, WiajRefs.block("hbm:foundry_mold")));

        scene0.add(new Wait(5));
        scene0.add(new SetBlock(3, 2, 3, Blocks.BRICKS.defaultBlockState()));
        scene0.add(new SetTile(1, 2, 2, mold(2, 0F, 0)));
        scene0.add(new CreateActor(3, new TileActor("foundry", coords(1, 2, 2))));
        scene0.add(new SetBlock(1, 2, 2, WiajRefs.block("hbm:foundry_mold")));
        scene0.add(new SetTile(2, 2, 2, channel(0F)));
        scene0.add(new SetBlock(2, 2, 2, WiajRefs.block("hbm:foundry_channel")));
        scene0.add(new SetTile(3, 2, 2, channel(0F)));
        scene0.add(new SetBlock(3, 2, 2, WiajRefs.block("hbm:foundry_channel")));

        scene0.add(new SetTile(2, 2, 1, outlet()));
        scene0.add(new SetBlock(2, 2, 1, WiajRefs.block("hbm:foundry_outlet", 2)));
        scene0.add(new SetTile(3, 2, 1, outlet()));
        scene0.add(new SetBlock(3, 2, 1, WiajRefs.block("hbm:foundry_outlet", 2)));
        scene0.add(new Wait(5));
        scene0.add(new SetTile(3, 3, 3, tank(1F)));
        scene0.add(new SetBlock(3, 3, 3, WiajRefs.block("hbm:foundry_tank")));
        scene0.add(new SetTile(3, 3, 2, outlet()));
        scene0.add(new SetBlock(3, 3, 2, WiajRefs.block("hbm:foundry_outlet", 2)));

        scene0.add(new Wait(10));
        scene0.add(new CreateActor(0, new PanelActor(0, -25, new Object[][]{{"cannery.foundryChannel.0"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene0.add(new Wait(60));
        scene0.add(new RemoveActor(0));
        scene0.add(new CreateActor(0, new PanelActor(-5, -40, new Object[][]{{"cannery.foundryChannel.1"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.TOP)));
        scene0.add(new Wait(60));
        scene0.add(new RemoveActor(0));
        scene0.add(new Wait(10));
        scene0.add(new SetTile(3, 2, 2, channel(1F / 9F)));
        scene0.add(new Wait(10));
        scene0.add(new CreateActor(0, new PanelActor(0, -25, new Object[][]{{"cannery.foundryChannel.2"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene0.add(new Wait(60));
        scene0.add(new RemoveActor(0));
        for (int i = 0; i < 60; i++) {
            scene0.add(new SetTile(3, 1, 1, basin(i / 60F, 0)));
            scene0.add(new Wait(1));
        }

        JarScene scene1 = new JarScene(script);
        scene1.add(new Wait(10));
        scene1.add(new CreateActor(0, new PanelActor(0, -25, new Object[][]{{"cannery.foundryChannel.3"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(0));
        scene1.add(new Wait(10));
        scene1.add(new SetTile(2, 2, 2, channel(1F / 9F)));
        scene1.add(new Wait(10));
        for (int i = 0; i < 60; i++) {
            scene1.add(new SetTile(2, 1, 1, mold(2, i / 60F, 0)));
            scene1.add(new SetTile(1, 2, 2, mold(2, i / 60F, 0)));
            scene1.add(new Wait(1));
        }
        scene1.add(new Wait(2));
        scene1.add(new SetTile(3, 3, 3, tank(0F)));
        scene1.add(new Wait(20));
        scene1.add(new CreateActor(0, new PanelActor(0, -25, new Object[][]{{"cannery.foundryChannel.4"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene1.add(new Wait(40));
        scene1.add(new RemoveActor(0));
        scene1.add(new Wait(10));
        scene1.add(new SetTile(2, 2, 2, channel(0F)));
        scene1.add(new SetTile(3, 2, 2, channel(0F)));
        scene1.add(new CreateActor(0, new PanelActor(0, -25, new Object[][]{{new ItemStack(Items.IRON_SHOVEL),
                " -> ", WiajRefs.Marker.of("ItemScraps:GOLD x1")}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene1.add(new Wait(40));
        scene1.add(new RemoveActor(0));
        scene1.add(new Wait(60));
        scene1.add(new SetTile(2, 1, 1, mold(2, 0F, 1)));
        scene1.add(new SetTile(1, 2, 2, mold(2, 0F, 1)));
        scene1.add(new SetTile(3, 1, 1, basin(0F, 1)));

        script.addScene(scene0);
        script.addScene(scene1);
        return script;
    }

    private static CompoundTag coords(int x, int y, int z) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", x);
        tag.putInt("y", y);
        tag.putInt("z", z);
        return tag;
    }
}
