package fr.wecraft.rebirth.identity;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.meridian.MeridianLink;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.registry.ModDataComponents;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

/**
 * Identités à bord.
 * - Chaque membre reçoit une puce à son nom (première puce : dès qu'il a choisi son nom à bord).
 * - La puce portée décide de l'identité : portes, consoles, présentations. Une puce ramassée sur un mort se porte
 *   d'un clic droit ; elle reste valable tant que le RH ne la réémet pas (l'ancienne est alors invalidée).
 * - Personne n'est nommé tant qu'il ne s'est pas présenté : « Inconnu » au-dessus des têtes et dans le chat.
 *   On se présente sous le nom de sa puce ou sous un pseudonyme ; on peut révéler sa vraie identité à quelqu'un.
 * - Aide : demandes envoyées au staff (anonymes ou non), traitées depuis le menu admin.
 */
public final class Identity {
    private Identity() {}

    public static final String UNKNOWN = "Inconnu";
    private static final int OFFER_TICKS = 20 * 60;
    private static final double PRESENT_RANGE = 8;

    public record Chip(UUID owner, String name, int serial) {}
    record Offer(UUID from, String key, String name, long expires) {}

    /** Propositions de présentation en attente, par destinataire. */
    private static final Map<UUID, List<Offer>> OFFERS = new HashMap<>();
    /** Derniers noms envoyés à chaque client (pour n'envoyer que les changements). */
    private static final Map<UUID, String> LAST_SENT = new HashMap<>();
    private static final Map<UUID, Long> HELP_COOLDOWN = new HashMap<>();

    /* ================================================================ puces */

