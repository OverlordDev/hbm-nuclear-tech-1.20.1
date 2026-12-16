package com.hbm.port.weapon.mods;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.turret.TurretAmmo;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.Guns2Registration;
import com.hbm.port.weapon.Guns3Registration;
import com.hbm.port.weapon.Guns4Registration;
import com.hbm.port.weapon.Guns5Registration;
import com.hbm.port.weapon.IMagazine;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.MagazineBelt;
import com.hbm.port.weapon.MagazineStandard;
import com.hbm.port.weapon.Receiver;
import com.hbm.port.weapon.sedna2.MagazineElectricEngine;
import com.hbm.port.weapon.sedna2.MagazineLiquidEngine;
import com.hbm.port.weapon.sedna2.Weapons1Registration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.items.weapon.sedna.mods.XWeaponModManager}. The original stores the
 * installed mod ids under {@code KEY_MOD_LIST_<config>} (an int array) and iterates them in
 * install order, passing each value through {@code IWeaponMod.eval}. Mod definitions are keyed by
 * the flattened port item id; everything else (priorities, slot mutexes, magazine save/restore,
 * install/uninstall callbacks) follows the original method for method.
 */
public final class WeaponModManager {
    public static final String KEY_MOD_LIST = "KEY_MOD_LIST_";

    /* Original id constants, unchanged. */
    public static final int ID_SILENCER = 201;
    public static final int ID_SCOPE = 202;
    public static final int ID_SAWED_OFF = 203;
    public static final int ID_NO_SHIELD = 204;
    public static final int ID_NO_STOCK = 205;
    public static final int ID_GREASEGUN_CLEAN = 206;
    public static final int ID_MINIGUN_SPEED = 208;
    public static final int ID_FURNITURE_GREEN = 211;
    public static final int ID_FURNITURE_BLACK = 212;
    public static final int ID_MAS_BAYONET = 213;
    public static final int ID_UZI_SATURN = 215;
    public static final int ID_LAS_SHOTGUN = 216;
    public static final int ID_LAS_CAPACITOR = 217;
    public static final int ID_LAS_AUTO = 218;
    public static final int ID_CARBINE_BAYONET = 219;
    public static final int ID_NI4NI_NICKEL = 220;
    public static final int ID_NI4NI_DOUBLOONS = 221;
    public static final int ID_DRILL_HSS = 222;
    public static final int ID_DRILL_WSTEEL = 223;
    public static final int ID_DRILL_TCALLOY = 224;
    public static final int ID_DRILL_SATURN = 225;
    public static final int ID_ENGINE_DIESEL = 226;
    public static final int ID_ENGINE_AVIATION = 227;
    public static final int ID_ENGINE_ELECTRIC = 228;
    public static final int ID_ENGINE_TURBO = 229;

    /** Reduction of the original gun recoil lambda: gaussian means and deviations. */
    public record Recoil(float pitchMean, float pitchDeviation, float yawMean, float yawDeviation) { }

    public static final LinkedHashMap<Integer, IWeaponMod> idToMod = new LinkedHashMap<>();
    private static final Map<IWeaponMod, Integer> MOD_TO_ID = new IdentityHashMap<>();
    private static final Map<String, WeaponModDefinition> STACK_TO_MOD = new HashMap<>();
    /** Original modToStack: mod definition -> its source item id. */
    public static final Map<IWeaponMod, String> modToStack = new IdentityHashMap<>();
    /** Original ItemGunBaseNT.recognizedMods, keyed by port gun item id. */
    private static final Map<String, Set<String>> RECOGNIZED_MODS = new HashMap<>();

    public static final Comparator<IWeaponMod> modSorter = (o1, o2) -> o2.getModPriority() - o1.getModPriority();

    private static Object prevMagType;
    private static int prevMagCount;
    private static boolean changedMagState = false;
    private static boolean initialized;
    private static boolean initializing;

    private WeaponModManager() { }

