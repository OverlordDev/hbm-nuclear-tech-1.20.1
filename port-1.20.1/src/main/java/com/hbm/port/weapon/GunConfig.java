package com.hbm.port.weapon;

import java.util.function.BiConsumer;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import com.hbm.port.weapon.mods.WeaponModManager;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.GunConfig}. Holds the receivers, durability, draw
 * delay and the press/release/decider lambdas of a gun. All getters pass through
 * {@link WeaponModManager#eval} with the original key names, so installed weapon mods change the
 * values seen by the gun state machine, tooltips and the weapon table. The original animation,
 * orchestra, smoke and HUD-component hooks remain unported.
 */
public class GunConfig {
    public static final String O_RECEIVERS = "O_RECEIVERS";
    public static final String F_DURABILITY = "F_DURABILITY";
    public static final String I_DRAWDURATION = "I_DRAWDURATION";
    public static final String I_INSPECTDURATION = "I_INSPECTDURATION";
    public static final String I_INSPECTCANCEL = "I_INSPECTCANCEL";
    public static final String O_CROSSHAIR = "O_CROSSHAIR";
    public static final String B_HIDECROSSHAIR = "B_HIDECROSSHAIR";
    public static final String B_THERMALSIGHTS = "B_THERMALSIGHTS";
    public static final String B_RELOADREQUIRESTYPECHANGE = "B_RELOADREQUIRESTYPECHANGE";
    public static final String B_RELOADANIMATIONSEQUENTIAL = "B_RELOADANIMATIONSEQUENTIAL";
    public static final String O_SCOPETEXTURE = "O_SCOPETEXTURE";
    public static final String CON_ORCHESTRA = "CON_ORCHESTRA";
    public static final String CON_ONPRESSPRIMARY = "CON_ONPRESSPRIMARY";
    public static final String CON_ONPRESSSECONDARY = "CON_ONPRESSSECONDARY";
    public static final String CON_ONPRESSRELOAD = "CON_ONPRESSRELOAD";
    public static final String CON_ONRELEASEPRIMARY = "CON_ONRELEASEPRIMARY";
    public static final String CON_ONRELEASESECONDARY = "CON_ONRELEASESECONDARY";
    public static final String CON_ONRELEASERELOAD = "CON_ONRELEASERELOAD";
    public static final String CON_DECIDER = "CON_DECIDER";
    public static final String FUN_ANIMNATIONS = "FUN_ANIMNATIONS";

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

    public Receiver[] getReceivers(ItemStack stack) { return WeaponModManager.eval(receivers, stack, O_RECEIVERS, this, this.index); }
    public float getDurability(ItemStack stack) { return WeaponModManager.eval(durability, stack, F_DURABILITY, this, this.index); }
    public int getDrawDuration(ItemStack stack) { return WeaponModManager.eval(drawDuration, stack, I_DRAWDURATION, this, this.index); }
    public int getInspectDuration(ItemStack stack) { return WeaponModManager.eval(inspectDuration, stack, I_INSPECTDURATION, this, this.index); }
    public boolean getInspectCancel(ItemStack stack) { return WeaponModManager.eval(inspectCancel, stack, I_INSPECTCANCEL, this, this.index); }
    public String getCrosshair(ItemStack stack) { return WeaponModManager.eval(crosshair, stack, O_CROSSHAIR, this, this.index); }
    public boolean getHideCrosshair(ItemStack stack) { return WeaponModManager.eval(hideCrosshair, stack, B_HIDECROSSHAIR, this, this.index); }
    public boolean getThermalSights(ItemStack stack) { return WeaponModManager.eval(thermalSights, stack, B_THERMALSIGHTS, this, this.index); }
    public boolean getReloadChangesType(ItemStack stack) { return WeaponModManager.eval(reloadChangesType, stack, B_RELOADREQUIRESTYPECHANGE, this, this.index); }
    public boolean getReloadSequential(ItemStack stack) { return WeaponModManager.eval(reloadSequential, stack, B_RELOADANIMATIONSEQUENTIAL, this, this.index); }
    public String getScopeTexture(ItemStack stack) { return WeaponModManager.eval(scopeTexture, stack, O_SCOPETEXTURE, this, this.index); }
    public BiConsumer<ItemStack, LambdaContext> getPressPrimary(ItemStack stack) { return WeaponModManager.eval(onPressPrimary, stack, CON_ONPRESSPRIMARY, this, this.index); }
    public BiConsumer<ItemStack, LambdaContext> getPressSecondary(ItemStack stack) { return WeaponModManager.eval(onPressSecondary, stack, CON_ONPRESSSECONDARY, this, this.index); }
    public BiConsumer<ItemStack, LambdaContext> getPressReload(ItemStack stack) { return WeaponModManager.eval(onPressReload, stack, CON_ONPRESSRELOAD, this, this.index); }
    public BiConsumer<ItemStack, LambdaContext> getReleasePrimary(ItemStack stack) { return WeaponModManager.eval(onReleasePrimary, stack, CON_ONRELEASEPRIMARY, this, this.index); }
    public BiConsumer<ItemStack, LambdaContext> getReleaseSecondary(ItemStack stack) { return WeaponModManager.eval(onReleaseSecondary, stack, CON_ONRELEASESECONDARY, this, this.index); }
    public BiConsumer<ItemStack, LambdaContext> getReleaseReload(ItemStack stack) { return WeaponModManager.eval(onReleaseReload, stack, CON_ONRELEASERELOAD, this, this.index); }
    public BiConsumer<ItemStack, LambdaContext> getDecider(ItemStack stack) { return WeaponModManager.eval(decider, stack, CON_DECIDER, this, this.index); }
}
