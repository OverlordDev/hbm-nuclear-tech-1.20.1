package com.hbm.port.block.radio;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Port of {@code com.hbm.world.gen.util.LogicBlockInteractions}. */
public final class LogicBlockInteractions {
    public static LinkedHashMap<String, Consumer<Object[]>> interactions;

    public static Consumer<Object[]> TEST = (array) -> {
        LogicBlock.TileEntityLogicBlock logic = (LogicBlock.TileEntityLogicBlock) array[1];
        Player player = (Player) array[5];
        if (logic.phase > 1) return;
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty()) held.shrink(1);
        logic.phase++;
    };

    private LogicBlockInteractions() { }

    public static List<String> getInteractionNames() {
        return new ArrayList<>(interactions.keySet());
    }

    static {
        initialize();
    }

    public static void initialize() {
        interactions = new LinkedHashMap<>();
        interactions.put("TEST", TEST);
    }
}