    static synchronized void registerMod(int id, IWeaponMod mod) {
        idToMod.put(id, mod);
        MOD_TO_ID.put(mod, id);
    }

    /** Assigns the IWeaponMod instances to items and guns, mirroring {@code XWeaponModManager.init()}. */
    public static synchronized void init() {
        if (initialized) return;
        initializing = true;
        initialized = true;

        /* ORDER MATTERS! Constructors register into idToMod; do not reorder. */
        /* TEST */
        IWeaponMod testFirerate = new WeaponModTestFirerate(0, "FIRERATE");
        IWeaponMod testDamage = new WeaponModTestDamage(1, "DAMAGE");
        IWeaponMod testMulti = new WeaponModTestMulti(2, "MULTI");

        new WeaponModDefinition(EnumModTest.FIRERATE).addDefault(testFirerate);
        new WeaponModDefinition(EnumModTest.DAMAGE).addDefault(testDamage);
        new WeaponModDefinition(EnumModTest.MULTI).addDefault(testMulti);

        new WeaponModDefinition(EnumModTest.OVERRIDE_2_5).addDefault(new WeaponModOverride(3, 2.5F, "OVERRIDE"));
        new WeaponModDefinition(EnumModTest.OVERRIDE_5).addDefault(new WeaponModOverride(4, 5F, "OVERRIDE"));
        new WeaponModDefinition(EnumModTest.OVERRIDE_7_5).addDefault(new WeaponModOverride(5, 7.5F, "OVERRIDE"));
        new WeaponModDefinition(EnumModTest.OVERRIDE_10).addDefault(new WeaponModOverride(6, 10F, "OVERRIDE"));
        new WeaponModDefinition(EnumModTest.OVERRIDE_12_5).addDefault(new WeaponModOverride(7, 12.5F, "OVERRIDE"));
        new WeaponModDefinition(EnumModTest.OVERRIDE_15).addDefault(new WeaponModOverride(8, 15F, "OVERRIDE"));
        new WeaponModDefinition(EnumModTest.OVERRIDE_20).addDefault(new WeaponModOverride(9, 20F, "OVERRIDE"));

        new WeaponModDefinition(EnumModGeneric.IRON_DAMAGE)
                .addMod("gun_pepperbox", new WeaponModGenericDamage(100));
        new WeaponModDefinition(EnumModGeneric.IRON_DURA)
                .addMod("gun_pepperbox", new WeaponModGenericDurability(101));

        String[] steelGuns = {
                "gun_light_revolver", "gun_light_revolver_atlas",
                "gun_henry", "gun_henry_lincoln",
                "gun_greasegun",
                "gun_maresleg", "gun_maresleg_akimbo",
                "gun_flaregun"};
        String[] duraGuns = {
                "gun_am180", "gun_liberator", "gun_congolake", "gun_flamer", "gun_flamer_topaz"};
        String[] deshGuns = {
                "gun_heavy_revolver", "gun_carbine", "gun_uzi", "gun_uzi_akimbo",
                "gun_spas12", "gun_panzerschreck"};
        String[] wsteelGuns = {
                "gun_star_f", "gun_star_f_akimbo", "gun_g3", "gun_g3_zebra",
                "gun_mk108", "gun_chemthrower"};
        String[] ferroGuns = {
                "gun_amat", "gun_m2", "gun_autoshotgun", "gun_autoshotgun_shredder", "gun_quadro"};
        String[] tcalloyGuns = {
                "gun_lag", "gun_minigun", "gun_missile_launcher", "gun_tesla_cannon"};
        String[] bigmtGuns = {
                "gun_laser_pistol", "gun_laser_pistol_pew_pew", "gun_stg77", "gun_fatman", "gun_tau"};
        String[] bronzeGuns = {"gun_lasrifle"};

        new WeaponModDefinition(EnumModGeneric.STEEL_DAMAGE).addMod(steelGuns, new WeaponModGenericDamage(102));
        new WeaponModDefinition(EnumModGeneric.STEEL_DURA).addMod(steelGuns, new WeaponModGenericDurability(103));
        new WeaponModDefinition(EnumModGeneric.DURA_DAMAGE).addMod(duraGuns, new WeaponModGenericDamage(104));
        new WeaponModDefinition(EnumModGeneric.DURA_DURA).addMod(duraGuns, new WeaponModGenericDurability(105));
        new WeaponModDefinition(EnumModGeneric.DESH_DAMAGE).addMod(deshGuns, new WeaponModGenericDamage(106));
        new WeaponModDefinition(EnumModGeneric.DESH_DURA).addMod(deshGuns, new WeaponModGenericDurability(107));
        new WeaponModDefinition(EnumModGeneric.WSTEEL_DAMAGE).addMod(wsteelGuns, new WeaponModGenericDamage(108));
        new WeaponModDefinition(EnumModGeneric.WSTEEL_DURA).addMod(wsteelGuns, new WeaponModGenericDurability(109));
        new WeaponModDefinition(EnumModGeneric.FERRO_DAMAGE).addMod(ferroGuns, new WeaponModGenericDamage(110));
        new WeaponModDefinition(EnumModGeneric.FERRO_DURA).addMod(ferroGuns, new WeaponModGenericDurability(111));
        new WeaponModDefinition(EnumModGeneric.TCALLOY_DAMAGE).addMod(tcalloyGuns, new WeaponModGenericDamage(112));
        new WeaponModDefinition(EnumModGeneric.TCALLOY_DURA).addMod(tcalloyGuns, new WeaponModGenericDurability(113));
        new WeaponModDefinition(EnumModGeneric.BIGMT_DAMAGE).addMod(bigmtGuns, new WeaponModGenericDamage(114));
        new WeaponModDefinition(EnumModGeneric.BIGMT_DURA).addMod(bigmtGuns, new WeaponModGenericDurability(115));
        new WeaponModDefinition(EnumModGeneric.BRONZE_DAMAGE).addMod(bronzeGuns, new WeaponModGenericDamage(116));
        new WeaponModDefinition(EnumModGeneric.BRONZE_DURA).addMod(bronzeGuns, new WeaponModGenericDurability(117));

        new WeaponModDefinition(EnumModSpecial.SPEEDLOADER)
                .addMod("gun_liberator", new WeaponModLiberatorSpeedloader(200));
        new WeaponModDefinition(EnumModSpecial.SILENCER).addMod(new String[] {
                "gun_am180", "gun_uzi", "gun_uzi_akimbo", "gun_star_f", "gun_star_f_akimbo",
                "gun_g3", "gun_amat"}, new WeaponModSilencer(ID_SILENCER));
        new WeaponModDefinition(EnumModSpecial.SCOPE).addMod(new String[] {
                "gun_heavy_revolver", "gun_carbine", "gun_g3", "gun_mas36", "gun_charge_thrower"},
                new WeaponModScope(ID_SCOPE));
        new WeaponModDefinition(EnumModSpecial.SAW)
                .addMod(new String[] {"gun_maresleg", "gun_double_barrel"}, new WeaponModSawedOff(ID_SAWED_OFF))
                .addMod("gun_panzerschreck", new WeaponModPanzerschreckSawedOff(ID_NO_SHIELD))
                .addMod(new String[] {"gun_g3", "gun_g3_zebra"}, new WeapnModG3SawedOff(ID_NO_STOCK));
        new WeaponModDefinition(EnumModSpecial.GREASEGUN)
                .addMod("gun_greasegun", new WeaponModGreasegun(ID_GREASEGUN_CLEAN));
        new WeaponModDefinition(EnumModSpecial.SLOWDOWN)
                .addMod(new String[] {"gun_minigun", "gun_minigun_dual"}, new WeaponModSlowdown(207));
        new WeaponModDefinition(EnumModSpecial.SPEEDUP)
                .addMod(new String[] {"gun_minigun", "gun_minigun_dual"},
                        new WeaponModMinigunSpeedup(ID_MINIGUN_SPEED))
                .addMod(new String[] {"gun_autoshotgun", "gun_autoshotgun_shredder", "gun_mk108"},
                        new WeaponModShredderSpeedup(209));
        new WeaponModDefinition(EnumModSpecial.CHOKE).addMod(new String[] {
                "gun_pepperbox", "gun_maresleg", "gun_double_barrel", "gun_liberator", "gun_spas12",
                "gun_autoshotgun_sexy", "gun_autoshotgun_heretic"}, new WeaponModChoke(210));
        new WeaponModDefinition(EnumModSpecial.FURNITURE_GREEN)
                .addMod("gun_g3", new WeaponModPolymerFurniture(ID_FURNITURE_GREEN));
        new WeaponModDefinition(EnumModSpecial.FURNITURE_BLACK)
                .addMod("gun_g3", new WeaponModPolymerFurniture(ID_FURNITURE_BLACK));
        new WeaponModDefinition(EnumModSpecial.BAYONET)
                .addMod("gun_mas36", new WeaponModMASBayonet(ID_MAS_BAYONET))
                .addMod("gun_carbine", new WeaponModCarbineBayonet(ID_CARBINE_BAYONET));
        new WeaponModDefinition(EnumModSpecial.STACK_MAG).addMod(new String[] {
                "gun_greasegun", "gun_uzi", "gun_uzi_akimbo", "gun_aberrator", "gun_aberrator_eott"},
                new WeaponModStackMag(214));
        new WeaponModDefinition(EnumModSpecial.SKIN_SATURNITE)
                .addMod(new String[] {"gun_uzi", "gun_uzi_akimbo"}, new WeaponModUziSaturnite(ID_UZI_SATURN));
        new WeaponModDefinition(EnumModSpecial.LAS_SHOTGUN)
                .addMod(new String[] {"gun_lasrifle"}, new WeaponModLasShotgun(ID_LAS_SHOTGUN));
        new WeaponModDefinition(EnumModSpecial.LAS_CAPACITOR)
                .addMod(new String[] {"gun_lasrifle"}, new WeaponModLasCapacitor(ID_LAS_CAPACITOR));
        new WeaponModDefinition(EnumModSpecial.LAS_AUTO)
                .addMod(new String[] {"gun_lasrifle"}, new WeaponModLasAuto(ID_LAS_AUTO));
        new WeaponModDefinition(EnumModSpecial.NICKEL)
                .addMod(new String[] {"gun_n_i_4_n_i"}, new WeaponModNickel(ID_NI4NI_NICKEL, "COIN1"));
        new WeaponModDefinition(EnumModSpecial.DOUBLOONS)
                .addMod(new String[] {"gun_n_i_4_n_i"}, new WeaponModNickel(ID_NI4NI_DOUBLOONS, "COIN2"));

        new WeaponModDefinition(EnumModSpecial.DRILL_HSS)
                .addMod(new String[] {"gun_drill"}, new WeaponModDrill(ID_DRILL_HSS)
                        .damage(1.25F).dt(3F).pierce(0.15F).harvest(3));
        new WeaponModDefinition(EnumModSpecial.DRILL_WEAPONSTEEL)
                .addMod(new String[] {"gun_drill"}, new WeaponModDrill(ID_DRILL_WSTEEL)
                        .damage(1.5F).dt(5F).pierce(0.2F).aoe(2).harvest(3));
        new WeaponModDefinition(EnumModSpecial.DRILL_TCALLOY)
                .addMod(new String[] {"gun_drill"}, new WeaponModDrill(ID_DRILL_TCALLOY)
                        .damage(2F).dt(7.5F).pierce(0.2F).reach(2).aoe(3).harvest(4));
        new WeaponModDefinition(EnumModSpecial.DRILL_SATURNITE)
                .addMod(new String[] {"gun_drill"}, new WeaponModDrill(ID_DRILL_SATURN)
                        .damage(3F).dt(10F).pierce(0.25F).reach(2).aoe(3).harvest(5));
        new WeaponModDefinition(EnumModSpecial.ENGINE_DIESEL)
                .addMod(new String[] {"gun_drill"}, new WeaponModEngine(ID_ENGINE_DIESEL)
                        .mag(WeaponModEngine.ENGINE_DIESEL).delay(15));
        new WeaponModDefinition(EnumModSpecial.ENGINE_AVIATION)
                .addMod(new String[] {"gun_drill"}, new WeaponModEngine(ID_ENGINE_AVIATION)
                        .mag(WeaponModEngine.ENGINE_AVIATION).delay(10));
        new WeaponModDefinition(EnumModSpecial.ENGINE_ELECTRIC)
                .addMod(new String[] {"gun_drill"}, new WeaponModEngine(ID_ENGINE_ELECTRIC)
                        .mag(WeaponModEngine.ENGINE_ELECTRIC).delay(15));
        new WeaponModDefinition(EnumModSpecial.ENGINE_TURBO)
                .addMod(new String[] {"gun_drill"}, new WeaponModEngine(ID_ENGINE_TURBO)
                        .mag(WeaponModEngine.ENGINE_TURBO).delay(5));
        new WeaponModDefinition(EnumModSpecial.MAGNET)
                .addMod(new String[] {"gun_drill"}, new WeaponModDrillFortune(230, "MAGNET", 2));
        new WeaponModDefinition(EnumModSpecial.SIFTER)
                .addMod(new String[] {"gun_drill"}, new WeaponModDrillFortune(231, "SIFTER", 1));
        new WeaponModDefinition(EnumModSpecial.CANISTERS)
                .addMod(new String[] {"gun_drill"}, new WeaponModCanisters(232));

        BulletConfig[] p9 = {Guns3Registration.P9_SP, Guns3Registration.P9_FMJ,
                Guns3Registration.P9_JHP, Guns3Registration.P9_AP};
        BulletConfig[] p45 = {Weapons1Registration.P45_SP, Weapons1Registration.P45_FMJ,
                Weapons1Registration.P45_JHP, Weapons1Registration.P45_AP, Weapons1Registration.P45_DU};
        BulletConfig[] p22 = {Weapons1Registration.P22_SP, Weapons1Registration.P22_FMJ,
                Weapons1Registration.P22_JHP, Weapons1Registration.P22_AP};
        BulletConfig[] m357 = {Guns2Registration.M357_SP, Guns2Registration.M357_FMJ,
                Guns2Registration.M357_JHP, Guns2Registration.M357_AP, Guns2Registration.M357_EXPRESS};
        BulletConfig[] m44 = {Guns2Registration.M44_SP, Guns2Registration.M44_FMJ,
                Guns2Registration.M44_JHP, Guns2Registration.M44_AP, Guns2Registration.M44_EXPRESS};
        BulletConfig[] r556 = {Guns4Registration.R556_SP, Guns4Registration.R556_FMJ,
                Guns4Registration.R556_JHP, Guns4Registration.R556_AP};
        BulletConfig[] r762 = {Guns5Registration.R762_SP, Guns5Registration.R762_FMJ,
                Guns5Registration.R762_JHP, Guns5Registration.R762_AP, Guns5Registration.R762_DU,
                Guns5Registration.R762_HE};
        BulletConfig[] bmg50 = {TurretAmmo.BMG50_SP, TurretAmmo.BMG50_FMJ, TurretAmmo.BMG50_JHP,
                TurretAmmo.BMG50_AP, TurretAmmo.BMG50_DU, Weapons1Registration.BMG50_HE};

        new WeaponModDefinition(EnumModCaliber.P9)
                .addMod("gun_henry", new WeaponModCaliber(300, 28, 10F, p9))
                .addMod("gun_star_f", new WeaponModCaliber(301, 12, 15F, p9))
                .addMod("gun_star_f_akimbo", new WeaponModCaliber(302, 12, 15F, p9));
        new WeaponModDefinition(EnumModCaliber.P45)
                .addMod("gun_henry", new WeaponModCaliber(310, 28, 10F, p45))
                .addMod("gun_greasegun", new WeaponModCaliber(311, 24, 3F, p45))
                .addMod("gun_uzi", new WeaponModCaliber(312, 24, 3F, p45))
                .addMod("gun_uzi_akimbo", new WeaponModCaliber(313, 24, 3F, p45))
                .addMod("gun_lag", new WeaponModCaliber(314, 15, 25F, p45));
        new WeaponModDefinition(EnumModCaliber.P22)
                .addMod("gun_henry", new WeaponModCaliber(320, 28, 10F, p22))
                .addMod("gun_uzi", new WeaponModCaliber(321, 40, 3F, p22))
                .addMod("gun_uzi_akimbo", new WeaponModCaliber(322, 40, 3F, p22));
        new WeaponModDefinition(EnumModCaliber.M357)
                .addMod("gun_henry", new WeaponModCaliber(330, 20, 10F, m357))
                .addMod("gun_lag", new WeaponModCaliber(331, 15, 25F, m357));
        new WeaponModDefinition(EnumModCaliber.M44)
                .addMod("gun_lag", new WeaponModCaliber(340, 13, 25F, m44));
        new WeaponModDefinition(EnumModCaliber.R556)
                .addMod("gun_henry", new WeaponModCaliber(350, 10, 10F, r556))
                .addMod("gun_carbine", new WeaponModCaliber(351, 20, 15F, r556))
                .addMod(new String[] {"gun_minigun", "gun_minigun_dual"},
                        new WeaponModCaliber(352, 0, 6F, r556));
        new WeaponModDefinition(EnumModCaliber.R762)
                .addMod("gun_henry", new WeaponModCaliber(360, 8, 10F, r762))
                .addMod("gun_g3", new WeaponModCaliber(361, 24, 5F, r762));
        new WeaponModDefinition(EnumModCaliber.BMG50)
                .addMod("gun_henry", new WeaponModCaliber(370, 5, 10F, bmg50))
                .addMod(new String[] {"gun_minigun", "gun_minigun_dual"},
                        new WeaponModCaliber(371, 0, 6F, bmg50));

        initializing = false;
    }

