package fr.wecraft.rebirth.identity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.meridian.MeridianLink;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.meridian.ShipSnapshot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Piratage d'un ordinateur de bord, sans mini-jeu : le boîtier d'intrusion branché sur le terminal travaille
 * plusieurs minutes (selon le pare-feu réglé sur le Meridian), l'intrus doit rester à côté, et l'ordinateur
 * peut le repérer avant la fin. Au bout : une session console fantôme et un fragment de données lisible.
 */
public final class Intrusion {
    private Intrusion() {}

    private static final double RANGE = 6;

    private static final class Session {
        String id;
        BlockPos pos;
        ResourceKey<Level> dim;
        long start;
        int seconds;
        boolean ready;
    }

    private static final Map<UUID, Session> ACTIVE = new HashMap<>();

    public static boolean busy(ServerPlayer p) { return ACTIVE.containsKey(p.getUUID()); }

    /** Le boîtier est branché sur ce terminal. */
    public static void start(ServerPlayer p, BlockPos pos) {
        MeridianService svc = MeridianService.get();
        MeridianLink link = svc == null ? null : svc.link();
        if (link == null || !link.online()) {
            p.displayClientMessage(Component.literal("Le terminal ne répond pas : aucune liaison avec l'ordinateur de bord.").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (ACTIVE.containsKey(p.getUUID())) {
            p.displayClientMessage(Component.literal("Une intrusion est déjà en cours.").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        ServerLevel level = p.serverLevel();
        Compartment room = CompartmentManager.get(level).at(pos.above());
        if (room == null) room = CompartmentManager.get(level).adjacentTo(pos);
        Session s = new Session();
        s.pos = pos.immutable();
        s.dim = level.dimension();
        s.start = p.server.getTickCount();
        ACTIVE.put(p.getUUID(), s);
        JsonObject b = new JsonObject();
        b.addProperty("op", "start");
        b.addProperty("uuid", p.getUUID().toString());
        b.addProperty("name", Identity.shipName(p));
        if (room != null) b.addProperty("room", ShipSnapshot.roomId(level, room));
        b.addProperty("x", pos.getX()); b.addProperty("y", pos.getY()); b.addProperty("z", pos.getZ());
        level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8f, 1.6f);
        link.hack(b).whenComplete((r, err) -> p.server.execute(() -> {
            if (err != null || r == null || !r.has("id")) {
                ACTIVE.remove(p.getUUID());
                p.displayClientMessage(Component.literal("Le boîtier n'arrive pas à se synchroniser avec le terminal.").withStyle(ChatFormatting.RED), true);
                return;
            }
            s.id = r.get("id").getAsString();
            s.seconds = Math.max(20, r.get("seconds").getAsInt());
            s.start = p.server.getTickCount();
            s.ready = true;
            p.sendSystemMessage(Component.literal("[BOÎTIER] ").withStyle(ChatFormatting.DARK_GREEN)
                    .append(Component.literal("Branché. Contournement du pare-feu : environ " + (s.seconds / 60) + " min " + (s.seconds % 60) + " s. Restez près du terminal.").withStyle(ChatFormatting.GRAY)));
        }));
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (ACTIVE.isEmpty() || e.getServer().getTickCount() % 20 != 0) return;
        for (Map.Entry<UUID, Session> en : new ArrayList<>(ACTIVE.entrySet())) {
            Session s = en.getValue();
            ServerPlayer p = e.getServer().getPlayerList().getPlayer(en.getKey());
            if (!s.ready) continue;
            if (p == null || p.level().dimension() != s.dim || p.distanceToSqr(s.pos.getCenter()) > RANGE * RANGE || p.isDeadOrDying()) {
                abort(e.getServer(), en.getKey(), s, p);
                continue;
            }
            ServerLevel level = p.serverLevel();
            long elapsed = (e.getServer().getTickCount() - s.start) / 20;
            int pct = (int) Math.min(100, elapsed * 100 / s.seconds);
            p.displayClientMessage(Component.literal("Intrusion en cours · " + pct + " %  ").withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(bar(pct)).withStyle(ChatFormatting.DARK_GREEN)), true);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, s.pos.getX() + 0.5, s.pos.getY() + 1.0, s.pos.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0.05);
            if (elapsed % 6 == 0) level.playSound(null, s.pos, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.3f, 1.8f);
            if (elapsed >= s.seconds) finish(p, s);
        }
    }

    private static String bar(int pct) {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < 20; i++) b.append(i < pct / 5 ? '|' : '·');
        return b.append(']').toString();
    }

    private static void abort(net.minecraft.server.MinecraftServer server, UUID id, Session s, ServerPlayer p) {
        ACTIVE.remove(id);
        if (p != null) p.displayClientMessage(Component.literal("Intrusion interrompue : connexion perdue avec le terminal.").withStyle(ChatFormatting.RED), true);
        MeridianService svc = MeridianService.get();
        if (svc != null && svc.link() != null && s.id != null) {
            JsonObject b = new JsonObject();
            b.addProperty("op", "abort");
            b.addProperty("id", s.id);
            svc.link().hack(b);
        }
    }

    private static void finish(ServerPlayer p, Session s) {
        ACTIVE.remove(p.getUUID());
        MeridianService svc = MeridianService.get();
        if (svc == null || svc.link() == null) return;
        JsonObject b = new JsonObject();
        b.addProperty("op", "done");
        b.addProperty("id", s.id);
        b.addProperty("uuid", p.getUUID().toString());
        svc.link().hack(b).whenComplete((r, err) -> p.server.execute(() -> {
            if (err != null || r == null) {
                p.displayClientMessage(Component.literal("Le terminal a coupé la connexion au dernier moment.").withStyle(ChatFormatting.RED), true);
                return;
            }
            p.serverLevel().playSound(null, s.pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.7f, 1.4f);
            // Fragment de données : un livre écrit, lisible et transmissible
            if (r.has("pages")) {
                List<Filterable<Component>> pages = new ArrayList<>();
                for (JsonElement el : r.getAsJsonArray("pages")) pages.add(Filterable.passThrough(Component.literal(el.getAsString())));
                ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
                String title = r.has("title") ? r.get("title").getAsString() : "Données Meridian";
                book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title.length() > 32 ? title.substring(0, 32) : title), "inconnu", 0, pages, true));
                book.set(DataComponents.CUSTOM_NAME, Component.literal("Fragment de données · " + (r.has("ref") ? r.get("ref").getAsString() : "")).withStyle(ChatFormatting.GREEN));
                if (!p.getInventory().add(book)) p.drop(book, false);
            }
            p.sendSystemMessage(Component.literal("[BOÎTIER] ").withStyle(ChatFormatting.DARK_GREEN)
                    .append(Component.literal("Accès obtenu. Fragment de données copié. Session fantôme ouverte (" + (r.has("minutes") ? r.get("minutes").getAsInt() : 15) + " min).").withStyle(ChatFormatting.GREEN)));
            if (r.has("url"))
                PacketDistributor.sendToPlayer(p, new fr.wecraft.rebirth.screen.ScreenPayloads.OpenComputer(s.pos, r.get("url").getAsString(), "default", "overview", "", 0, 0));
        }));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        Session s = ACTIVE.get(e.getEntity().getUUID());
        if (s != null && e.getEntity() instanceof ServerPlayer p) abort(p.server, p.getUUID(), s, null);
    }
}
