package com.hbm.port.block.miscmat;

import com.hbm.port.HbmPort;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of the original {@code ContainerUpgradeCraftingHandler} recipe
 * {@code "LAL","ACA","LAL"} with four lead plates, four titanium plates and a steel crate,
 * yielding a safe with the source container's contents. The original copied the whole NBT
 * compound because crate and safe shared one slot layout; the port converts the ported
 * {@code crate_steel} item's {@code BlockEntityTag.Items} list into the safe item's
 * {@code slot0..slot14} layout (the safe has 15 slots, the steel crate 54).
 */
final class SafeRecipe extends CustomRecipe {
    private static final int SAFE_SLOTS = 15;
    private final ResourceLocation id;
    private final Ingredient leadPlate;
    private final Ingredient titaniumPlate;
    private final Item steelCrate;

    SafeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
        this.id = id;
        this.leadPlate = Ingredient.of(ItemTags.create(new ResourceLocation("forge", "plates/lead")));
        this.titaniumPlate = Ingredient.of(ItemTags.create(new ResourceLocation("forge", "plates/titanium")));
        this.steelCrate = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, "crate_steel"));
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        if (container.getWidth() != 3 || container.getHeight() != 3) return false;
        for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) {
            ItemStack stack = container.getItem(x + y * 3);
            if (x != 1 && y != 1) {
                if (!leadPlate.test(stack)) return false;
            } else if (x == 1 && y == 1) {
                if (steelCrate == null || stack.isEmpty() || stack.getItem() != steelCrate) return false;
            } else if (!titaniumPlate.test(stack)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        ItemStack source = container.getItem(4);
        ItemStack result = new ItemStack(MiscMatRegistration.SAFE.get());
        CompoundTag tag = new CompoundTag();
        boolean stored = false;
        CompoundTag entity = source.getTagElement("BlockEntityTag");
        if (entity != null) {
            ListTag items = entity.getList("Items", Tag.TAG_COMPOUND);
            for (int i = 0; i < items.size(); i++) {
                CompoundTag entry = items.getCompound(i);
                int slot = entry.getByte("Slot") & 255;
                if (slot >= SAFE_SLOTS) continue;
                CompoundTag item = entry.copy();
                item.remove("Slot");
                tag.put("slot" + slot, item);
                stored = true;
            }
            if (entity.getBoolean("spiders")) {
                tag.putBoolean("spiders", true);
                stored = true;
            }
        }
        if (stored) tag.putLong("stacklock", ThreadLocalRandom.current().nextLong());
        if (!tag.isEmpty()) result.setTag(tag);
        if (source.hasCustomHoverName()) result.setHoverName(source.getHoverName());
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return new ItemStack(MiscMatRegistration.SAFE.get());
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MiscMatRegistration.SAFE_UPGRADE.get();
    }
}
