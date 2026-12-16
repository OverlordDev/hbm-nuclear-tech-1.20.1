package com.hbm.port.client.items1;

import com.hbm.port.item.battpack.ItemBatteryPack;
import com.hbm.port.material.tool.HbmAxeItem;
import com.hbm.port.material.tool.HbmPickaxeItem;
import com.hbm.port.material.tool.HbmSwordItem;
import com.hbm.port.material.tool.special.ChainsawItem;
import com.hbm.port.missile.MissileItem;
import com.hbm.port.missile.assembly.ItemCustomMissile;
import com.hbm.port.missile.assembly.ItemCustomMissilePart;
import com.hbm.port.weapon.grenade.ItemGrenadeUniversal;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Attachment point used by the shared item classes' {@code initializeClient} hooks:
 * resolves the ported item to its clientitems1 renderer, mirroring the original
 * {@code GunFactoryClient} / {@code ClientProxy.registerItemRenderer} tables. This class
 * is client-only; the hooks reference it from method bodies that Forge only invokes on
 * the client dist (the {@code DoorItem} precedent in this codebase).
 */
public final class ClientItems1 {
    private static final Map<String, ItemObjRenderer.Gun> GUNS = new HashMap<>();
    private static OtherRenderers.Grenade grenade;
    private static OtherRenderers.Missile missile;
    private static OtherRenderers.Battery battery;
    private static OtherRenderers.Boltgun boltgun;
    private static OtherRenderers.Chainsaw chainsaw;
    private static B92ItemRenderer b92;
    private static ObjTesterRenderer.Item objTester;
    private static OtherRenderers.Transformer transformerHigh;
    private static OtherRenderers.Transformer transformerLow;
    private static OtherRenderers.Transformer transformerTool;
    private static CustomMissileRenderers.Part missilePart;
    private static CustomMissileRenderers.Assembled assembledMissile;

    private static final Set<String> SWORD_HIGH = Set.of(
            "steel_sword", "titanium_sword", "alloy_sword", "cobalt_sword", "cobalt_decorated_sword",
            "starmetal_sword", "schrabidium_sword", "cmb_sword", "dnt_sword");
    private static final Set<String> SWORD_LOW = Set.of("desh_sword");
    private static final Set<String> TOOL_DEFAULT = Set.of(
            "bismuth_pickaxe", "bismuth_axe", "volcanic_pickaxe", "volcanic_axe",
            "chlorophyte_pickaxe", "chlorophyte_axe", "mese_pickaxe", "mese_axe");

    private ClientItems1() { }

    /** Attaches the item's renderer when the ported slice covers it. */
    public static void attach(Item item, Consumer<IClientItemExtensions> consumer) {
        // Forge calls initializeClient from the Item constructor: the item is not registered yet
        // and its id reads as minecraft:air, so the renderer can only be looked up on first use.
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            /** The original set {@code aimedBow} on the player model for every held gun. */
            @Override
            public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(
                    net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.InteractionHand hand,
                    net.minecraft.world.item.ItemStack stack) {
                return item instanceof com.hbm.port.weapon.ItemGunBase
                        ? net.minecraft.client.model.HumanoidModel.ArmPose.BOW_AND_ARROW : null;
            }

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    var found = forItem(item);
                    this.renderer = found != null ? found : IClientItemExtensions.DEFAULT.getCustomRenderer();
                }
                return this.renderer;
            }
        });
    }

    private static ItemObjRenderer forItem(Item item) {
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
        if (id == null) return null;
        String path = id.getPath();
        if (path.equals("gun_b92")) {
            if (b92 == null) b92 = new B92ItemRenderer();
            return b92;
        }
        var spec = GunSpecs.forId(path);
        if (spec != null) {
            return GUNS.computeIfAbsent(path, key -> new ItemObjRenderer.Gun(spec));
        }
        if (item instanceof MissileItem && OtherRenderers.Missile.hasSpec(path)) {
            if (missile == null) missile = new OtherRenderers.Missile();
            return missile;
        }
        if (item instanceof ItemGrenadeUniversal) {
            if (grenade == null) grenade = new OtherRenderers.Grenade();
            return grenade;
        }
        if (item instanceof ItemBatteryPack) {
            if (battery == null) battery = new OtherRenderers.Battery();
            return battery;
        }
        if (item instanceof ChainsawItem) {
            if (chainsaw == null) chainsaw = new OtherRenderers.Chainsaw();
            return chainsaw;
        }
        if (path.equals("boltgun")) {
            if (boltgun == null) boltgun = new OtherRenderers.Boltgun();
            return boltgun;
        }
        if (path.equals("obj_tester")) {
            if (objTester == null) objTester = new ObjTesterRenderer.Item();
            return objTester;
        }
        if (item instanceof ItemCustomMissilePart && MissilePartSpecs.forId(path) != null) {
            if (missilePart == null) missilePart = new CustomMissileRenderers.Part();
            return missilePart;
        }
        if (item instanceof ItemCustomMissile) {
            if (assembledMissile == null) assembledMissile = new CustomMissileRenderers.Assembled();
            return assembledMissile;
        }
        if (item instanceof HbmSwordItem || item instanceof HbmPickaxeItem || item instanceof HbmAxeItem) {
            if (SWORD_HIGH.contains(path)) {
                if (transformerHigh == null) {
                    transformerHigh = new OtherRenderers.Transformer(
                            new float[] {0.125F, 0.625F, 0F}, new float[] {1.36F, 1.36F, 0.68F});
                }
                return transformerHigh;
            }
            if (SWORD_LOW.contains(path)) {
                if (transformerLow == null) {
                    transformerLow = new OtherRenderers.Transformer(
                            new float[] {0F, 0.75F, 0F}, new float[] {1.36F, 1.36F, 0.68F});
                }
                return transformerLow;
            }
            if (TOOL_DEFAULT.contains(path)) {
                if (transformerTool == null) {
                    transformerTool = new OtherRenderers.Transformer(
                            new float[] {0.125F, 0.625F, 0F}, new float[] {1F, 1F, 1F});
                }
                return transformerTool;
            }
        }
        return null;
    }
}
