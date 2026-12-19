package dev.kecks.daremod;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** Small helpers for chat, titles and sounds. */
public final class Msg {
    private Msg() {}

    public static MutableComponent text(String s, ChatFormatting... formats) {
        return Component.literal(s).withStyle(formats);
    }

    public static MutableComponent prefix() {
        return Component.literal("[DARE] ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    public static void title(ServerPlayer p, Component title, Component subtitle, int fadeIn, int stay, int fadeOut) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    public static void actionBar(ServerPlayer p, Component c) {
        p.displayClientMessage(c, true);
    }

    public static void chat(ServerPlayer p, Component c) {
        p.sendSystemMessage(c);
    }

    public static void broadcast(MinecraftServer server, Component c) {
        server.getPlayerList().broadcastSystemMessage(c, false);
    }

    public static void sound(ServerPlayer p, SoundEvent event, float volume, float pitch) {
        p.level().playSound((Entity) null, p.getX(), p.getY(), p.getZ(), event, SoundSource.PLAYERS, volume, pitch);
    }
}
