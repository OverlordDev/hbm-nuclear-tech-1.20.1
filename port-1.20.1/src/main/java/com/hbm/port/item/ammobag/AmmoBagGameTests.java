package com.hbm.port.item.ammobag;

import com.hbm.port.HbmPort;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.MagazineBelt;
import com.hbm.port.weapon.MagazineStandard;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Ammo bags feed guns, the casing bag collects casings. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AmmoBagGameTests {
    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    private static BulletConfig config(Item ammo) {
        for (BulletConfig config : BulletConfig.CONFIGS) if (config.getAmmoItem() == ammo) return config;
        return null;
    }

    private static ItemStack bagWith(boolean infinite, ItemStack... contents) {
        ItemStack bag = new ItemStack(infinite ? AmmoBagRegistration.AMMO_BAG_INFINITE.get() : AmmoBagRegistration.AMMO_BAG.get());
        BagInventory inv = AmmoBags.ammo(bag);
        for (int i = 0; i < contents.length; i++) inv.setItem(i, contents[i]);
        return bag;
    }

    private static Inventory emptyInventory(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        player.getInventory().clearContent();
        return player.getInventory();
    }

    @GameTest(template = "empty")
    public static void bagsRecipesAndSlotRules(GameTestHelper h) {
        for (String id : new String[]{"ammo_bag", "ammo_bag_rubber", "casing_bag", "casing_bag_rubber"}) {
            if (h.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id)).isEmpty()) { h.fail("Missing recipe " + id); return; }
        }
        Item ammo = item("ammo_r556_sp");
        ItemStack tagged = new ItemStack(ammo);
        tagged.setTag(new CompoundTag());
        tagged.getTag().putInt("x", 1);
        if (!AmmoBagItem.accepts(new ItemStack(ammo)) || AmmoBagItem.accepts(tagged) || AmmoBagItem.accepts(new ItemStack(Items.STONE))
                || AmmoBagItem.accepts(new ItemStack(item("ammo_shell")))) {
            h.fail("Ammo bags take plain rounds only"); return;
        }
        ItemStack bag = bagWith(false);
        if (AmmoBagItem.fill(bag) != 0F || bag.getItem().getBarWidth(bag) != 0) { h.fail("An empty bag shows an empty bar"); return; }
        AmmoBags.ammo(bag).setItem(0, new ItemStack(ammo, 64));
        float expected = 64F / (64 * 8);
        if (Math.abs(AmmoBagItem.fill(bag) - expected) > 1e-6F) { h.fail("Fill fraction " + AmmoBagItem.fill(bag)); return; }
        ItemStack infiniteBag = new ItemStack(AmmoBagRegistration.AMMO_BAG_INFINITE.get());
        if (infiniteBag.getItem().isBarVisible(infiniteBag)) { h.fail("The infinite bag has no bar"); return; }
        // The contents survive a save and load of the stack.
        ItemStack copy = ItemStack.of(bag.save(new CompoundTag()));
        if (AmmoBags.ammo(copy).getItem(0).getCount() != 64) { h.fail("Bag contents persist"); return; }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void beltDrawsFromBagsAndInfiniteNeverRunsOut(GameTestHelper h) {
        Item ammo = item("ammo_r556_sp");
        BulletConfig config = config(ammo);
        if (config == null) { h.fail("No config for the 5.56 soft point round"); return; }
        MagazineBelt belt = new MagazineBelt().addConfigs(config);
        ItemStack gun = new ItemStack(Items.STICK);
        Inventory inv = emptyInventory(h);
        inv.setItem(0, bagWith(false, new ItemStack(ammo, 30)));
        inv.setItem(1, new ItemStack(ammo, 10));
        if (belt.getAmount(gun, inv) != 40) { h.fail("Belt counts bag plus loose rounds: " + belt.getAmount(gun, inv)); return; }
        belt.useUpAmmo(gun, inv, 25);
        if (belt.getAmount(gun, inv) != 15 || AmmoBags.ammo(inv.getItem(0)).getItem(0).getCount() != 5 || inv.getItem(1).getCount() != 10) {
            h.fail("Bag rounds go first, in slot order: " + belt.getAmount(gun, inv)); return;
        }
        Inventory inf = emptyInventory(h);
        inf.setItem(0, bagWith(true, new ItemStack(ammo, 1)));
        if (belt.getAmount(gun, inf) != 9_999) { h.fail("Infinite bag reports 9999"); return; }
        belt.useUpAmmo(gun, inf, 500);
        if (AmmoBags.ammo(inf.getItem(0)).getItem(0).getCount() != 1) { h.fail("Infinite bag keeps its rounds"); return; }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void magazineReloadsFromBags(GameTestHelper h) {
        Item ammo = item("ammo_r556_sp");
        BulletConfig config = config(ammo);
        MagazineStandard mag = MagazineStandard.full(0, 30).addConfigs(config);
        ItemStack gun = new ItemStack(Items.STICK);
        Inventory inv = emptyInventory(h);
        if (mag.canReload(gun, inv)) { h.fail("No ammo, no reload"); return; }
        inv.setItem(3, bagWith(false, new ItemStack(ammo, 20)));
        if (!mag.canReload(gun, inv)) { h.fail("A bag with rounds allows reloading"); return; }
        mag.reloadAction(gun, inv);
        if (mag.getAmount(gun, inv) != 20 || !AmmoBags.ammo(inv.getItem(3)).isEmpty()) { h.fail("Reload empties the bag into the gun: " + mag.getAmount(gun, inv)); return; }
        Inventory inf = emptyInventory(h);
        inf.setItem(0, bagWith(true, new ItemStack(ammo, 1)));
        MagazineStandard other = MagazineStandard.full(0, 30).addConfigs(config);
        ItemStack gun2 = new ItemStack(Items.STICK);
        other.reloadAction(gun2, inf);
        if (other.getAmount(gun2, inf) != 30 || AmmoBags.ammo(inf.getItem(0)).getItem(0).getCount() != 1) { h.fail("Infinite bag fills the gun for free"); return; }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void casingBagCollectsHalfTheCasings(GameTestHelper h) {
        Item ammo = item("ammo_r556_sp");
        BulletConfig config = config(ammo);
        MagazineStandard mag = MagazineStandard.full(0, 30).addConfigs(config);
        ItemStack gun = new ItemStack(Items.STICK);
        mag.setAmount(gun, 30);
        Inventory inv = emptyInventory(h);
        ItemStack bag = new ItemStack(AmmoBagRegistration.CASING_BAG.get());
        inv.setItem(0, bag);
        // ammo_r556_sp leaves 1 small casing per 8 rounds, the bag keeps half of them.
        mag.useUpAmmo(gun, inv, 8);
        if (!bag.hasTag() || new BagInventory(bag, AmmoBags.CASING_SIZE, s -> false).isEmpty() == false) { h.fail("Half a casing is not a casing yet"); return; }
        mag.useUpAmmo(gun, inv, 8);
        BagInventory contents = new BagInventory(bag, AmmoBags.CASING_SIZE, s -> false);
        if (contents.getItem(0).getCount() != 1 || contents.getItem(0).getItem() != item("casing_small")) {
            h.fail("Sixteen rounds leave one small casing in the bag: " + contents.getItem(0)); return;
        }
        for (var entry : CasingMap.all().entrySet()) {
            if (item(entry.getKey()) == null || item(entry.getKey()) == Items.AIR || item(entry.getValue().itemId()) == null
                    || item(entry.getValue().itemId()) == Items.AIR) {
                h.fail("Casing map row " + entry.getKey() + " has a missing item"); return;
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bagMenuKeepsAmmoInAndCasingsTakeOnly(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        player.getInventory().clearContent();
        ItemStack bag = bagWith(false);
        player.getInventory().setItem(0, bag);
        player.getInventory().setItem(10, new ItemStack(item("ammo_r556_sp"), 40));
        player.getInventory().setItem(11, new ItemStack(Items.STONE, 5));
        BagMenu menu = new BagMenu(AmmoBagRegistration.AMMO_MENU.get(), 1, player.getInventory(), AmmoBags.ammo(bag), true);
        if (menu.slots.size() != 8 + 36 || menu.imageHeight() != 168) { h.fail("Ammo bag menu has 8 + 36 slots"); return; }
        if (!menu.slots.get(0).mayPlace(new ItemStack(item("ammo_r556_sp"))) || menu.slots.get(0).mayPlace(new ItemStack(Items.STONE))) {
            h.fail("Ammo bag slots only take rounds"); return;
        }
        // Slot 8 + 9 is main inventory slot 9 + 1 = 10 (the menu lists the 27 storage slots before the hotbar).
        menu.quickMoveStack(player, 8 + 1);
        if (AmmoBags.ammo(bag).getItem(0).getCount() != 40) { h.fail("Shift click moves the rounds into the bag"); return; }
        menu.quickMoveStack(player, 8 + 2);
        if (player.getInventory().getItem(11).getCount() != 5) { h.fail("Stone does not go into the bag"); return; }
        ItemStack casingBag = new ItemStack(AmmoBagRegistration.CASING_BAG.get());
        BagMenu casing = new BagMenu(AmmoBagRegistration.CASING_MENU.get(), 2, player.getInventory(),
                new BagInventory(casingBag, AmmoBags.CASING_SIZE, s -> false), false);
        if (casing.slots.size() != 15 + 36 || casing.imageHeight() != 186 || casing.slots.get(0).mayPlace(new ItemStack(item("casing_small")))) {
            h.fail("Casing bag menu is take-only with 15 slots"); return;
        }
        h.succeed();
    }
}
