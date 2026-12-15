package com.hbm.port.api.persist;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.blocks.IPersistentInfoProvider}: the block-side tooltip lines for a
 * dropped machine item that carries persistent data. The original was implemented by the
 * block and invoked from {@code ItemBlockBase.addInformation} with the {@code persistent}
 * sub-compound of the stack tag; see {@link PersistentInfo#addInformation} for the gate.
 */
public interface IPersistentInfoProvider {

    /**
     * {@code addInformation(stack, persistentTag, player, list, ext)}: append the stored
     * amounts, in the original colours and formats, to the tooltip list.
     */
    void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, @Nullable Player player,
            List<Component> list, boolean ext);
}