    private static void ensureInit() {
        if (!initialized && !initializing) init();
    }

    /** Public id lookup for tests and the utility table. */
    public static IWeaponMod getMod(int id) {
        ensureInit();
        return idToMod.get(id);
    }

    public static Set<String> recognizedMods(String gunId) {
        ensureInit();
        Set<String> set = RECOGNIZED_MODS.get(gunId);
        return set == null ? Set.of() : Set.copyOf(set);
    }

    public static ItemStack[] getUpgradeItems(ItemStack stack, int cfg) {
        ensureInit();
        if (stack == null || !stack.hasTag()) return new ItemStack[0];
        int[] modIds = stack.getTag().getIntArray(KEY_MOD_LIST + cfg);
        if (modIds.length == 0) return new ItemStack[0];
        ItemStack[] mods = new ItemStack[modIds.length];
        for (int i = 0; i < mods.length; i++) {
            IWeaponMod mod = idToMod.get(modIds[i]);
            if (mod != null) {
                String itemId = modToStack.get(mod);
                Item item = itemId == null ? null : WeaponModRegistration.item(itemId);
                if (item != null) mods[i] = new ItemStack(item);
            }
        }
        return mods;
    }

    public static boolean hasUpgrade(ItemStack stack, int cfg, int id) {
        ensureInit();
        if (stack == null || !stack.hasTag()) return false;
        int[] modIds = stack.getTag().getIntArray(KEY_MOD_LIST + cfg);
        for (int modId : modIds) {
            if (modId == id) return true;
        }
        return false;
    }

