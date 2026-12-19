package dev.kecks.daremod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** The funny (and nasty) punishments. */
public final class Penalties {
    private Penalties() {}

    public static final List<Penalty> ALL = new ArrayList<>();

    private static final Identifier SCALE_ID = Identifier.fromNamespaceAndPath("daremod", "penalty_scale");

    private static final SoundEvent[] SPOOKY = {
            SoundEvents.ENDERMAN_STARE, SoundEvents.GHAST_SCREAM, SoundEvents.ELDER_GUARDIAN_CURSE,
            SoundEvents.WARDEN_NEARBY_CLOSE, SoundEvents.VILLAGER_NO, SoundEvents.ZOMBIE_AMBIENT,
            SoundEvents.CAT_AMBIENT, SoundEvents.GOAT_SCREAMING_AMBIENT, SoundEvents.COW_AMBIENT,
            SoundEvents.CREEPER_PRIMED
    };

    private static final String[] APOLOGIES = {
            "I am sorry everyone. I am bad at video games.",
            "I would like to thank the chickens for believing in me.",
            "Please do not laugh. Okay, you can laugh.",
            "I promise to touch grass after this.",
            "My mouse was too powerful, that is why I failed.",
            "It was lag. It was not lag. I am just bad.",
            "I will now go and think about what I did."
    };

    // ------------------------------------------------------------------ helpers

    static Entity spawn(ServerLevel level, EntityType<?> type, double x, double y, double z) {
        Entity e = type.create(level, EntitySpawnReason.COMMAND);
        if (e == null) return null;
        e.snapTo(x, y, z, level.getRandom().nextFloat() * 360f, 0f);
        level.addFreshEntity(e);
        return e;
    }

    static void effect(ServerPlayer p, Holder<MobEffect> eff, int seconds, int amplifier) {
        p.addEffect(new MobEffectInstance(eff, seconds * 20, amplifier));
    }

    static ServerPlayer find(MinecraftServer server, UUID id) {
        return server.getPlayerList().getPlayer(id);
    }

