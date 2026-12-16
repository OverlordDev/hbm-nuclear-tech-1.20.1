package com.hbm.port.machine.bedrock;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.slopperradiolysis.BedrockOreGrade;
import com.hbm.port.machine.slopperradiolysis.BedrockOreItem;
import com.hbm.port.machine.slopperradiolysis.BedrockOreType;
import com.hbm.port.material.missing.MissingItemsRegistration;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code BlockBedrockOreTE.TileEntityBedrockOre}: the resource stack a bedrock-ore block
 * yields, its acid requirement, tier, display colour and overlay shape.
 *
 * <p>The NBT keys are the original ones ({@code 0id}, {@code size}, {@code meta}, {@code fluid},
 * {@code amount}, {@code tier}, {@code color}, {@code shape}). Two values cannot be carried over
 * literally: the 1.7.10 numeric item id becomes the registry id string under {@code 0id}, and the
 * 1.7.10 item damage under {@code meta} becomes the {@code hbm:bedrock_ore} variant meta (grade
 * and type), rebuilt through {@link BedrockOreItem#make} on load. An unknown or missing item id
 * falls back to {@code powder_iron}, exactly like the original fallback. The original client
 * colour lookup ({@code color == 0} resolved through the proxy) is omitted; generation always
 * writes a colour.</p>
 */
public class BedrockOreEntity extends BlockEntity {
    public ItemStack resource = ItemStack.EMPTY;
    @Nullable public HbmFluid acidFluid;
    public int acidAmount;
    public int tier;
    public int color;
    public int shape;

    public BedrockOreEntity(BlockPos pos, BlockState state) {
        super(BedrockRegistration.ORE_BEDROCK_ENTITY.get(), pos, state);
    }

    public BedrockOreEntity setStyle(int color, int shape) {
        this.color = color;
        this.shape = shape;
        return this;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.resource = readResource(tag);
        HbmFluid fluid = HbmFluids.fromId(tag.getInt("fluid"));
        if (fluid != HbmFluids.NONE) {
            this.acidFluid = fluid;
            this.acidAmount = tag.getInt("amount");
        } else {
            this.acidFluid = null;
            this.acidAmount = 0;
        }
        this.tier = tag.getInt("tier");
        this.color = tag.getInt("color");
        this.shape = tag.getInt("shape");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!this.resource.isEmpty()) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(this.resource.getItem());
            if (id != null) tag.putString("0id", id.toString());
            tag.putByte("size", (byte) this.resource.getCount());
            int meta = this.resource.is(BedrockRegistration.bedrockOreItem())
                    ? BedrockOreItem.meta(this.resource) : this.resource.getDamageValue();
            tag.putShort("meta", (short) meta);
        }
        if (this.acidFluid != null) {
            tag.putInt("fluid", this.acidFluid.getId());
            tag.putInt("amount", this.acidAmount);
        }
        tag.putInt("tier", this.tier);
        tag.putInt("color", this.color);
        tag.putInt("shape", this.shape);
    }

    private static ItemStack readResource(CompoundTag tag) {
        String id = tag.getString("0id");
        Item item = id.isEmpty() ? null : ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(id));
        if (item == null || item == Items.AIR) {
            Item powder = MissingItemsRegistration.item("powder_iron");
            return powder != null ? new ItemStack(powder) : new ItemStack(Items.IRON_INGOT);
        }
        int count = tag.getByte("size");
        if (count <= 0) count = 1;
        if (item == BedrockRegistration.bedrockOreItem()) {
            int meta = tag.getShort("meta");
            return BedrockOreItem.make(BedrockOreGrade.fromMeta(meta), BedrockOreType.fromMeta(meta), count);
        }
        return new ItemStack(item, count);
    }
}