    public static void changedMagState() {
        changedMagState = true;
    }

    /** Saves the state on receiver 0 so that if the mag changes through upgrading, the state may be restored if compatible. */
    private static void saveMagState(ItemStack stack, int cfg) {
        if (stack == null || !(stack.getItem() instanceof ItemGunBase gun)) return;
        Receiver[] receivers = gun.getConfig(stack, cfg).getReceivers(stack);
        if (receivers.length == 0) return;
        IMagazine mag = receivers[0].getMagazine(stack);
        if (mag == null) return;
        prevMagType = magTypeOf(mag, stack);
        prevMagCount = mag.getAmount(stack, null);
    }

    /** Original MagazineLiquidEngine returns its first accepted fluid type, the electric engine null. */
    private static Object magTypeOf(IMagazine mag, ItemStack stack) {
        if (mag instanceof MagazineLiquidEngine liquid) {
            return liquid.acceptedTypes.isEmpty() ? null : liquid.acceptedTypes.get(0);
        }
        if (mag instanceof MagazineElectricEngine) return null;
        return mag.getType(stack, null);
    }

    private static void restoreMagState(ItemStack stack, int cfg) {
        if (!changedMagState) return;
        changedMagState = false;
        if (stack == null || !(stack.getItem() instanceof ItemGunBase gun)) return;
        Receiver[] receivers = gun.getConfig(stack, cfg).getReceivers(stack);
        if (receivers.length == 0) return;
        IMagazine mag = receivers[0].getMagazine(stack);
        if (mag == null) return;
        if (Objects.equals(magTypeOf(mag, stack), prevMagType)) {
            mag.setAmount(stack, Mth.clamp(prevMagCount, 0, mag.getCapacity(stack)));
        } else {
            mag.setAmount(stack, 0);
        }
    }