    static void scale(Penalty.Ctx c, double factor, int ticks) {
        AttributeInstance a = c.p().getAttribute(Attributes.SCALE);
        if (a == null) return;
        a.removeModifier(SCALE_ID);
        a.addTransientModifier(new AttributeModifier(SCALE_ID, factor - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        MinecraftServer server = c.server();
        UUID id = c.p().getUUID();
        DareManager.timed(c.st(), ticks, () -> {
            ServerPlayer q = find(server, id);
            if (q == null) return;
            AttributeInstance b = q.getAttribute(Attributes.SCALE);
            if (b != null) b.removeModifier(SCALE_ID);
        });
    }

    static void reg(String id, String name, String desc, int minStreak, Predicate<ServerPlayer> can, Consumer<Penalty.Ctx> run) {
        ALL.add(new Penalty(id, name, desc, minStreak, can, run));
    }

    public static List<String> ids() {
        List<String> out = new ArrayList<>();
        for (Penalty p : ALL) out.add(p.id());
        return out;
    }

    public static Penalty byId(String id) {
        for (Penalty p : ALL) if (p.id().equalsIgnoreCase(id)) return p;
        return null;
    }

    public static List<Penalty> pick(ServerPlayer p, PlayerState st, int count) {
        List<Penalty> pool = new ArrayList<>();
        for (Penalty pen : ALL) {
            if (pen.minStreak() > st.failStreak) continue;
            if (pen.can() != null && !pen.can().test(p)) continue;
            pool.add(pen);
        }
        Collections.shuffle(pool);
        return new ArrayList<>(pool.subList(0, Math.min(count, pool.size())));
    }

    // ------------------------------------------------------------------ the list

    static {
        reg("tiny", "Tiny Human",
                "You are the size of a potato for 60 seconds. Everything is huge. Especially your mistakes.",
                1, null, c -> scale(c, 0.25, 60 * 20));

        reg("giant", "Giant Mode",
                "You are 4 times bigger for 40 seconds. Doorways hate you.",
                2, null, c -> scale(c, 4.0, 40 * 20));

        reg("chickens", "Chicken Rain",
                "It is raining chickens. Nobody asked for this.",
                1, null, c -> {
                    ServerPlayer p = c.p();
                    ServerLevel lv = c.level();
                    RandomSource r = c.rnd();
                    List<Entity> spawned = new ArrayList<>();
                    for (int i = 0; i < 25; i++) {
                        double x = p.getX() + (r.nextDouble() - 0.5) * 8.0;
                        double z = p.getZ() + (r.nextDouble() - 0.5) * 8.0;
                        double y = p.getY() + 8 + r.nextInt(8);
                        Entity e = spawn(lv, EntityType.CHICKEN, x, y, z);
                        if (e != null) spawned.add(e);
                    }
                    Msg.sound(p, SoundEvents.CHICKEN_AMBIENT, 2.0f, 1.0f);
                    DareManager.timed(c.st(), 45 * 20, () -> spawned.forEach(Entity::discard));
                });

        reg("pigtaxi", "Pig Taxi",
                "A pig picked you up. You have no control. Enjoy the ride for 30 seconds.",
                1, null, c -> {
                    ServerPlayer p = c.p();
                    Entity e = spawn(c.level(), EntityType.PIG, p.getX(), p.getY(), p.getZ());
                    if (!(e instanceof Pig pig)) return;
                    pig.setCustomName(Component.literal("Dare Taxi").withStyle(ChatFormatting.LIGHT_PURPLE));
                    pig.setCustomNameVisible(true);
                    p.startRiding(pig, true, true);
                    MinecraftServer server = c.server();
                    UUID id = p.getUUID();
                    DareManager.timed(c.st(), 30 * 20, () -> {
                        ServerPlayer q = find(server, id);
                        if (q != null && q.getVehicle() == pig) q.stopRiding();
                        pig.discard();
                    });
                });

        reg("butterfingers", "Butterfingers",
                "You dropped your entire hotbar. Better pick it up before somebody else does.",
                2, null, c -> {
                    ServerPlayer p = c.p();
                    Inventory inv = p.getInventory();
                    for (int i = 0; i < 9; i++) {
                        ItemStack s = inv.getItem(i);
                        if (s.isEmpty()) continue;
                        inv.setItem(i, ItemStack.EMPTY);
                        p.drop(s, true, false);
                    }
                });

        reg("shuffle", "Inventory Roulette",
                "Your inventory was shuffled. Good luck finding your sword.",
                1, null, c -> {
                    Inventory inv = c.p().getInventory();
                    List<ItemStack> list = new ArrayList<>();
                    for (int i = 0; i < 36; i++) list.add(inv.getItem(i).copy());
                    Collections.shuffle(list);
                    for (int i = 0; i < 36; i++) inv.setItem(i, list.get(i));
                });

        reg("noodle", "Noodle Arms",
                "Your arms turned into wet noodles for 60 seconds. You cannot hit or dig properly.",
                1, null, c -> {
                    effect(c.p(), MobEffects.WEAKNESS, 60, 2);
                    effect(c.p(), MobEffects.MINING_FATIGUE, 60, 2);
                });

        reg("sonic", "Gotta Go Fast",
                "You are way too fast for 25 seconds. Try to steer. Go on.",
                1, null, c -> effect(c.p(), MobEffects.SPEED, 25, 7));

        reg("moonboots", "Moon Boots",
                "Your legs have opinions. Huge jumps for 30 seconds, slow falling included.",
                1, null, c -> {
                    effect(c.p(), MobEffects.JUMP_BOOST, 30, 8);
                    effect(c.p(), MobEffects.SLOW_FALLING, 40, 0);
                });

        reg("disco", "Disco Fever",
                "You are dizzy and glowing. The whole server can see you. Party time.",
                1, null, c -> {
                    effect(c.p(), MobEffects.NAUSEA, 15, 0);
                    effect(c.p(), MobEffects.GLOWING, 60, 0);
                });

        reg("hunger", "Bottomless Stomach",
                "Your stomach is filing a complaint. Hunger drains super fast for 25 seconds.",
                1, null, c -> effect(c.p(), MobEffects.HUNGER, 25, 20));

        reg("lights", "Lights Out",
                "Somebody turned off the lights. Darkness for 25 seconds, blindness for 5.",
                1, null, c -> {
                    effect(c.p(), MobEffects.DARKNESS, 25, 0);
                    effect(c.p(), MobEffects.BLINDNESS, 5, 0);
                });

        reg("balloon", "Balloon Ride",
                "You float up like a balloon, then drift down slowly. Enjoy the view.",
                1, null, c -> {
                    effect(c.p(), MobEffects.LEVITATION, 3, 4);
                    // slow falling from the start, so the ride down never hurts
                    effect(c.p(), MobEffects.SLOW_FALLING, 30, 0);
                });

        reg("lag", "Lag Spike",
                "Reconnecting... you got rubberbanded back about 5 seconds and feel very slow.",
                1, null, c -> {
                    ServerPlayer p = c.p();
                    PlayerState.Snap snap = c.st().history.peekFirst();
                    if (snap != null && snap.level() == p.level()) {
                        p.teleportTo(snap.pos().x, snap.pos().y, snap.pos().z);
                    }
                    effect(p, MobEffects.SLOWNESS, 6, 4);
                    Msg.title(p, Msg.text("LAG SPIKE", ChatFormatting.RED, ChatFormatting.BOLD),
                            Msg.text("Reconnecting...", ChatFormatting.GRAY), 0, 50, 10);
                });

        reg("neighborhood", "Wrong Neighborhood",
                "You got teleported to a random spot nearby. Hope you like the view.",
                1, p -> p.level().dimension() == Level.OVERWORLD, c -> {
                    ServerPlayer p = c.p();
                    ServerLevel lv = c.level();
                    RandomSource r = c.rnd();
                    for (int tries = 0; tries < 10; tries++) {
                        double ang = r.nextDouble() * Math.PI * 2.0;
                        double dist = 25 + r.nextInt(40);
                        int x = Mth.floor(p.getX() + Math.cos(ang) * dist);
                        int z = Mth.floor(p.getZ() + Math.sin(ang) * dist);
                        int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                        if (lv.getBlockState(new BlockPos(x, y - 1, z)).is(Blocks.LAVA)) continue;
                        p.teleportTo(x + 0.5, y, z + 0.5);
                        break;
                    }
                });

        reg("creeper", "Creeper Prank",
                "SSSSSSS... Something is hissing right behind you. Probably nothing.",
                1, null, c -> {
                    MinecraftServer server = c.server();
                    UUID id = c.p().getUUID();
                    for (int i = 0; i < 3; i++) {
                        DareManager.schedule(i * 20, () -> {
                            ServerPlayer q = find(server, id);
                            if (q == null) return;
                            Msg.sound(q, SoundEvents.CREEPER_PRIMED, 2.0f, 1.0f);
                            Msg.title(q, Msg.text("SSSSSSS", ChatFormatting.GREEN, ChatFormatting.BOLD),
                                    Msg.text("behind you", ChatFormatting.DARK_GREEN), 0, 30, 5);
                        });
                    }
                    DareManager.schedule(70, () -> {
                        ServerPlayer q = find(server, id);
                        if (q != null) Msg.title(q, Msg.text("BOO!", ChatFormatting.YELLOW, ChatFormatting.BOLD),
                                Msg.text("Just kidding. No creeper.", ChatFormatting.GRAY), 0, 40, 10);
                    });
                });

        reg("haunted", "Haunted House",
                "Strange noises are all around you for 15 seconds. Do not look behind you.",
                1, null, c -> {
                    MinecraftServer server = c.server();
                    UUID id = c.p().getUUID();
                    for (int i = 0; i < 30; i++) {
                        DareManager.schedule(i * 10 + 1, () -> {
                            ServerPlayer q = find(server, id);
                            if (q == null) return;
                            RandomSource r = q.getRandom();
                            double x = q.getX() + (r.nextDouble() - 0.5) * 12.0;
                            double z = q.getZ() + (r.nextDouble() - 0.5) * 12.0;
                            q.level().playSound((Entity) null, x, q.getY(), z, SPOOKY[r.nextInt(SPOOKY.length)],
                                    net.minecraft.sounds.SoundSource.HOSTILE, 1.5f, 0.8f + r.nextFloat() * 0.4f);
                        });
                    }
                });

        reg("tax", "Level Tax",
                "The server took up to 5 of your experience levels. Taxes are theft.",
                2, null, c -> {
                    ServerPlayer p = c.p();
                    int n = Math.min(5, p.experienceLevel);
                    if (n > 0) p.giveExperienceLevels(-n);
                    else Msg.chat(p, Msg.text("You had no levels to tax. Poor AND bad.", ChatFormatting.GRAY));
                });

        reg("pumpkin", "Pumpkin of Shame",
                "You wear the Pumpkin of Shame for 90 seconds. Wear it with pride. Or not.",
                1, p -> p.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), c -> {
                    ServerPlayer p = c.p();
                    ItemStack pk = new ItemStack(Items.CARVED_PUMPKIN);
                    pk.set(DataComponents.CUSTOM_NAME, Component.literal("Pumpkin of Shame").withStyle(ChatFormatting.GOLD));
                    p.setItemSlot(EquipmentSlot.HEAD, pk);
                    MinecraftServer server = c.server();
                    UUID id = p.getUUID();
                    DareManager.timed(c.st(), 90 * 20, () -> {
                        ServerPlayer q = find(server, id);
                        if (q != null && q.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN)) {
                            q.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                        }
                    });
                });

        reg("apology", "Public Apology",
                "The server speaks for you. You are very sorry. Everybody can read it.",
                1, null, c -> {
                    MinecraftServer server = c.server();
                    UUID id = c.p().getUUID();
                    String name = c.p().getName().getString();
                    RandomSource r = c.rnd();
                    for (int i = 0; i < 3; i++) {
                        String line = APOLOGIES[r.nextInt(APOLOGIES.length)];
                        DareManager.schedule(i * 50, () -> {
                            if (find(server, id) == null) return;
                            Msg.broadcast(server, Component.literal("<" + name + "> " + line));
                        });
                    }
                });

        reg("collectors", "Debt Collectors",
                "Three angry baby zombies came to collect your dare debt. They are fast. Run.",
                3, null, c -> {
                    ServerPlayer p = c.p();
                    List<Entity> spawned = new ArrayList<>();
                    for (int i = 0; i < 3; i++) {
                        double x = p.getX() + (c.rnd().nextDouble() - 0.5) * 6.0;
                        double z = p.getZ() + (c.rnd().nextDouble() - 0.5) * 6.0;
                        Entity e = spawn(c.level(), EntityType.ZOMBIE, x, p.getY(), z);
                        if (e instanceof Zombie zom) {
                            zom.setBaby(true);
                            zom.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                            zom.setCustomName(Component.literal("Debt Collector").withStyle(ChatFormatting.RED));
                            zom.setCustomNameVisible(true);
                            zom.setPersistenceRequired();
                            zom.setTarget(p);
                            spawned.add(zom);
                        }
                    }
                    DareManager.timed(c.st(), 45 * 20, () -> spawned.forEach(Entity::discard));
                });
    }
}
