package com.hbm.port.block.machines7;

import com.hbm.port.material.waste.WasteLongClass;
import com.hbm.port.material.waste.WasteRegistration;
import com.hbm.port.material.waste.WasteShortClass;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

record Drum(Item output, int chance, int liquid, int gas, boolean automated) {
    private static final Map<Item, Drum> DECAY = new HashMap<>();
    private static final int SHORT = 15 * 60 * 20, LONG = 3 * 60 * 60 * 20;
    static {
        for (WasteLongClass t : WasteLongClass.values()) {
            DECAY.put(WasteRegistration.longWaste(t), new Drum(WasteRegistration.longWasteDepleted(t), LONG, t.liquid, t.gas, true));
            DECAY.put(WasteRegistration.longWasteTiny(t), new Drum(WasteRegistration.longWasteDepletedTiny(t), LONG / 10, t.liquid / 10, t.gas / 10, true));
        }
        for (WasteShortClass t : WasteShortClass.values()) {
            // Both short branches use ItemWasteLong.rectify(meta) for yield only.
            WasteShortClass yieldClass = WasteShortClass.values()[t.ordinal() % WasteLongClass.values().length];
            DECAY.put(WasteRegistration.shortWaste(t), new Drum(WasteRegistration.shortWasteDepleted(t), SHORT, yieldClass.liquid, yieldClass.gas, true));
            DECAY.put(WasteRegistration.shortWasteTiny(t), new Drum(WasteRegistration.shortWasteDepletedTiny(t), SHORT / 10, yieldClass.liquid / 10, yieldClass.gas / 10, true));
        }
        isotope("ingot_au198", "ingot_mercury", 20);
        isotope("nugget_au198", "nugget_mercury", 100);
        isotope("ingot_pb209", "ingot_bismuth", 10);
        isotope("nugget_pb209", "nugget_bismuth", 50);
        isotope("powder_sr90", "powder_zirconium", 10);
        isotope("nugget_sr90", "nugget_zirconium", 50);
    }
    private static void isotope(String input, String output, int divisor) {
        ResourceLocation from = new ResourceLocation("hbm", input), to = new ResourceLocation("hbm", output);
        if (ForgeRegistries.ITEMS.containsKey(from) && ForgeRegistries.ITEMS.containsKey(to)) DECAY.put(ForgeRegistries.ITEMS.getValue(from),
                new Drum(ForgeRegistries.ITEMS.getValue(to), SHORT / divisor, 0, 0, input.equals("ingot_au198")));
    }
    static Drum rule(ItemStack stack) { return DECAY.get(stack.getItem()); }
    static boolean extract(ItemStack stack) {
        for (Drum d : DECAY.values()) if (d.automated && stack.is(d.output)) return true;
        return false;
    }
    static void run(MachineEntity m, Level l, BlockPos p, RandomSource random) {
        float rads = 0;
        for (int i = 0; i < 24; i++) {
            ItemStack s = m.getItem(i);
            if (s.isEmpty()) continue;
            if (l.getGameTime() % 20 == 0) rads += HazardRegistry.getRadiation(s);
            Drum d = rule(s);
            if (d != null && random.nextInt(d.chance) == 0) {
                m.tanks[0].setFill(m.tanks[0].getFill() + d.liquid);
                m.tanks[1].setFill(m.tanks[1].getFill() + d.gas);
                m.setItem(i, new ItemStack(d.output));
            }
        }
        if (rads <= 0) return;
        Vec3 center = Vec3.atCenterOf(p);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(32))) {
            Vec3 delta = e.getEyePosition().subtract(center);
            double length = delta.length();
            Vec3 step = delta.normalize();
            float resistance = 0;
            for (int i = 1; i < length; i++) {
                BlockPos q = BlockPos.containing(center.add(step.scale(i)));
                resistance += l.getBlockState(q).getBlock().getExplosionResistance();
            }
            RadiationContamination.contaminate(e, RadiationContamination.ContaminationType.CREATIVE,
                    rads / Math.max(1, resistance) / (float) (length * length));
        }
    }
}