    /**
     * Saves the mag state on receiver 0, uninstalls all existing mods to avoid double install calls,
     * then installs the mods sorted by priority. If a mag state change was reported, the amount is
     * restored when the magazine type is unchanged, otherwise the magazine is cleared.
     */
    public static void install(ItemStack stack, int cfg, ItemStack... mods) {
        ensureInit();
        if (stack == null || !(stack.getItem() instanceof ItemGunBase)) return;
        saveMagState(stack, cfg);
        uninstall(stack, cfg);

        List<IWeaponMod> toInstall = new ArrayList<>();
        if (mods != null) {
            for (ItemStack mod : mods) {
                if (mod == null || mod.isEmpty()) continue;
                WeaponModDefinition def = definitionFor(mod);
                if (def == null) continue;
                IWeaponMod forGun = gunIdOf(stack) == null ? null : def.modByGun.get(gunIdOf(stack));
                if (forGun == null) forGun = def.modByGun.get(null);
                if (forGun != null) toInstall.add(forGun);
            }
        }
        if (toInstall.isEmpty()) return;
        toInstall.sort(modSorter);
        CompoundTag tag = stack.getOrCreateTag();
        int[] modIds = new int[toInstall.size()];
        for (int i = 0; i < modIds.length; i++) {
            IWeaponMod mod = toInstall.get(i);
            Integer id = MOD_TO_ID.get(mod);
            modIds[i] = id == null ? 0 : id;
            onInstallStack(stack, modStackFor(mod), cfg);
        }
        tag.putIntArray(KEY_MOD_LIST + cfg, modIds);
        restoreMagState(stack, cfg);
    }

