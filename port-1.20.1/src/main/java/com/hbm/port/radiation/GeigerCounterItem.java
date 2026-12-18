package com.hbm.port.radiation;

import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemGeigerCounter}: the five-tick geiger click loop driven by the radiation
 * buffer, and the chat readout plus boop on right click.
 *
 * <p>The HUD half of the original (the radiation gauge drawn while the counter is carried) lives
 * in {@code com.hbm.port.overlay.GeigerHud}, the 1.20.1 client replacement for
 * {@code RenderScreenOverlay.renderRadCounter}.</p>
 */
public class GeigerCounterItem extends Item {
    public GeigerCounterItem() {
        super(new Item.Properties().stacksTo(1));
    }

    /** {@code ItemGeigerCounter.onUpdate}: every five world ticks. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        if (level.getGameTime() % 5 != 0) return;
        playGeigerSound(level, living);
    }

    /**
     * The sound-selection half of the original update, split out so it can be tested without
     * controlling the world clock. A silent buffer clicks rarely, louder buffers pick from the
     * matching sample ids; id 0 is a deliberately silent entry.
     */
    public static void playGeigerSound(Level level, LivingEntity entity) {
        float x = EntityRadiation.getRadBuf(entity);
        RandomSource random = entity.getRandom();

        if (x > 1E-5F) {
            List<Integer> list = new ArrayList<>();
            if (x < 1) list.add(0);
            if (x < 5) list.add(0);
            if (x < 10) list.add(1);
            if (x > 5 && x < 15) list.add(2);
            if (x > 10 && x < 20) list.add(3);
            if (x > 15 && x < 25) list.add(4);
            if (x > 20 && x < 30) list.add(5);
            if (x > 25) list.add(6);

            int r = list.get(random.nextInt(list.size()));
            if (r > 0) HbmSounds.play(level, entity.getX(), entity.getY(), entity.getZ(), "item.geiger" + r, 1F, 1F);
        } else if (random.nextInt(50) == 0) {
            HbmSounds.play(level, entity.getX(), entity.getY(), entity.getZ(), "item.geiger1", 1F, 1F);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            HbmSounds.play(level, player.getX(), player.getY(), player.getZ(), "item.techBoop", 1F, 1F);
            RadiationContamination.printGeigerData(player);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
