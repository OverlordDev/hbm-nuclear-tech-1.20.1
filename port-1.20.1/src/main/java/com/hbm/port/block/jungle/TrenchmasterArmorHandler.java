package com.hbm.port.block.jungle;

import com.hbm.port.HbmPort;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The {@code ArmorTrenchmaster.handleHurt}/{@code handleAttack} pair, gated on the full
 * Trenchmaster set like the original's {@code ArmorFSB.hasFSBArmor} check: self-caused
 * explosions deal no damage, and one attack in three is cancelled with a break sound.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TrenchmasterArmorHandler {
    private TrenchmasterArmorHandler() { }

    /** {@code ArmorTrenchmaster.isTrenchMaster}: plate is the Trenchmaster's and the set is complete. */
    public static boolean isTrenchMaster(Player player) {
        if (player == null) return false;
        ItemStack plate = player.getItemBySlot(EquipmentSlot.CHEST);
        return plate.is(Jungle2Registration.TRENCH_PLATE.get()) && hasFullSet(player);
    }

    static boolean hasFullSet(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(Jungle2Registration.TRENCH_HELMET.get())
                && player.getItemBySlot(EquipmentSlot.CHEST).is(Jungle2Registration.TRENCH_PLATE.get())
                && player.getItemBySlot(EquipmentSlot.LEGS).is(Jungle2Registration.TRENCH_LEGS.get())
                && player.getItemBySlot(EquipmentSlot.FEET).is(Jungle2Registration.TRENCH_BOOTS.get());
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player player && isTrenchMaster(player)
                && event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)
                && event.getSource().getDirectEntity() == player) {
            event.setAmount(0F);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player && isTrenchMaster(player)
                && player.getRandom().nextInt(3) == 0) {
            float pitch = 1.0F + player.getRandom().nextFloat() * 0.5F;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.5F, pitch);
            event.setCanceled(true);
        }
    }
}