    /** Wipes all mods from the gun. */
    public static void uninstall(ItemStack stack, int cfg) {
        ensureInit();
        if (stack != null && stack.hasTag()) {
            for (ItemStack mod : getUpgradeItems(stack, cfg)) {
                if (mod != null && !mod.isEmpty()) onUninstallStack(stack, mod, cfg);
            }
            stack.getTag().remove(KEY_MOD_LIST + cfg);
        }
    }

    public static void onInstallStack(ItemStack gun, ItemStack mod, int cfg) {
        IWeaponMod newMod = modFromStack(gun, mod, cfg);
        if (newMod == null) return;
        newMod.onInstall(gun, mod, cfg);
    }

    public static void onUninstallStack(ItemStack gun, ItemStack mod, int cfg) {
        IWeaponMod newMod = modFromStack(gun, mod, cfg);
        if (newMod == null) return;
        newMod.onUninstall(gun, mod, cfg);
    }

    public static IWeaponMod modFromStack(ItemStack gun, ItemStack mod, int cfg) {
        ensureInit();
        if (gun == null || gun.isEmpty() || mod == null || mod.isEmpty()) return null;
        WeaponModDefinition def = definitionFor(mod);
        if (def == null) return null;
        IWeaponMod newMod = gunIdOf(gun) == null ? null : def.modByGun.get(gunIdOf(gun));
        if (newMod == null) newMod = def.modByGun.get(null);
        return newMod;
    }

