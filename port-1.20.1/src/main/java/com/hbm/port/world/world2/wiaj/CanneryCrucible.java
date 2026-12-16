package com.hbm.port.world.world2.wiaj;

import static com.hbm.port.world.world2.wiaj.WiajActions.CreateActor;
import static com.hbm.port.world.world2.wiaj.WiajActions.RemoveActor;
import static com.hbm.port.world.world2.wiaj.WiajActions.RotateBy;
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

/**
 * Headless port of {@code com.hbm.wiaj.cannery.CanneryCrucible}: the three-scene crucible
 * tutorial, including the 60-frame gold casting loop. The original {@code TileEntityFauxCrucible}
 * / {@code TileEntityFoundryBasin} tile payloads are represented as tile markers with their
 * original meta/slot/amount progression.
 */
public final class CanneryCrucible extends CanneryBase {
    @Override
    public ItemStack getIcon() {
        return WiajRefs.stack("hbm:machine_crucible");
    }

    @Override
    public String getName() {
        return "cannery.crucible";
    }

    @Override
    public CanneryBase[] seeAlso() {
        return new CanneryBase[]{new CanneryFoundryChannel()};
    }

    private static Object crucible(int meta) {
        return WiajRefs.Marker.of("crucible:meta=" + meta);
    }

    private static Object crucibleGold(float blocks) {
        return WiajRefs.Marker.of("crucible:meta=14:gold=" + blocks);
    }

    private static Object basin(int moldMeta, float goldBlocks, int output) {
        return WiajRefs.Marker.of("foundry_basin:mold=" + moldMeta + ":gold=" + goldBlocks + ":out=" + output);
    }

