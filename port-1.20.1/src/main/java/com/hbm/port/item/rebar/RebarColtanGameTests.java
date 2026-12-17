package com.hbm.port.item.rebar;

import com.hbm.port.HbmPort;
import com.hbm.port.block.barbwire.BarbwireRegistration;
import com.hbm.port.block.barbwire.RebarEntity;
import com.hbm.port.item.ammobag.BagInventory;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.material.armor.powered.HevBatteryItem;
import com.hbm.port.material.coltan.ColtanCompassItem;
import com.hbm.port.material.coltan.ColtanDeposit;
import com.hbm.port.material.coltan.ColtanRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Fusion core, coltan compass and deposit, rebar placer. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RebarColtanGameTests {
    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    @GameTest(template = "empty")
    public static void fusionCoreAndRecipes(GameTestHelper h) {
        Item core = item("fusion_core");
        if (!(core instanceof HevBatteryItem battery) || battery.charge() != 2_500_000L || new ItemStack(core).getMaxStackSize() != 1) {
            h.fail("fusion_core is the 2.5M HE single charger"); return;
        }
        for (String id : new String[]{"rebar_placer", "coltan_tool"}) {
            if (h.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id)).isEmpty()) { h.fail("Missing recipe " + id); return; }
        }
        boolean wood = false;
        for (var recipe : AnvilRecipes.construction()) {
            if (recipe.input.size() == 1 && recipe.input.get(0).displayStack().getItem() == item("deco_toaster_wood")
                    && recipe.output.stream().filter(o -> o.stack.getItem() == core).count() == 2) wood = true;
        }
        if (!wood) { h.fail("The wooden toaster recycles into two fusion cores at 50%"); return; }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void coltanCompassStoresTheDepositCentre(GameTestHelper h) {
        ItemStack compass = new ItemStack(ColtanRegistration.COLTAN_TOOL.get());
        Player player = h.makeMockPlayer();
        compass.getItem().inventoryTick(compass, h.getLevel(), player, 0, true);
        int[] centre = ColtanDeposit.center(h.getLevel().getSeed());
        if (compass.getTag() == null || compass.getTag().getInt(ColtanCompassItem.KEY_X) != centre[0]
                || compass.getTag().getInt(ColtanCompassItem.KEY_Z) != centre[1]) {
            h.fail("The compass stores the seed derived centre"); return;
        }
        int[] again = ColtanDeposit.center(h.getLevel().getSeed());
        int[] other = ColtanDeposit.center(h.getLevel().getSeed() + 1);
        if (again[0] != centre[0] || again[1] != centre[1] || (other[0] == centre[0] && other[1] == centre[1])) {
            h.fail("The centre is a pure function of the seed"); return;
        }
        if (compass.getMaxStackSize() != 1) { h.fail("One compass per stack"); return; }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void coltanDepositThinsOutAndIsRegistered(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        var placed = access.registryOrThrow(Registries.PLACED_FEATURE).get(new ResourceLocation(HbmPort.MOD_ID, "coltan_deposit"));
        var plains = access.registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        if (placed == null || plains.getGenerationSettings().features().stream().flatMap(set -> set.stream()).noneMatch(f -> f.value() == placed)) {
            h.fail("The deposit feature is generated in the overworld"); return;
        }
        BlockPos base = h.absolutePos(BlockPos.ZERO);
        int chunkX = base.getX() & ~15;
        int chunkZ = base.getZ() & ~15;
        Block ore = ColtanRegistration.block("ore_coltan");
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 15; y < 40; y++) {
            h.getLevel().setBlock(new BlockPos(chunkX + x, y, chunkZ + z), Blocks.STONE.defaultBlockState(), 2);
        }
        boolean far = ColtanDeposit.generate(h.getLevel(), RandomSource.create(5), chunkX, chunkZ, chunkX + 5000, chunkZ);
        boolean near = ColtanDeposit.generate(h.getLevel(), RandomSource.create(5), chunkX, chunkZ, chunkX + 8, chunkZ + 8);
        int count = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 15; y < 40; y++) {
            BlockPos pos = new BlockPos(chunkX + x, y, chunkZ + z);
            if (h.getLevel().getBlockState(pos).is(ore)) count++;
            h.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        if (far) { h.fail("Nothing generates far from the centre"); return; }
        if (!near || count < 8) { h.fail("A chunk at the centre gets ten veins: " + count); return; }
        h.succeed();
    }

    private static UseOnContext click(GameTestHelper h, Player player, ItemStack stack, BlockPos rel) {
        BlockPos pos = h.absolutePos(rel);
        return new UseOnContext(h.getLevel(), player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    @GameTest(template = "empty")
    public static void rebarPlacerFillsTheBoxAndNamesTheConcrete(GameTestHelper h) {
        Player player = h.makeMockSurvivalPlayer();
        player.getInventory().clearContent();
        Item rebar = BarbwireRegistration.REBAR.get().asItem();
        player.getInventory().setItem(5, new ItemStack(rebar, 20));
        ItemStack placer = new ItemStack(RebarPlacerRegistration.REBAR_PLACER.get());
        player.getInventory().setItem(0, placer);
        h.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        h.setBlock(new BlockPos(3, 1, 2), Blocks.STONE);
        BagInventory slot = RebarPlacerItem.slot(placer);
        slot.setItem(0, new ItemStack(item("concrete_smooth")));
        placer.getItem().useOn(click(h, player, placer, new BlockPos(1, 1, 1)));
        if (!placer.getTag().contains(RebarPlacerItem.POS_KEY)) { h.fail("First click marks the corner"); return; }
        placer.getItem().useOn(click(h, player, placer, new BlockPos(3, 1, 2)));
        int blocks = 0;
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 2; z++) {
            BlockPos pos = h.absolutePos(new BlockPos(x, 2, z));
            if (h.getLevel().getBlockState(pos).is(BarbwireRegistration.REBAR.get())) {
                blocks++;
                if (!(h.getLevel().getBlockEntity(pos) instanceof RebarEntity entity)
                        || !entity.saveWithoutMetadata().getString("block").equals("hbm:concrete_smooth")) {
                    h.fail("Each rebar remembers the concrete: " + pos); return;
                }
            }
        }
        int left = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.getItem() == rebar) left += stack.getCount();
        if (blocks != 6 || left != 14 || placer.getTag().contains(RebarPlacerItem.POS_KEY)) {
            h.fail("Six rebar for a 3 x 2 box, 14 left, marker cleared: " + blocks + " / " + left); return;
        }
        // The marker is forgotten when the placer is not in hand, or the slot gets emptied.
        placer.getTag().putIntArray(RebarPlacerItem.POS_KEY, new int[]{0, 0, 0});
        placer.getItem().inventoryTick(placer, h.getLevel(), player, 3, false);
        if (placer.getTag().contains(RebarPlacerItem.POS_KEY)) { h.fail("Marker dropped when not held"); return; }
        if (RebarPlacerItem.isValidConcrete(new ItemStack(Items.STONE)) || !RebarPlacerItem.isValidConcrete(new ItemStack(item("concrete_colored_red")))
                || RebarPlacerItem.isValidConcrete(new ItemStack(item("brick_concrete")))) {
            h.fail("Only the concrete family is valid"); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void rebarPlacerMenuCopiesTheCursorStack(GameTestHelper h) {
        Player player = h.makeMockSurvivalPlayer();
        player.getInventory().clearContent();
        ItemStack placer = new ItemStack(RebarPlacerRegistration.REBAR_PLACER.get());
        player.getInventory().setItem(0, placer);
        RebarPlacerMenu menu = new RebarPlacerMenu(RebarPlacerRegistration.MENU.get(), 1, player.getInventory(), RebarPlacerItem.slot(placer));
        if (menu.slots.size() != 1 + 36 || menu.slots.get(0).mayPickup(player)) { h.fail("One non-pickable slot over the inventory"); return; }
        menu.setCarried(new ItemStack(item("concrete_pillar"), 32));
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        if (menu.slots.get(0).getItem().getItem() != item("concrete_pillar") || menu.slots.get(0).getItem().getCount() != 1
                || menu.getCarried().getCount() != 32) {
            h.fail("The slot shows one of the cursor stack and leaves the cursor alone"); return;
        }
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        if (!menu.slots.get(0).getItem().isEmpty()) { h.fail("An empty cursor clears the slot"); return; }
        h.succeed();
    }
}