    public static boolean isApplicable(ItemStack gun, ItemStack mod, int cfg, boolean checkMutex) {
        ensureInit();
        if (gun == null || gun.isEmpty() || mod == null || mod.isEmpty()) return false;
        IWeaponMod newMod = modFromStack(gun, mod, cfg);
        if (newMod == null) return false;
        if (checkMutex && gun.hasTag()) {
            for (int i : gun.getTag().getIntArray(KEY_MOD_LIST + cfg)) {
                IWeaponMod iMod = idToMod.get(i);
                if (iMod != null) {
                    for (String mutex0 : newMod.getSlots()) {
                        for (String mutex1 : iMod.getSlots()) {
                            if (mutex0.equals(mutex1)) return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    /** Scrapes all installed upgrades and evaluates the given value through them in order. */
    @SuppressWarnings("unchecked")
    public static <T> T eval(T base, ItemStack stack, String key, Object parent, int cfg) {
        if (stack == null || !stack.hasTag()) return base;
        int[] modIds = stack.getTag().getIntArray(KEY_MOD_LIST + cfg);
        if (modIds.length == 0) return base;
        ensureInit();
        for (int i : modIds) {
            IWeaponMod mod = idToMod.get(i);
            if (mod != null) base = (T) mod.eval(base, stack, key, parent);
        }
        return base;
    }

    private static String gunIdOf(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key == null || !HbmPort.MOD_ID.equals(key.getNamespace()) ? null : key.getPath();
    }

    /** True when the stack is the given HBM item id (used by mods that special-case one gun). */
    public static boolean isItem(ItemStack stack, String id) {
        return stack != null && !stack.isEmpty() && id.equals(gunIdOf(stack));
    }

    private static WeaponModDefinition definitionFor(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace())) return null;
        return STACK_TO_MOD.get(key.getPath());
    }

    private static ItemStack modStackFor(IWeaponMod mod) {
        String itemId = modToStack.get(mod);
        Item item = itemId == null ? null : WeaponModRegistration.item(itemId);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    public static class WeaponModDefinition {
        /** Holds the weapon mod handlers for each given gun id. Key null refers to mods that apply to all other guns. */
        public final Map<String, IWeaponMod> modByGun = new HashMap<>();
        public final String itemId;

        public WeaponModDefinition(String itemId) {
            this.itemId = itemId;
            STACK_TO_MOD.put(itemId, this);
        }

        public WeaponModDefinition(EnumModTest num) { this(num.id()); }
        public WeaponModDefinition(EnumModGeneric num) { this(num.id()); }
        public WeaponModDefinition(EnumModSpecial num) { this(num.id()); }
        public WeaponModDefinition(EnumModCaliber num) { this(num.id()); }

        public WeaponModDefinition addMod(String gunId, IWeaponMod mod) {
            modByGun.put(gunId, mod);
            modToStack.put(mod, itemId);
            if (gunId != null) {
                RECOGNIZED_MODS.computeIfAbsent(gunId, key -> new LinkedHashSet<>()).add(itemId);
            }
            return this;
        }

        public WeaponModDefinition addMod(String[] gunIds, IWeaponMod mod) {
            for (String id : gunIds) addMod(id, mod);
            return this;
        }

        public WeaponModDefinition addDefault(IWeaponMod mod) {
            return addMod((String) null, mod);
        }
    }
}
