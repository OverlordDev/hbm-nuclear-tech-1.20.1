package com.hbm.port.block.machines3;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.Tags;

public record RockRecipes(String id, String input, int count, int duration, int fluid, HbmFluid result, int yield, List<Drop> drops) {
    public record Drop(String item, int weight) { }
    public static final List<RockRecipes> ALL = List.of(
            crush("cobble", "minecraft:cobblestone", 100, false, new Drop("minecraft:gravel", 95), new Drop("powder_quartz", 5)),
            crush("gravel", "minecraft:gravel", 100, false, new Drop("minecraft:sand", 75), new Drop("minecraft:flint", 20), new Drop("powder_boron", 5)),
            crush("sand", "minecraft:sand", 100, false, new Drop("dust", 90), new Drop("powder_calcium", 5), new Drop("fluorite", 5)),
            crush("netherrack", "minecraft:netherrack", 100, true, new Drop("minecraft:gravel", 50), new Drop("minecraft:soul_sand", 25),
                    new Drop("minecraft:glowstone_dust", 15), new Drop("powder_quartz", 10)),
            crush("soulsand", "minecraft:soul_sand", 100, true, new Drop("minecraft:sand", 50), new Drop("powder_fire", 25),
                    new Drop("powder_uranium", 15), new Drop("minecraft:blaze_powder", 5), new Drop("minecraft:nether_wart", 5)),
            crush("schist", "stone_gneiss", 200, false, new Drop("minecraft:gravel", 50), new Drop("minecraft:sand", 10),
                    new Drop("powder_lithium", 25), new Drop("powder_niobium", 5), new Drop("powder_uranium", 5), new Drop("powder_gold", 5)),
            crush("basalt", "basalt", 200, false, new Drop("minecraft:gravel", 50), new Drop("ash_misc", 25),
                    new Drop("powder_quartz", 15), new Drop("gravel_obsidian", 10)),
            new RockRecipes("rock.clay", "minecraft:sand", 2, 200, 2500, HbmFluids.NONE, 0, List.of(new Drop("minecraft:clay_ball", 1))),
            new RockRecipes("rock.colloid", "", 0, 100, 1000, HbmFluids.NONE, 0, List.of(new Drop("minecraft:sand", 1))));

    private static RockRecipes crush(String name, String input, int duration, boolean lava, Drop... drops) {
        return new RockRecipes("rock." + name, input, 1, duration, 250, lava ? HbmFluids.LAVA : HbmFluids.COLLOID, lava ? 100 : 250, List.of(drops));
    }

    boolean matches(ItemStack stack) {
        return switch (input) {
            case "" -> false;
            case "minecraft:cobblestone" -> stack.is(Tags.Items.COBBLESTONE);
            case "minecraft:sand" -> stack.is(ItemTags.SAND);
            default -> stack.is(Machines3Registration.item(input));
        };
    }

    ItemStack roll(RandomSource random) {
        int choice = random.nextInt(drops.stream().mapToInt(Drop::weight).sum());
        for (Drop drop : drops) if ((choice -= drop.weight) < 0) return new ItemStack(Machines3Registration.item(drop.item), count == 2 ? 4 : 1);
        return ItemStack.EMPTY;
    }

    void configure(MachineEntity m) {
        m.input.setTankType(yield > 0 ? HbmFluids.WATER : HbmFluids.COLLOID);
        m.input.changeTankSize(Math.max(m.input.getFill(), Math.max(4000, fluid * 2)));
        m.output.setTankType(result);
    }

    void tick(MachineEntity m) {
        configure(m);
        ItemStack in = m.inventory.getItem(2);
        ItemStack out = m.inventory.getItem(5);
        if (yield > 0 && !in.isEmpty() && !matches(in)) {
            for (RockRecipes next : ALL) if (next.yield > 0 && next.matches(in)) {
                m.recipe = next;
                break;
            }
        }
        if (m.power < 25 || count > 0 && (!matches(in) || in.getCount() < count) || m.input.getFill() < fluid
                || m.output.getFill() + yield > m.output.getMaxFill() || !out.isEmpty() && (drops.size() > 1
                || !out.is(Machines3Registration.item(drops.get(0).item)) || out.getCount() + (count == 2 ? 4 : 1) > out.getMaxStackSize())) {
            m.progress = 0;
            return;
        }
        m.power -= 25;
        m.progress += 1D / duration;
        if (m.progress < 1) return;
        m.progress = 0;
        in.shrink(count);
        m.input.setFill(m.input.getFill() - fluid);
        m.output.setFill(m.output.getFill() + yield);
        ItemStack product = roll(m.getLevel().random);
        if (out.isEmpty()) m.inventory.setItem(5, product);
        else out.grow(product.getCount());
    }
}