    public static Chip chipOf(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(ModItems.CHIP.get())) return null;
        CompoundTag t = stack.get(ModDataComponents.CHIP.get());
        if (t == null || !t.hasUUID("owner")) return null;
        return new Chip(t.getUUID("owner"), t.getString("name"), t.getInt("serial"));
    }

    static ItemStack makeChip(UUID owner, String name, int serial) {
        ItemStack s = new ItemStack(ModItems.CHIP.get());
        CompoundTag t = new CompoundTag();
        t.putUUID("owner", owner);
        t.putString("name", name);
        t.putInt("serial", serial);
        s.set(ModDataComponents.CHIP.get(), t);
        return s;
    }

    public static boolean valid(MinecraftServer server, Chip c) {
        Integer v = IdentityData.get(server).validSerial.get(c.owner());
        return v != null && v == c.serial();
    }

    /** Toutes les puces dans l'inventaire du joueur. */
    static List<Chip> chipsIn(ServerPlayer p) {
        List<Chip> l = new ArrayList<>();
        Chip g = chipOf(fr.wecraft.rebirth.suit.Gear.chip(p));   // l'emplacement « puce » passe en premier
        if (g != null) l.add(g);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            Chip c = chipOf(st);
            if (c != null) l.add(c);
            if (st.getItem() instanceof fr.wecraft.rebirth.door.reader.CardHolderItem)
                for (ItemStack in : fr.wecraft.rebirth.door.reader.CardHolderItem.cards(st)) { Chip ci = chipOf(in); if (ci != null) l.add(ci); }
        }
        return l;
    }

    /** Puce portée : celle choisie (clic droit) si elle est encore sur soi, sinon la sienne, sinon aucune. */
    public static Chip worn(ServerPlayer p) {
        IdentityData d = IdentityData.get(p.server);
        Integer w = d.worn.get(p.getUUID());
        List<Chip> chips = chipsIn(p);
        if (w != null) for (Chip c : chips) if (c.serial() == w) return c;
        for (Chip c : chips) if (c.owner().equals(p.getUUID())) return c;
        return null;
    }

    /** Identité vue par le vaisseau (propriétaire de la puce portée et valide), ou null sans puce valable. */
    public static UUID shipIdentity(ServerPlayer p) {
        Chip c = worn(p);
        return c != null && valid(p.server, c) ? c.owner() : null;
    }

    /** Une puce d'identité ne passe pas par le Store (elle ouvre portes et comptes). */
    public static boolean sellable(ItemStack s) { return !s.is(fr.wecraft.rebirth.registry.ModItems.CHIP.get()); }

    /** Nom vu par le vaisseau : celui de la puce portée. */
    public static String shipName(ServerPlayer p) {
        Chip c = worn(p);
        return c != null ? c.name() : MeridianService.displayName(p);
    }

    public static String rpName(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p != null) return MeridianService.displayName(p);
        return IdentityData.get(server).names.getOrDefault(id, UNKNOWN);
    }

    static void wear(ServerPlayer p, ItemStack stack) {
        Chip c = chipOf(stack);
        if (c == null) { p.sendSystemMessage(msg("Puce vierge : demandez une puce au bureau RH.", ChatFormatting.RED)); return; }
        IdentityData d = IdentityData.get(p.server);
        d.worn.put(p.getUUID(), c.serial());
        d.setDirty();
        boolean own = c.owner().equals(p.getUUID());
        p.sendSystemMessage(msg(own ? "Vous portez votre puce." : "Vous portez la puce de « " + c.name() + " ». Pour le vaisseau, vous êtes cette personne.", ChatFormatting.AQUA));
        if (!valid(p.server, c)) p.sendSystemMessage(msg("Cette puce n'est plus valide : les portes la refuseront.", ChatFormatting.RED));
        sync(p, true);
    }

    /** Émet une puce neuve au nom du joueur ; toute puce précédente à son nom devient invalide. */
    public static void issue(ServerPlayer p) {
        IdentityData d = IdentityData.get(p.server);
        String name = MeridianService.displayName(p);
        int serial = d.nextSerial++;
        d.validSerial.put(p.getUUID(), serial);
        d.worn.put(p.getUUID(), serial);
        d.names.put(p.getUUID(), name);
        d.setDirty();
        ItemStack s = makeChip(p.getUUID(), name, serial);
        if (fr.wecraft.rebirth.suit.Gear.chip(p).isEmpty()) fr.wecraft.rebirth.suit.Gear.of(p).setStackInSlot(fr.wecraft.rebirth.suit.Gear.CHIP, s);
        else if (!p.getInventory().add(s)) p.drop(s, false);
        p.sendSystemMessage(msg(String.format("Puce d'identité n° %06d remise au nom de « %s ». Gardez-la sur vous.", serial, name), ChatFormatting.AQUA));
    }

    /**
     * La puce va dans son emplacement : si l'emplacement est vide et que le joueur a sa propre puce valide dans son
     * inventaire, elle y est rangée (chaque seconde, aussi en créatif).
     */
    public static void keepChipSlotted(ServerPlayer p) {
        var gear = fr.wecraft.rebirth.suit.Gear.of(p);
        if (!gear.getStackInSlot(fr.wecraft.rebirth.suit.Gear.CHIP).isEmpty()) return;
        Integer v = IdentityData.get(p.server).validSerial.get(p.getUUID());
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            Chip c = chipOf(inv.getItem(i));
            if (c == null || !c.owner().equals(p.getUUID()) || (v != null && c.serial() != v)) continue;
            gear.setStackInSlot(fr.wecraft.rebirth.suit.Gear.CHIP, inv.removeItem(i, 1));
            return;
        }
    }

    /** Appelé quand le joueur choisit ou change son nom à bord. */
    public static void onNamed(ServerPlayer p) {
        IdentityData d = IdentityData.get(p.server);
        d.names.put(p.getUUID(), MeridianService.displayName(p));
        d.setDirty();
        Integer v = d.validSerial.get(p.getUUID());
        boolean has = false;
        for (Chip c : chipsIn(p)) if (c.owner().equals(p.getUUID()) && v != null && c.serial() == v) has = true;
        if (!has && v == null) issue(p);
    }

    /* ======================================================== présentations */

    /** Noms des personnes qui se sont présentées à ce joueur (pour les applications des ordinateurs). */
    /** Contacts de la puce : identités présentées au joueur (uuid de puce → nom). */
    public static Map<String, String> knownContacts(ServerPlayer viewer) {
        Map<String, String> k = IdentityData.get(viewer.server).known.getOrDefault(viewer.getUUID(), Map.of()), out = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, String> e : k.entrySet())
            if (e.getKey().startsWith("id:") && e.getValue() != null && !e.getValue().isBlank() && !e.getValue().equals(UNKNOWN)) out.put(e.getKey().substring(3), e.getValue());
        return out;
    }

    public static List<String> knownNames(ServerPlayer viewer) {
        Map<String, String> k = IdentityData.get(viewer.server).known.getOrDefault(viewer.getUUID(), Map.of());
        return k.values().stream().filter(n -> n != null && !n.isBlank() && !n.equals(UNKNOWN)).distinct().limit(40).toList();
    }

    /** Personnes à qui chacun s'est présenté sous pseudonyme (pour proposer « révéler ma véritable identité »). */
    static final Map<UUID, Set<UUID>> ALIASED = new HashMap<>();

    static String shown(MinecraftServer server, ServerPlayer viewer, ServerPlayer subject) {
        if (viewer == subject) return shipName(subject);
        IdentityData d = IdentityData.get(server);
        if (d.seeAll.contains(viewer.getUUID())) {
            Chip c = worn(subject);
            String real = MeridianService.displayName(subject);
            return c != null && !c.owner().equals(subject.getUUID()) ? real + " (puce : " + c.name() + ")" : real;
        }
        Map<String, String> k = d.known.getOrDefault(viewer.getUUID(), Map.of());
        String nick = k.get("nick:" + subject.getUUID());
        if (nick != null && !nick.isBlank()) return nick;
        String face = k.get("face:" + subject.getUUID());
        if (face != null) return face;
        Chip c = worn(subject);
        if (c != null) {
            String n = k.get("id:" + c.owner());
            if (n != null) return n;
        }
        return UNKNOWN;
    }

    static List<ServerPlayer> nearby(ServerPlayer p, double range) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer o : p.serverLevel().players())
            if (o != p && !o.isSpectator() && o.distanceToSqr(p) <= range * range) l.add(o);
        l.sort(Comparator.comparingDouble(o -> o.distanceToSqr(p)));
        return l;
    }

    /** Joueur visé (ou le plus proche à 4 blocs). */
    static ServerPlayer target(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        ServerPlayer best = null; double bestDot = 0.93;
        for (ServerPlayer o : nearby(p, PRESENT_RANGE)) {
            Vec3 to = o.getEyePosition().subtract(eye).normalize();
            double dot = to.dot(look);
            if (dot > bestDot) { bestDot = dot; best = o; }
        }
        if (best != null) return best;
        List<ServerPlayer> n = nearby(p, 4);
        return n.isEmpty() ? null : n.get(0);
    }

    /** kind : "chip" (nom de la puce portée), "alias" (pseudonyme), "real" (révéler sa vraie identité). */
    static String present(ServerPlayer from, UUID targetId, boolean all, String kind, String alias) {
        Chip c = worn(from);
        String key, name;
        switch (kind) {
            case "real" -> { key = "face:" + from.getUUID(); name = MeridianService.displayName(from); }
            case "alias" -> {
                name = alias == null ? "" : alias.trim();
                if (name.isEmpty() || name.length() > 32) return "Le pseudonyme doit faire entre 1 et 32 caractères.";
                key = c != null ? "id:" + c.owner() : "face:" + from.getUUID();
            }
            default -> {
                if (c == null) return "Vous ne portez aucune puce : présentez-vous sous un pseudonyme ou révélez votre identité.";
                key = "id:" + c.owner(); name = c.name();
            }
        }
        List<ServerPlayer> targets = new ArrayList<>();
        if (all) targets.addAll(nearby(from, PRESENT_RANGE));
        else {
            ServerPlayer t = targetId != null ? from.server.getPlayerList().getPlayer(targetId) : target(from);
            if (t != null && t.distanceToSqr(from) <= PRESENT_RANGE * PRESENT_RANGE * 4) targets.add(t);
        }
        if (targets.isEmpty()) return "Personne à proximité. Regardez la personne à qui vous voulez vous présenter.";
        long now = from.server.getTickCount();
        IdentityData d = IdentityData.get(from.server);
        int sent = 0;
        for (ServerPlayer t : targets) {
            if (name.equals(d.known.getOrDefault(t.getUUID(), Map.of()).get(key))) continue;
            List<Offer> l = OFFERS.computeIfAbsent(t.getUUID(), k -> new ArrayList<>());
            l.removeIf(o -> o.from().equals(from.getUUID()) && o.key().equals(key));
            l.add(new Offer(from.getUUID(), key, name, now + OFFER_TICKS));
            if (kind.equals("alias")) ALIASED.computeIfAbsent(from.getUUID(), k -> new HashSet<>()).add(t.getUUID());
            else if (kind.equals("real")) { Set<UUID> al = ALIASED.get(from.getUUID()); if (al != null) al.remove(t.getUUID()); }
            MutableComponent m = msg(kind.equals("real") ? "Quelqu'un vous révèle sa véritable identité : « " + name + " ». "
                    : shown(from.server, t, from) + " se présente : « " + name + " ». ", ChatFormatting.AQUA);
            m.append(Component.literal("[Accepter]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/identite accepter"))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Ou la touche « Accepter une présentation »")))));
            t.sendSystemMessage(m);
            sent++;
        }
        if (sent == 0) return "Les personnes proches vous connaissent déjà sous ce nom.";
        from.sendSystemMessage(msg(kind.equals("real") ? "Identité révélée à " + sent + " personne(s) ; en attente de leur accord."
                : "Présentation « " + name + " » proposée à " + sent + " personne(s).", ChatFormatting.AQUA));
        return null;
    }

    /** Demander son identité à la personne en face : elle reçoit un message avec « Me présenter ». */
    static String ask(ServerPlayer from, UUID targetId) {
        ServerPlayer t = from.server.getPlayerList().getPlayer(targetId);
        if (t == null || t.distanceToSqr(from) > PRESENT_RANGE * PRESENT_RANGE * 4) return "Cette personne n'est plus à côté de vous.";
        MutableComponent m = msg(shown(from.server, t, from) + " vous demande votre identité. ", ChatFormatting.AQUA);
        m.append(Component.literal("[Me présenter]").withStyle(st -> st.withColor(ChatFormatting.GREEN).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/identite repondre " + from.getUUID()))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Donner le nom de votre puce (ou votre vrai nom sans puce)")))));
        t.sendSystemMessage(m);
        from.sendSystemMessage(msg("Demande d'identité envoyée.", ChatFormatting.AQUA));
        return null;
    }

    /** Fouiller : seulement une personne menottée ou au sol (taser). Ouvre son sac. */
    static String frisk(ServerPlayer from, UUID targetId) {
        ServerPlayer t = from.server.getPlayerList().getPlayer(targetId);
        if (t == null || t.distanceToSqr(from) > 9) return "Approchez-vous de la personne.";
        if (!fr.wecraft.rebirth.restraint.Restraint.restrained(t)) return "On ne fouille qu'une personne menottée ou au sol.";
        net.minecraft.world.Container bag = new net.minecraft.world.Container() {
            final net.minecraft.world.entity.player.Inventory inv = t.getInventory();
            @Override public int getContainerSize() { return 36; }
            @Override public boolean isEmpty() { for (int i = 0; i < 36; i++) if (!inv.getItem(i).isEmpty()) return false; return true; }
            @Override public net.minecraft.world.item.ItemStack getItem(int i) { return inv.getItem(i); }
            @Override public net.minecraft.world.item.ItemStack removeItem(int i, int n) { return inv.removeItem(i, n); }
            @Override public net.minecraft.world.item.ItemStack removeItemNoUpdate(int i) { return inv.removeItemNoUpdate(i); }
            @Override public void setItem(int i, net.minecraft.world.item.ItemStack st) { inv.setItem(i, st); }
            @Override public void setChanged() { inv.setChanged(); }
            @Override public boolean stillValid(net.minecraft.world.entity.player.Player pl) { return t.isAlive() && !t.hasDisconnected() && pl.distanceToSqr(t) < 16 && fr.wecraft.rebirth.restraint.Restraint.restrained(t); }
            @Override public void clearContent() {}
        };
        String who = shown(from.server, from, t);
        from.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inv, pl) -> new net.minecraft.world.inventory.ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x4, id, inv, bag, 4),
                Component.literal("Fouille : " + who)));
        t.sendSystemMessage(msg("Vous êtes fouillé.", ChatFormatting.YELLOW));
        return null;
    }

    static int accept(ServerPlayer p) {
        List<Offer> l = OFFERS.remove(p.getUUID());
        long now = p.server.getTickCount();
        if (l == null) { p.sendSystemMessage(msg("Aucune présentation en attente.", ChatFormatting.GRAY)); return 0; }
        IdentityData d = IdentityData.get(p.server);
        int n = 0;
        for (Offer o : l) {
            if (o.expires() < now) continue;
            d.known.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(o.key(), o.name());
            ServerPlayer from = p.server.getPlayerList().getPlayer(o.from());
            if (from != null) from.sendSystemMessage(msg(shown(p.server, from, p) + " a retenu votre nom « " + o.name() + " ».", ChatFormatting.GRAY));
            n++;
        }
        d.setDirty();
        p.sendSystemMessage(msg(n == 0 ? "Les présentations ont expiré." : n + " présentation(s) acceptée(s).", ChatFormatting.AQUA));
        sync(p, true);
        return n;
    }

    /* ================================================== noms vus par chacun */

    static void sync(ServerPlayer viewer, boolean force) {
        JsonObject o = new JsonObject();
        for (ServerPlayer s : viewer.serverLevel().players()) if (s != viewer) o.addProperty(s.getUUID().toString(), shown(viewer.server, viewer, s));
        String js = o.toString();
        if (!force && js.equals(LAST_SENT.get(viewer.getUUID()))) return;
        LAST_SENT.put(viewer.getUUID(), js);
        PacketDistributor.sendToPlayer(viewer, new IdPayloads.Names(js));
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) sync(p, false);
        long now = server.getTickCount();
        OFFERS.values().forEach(l -> l.removeIf(o -> o.expires() < now));
        OFFERS.values().removeIf(List::isEmpty);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { LAST_SENT.remove(e.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        IdentityData d = IdentityData.get(p.server);
        if (d.pendingReset.remove(p.getUUID())) { d.setDirty(); wipe(p); }
        if (p.getPersistentData().contains("rebirth_meridian_name") && !d.validSerial.containsKey(p.getUUID())) issue(p);
        if (p.getPersistentData().contains("rebirth_meridian_name")) { d.names.put(p.getUUID(), MeridianService.displayName(p)); d.setDirty(); }
    }

    /** Liste des joueurs (tab) : personne n'y est nommé. */
    @SubscribeEvent
    public static void onTabName(PlayerEvent.TabListNameFormat e) {
        e.setDisplayName(Component.literal(UNKNOWN).withStyle(ChatFormatting.GRAY));
    }

    /** Chat : chaque destinataire voit l'auteur sous le nom qu'il lui connaît. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onChat(ServerChatEvent e) {
        if (e.isCanceled()) return;
        ServerPlayer from = e.getPlayer();
        e.setCanceled(true);
        fr.wecraft.rebirth.staff.Moderation.check(from, "chat", "", "", e.getRawText());
        net.minecraft.network.chat.MutableComponent tags = ChatTags.prefix(from);
        for (ServerPlayer to : from.server.getPlayerList().getPlayers()) {
            String n = shown(from.server, to, from);
            fr.wecraft.rebirth.comms.Comms.envoyer(from, to, tags.copy().append(Component.literal("<" + n + "> ").withStyle(n.equals(UNKNOWN) ? ChatFormatting.GRAY : ChatFormatting.WHITE))
                    .append(Component.literal(e.getRawText()).withStyle(ChatFormatting.WHITE)));
        }
        RebirthMod.LOGGER.info("[chat] <{} / {}> {}", from.getGameProfile().getName(), shipName(from), e.getRawText());
    }

    /** Mort : les puces tombent au sol (même avec keepInventory) et peuvent être ramassées. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (chipOf(s) == null) continue;
            p.getInventory().setItem(i, ItemStack.EMPTY);
            ItemEntity it = new ItemEntity(level, p.getX(), p.getY() + 0.3, p.getZ(), s.copy());
            it.setPickUpDelay(40);
            level.addFreshEntity(it);
        }
        IdentityData.get(p.server).worn.remove(p.getUUID());
        IdentityData.get(p.server).setDirty();
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && worn(p) == null)
            p.sendSystemMessage(msg("Vous n'avez plus de puce d'identité. Le bureau RH peut vous en remettre une nouvelle.", ChatFormatting.GOLD));
    }

    /* ================================================================= aide */

    static String help(ServerPlayer p, String type, String text, boolean anon) {
        text = text == null ? "" : text.trim();
        if (text.length() < 3) return "Décrivez votre demande.";
        if (text.length() > 500) text = text.substring(0, 500);
        long now = System.currentTimeMillis();
        Long last = HELP_COOLDOWN.get(p.getUUID());
        if (last != null && now - last < 30_000) return "Patientez quelques secondes avant une nouvelle demande.";
        HELP_COOLDOWN.put(p.getUUID(), now);
        IdentityData d = IdentityData.get(p.server);
        IdentityData.Ticket t = new IdentityData.Ticket();
        t.id = d.nextTicket++; t.from = p.getUUID(); t.mc = p.getGameProfile().getName(); t.rp = shipName(p);
        t.type = type == null || type.isBlank() ? "question" : type; t.msg = text; t.anon = anon; t.created = now;
        t.dim = p.level().dimension().location().toString(); t.x = p.getX(); t.y = p.getY(); t.z = p.getZ();
        d.tickets.add(t);
        if (d.tickets.size() > 300) d.tickets.remove(0);
        d.setDirty();
        int staff = 0;
        for (ServerPlayer s : p.server.getPlayerList().getPlayers()) {
            if (!fr.wecraft.rebirth.staff.Staff.can(s, "tickets")) continue;
            staff++;
            MutableComponent m = msg("Aide #" + t.id + " · " + label(t.type) + " · " + (anon ? "anonyme" : t.mc + " (" + t.rp + ")") + " : " + text + " ", ChatFormatting.LIGHT_PURPLE);
            m.append(Component.literal("[Prendre en charge]").withStyle(st -> st.withColor(ChatFormatting.GREEN).withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/moderation ticket " + t.id))));
            s.sendSystemMessage(m);
            if ("urgence".equals(t.type)) s.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.MASTER, 1f, 0.7f);
        }
        MeridianService svc = MeridianService.get();
        MeridianLink link = svc == null ? null : svc.link();
        if (link != null) link.event("AIDE", "#" + t.id + " " + label(t.type) + (anon ? " (anonyme)" : " · " + t.rp) + " : " + text, "help");
        p.sendSystemMessage(msg("Demande #" + t.id + " envoyée" + (staff == 0 ? " (aucun membre du staff en ligne pour l'instant, elle sera traitée dès que possible)." : " à " + staff + " membre(s) du staff."), ChatFormatting.AQUA));
        return null;
    }

    static String label(String type) {
        return switch (type) { case "role" -> "Rôle"; case "bug" -> "Bug"; case "urgence" -> "Urgence"; default -> "Question"; };
    }

    public static String ticketAct(ServerPlayer staff, int id, String op) {
        IdentityData d = IdentityData.get(staff.server);
        IdentityData.Ticket t = d.ticket(id);
        if (t == null) return "Demande #" + id + " introuvable.";
        switch (op) {
            case "claim" -> {
                t.status = "claimed"; t.claimedBy = staff.getGameProfile().getName();
                ServerPlayer from = staff.server.getPlayerList().getPlayer(t.from);
                if (from != null) from.sendSystemMessage(msg("Votre demande #" + id + " est prise en charge par le staff.", ChatFormatting.AQUA));
            }
            case "close" -> {
                t.status = "closed";
                ServerPlayer from = staff.server.getPlayerList().getPlayer(t.from);
                if (from != null) from.sendSystemMessage(msg("Votre demande #" + id + " est close.", ChatFormatting.GRAY));
            }
            case "reopen" -> t.status = "open";
            case "tp" -> {
                if (t.anon) return "Demande anonyme : position masquée.";
                ServerLevel lvl = staff.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.dim)));
                if (lvl == null) return "Dimension introuvable.";
                staff.teleportTo(lvl, t.x, t.y, t.z, staff.getYRot(), staff.getXRot());
            }
            default -> { return "Action inconnue."; }
        }
        d.setDirty();
        return null;
    }

    /* ============================================================ menus */

    /** Demandes du joueur au staff, les plus récentes d'abord (appli Canaux de la puce). */
    public static JsonArray ticketsOf(ServerPlayer p) {
        JsonArray out = new JsonArray();
        List<IdentityData.Ticket> l = IdentityData.get(p.server).tickets;
        for (int i = l.size() - 1; i >= 0 && out.size() < 8; i--) {
            IdentityData.Ticket t = l.get(i);
            if (!t.from.equals(p.getUUID())) continue;
            JsonObject o = new JsonObject();
            o.addProperty("id", t.id); o.addProperty("ty", label(t.type)); o.addProperty("st", t.status); o.addProperty("x", t.msg.length() > 80 ? t.msg.substring(0, 80) : t.msg);
            out.add(o);
        }
        return out;
    }

    static JsonObject menuData(ServerPlayer p) {
        JsonObject o = new JsonObject();
        Chip w = worn(p);
        o.addProperty("rp", MeridianService.displayName(p));
        // État personnel : poste, grade, niveau d'accès, santé
        UUID sid = shipIdentity(p);
        if (sid != null) {
            JsonObject me = fr.wecraft.rebirth.chip.ChipData.person(sid.toString());
            for (String k : new String[]{"job", "role", "rank", "group"}) {
                String v = fr.wecraft.rebirth.chip.ChipData.str(me, k, "");
                if (!v.isBlank()) o.addProperty(k, v);
            }
            if (me != null && me.has("level") && me.get("level").isJsonPrimitive()) o.addProperty("level", me.get("level").getAsInt());
        }
        if (ShipAi.is(p)) { o.addProperty("ai", true); if (!o.has("rank")) o.addProperty("rank", "Ordinateur de bord"); }
        o.addProperty("hp", p.getHealth()); o.addProperty("maxHp", p.getMaxHealth());
        o.addProperty("cuffed", fr.wecraft.rebirth.restraint.Restraint.cuffed(p));
        if (w != null) {
            JsonObject c = new JsonObject();
            c.addProperty("name", w.name()); c.addProperty("serial", w.serial());
            c.addProperty("own", w.owner().equals(p.getUUID())); c.addProperty("valid", valid(p.server, w));
            o.add("worn", c);
        }
        JsonArray chips = new JsonArray();
        for (Chip c : chipsIn(p)) {
            JsonObject j = new JsonObject();
            j.addProperty("name", c.name()); j.addProperty("serial", c.serial()); j.addProperty("own", c.owner().equals(p.getUUID()));
            chips.add(j);
        }
        o.add("chips", chips);
        JsonArray near = new JsonArray();
        for (ServerPlayer n : nearby(p, PRESENT_RANGE)) {
            JsonObject j = new JsonObject();
            j.addProperty("uuid", n.getUUID().toString()); j.addProperty("name", shown(p.server, p, n));
            near.add(j);
        }
        o.add("near", near);
        List<Offer> offers = OFFERS.getOrDefault(p.getUUID(), List.of());
        o.addProperty("offers", offers.size());
        JsonArray mine = new JsonArray();
        for (IdentityData.Ticket t : IdentityData.get(p.server).tickets)
            if (t.from.equals(p.getUUID()) && !t.status.equals("closed")) mine.add("#" + t.id + " · " + label(t.type) + " · " + (t.status.equals("claimed") ? "prise en charge" : "en attente"));
        o.add("tickets", mine);
        return o;
    }

    static JsonObject adminData(ServerPlayer staff) {
        MinecraftServer server = staff.server;
        IdentityData d = IdentityData.get(server);
        JsonObject o = new JsonObject();
        JsonArray tickets = new JsonArray();
        List<IdentityData.Ticket> list = new ArrayList<>(d.tickets);
        Collections.reverse(list);
        int closed = 0;
        for (IdentityData.Ticket t : list) {
            if (t.status.equals("closed") && closed++ >= 15) continue;
            JsonObject j = new JsonObject();
            j.addProperty("id", t.id); j.addProperty("type", label(t.type)); j.addProperty("msg", t.msg); j.addProperty("status", t.status);
            j.addProperty("who", t.anon ? "Anonyme" : t.mc + " · " + t.rp); j.addProperty("anon", t.anon);
            j.addProperty("by", t.claimedBy); j.addProperty("ago", (System.currentTimeMillis() - t.created) / 60000);
            tickets.add(j);
        }
        o.add("tickets", fr.wecraft.rebirth.staff.Staff.can(staff, "tickets") ? tickets : new JsonArray());
        o.add("perms", fr.wecraft.rebirth.staff.Staff.perms(staff));
        o.addProperty("flags", fr.wecraft.rebirth.staff.Moderation.open(server));
        JsonArray players = new JsonArray();
        if (fr.wecraft.rebirth.staff.Staff.can(staff, "joueurs")) for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            JsonObject j = new JsonObject();
            Chip c = worn(p);
            j.addProperty("uuid", p.getUUID().toString()); j.addProperty("mc", p.getGameProfile().getName());
            j.addProperty("rp", MeridianService.displayName(p));
            j.addProperty("chip", c == null ? "aucune" : c.name() + (c.owner().equals(p.getUUID()) ? "" : " (VOLÉE)") + (valid(server, c) ? "" : " · invalide"));
            j.addProperty("hp", Math.round(p.getHealth())); j.addProperty("alive", p.isAlive());
            j.addProperty("where", p.level().dimension().location().getPath() + " " + p.blockPosition().toShortString());
            players.add(j);
        }
        o.add("players", players);
        MeridianService svc = MeridianService.get();
        o.addProperty("link", svc != null && svc.link() != null && svc.link().online());
        o.addProperty("seeAll", d.seeAll.contains(staff.getUUID()));
        return o;
    }

    /** Actions venues des écrans (client → serveur). */
    public static void onAction(ServerPlayer p, String json) {
        JsonObject a;
        try { a = JsonParser.parseString(json).getAsJsonObject(); } catch (Exception e) { return; }
        String op = str(a, "a");
        if (op.startsWith("work") || op.startsWith("grp.")) { fr.wecraft.rebirth.work.Work.onAction(p, a); return; }
        boolean staff = fr.wecraft.rebirth.staff.Staff.is(p), tickets = fr.wecraft.rebirth.staff.Staff.can(p, "tickets"), crew = fr.wecraft.rebirth.staff.Staff.can(p, "joueurs");
        if (op.equals("stranded")) { fr.wecraft.rebirth.nav.JumpCall.choose(p, str(a, "what")); return; }
        if (op.startsWith("mod.")) { fr.wecraft.rebirth.staff.Moderation.onAction(p, a); return; }
        String err = null;
        switch (op) {
            case "menu" -> { PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("menu", menuData(p).toString())); return; }
            case "idsheet" -> { IdentitySheet.submit(p, a); return; }
            case "admin" -> {
                if (!staff) { p.sendSystemMessage(msg("Menu réservé au staff.", ChatFormatting.RED)); return; }
                PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("admin", adminData(p).toString())); return;
            }
            case "present" -> err = present(p, a.has("target") ? UUID.fromString(str(a, "target")) : null, a.has("all") && a.get("all").getAsBoolean(), str(a, "kind"), str(a, "alias"));
            case "accept" -> { accept(p); return; }
            case "ask" -> err = ask(p, UUID.fromString(str(a, "target")));
            case "face" -> {
                // Menu d'identité : nom connu, et « révéler » seulement si on s'est présenté à elle sous pseudonyme
                ServerPlayer t = p.server.getPlayerList().getPlayer(UUID.fromString(str(a, "target")));
                if (t == null) return;
                JsonObject o = new JsonObject();
                o.addProperty("target", t.getUUID().toString());
                o.addProperty("name", shown(p.server, p, t));
                boolean aliased = ALIASED.getOrDefault(p.getUUID(), Set.of()).contains(t.getUUID());
                if (!aliased) {
                    Map<String, String> tk = IdentityData.get(p.server).known.getOrDefault(t.getUUID(), Map.of());
                    Chip mine = worn(p);
                    String real = MeridianService.displayName(p);
                    for (String key : new String[]{"face:" + p.getUUID(), mine != null ? "id:" + mine.owner() : null}) {
                        String v = key == null ? null : tk.get(key);
                        if (v != null && !v.equals(real) && (mine == null || !v.equals(mine.name()))) aliased = true;
                    }
                }
                o.addProperty("alias", aliased);
                // déjà présenté à cette personne (sous un nom ou un autre, accepté ou en attente) : plus de « Me présenter »
                boolean intro = aliased;
                if (!intro) {
                    Map<String, String> tk = IdentityData.get(p.server).known.getOrDefault(t.getUUID(), Map.of());
                    Chip mine = worn(p);
                    intro = tk.containsKey("face:" + p.getUUID()) || (mine != null && tk.containsKey("id:" + mine.owner()));
                }
                if (!intro) for (Offer of : OFFERS.getOrDefault(t.getUUID(), List.of())) if (of.from().equals(p.getUUID())) { intro = true; break; }
                o.addProperty("introduced", intro);
                PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("face", o.toString()));
                return;
            }
            case "nick" -> {
                ServerPlayer t = p.server.getPlayerList().getPlayer(UUID.fromString(str(a, "target")));
                String n = str(a, "alias").trim();
                if (t == null) err = "Cette personne n'est plus à côté de vous.";
                else if (n.length() > 32) err = "Le surnom fait au plus 32 caractères.";
                else {
                    IdentityData d = IdentityData.get(p.server);
                    if (n.isEmpty()) d.known.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).remove("nick:" + t.getUUID());
                    else d.known.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put("nick:" + t.getUUID(), n);
                    d.setDirty();
                    sync(p, true);
                    p.sendSystemMessage(msg(n.isEmpty() ? "Surnom retiré." : "Vous l'appellerez désormais « " + n + " ».", ChatFormatting.AQUA));
                }
            }
            case "frisk" -> err = frisk(p, UUID.fromString(str(a, "target")));
            case "mcname" -> {
                ServerPlayer t = p.server.getPlayerList().getPlayer(UUID.fromString(str(a, "target")));
                if (t == null || t.distanceToSqr(p) > 64) err = "Cette personne n'est plus à côté de vous.";
                else p.sendSystemMessage(msg("Pseudo Minecraft (hors jeu) : " + t.getGameProfile().getName(), ChatFormatting.GRAY));
            }
            case "wear" -> {
                int serial = a.get("serial").getAsInt();
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                    Chip c = chipOf(p.getInventory().getItem(i));
                    if (c != null && c.serial() == serial) { wear(p, p.getInventory().getItem(i)); break; }
                }
            }
            case "help" -> err = help(p, str(a, "type"), str(a, "msg"), a.has("anon") && a.get("anon").getAsBoolean());
            case "ticket" -> { if (tickets) err = ticketAct(p, a.get("id").getAsInt(), str(a, "op")); }
            case "player" -> {
                if (!crew) break;
                if (str(a, "op").equals("reset") && !fr.wecraft.rebirth.staff.Staff.can(p, "reset")) { err = "Votre grade ne permet pas de réinitialiser un joueur."; break; }
                ServerPlayer t = p.server.getPlayerList().getPlayer(UUID.fromString(str(a, "uuid")));
                if (t == null) { err = "Joueur hors ligne."; break; }
                switch (str(a, "op")) {
                    case "tp" -> p.teleportTo(t.serverLevel(), t.getX(), t.getY(), t.getZ(), p.getYRot(), p.getXRot());
                    case "chip" -> issue(t);
                    case "reset" -> {
                        resetPlayer(p.server, t.getUUID(), true);
                        p.sendSystemMessage(msg("Joueur réinitialisé : " + t.getGameProfile().getName() + ".", ChatFormatting.GOLD));
                    }
                    default -> err = "Action inconnue.";
                }
            }
            case "seeall" -> {
                if (!crew) break;
                IdentityData d = IdentityData.get(p.server);
                if (!d.seeAll.add(p.getUUID())) d.seeAll.remove(p.getUUID());
                d.setDirty();
                sync(p, true);
            }
            default -> { return; }
        }
        if (err != null) p.sendSystemMessage(msg(err, ChatFormatting.RED));
        if (op.equals("ticket") || op.equals("player") || op.equals("seeall")) PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("admin", adminData(p).toString()));
        else if (!op.equals("help") || err == null) PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("menu-refresh", menuData(p).toString()));
    }

    /* ============================================================ commandes */

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("identite")
                .then(Commands.literal("presenter").executes(c -> cmd(c, () -> present(c.getSource().getPlayerOrException(), null, false, "chip", null))))
                .then(Commands.literal("pseudo").then(Commands.argument("nom", StringArgumentType.greedyString())
                        .executes(c -> cmd(c, () -> present(c.getSource().getPlayerOrException(), null, false, "alias", StringArgumentType.getString(c, "nom"))))))
                .then(Commands.literal("tous").executes(c -> cmd(c, () -> present(c.getSource().getPlayerOrException(), null, true, "chip", null))))
                .then(Commands.literal("reveler").executes(c -> cmd(c, () -> present(c.getSource().getPlayerOrException(), null, false, "real", null))))
                .then(Commands.literal("accepter").executes(c -> accept(c.getSource().getPlayerOrException())))
                .then(Commands.literal("repondre").then(Commands.argument("uuid", StringArgumentType.word())
                        .executes(c -> cmd(c, () -> present(c.getSource().getPlayerOrException(), UUID.fromString(StringArgumentType.getString(c, "uuid")), false,
                                worn(c.getSource().getPlayerOrException()) != null ? "chip" : "real", null))))));
        e.getDispatcher().register(Commands.literal("aide").then(Commands.argument("message", StringArgumentType.greedyString())
                .executes(c -> cmd(c, () -> help(c.getSource().getPlayerOrException(), "question", StringArgumentType.getString(c, "message"), false)))));
        e.getDispatcher().register(Commands.literal("rebirth").requires(s -> s.hasPermission(2))
                .then(Commands.literal("aide")
                        .then(Commands.literal("prendre").then(Commands.argument("id", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                .executes(c -> cmd(c, () -> ticketAct(c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "id"), "claim")))))
                        .then(Commands.literal("clore").then(Commands.argument("id", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                .executes(c -> cmd(c, () -> ticketAct(c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "id"), "close"))))))
                .then(Commands.literal("puce").then(Commands.literal("donner").then(Commands.argument("joueur", EntityArgument.player())
                        .executes(c -> { issue(EntityArgument.getPlayer(c, "joueur")); return 1; })))));
    }

    interface Act { String run() throws com.mojang.brigadier.exceptions.CommandSyntaxException; }

    private static int cmd(CommandContext<CommandSourceStack> c, Act act) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String err = act.run();
        if (err != null) { c.getSource().sendFailure(msg(err, ChatFormatting.RED)); return 0; }
        return 1;
    }

    /* ================================================================ outils */

    static MutableComponent msg(String text, ChatFormatting color) {
        return Component.literal("[PUCE] ").withStyle(ChatFormatting.DARK_AQUA).append(Component.literal(text).withStyle(color));
    }

    private static String str(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : null; }

    /** Pour le Meridian : RH qui réémet une puce depuis le site. */
    public static String reissue(MinecraftServer server, UUID owner) {
        ServerPlayer p = server.getPlayerList().getPlayer(owner);
        IdentityData d = IdentityData.get(server);
        if (p != null) { issue(p); return null; }
        d.validSerial.remove(owner);   // l'ancienne puce devient invalide ; une puce neuve sera remise à la prochaine connexion
        d.setDirty();
        return null;
    }

    /**
     * Réinitialise un joueur comme à sa première arrivée : inventaire, coffre de l'End, expérience et effets vidés,
     * nom à bord oublié (il devra le rechoisir), puce invalidée, inconnu de tous, renvoyé au point d'apparition.
     * Hors ligne, la réinitialisation est appliquée à sa prochaine connexion.
     * @param tellMeridian vrai si la demande vient du jeu : le registre du Meridian est remis à zéro aussi.
     */
    public static String resetPlayer(MinecraftServer server, UUID id, boolean tellMeridian) {
        IdentityData d = IdentityData.get(server);
        d.names.remove(id);
        d.validSerial.remove(id);
        d.worn.remove(id);
        d.known.remove(id);
        for (Map<String, String> m : d.known.values()) { m.remove("id:" + id); m.remove("face:" + id); }
        d.seeAll.remove(id);
        OFFERS.remove(id);
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p != null) wipe(p); else d.pendingReset.add(id);
        d.setDirty();
        if (tellMeridian) {
            MeridianService svc = MeridianService.get();
            if (svc != null && svc.link() != null) {
                JsonObject o = new JsonObject();
                o.addProperty("type", "player.reset");
                o.addProperty("uuid", id.toString());
                svc.link().send(o);
            }
        }
        for (ServerPlayer v : server.getPlayerList().getPlayers()) sync(v, true);
        return null;
    }

    private static void wipe(ServerPlayer p) {
        p.getInventory().clearContent();
        p.getEnderChestInventory().clearContent();
        p.setExperienceLevels(0);
        p.setExperiencePoints(0);
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(5f);
        p.getPersistentData().remove("rebirth_meridian_name");
        IdentityData.get(p.server).names.remove(p.getUUID());
        ServerLevel ow = p.server.overworld();
        net.minecraft.core.BlockPos sp = ow.getSharedSpawnPos();
        p.setRespawnPosition(net.minecraft.world.level.Level.OVERWORLD, null, 0f, false, false);
        p.teleportTo(ow, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, p.getYRot(), p.getXRot());
        p.inventoryMenu.broadcastChanges();
        p.sendSystemMessage(Component.literal("[MERIDIAN] ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal("Votre dossier a été réinitialisé. Choisissez votre nom : ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal("/meridian nom <votre nom>").withStyle(s -> s.withColor(ChatFormatting.YELLOW)
                        .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND, "/meridian nom ")))));
    }
}
