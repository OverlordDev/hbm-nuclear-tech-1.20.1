package com.hbm.port.weapon;

import java.util.function.BiConsumer;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.GunConfig}. Holds the receivers, durability, draw
 * delay and the press/release/decider lambdas of a gun. The Sedna weapon-mod, animation, scope and
 * HUD-component hooks are not ported; the B92 does not use them.
 */
public class GunConfig {
    public int index;
    protected Receiver[] receivers = new Receiver[0];
    protected float durability;
    protected int drawDuration;
    protected int inspectDuration;
    protected boolean inspectCancel = true;
    protected String crosshair;
    protected boolean hideCrosshair = true;
    protected boolean thermalSights;
    protected boolean reloadChangesType;
    protected boolean reloadSequential;
    protected String scopeTexture;

    protected BiConsumer<ItemStack, LambdaContext> onPressPrimary;
    protected BiConsumer<ItemStack, LambdaContext> onPressSecondary;
    protected BiConsumer<ItemStack, LambdaContext> onPressReload;
    protected BiConsumer<ItemStack, LambdaContext> onReleasePrimary;
    protected BiConsumer<ItemStack, LambdaContext> onReleaseSecondary;
    protected BiConsumer<ItemStack, LambdaContext> onReleaseReload;
    protected BiConsumer<ItemStack, LambdaContext> decider;

    public GunConfig rec(Receiver... receivers) {
        this.receivers = receivers;
        for (Receiver receiver : receivers) receiver.parent = this;
        return this;
    }

    public GunConfig dura(float durability) { this.durability = durability; return this; }
    public GunConfig draw(int draw) { this.drawDuration = draw; return this; }
    public GunConfig inspect(int inspect) { this.inspectDuration = inspect; return this; }
    public GunConfig inspectCancel(boolean cancel) { this.inspectCancel = cancel; return this; }
    public GunConfig crosshair(String crosshair) { this.crosshair = crosshair; return this; }
    public GunConfig hideCrosshair(boolean hide) { this.hideCrosshair = hide; return this; }
    public GunConfig thermalSights(boolean thermal) { this.thermalSights = thermal; return this; }
    public GunConfig reloadChangeType(boolean flag) { this.reloadChangesType = flag; return this; }
    public GunConfig reloadSequential(boolean flag) { this.reloadSequential = flag; return this; }
    public GunConfig scopeTexture(String texture) { this.scopeTexture = texture; return this; }

    public GunConfig pp(BiConsumer<ItemStack, LambdaContext> lambda) { this.onPressPrimary = lambda; return this; }
    public GunConfig ps(BiConsumer<ItemStack, LambdaContext> lambda) { this.onPressSecondary = lambda; return this; }
    public GunConfig pr(BiConsumer<ItemStack, LambdaContext> lambda) { this.onPressReload = lambda; return this; }
    public GunConfig rp(BiConsumer<ItemStack, LambdaContext> lambda) { this.onReleasePrimary = lambda; return this; }
    public GunConfig rs(BiConsumer<ItemStack, LambdaContext> lambda) { this.onReleaseSecondary = lambda; return this; }
    public GunConfig rr(BiConsumer<ItemStack, LambdaContext> lambda) { this.onReleaseReload = lambda; return this; }
    public GunConfig decider(BiConsumer<ItemStack, LambdaContext> lambda) { this.decider = lambda; return this; }

    public Receiver[] getReceivers(ItemStack stack) { return receivers; }
    public float getDurability(ItemStack stack) { return durability; }
    public int getDrawDuration(ItemStack stack) { return drawDuration; }
    public int getInspectDuration(ItemStack stack) { return inspectDuration; }
    public boolean getInspectCancel(ItemStack stack) { return inspectCancel; }
    public String getCrosshair(ItemStack stack) { return crosshair; }
    public boolean getHideCrosshair(ItemStack stack) { return hideCrosshair; }
    public boolean getThermalSights(ItemStack stack) { return thermalSights; }
    public boolean getReloadChangesType(ItemStack stack) { return reloadChangesType; }
    public boolean getReloadSequential(ItemStack stack) { return reloadSequential; }
    public String getScopeTexture(ItemStack stack) { return scopeTexture; }
    public BiConsumer<ItemStack, LambdaContext> getPressPrimary(ItemStack stack) { return onPressPrimary; }
    public BiConsumer<ItemStack, LambdaContext> getPressSecondary(ItemStack stack) { return onPressSecondary; }
    public BiConsumer<ItemStack, LambdaContext> getPressReload(ItemStack stack) { return onPressReload; }
    public BiConsumer<ItemStack, LambdaContext> getReleasePrimary(ItemStack stack) { return onReleasePrimary; }
    public BiConsumer<ItemStack, LambdaContext> getReleaseSecondary(ItemStack stack) { return onReleaseSecondary; }
    public BiConsumer<ItemStack, LambdaContext> getReleaseReload(ItemStack stack) { return onReleaseReload; }
    public BiConsumer<ItemStack, LambdaContext> getDecider(ItemStack stack) { return decider; }
}
