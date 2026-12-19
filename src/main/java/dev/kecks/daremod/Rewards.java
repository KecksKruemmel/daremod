package dev.kecks.daremod;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** What you get for finishing a dare. */
public final class Rewards {
    private Rewards() {}

    private static List<ItemStack> pool(int difficulty) {
        List<ItemStack> l = new ArrayList<>();
        switch (difficulty) {
            case 1 -> {
                l.add(new ItemStack(Items.COOKIE, 10));
                l.add(new ItemStack(Items.BREAD, 5));
                l.add(new ItemStack(Items.COOKED_BEEF, 6));
                l.add(new ItemStack(Items.IRON_INGOT, 3));
                l.add(new ItemStack(Items.GOLDEN_CARROT, 3));
                l.add(new ItemStack(Items.ARROW, 16));
            }
            case 2 -> {
                l.add(new ItemStack(Items.GOLD_INGOT, 4));
                l.add(new ItemStack(Items.GOLDEN_CARROT, 6));
                l.add(new ItemStack(Items.DIAMOND, 1));
                l.add(new ItemStack(Items.EMERALD, 3));
                l.add(new ItemStack(Items.ENDER_PEARL, 2));
                l.add(new ItemStack(Items.COOKED_BEEF, 12));
                l.add(new ItemStack(Items.IRON_INGOT, 8));
            }
            default -> {
                l.add(new ItemStack(Items.DIAMOND, 2));
                l.add(new ItemStack(Items.GOLDEN_APPLE, 1));
                l.add(new ItemStack(Items.ENDER_PEARL, 4));
                l.add(new ItemStack(Items.EMERALD, 6));
                l.add(new ItemStack(Items.GOLD_INGOT, 8));
                l.add(new ItemStack(Items.NETHERITE_SCRAP, 1));
            }
        }
        return l;
    }

    public static void give(ServerPlayer p, PlayerState st, int difficulty, boolean raceWinner) {
        RandomSource r = p.getRandom();
        List<ItemStack> pool = pool(difficulty);
        Collections.shuffle(pool);
        List<ItemStack> loot = new ArrayList<>(pool.subList(0, Math.min(difficulty, pool.size())));

        if (st.streak >= 3) loot.add(new ItemStack(Items.DIAMOND, 1));
        if (st.streak > 0 && st.streak % 5 == 0) loot.add(new ItemStack(Items.TOTEM_OF_UNDYING, 1));
        if (raceWinner) loot.add(new ItemStack(Items.EMERALD, 3));

        MutableComponent line = Msg.text("Reward: ", ChatFormatting.GREEN);
        boolean first = true;
        for (ItemStack s : loot) {
            if (!first) line.append(Msg.text(", ", ChatFormatting.GRAY));
            first = false;
            line.append(Msg.text(s.getCount() + "x ", ChatFormatting.YELLOW)).append(s.getHoverName());
            ItemStack give = s.copy();
            p.getInventory().add(give);
            if (!give.isEmpty()) p.drop(give, false, false);
        }
        p.giveExperienceLevels(difficulty + (raceWinner ? 1 : 0));
        Msg.chat(p, Msg.prefix().append(line));

        if (difficulty >= 2 && !st.immunity && r.nextInt(100) < 12) {
            st.immunity = true;
            Msg.chat(p, Msg.prefix().append(Msg.text(
                    "You found a GET OUT OF SHAME FREE card! Your next failed dare has no punishment.",
                    ChatFormatting.AQUA, ChatFormatting.BOLD)));
        }
    }
}