    @Override
    public JarScript createScript() {
        WorldInAJar world = new WorldInAJar(5, 4, 5);
        JarScript script = new JarScript(world);

        JarScene scene0 = new JarScene(script);
        scene0.add(new SetZoom(3, 0));
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) scene0.add(new SetBlock(x, 0, z, Blocks.BRICKS.defaultBlockState()));
        }
        scene0.add(new Wait(5));
        for (int x = 1; x < 4; x++) {
            for (int z = 1; z < 4; z++) scene0.add(new SetBlock(x, 1, z, Blocks.BRICKS.defaultBlockState()));
        }
        scene0.add(new Wait(5));

        scene0.add(new SetTile(2, 2, 2, crucible(14)));
        CompoundTag crucibleTag = new CompoundTag();
        crucibleTag.putInt("x", 2);
        crucibleTag.putInt("y", 2);
        crucibleTag.putInt("z", 2);
        scene0.add(new CreateActor(1, new TileActor("crucible", crucibleTag)));
        scene0.add(new Wait(10));
        scene0.add(new CreateActor(0, new PanelActor(0, -30, new Object[][]{{"cannery.crucible.0"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(60));
        scene0.add(new RemoveActor(0));
        scene0.add(new CreateActor(0, new PanelActor(0, -30, new Object[][]{{"cannery.crucible.1"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene0.add(new Wait(60));
        scene0.add(new RemoveActor(0));
        scene0.add(new Wait(10));

        for (int x = 1; x < 4; x++) for (int z = 1; z < 4; z++) scene0.add(new SetBlock(x, 1, z, Blocks.AIR.defaultBlockState()));

        CompoundTag firebox = new CompoundTag();
        firebox.putDouble("x", 2);
        firebox.putDouble("y", 1);
        firebox.putDouble("z", 2);
        firebox.putInt("rotation", 5);
        scene0.add(new CreateActor(2, new TileActor("firebox", firebox)));
        scene0.add(new UpdateActor(2, "open", true));
        scene0.add(new Wait(30));
        scene0.add(new UpdateActor(2, "isOn", true));
        scene0.add(new CreateActor(0, new PanelActor(-50, 25, new Object[][]{{new ItemStack(Items.COAL)}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene0.add(new Wait(20));
        scene0.add(new RemoveActor(0));
        scene0.add(new Wait(10));
        scene0.add(new UpdateActor(2, "open", false));
        scene0.add(new Wait(30));

        JarScene scene1 = new JarScene(script);
        scene1.add(new CreateActor(0, new PanelActor(0, -30, new Object[][]{{"cannery.crucible.2"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(0));
        scene1.add(new RotateBy(45, -60, 20));
        scene1.add(new Wait(10));
        scene1.add(new CreateActor(0, new PanelActor(0, 0, new Object[][]{{"cannery.crucible.3"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.CENTER)));
        scene1.add(new Wait(40));
        scene1.add(new RemoveActor(0));
        scene1.add(new CreateActor(0, new PanelActor(-30, 0, new Object[][]{{"cannery.crucible.4"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(0));
        scene1.add(new CreateActor(0, new PanelActor(-30, 0, new Object[][]{{"cannery.crucible.5"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(0));
        scene1.add(new CreateActor(0, new PanelActor(-30, 0, new Object[][]{{"cannery.crucible.6"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.LEFT)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(0));
        scene1.add(new Wait(20));
        scene1.add(new CreateActor(0, new PanelActor(30, 0, new Object[][]{{"cannery.crucible.7"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(0));
        scene1.add(new CreateActor(0, new PanelActor(30, 0, new Object[][]{{"cannery.crucible.8"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(0));
        scene1.add(new CreateActor(0, new PanelActor(30, 0, new Object[][]{{"cannery.crucible.9"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene1.add(new Wait(60));
        scene1.add(new RemoveActor(0));
        scene1.add(new RotateBy(-45, 60, 20));
        scene1.add(new Wait(10));

        JarScene scene2 = new JarScene(script);
        scene2.add(new CreateActor(0, new PanelActor(30, 0, new Object[][]{{"cannery.crucible.10"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.RIGHT)));
        scene2.add(new Wait(60));
        scene2.add(new RemoveActor(0));
        scene2.add(new Wait(10));
        scene2.add(new CreateActor(0, new PanelActor(0, -40, new Object[][]{{new ItemStack(Items.GOLD_INGOT, 11)}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene2.add(new Wait(20));
        scene2.add(new RemoveActor(0));
        scene2.add(new SetTile(2, 2, 2, crucibleGold(16F)));
        scene2.add(new Wait(10));
        scene2.add(new SetTile(0, 1, 2, WiajRefs.Marker.of("foundry_basin")));
        CompoundTag foundryTag = new CompoundTag();
        foundryTag.putInt("x", 0);
        foundryTag.putInt("y", 1);
        foundryTag.putInt("z", 2);
        scene2.add(new CreateActor(3, new TileActor("foundry", foundryTag)));
        scene2.add(new SetBlock(0, 1, 2, WiajRefs.block("hbm:foundry_basin")));
        scene2.add(new CreateActor(0, new PanelActor(42, 25, new Object[][]{{WiajRefs.stack("hbm:mold", 1, 12)}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene2.add(new Wait(20));
        scene2.add(new RemoveActor(0));
        scene2.add(new SetTile(0, 1, 2, basin(12, 0F, 0)));
        scene2.add(new Wait(20));
        for (int i = 0; i < 60; i++) {
            scene2.add(new SetTile(2, 2, 2, crucibleGold(16F * (60 - i) / 60F)));
            scene2.add(new SetTile(0, 1, 2, basin(12, 16F * (i + 1) / 60F, 0)));
            scene2.add(new Wait(1));
        }
        scene2.add(new Wait(40));
        scene2.add(new SetTile(0, 1, 2, basin(12, 0F, 1)));
        scene2.add(new Wait(20));
        scene2.add(new SetTile(0, 1, 2, basin(12, 0F, 0)));
        scene2.add(new CreateActor(0, new PanelActor(42, 25, new Object[][]{{new ItemStack(Blocks.GOLD_BLOCK)}}, 0)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene2.add(new Wait(20));
        scene2.add(new RemoveActor(0));
        scene2.add(new CreateActor(0, new PanelActor(0, -30, new Object[][]{{"cannery.crucible.11"}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene2.add(new Wait(60));
        scene2.add(new RemoveActor(0));
        scene2.add(new CreateActor(0, new PanelActor(0, -30, new Object[][]{{new ItemStack(Items.IRON_SHOVEL),
                " -> ", WiajRefs.Marker.of("ItemScraps:GOLD x1")}}, 200)
                .setColors(colorCopper).setOrientation(Orientation.BOTTOM)));
        scene2.add(new SetTile(2, 2, 2, crucible(14)));
        scene2.add(new Wait(20));
        scene2.add(new RemoveActor(0));

        script.addScene(scene0).addScene(scene1).addScene(scene2);
        return script;
    }
}
