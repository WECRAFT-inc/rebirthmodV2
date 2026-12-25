package fr.wecraft.rebirth.eco;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.identity.Identity;
import fr.wecraft.rebirth.parcel.Parcels;
import fr.wecraft.rebirth.work.Work;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * Monnaie du vaisseau, côté serveur. Un compte par identité de puce : sans puce valide, pas d'accès à la banque.
 * Virements, demandes de paiement, caisses de groupe, boutiques de bord et petites annonces entre joueurs. Toutes les
 * opérations passent par {@link #move} : on ne peut ni créer d'argent ni descendre sous zéro.
 */
public final class Eco {
    private Eco() {}

    public static final long MAX = 1_000_000_000L;
    static final int LOG = 40, ADS = 200, ADS_EACH = 12, NEAR = 8;

    /* ============================================================ comptes */

    static JsonObject account(MinecraftServer s, String id) {
        EcoData d = EcoData.get(s);
        if (!d.accounts().has(id)) {
            JsonObject a = new JsonObject();
            a.addProperty("bal", EcoConfig.start); a.addProperty("tier", ""); a.add("log", new JsonArray());
            d.accounts().add(id, a);
            log(a, EcoConfig.start, "Ouverture du compte");
            d.setDirty();
        }
        return d.accounts().getAsJsonObject(id);
    }

    public static long balance(MinecraftServer s, String id) { return account(s, id).get("bal").getAsLong(); }

    private static void log(JsonObject acc, long amount, String why) {
        JsonArray l = acc.getAsJsonArray("log");
        JsonObject e = new JsonObject();
        e.addProperty("a", amount); e.addProperty("x", why); e.addProperty("t", System.currentTimeMillis());
        l.add(e);
        while (l.size() > LOG) l.remove(0);
    }

    /** Ajoute (ou retire) une somme à un compte ; faux si le solde ne suffit pas ou dépasserait le plafond. */
    public static boolean add(MinecraftServer s, String id, long amount, String why) {
        JsonObject a = account(s, id);
        long v = a.get("bal").getAsLong() + amount;
        if (v < 0 || v > MAX) return false;
        a.addProperty("bal", v);
        log(a, amount, why);
        EcoData.get(s).setDirty();
        return true;
    }

    /** Déplace une somme d'un compte à un autre : tout ou rien. */
    static boolean move(MinecraftServer s, String from, String to, long amount, String whyFrom, String whyTo) {
        if (amount <= 0 || from.equals(to) || balance(s, from) < amount || balance(s, to) + amount > MAX) return false;
        return add(s, from, -amount, whyFrom) && add(s, to, amount, whyTo);
    }

    /* ============================================================ outils */

    public static String fmt(long v) { return String.format(java.util.Locale.FRANCE, "%,d", v).replace('\u202f', ' ').replace('\u00a0', ' ') + " " + EcoConfig.symbol; }

    static String str(JsonObject o, String k) { return ChipData.str(o, k, ""); }

    static long amount(JsonObject a, String k) {
        try { return Math.max(0, Math.min(MAX, Long.parseLong(str(a, k).replaceAll("[^0-9]", "")))); } catch (NumberFormatException e) { return 0; }
    }

    static String clip(String s, int n) { s = s.trim(); return s.length() > n ? s.substring(0, n) : s; }

    static String pid(ServerPlayer p) { UUID u = Identity.shipIdentity(p); return u == null ? null : u.toString(); }

    public static ServerPlayer online(MinecraftServer s, String id) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (id.equals(pid(p))) return p;
        return null;
    }

    static String nameOf(MinecraftServer s, String id) {
        String n = ChipData.str(ChipData.person(id), "n", "");
        if (!n.isEmpty()) return n;
        ServerPlayer p = online(s, id);
        if (p != null) return Identity.shipName(p);
        try { return Identity.rpName(s, UUID.fromString(id)); } catch (Exception e) { return "?"; }
    }

    static void tell(ServerPlayer p, String msg, boolean good) {
        if (p == null) return;
        p.sendSystemMessage(Component.literal("[Banque] " + msg).withStyle(good ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        if (good) p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.4f, 1.6f);
    }

    public static void give(ServerPlayer p, ItemStack s) {
        ItemStack c = s.copy();
        if (!p.getInventory().add(c) || !c.isEmpty()) if (!c.isEmpty()) p.drop(c, false);
    }

    public static void describe(JsonObject o, ItemStack s) {
        o.addProperty("item", BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
        o.addProperty("count", s.getCount());
        if (s.has(DataComponents.CUSTOM_NAME)) o.addProperty("label", s.getHoverName().getString());
        if (s.isEnchanted()) o.addProperty("ench", true);
        if (s.isDamaged()) o.addProperty("wear", Math.round(100f * (s.getMaxDamage() - s.getDamageValue()) / s.getMaxDamage()));
    }

    /* ============================================================ données des applis */

    /** Appli Banque. */
    public static JsonObject bank(ServerPlayer p, String id) {
        MinecraftServer s = p.server;
        JsonObject o = new JsonObject(), acc = account(s, id);
        o.addProperty("bal", acc.get("bal").getAsLong()); o.addProperty("sym", EcoConfig.symbol); o.addProperty("cur", EcoConfig.name);
        EcoConfig.Tier t = EcoConfig.tier(str(acc, "tier"));
        if (t != null) { o.addProperty("tier", t.name()); o.addProperty("tierCol", t.color()); }
        o.add("log", acc.getAsJsonArray("log"));
        JsonArray near = new JsonArray();
        for (ServerPlayer q : s.getPlayerList().getPlayers()) {
            String qid = q == p ? null : pid(q);
            if (qid == null || qid.equals(id) || q.level() != p.level() || q.isSpectator() || q.distanceTo(p) > NEAR) continue;
            JsonObject n = new JsonObject(); n.addProperty("id", qid); n.addProperty("n", Identity.shipName(q)); near.add(n);
        }
        o.add("near", near);
        JsonArray in = new JsonArray();
        for (JsonElement e : EcoData.get(s).bills()) {
            JsonObject b = e.getAsJsonObject();
            if (!str(b, "to").equals(id)) continue;
            JsonObject x = new JsonObject();
            x.addProperty("id", str(b, "id")); x.addProperty("n", nameOf(s, str(b, "from"))); x.addProperty("a", b.get("a").getAsLong()); x.addProperty("x", str(b, "x"));
            in.add(x);
        }
        o.add("bills", in);
        o.add("groups", Work.treasuries(p));
        return o;
    }

    /** Appli Store : boutiques de bord, annonces, objet en main. */
    public static JsonObject store(ServerPlayer p, String id) {
        MinecraftServer s = p.server;
        EcoData d = EcoData.get(s);
        JsonObject o = new JsonObject();
        o.addProperty("bal", balance(s, id)); o.addProperty("sym", EcoConfig.symbol);
        JsonArray shops = new JsonArray();
        for (int i = 0; i < EcoConfig.shops.size(); i++) {
            EcoConfig.Shop sh = EcoConfig.shops.get(i);
            JsonObject so = new JsonObject();
            so.addProperty("n", sh.name());
            JsonArray items = new JsonArray();
            for (int k = 0; k < sh.articles().size(); k++) {
                EcoConfig.Article a = sh.articles().get(k);
                if (item(a.item()) == Items.AIR) continue;
                JsonObject x = new JsonObject();
                x.addProperty("k", i + ":" + k); x.addProperty("item", a.item()); x.addProperty("count", a.count()); x.addProperty("price", a.price()); x.addProperty("left", left(d, i, k, a));
                items.add(x);
            }
            so.add("items", items);
            shops.add(so);
        }
        o.add("shops", shops);
        JsonArray ads = new JsonArray();
        for (JsonElement e : d.ads()) {
            JsonObject a = e.getAsJsonObject();
            ItemStack g = d.goods.get(str(a, "id"));
            if (g == null) continue;
            JsonObject x = new JsonObject();
            x.addProperty("id", str(a, "id")); x.addProperty("price", a.get("price").getAsLong()); x.addProperty("x", str(a, "x")); x.addProperty("t", a.get("t").getAsLong());
            x.addProperty("by", str(a, "group").isEmpty() ? nameOf(s, str(a, "by")) : str(a, "gname"));
            boolean mine = str(a, "by").equals(id), coming = a.has("from") && a.get("from").getAsLong() > System.currentTimeMillis();
            if (coming && !mine) continue;   // le drone n'est pas encore passé prendre l'objet
            x.addProperty("mine", mine);
            if (coming) x.addProperty("coming", true);
            describe(x, g);
            ads.add(x);
        }
        o.add("ads", ads);
        ItemStack h = p.getMainHandItem();
        if (!h.isEmpty()) { JsonObject x = new JsonObject(); describe(x, h); o.add("hand", x); }
        o.add("groups", Work.treasuries(p));
        o.add("parcels", Parcels.list(s, id, null)); o.addProperty("hand_over", Parcels.hand(s, id));
        return o;
    }

    static Item item(String id) {
        ResourceLocation r = ResourceLocation.tryParse(id);
        return r == null ? Items.AIR : BuiltInRegistries.ITEM.get(r);
    }

    private static int left(EcoData d, int shop, int k, EcoConfig.Article a) {
        if (a.stock() < 0) return -1;
        String key = EcoConfig.shops.get(shop).name() + "|" + a.item() + "|" + k;
        return Math.max(0, a.stock() - (d.stock().has(key) ? d.stock().get(key).getAsInt() : 0));
    }

    /** Champs ajoutés à l'état permanent de la puce : solde, symbole, demandes de paiement en attente. */
    public static void summary(ServerPlayer p, String id, JsonObject o) {
        o.addProperty("bal", balance(p.server, id));
        o.addProperty("sym", EcoConfig.symbol);
        int n = 0;
        for (JsonElement e : EcoData.get(p.server).bills()) if (str(e.getAsJsonObject(), "to").equals(id)) n++;
        o.addProperty("bills", n);
        o.addProperty("parc", Parcels.ready(p.server, id));
    }

    /* ============================================================ actions (appli) */

    /** Phrase à afficher après la dernière opération réussie du Store (fil du serveur). */
    public static String note = "";

    /** Renvoie null si l'opération a réussi, sinon la raison du refus. */
    public static String onAction(ServerPlayer p, String id, String op, JsonObject a) {
        MinecraftServer s = p.server;
        EcoData d = EcoData.get(s);
        switch (op) {
            case "bank.pay" -> {
                String to = str(a, "to"), why = clip(str(a, "x"), 60);
                long v = amount(a, "a");
                if (v <= 0) return "Indiquez un montant.";
                if (to.isEmpty() || to.equals(id) || !known(p, to)) return "Destinataire inconnu.";
                if (balance(s, id) < v) return "Solde insuffisant.";
                if (!move(s, id, to, v, "Virement à " + nameOf(s, to) + (why.isEmpty() ? "" : " · " + why), "Virement de " + nameOf(s, id) + (why.isEmpty() ? "" : " · " + why))) return "Virement impossible.";
                tell(online(s, to), "+" + fmt(v) + " de " + nameOf(s, id) + (why.isEmpty() ? "" : " · " + why), true);
                tell(p, "Virement de " + fmt(v) + " à " + nameOf(s, to) + " effectué.", false);
                return null;
            }
            case "bank.ask" -> {
                String to = str(a, "to");
                long v = amount(a, "a");
                if (v <= 0) return "Indiquez un montant.";
                if (to.equals(id) || !known(p, to)) return "Destinataire inconnu.";
                int mine = 0;
                for (JsonElement e : d.bills()) if (str(e.getAsJsonObject(), "from").equals(id)) mine++;
                if (mine >= 20) return "Trop de demandes de paiement en attente.";
                JsonObject b = new JsonObject();
                b.addProperty("id", d.nextId("F")); b.addProperty("from", id); b.addProperty("to", to); b.addProperty("a", v); b.addProperty("x", clip(str(a, "x"), 60));
                b.addProperty("t", System.currentTimeMillis());
                d.bills().add(b);
                d.setDirty();
                tell(online(s, to), nameOf(s, id) + " vous demande " + fmt(v) + " (puce › Banque).", true);
                return null;
            }
            case "bank.bill" -> {
                for (int i = 0; i < d.bills().size(); i++) {
                    JsonObject b = d.bills().get(i).getAsJsonObject();
                    if (!str(b, "id").equals(str(a, "id")) || !str(b, "to").equals(id)) continue;
                    String from = str(b, "from"), why = str(b, "x");
                    long v = b.get("a").getAsLong();
                    if (ChipData.bool(a, "ok")) {
                        if (balance(s, id) < v) return "Solde insuffisant.";
                        if (!move(s, id, from, v, "Paiement à " + nameOf(s, from) + (why.isEmpty() ? "" : " · " + why), "Paiement de " + nameOf(s, id) + (why.isEmpty() ? "" : " · " + why))) return "Paiement impossible.";
                        tell(online(s, from), "+" + fmt(v) + " : " + nameOf(s, id) + " a réglé votre demande.", true);
                    } else tell(online(s, from), nameOf(s, id) + " a refusé votre demande de " + fmt(v) + ".", false);
                    d.bills().remove(i);
                    d.setDirty();
                    return null;
                }
                return "Demande introuvable.";
            }
            case "bank.group" -> {   // dépôt (montant positif) ou retrait (chef et adjoints)
                long v = amount(a, "a");
                boolean out = ChipData.bool(a, "out");
                if (v <= 0) return "Indiquez un montant.";
                if (!out && balance(s, id) < v) return "Solde insuffisant.";
                if (out && balance(s, id) + v > MAX) return "Plafond du compte atteint.";
                String err = Work.treasury(p, str(a, "id"), out ? -v : v);
                if (err != null) return err;
                add(s, id, out ? v : -v, (out ? "Retrait de la caisse " : "Dépôt dans la caisse ") + Work.groupName(s, str(a, "id")));
                return null;
            }
            case "shop.buy" -> {
                String[] k = str(a, "k").split(":");
                int i, j;
                try { i = Integer.parseInt(k[0]); j = Integer.parseInt(k[1]); } catch (Exception e) { return "Article introuvable."; }
                if (i < 0 || i >= EcoConfig.shops.size() || j < 0 || j >= EcoConfig.shops.get(i).articles().size()) return "Article introuvable.";
                EcoConfig.Shop sh = EcoConfig.shops.get(i);
                EcoConfig.Article ar = sh.articles().get(j);
                Item it = item(ar.item());
                if (it == Items.AIR) return "Article introuvable.";
                if (left(d, i, j, ar) == 0) return "Rupture de stock.";
                if (Parcels.full(s, id)) return "Trop de colis en attente : retirez-les d'abord.";
                ItemStack st = new ItemStack(it, ar.count());
                if (ar.price() > 0 && !add(s, id, -ar.price(), sh.name() + " · " + ar.count() + " × " + fr.wecraft.rebirth.util.Noms.de(st))) return "Solde insuffisant.";
                if (ar.stock() >= 0) {
                    String key = sh.name() + "|" + ar.item() + "|" + j;
                    d.stock().addProperty(key, (d.stock().has(key) ? d.stock().get(key).getAsInt() : 0) + 1);
                    d.setDirty();
                }
                note = Parcels.ship(p, id, st, sh.name());
                return null;
            }
            case "shop.sell" -> {
                long v = amount(a, "a");
                if (v <= 0) return "Indiquez un prix.";
                ItemStack h = p.getMainHandItem();
                if (h.isEmpty()) return "Prenez en main l'objet à vendre.";
                if (!Identity.sellable(h)) return "Une puce ne se vend pas ici.";
                String group = str(a, "group");
                if (!group.isEmpty() && Work.rankIn(p, group) == null) return "Vous n'êtes pas membre de ce groupe.";
                int mine = 0;
                for (JsonElement e : d.ads()) if (str(e.getAsJsonObject(), "by").equals(id)) mine++;
                if (mine >= ADS_EACH) return "Vous avez déjà " + ADS_EACH + " annonces.";
                if (d.ads().size() >= ADS) return "Le Store est plein.";
                JsonObject x = new JsonObject();
                String ad = d.nextId("A");
                x.addProperty("id", ad); x.addProperty("by", id); x.addProperty("price", v); x.addProperty("x", clip(str(a, "x"), 80)); x.addProperty("t", System.currentTimeMillis());
                if (!group.isEmpty()) { x.addProperty("group", group); x.addProperty("gname", Work.groupName(s, group)); }
                x.addProperty("from", System.currentTimeMillis() + EcoConfig.delivery * 500L);
                d.goods.put(ad, h.copy());
                Parcels.collect(p, h);
                fr.wecraft.rebirth.staff.Moderation.check(p, "annonce du Store", "", "", str(x, "x"));
                note = "Un drone vient chercher l'objet ; l'annonce paraît dès son passage.";
                p.getInventory().setItem(p.getInventory().selected, ItemStack.EMPTY);
                d.ads().add(x);
                d.setDirty();
                return null;
            }
            case "shop.ad" -> {   // acheter, ou reprendre sa propre annonce
                for (int i = 0; i < d.ads().size(); i++) {
                    JsonObject x = d.ads().get(i).getAsJsonObject();
                    if (!str(x, "id").equals(str(a, "id"))) continue;
                    ItemStack g = d.goods.get(str(x, "id"));
                    if (g == null) return "Annonce introuvable.";
                    String by = str(x, "by"), group = str(x, "group");
                    long v = x.get("price").getAsLong();
                    String what = g.getCount() + " × " + fr.wecraft.rebirth.util.Noms.de(g);
                    boolean mine = by.equals(id);
                    if (Parcels.full(s, id)) return "Trop de colis en attente : retirez-les d'abord.";
                    if (!mine && x.has("from") && x.get("from").getAsLong() > System.currentTimeMillis()) return "L'objet n'est pas encore au Store.";
                    if (!mine && a.has("price") && amount(a, "price") != v) return "Le prix a changé : regardez l'annonce.";
                    if (!mine) {
                        if (balance(s, id) < v) return "Solde insuffisant.";
                        if (!group.isEmpty() && Work.groupName(s, group) != null) {
                            String err = Work.treasuryAdd(s, group, v, "Vente de " + what + " à " + nameOf(s, id));
                            if (err != null) return err;
                            add(s, id, -v, "Achat à " + str(x, "gname") + " · " + what);
                        } else if (!move(s, id, by, v, "Achat à " + nameOf(s, by) + " · " + what, "Vente à " + nameOf(s, id) + " · " + what)) return "Achat impossible.";
                        tell(online(s, by), "Vendu : " + what + " pour " + fmt(v) + ".", true);
                    }
                    d.goods.remove(str(x, "id"));
                    d.ads().remove(i);
                    d.setDirty();
                    note = Parcels.ship(p, id, g, mine ? "Annonce retirée" : "Annonce de " + (group.isEmpty() ? nameOf(s, by) : str(x, "gname")));
                    return null;
                }
                return "Annonce déjà partie.";
            }
            default -> { return "Action inconnue."; }
        }
    }

    /** Peut-on payer cette personne : un contact, ou quelqu'un tout près. */
    private static boolean known(ServerPlayer p, String to) {
        if (Identity.knownContacts(p).containsKey(to)) return true;
        ServerPlayer q = online(p.server, to);
        return q != null && q.level() == p.level() && q.distanceTo(p) <= NEAR * 2;
    }

    /* ============================================================ commandes du staff */

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent e) { EcoConfig.load(); }

    private static int each(CommandSourceStack src, Collection<ServerPlayer> ps, BiFunction<ServerPlayer, String, String> f) {
        int n = 0;
        for (ServerPlayer p : ps) {
            String id = pid(p);
            if (id == null) { src.sendFailure(Component.literal(Identity.rpName(p.server, p.getUUID()) + " n'a pas de puce valide : pas de compte.")); continue; }
            String r = f.apply(p, id);
            src.sendSuccess(() -> Component.literal(r).withStyle(ChatFormatting.GREEN), true);
            n++;
        }
        return n;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        var money = Commands.literal("argent");
        money.then(Commands.literal("recharger").executes(c -> { String r = EcoConfig.load(); c.getSource().sendSuccess(() -> Component.literal(r), true); return 1; }));
        money.then(Commands.literal("voir").then(Commands.argument("joueurs", EntityArgument.players()).executes(c ->
                each(c.getSource(), EntityArgument.getPlayers(c, "joueurs"), (p, id) -> {
                    EcoConfig.Tier t = EcoConfig.tier(str(account(p.server, id), "tier"));
                    return nameOf(p.server, id) + " : " + fmt(balance(p.server, id)) + (t == null ? "" : " · " + t.name());
                }))));
        money.then(Commands.literal("prime").then(Commands.argument("joueurs", EntityArgument.players()).then(Commands.argument("montant", LongArgumentType.longArg(1, MAX))
                .executes(c -> bonus(c.getSource(), EntityArgument.getPlayers(c, "joueurs"), LongArgumentType.getLong(c, "montant"), "Prime"))
                .then(Commands.argument("motif", StringArgumentType.greedyString()).executes(c -> bonus(c.getSource(), EntityArgument.getPlayers(c, "joueurs"), LongArgumentType.getLong(c, "montant"), StringArgumentType.getString(c, "motif")))))));
        money.then(Commands.literal("retirer").then(Commands.argument("joueurs", EntityArgument.players()).then(Commands.argument("montant", LongArgumentType.longArg(1, MAX)).executes(c -> {
            long v = LongArgumentType.getLong(c, "montant");
            return each(c.getSource(), EntityArgument.getPlayers(c, "joueurs"), (p, id) -> {
                long w = Math.min(v, balance(p.server, id));
                add(p.server, id, -w, "Prélèvement");
                tell(p, "Prélèvement de " + fmt(w) + ".", false);
                return nameOf(p.server, id) + " : −" + fmt(w) + " (solde " + fmt(balance(p.server, id)) + ")";
            });
        }))));
        money.then(Commands.literal("fixer").then(Commands.argument("joueurs", EntityArgument.players()).then(Commands.argument("montant", LongArgumentType.longArg(0, MAX)).executes(c -> {
            long v = LongArgumentType.getLong(c, "montant");
            return each(c.getSource(), EntityArgument.getPlayers(c, "joueurs"), (p, id) -> { add(p.server, id, v - balance(p.server, id), "Régularisation du compte"); return nameOf(p.server, id) + " : " + fmt(v); });
        }))));
        money.then(Commands.literal("niveau").then(Commands.argument("joueurs", EntityArgument.players()).then(Commands.argument("niveau", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(java.util.stream.Stream.of("base"), EcoConfig.tiers.stream().map(EcoConfig.Tier::key)), b))
                .executes(c -> {
                    String key = StringArgumentType.getString(c, "niveau");
                    EcoConfig.Tier t = EcoConfig.tier(key);
                    if (t == null && !key.equals("base")) { c.getSource().sendFailure(Component.literal("Niveau inconnu : " + key)); return 0; }
                    return each(c.getSource(), EntityArgument.getPlayers(c, "joueurs"), (p, id) -> {
                        JsonObject acc = account(p.server, id);
                        EcoConfig.Tier old = EcoConfig.tier(str(acc, "tier"));
                        long diff = (t == null ? EcoConfig.start : t.start()) - (old == null ? EcoConfig.start : old.start());
                        acc.addProperty("tier", t == null ? "" : t.key());
                        add(p.server, id, Math.max(diff, -balance(p.server, id)), "Situation : " + (t == null ? "de base" : t.name()));
                        return nameOf(p.server, id) + " : " + (t == null ? "niveau de base" : t.name()) + ", solde " + fmt(balance(p.server, id));
                    });
                }))));
        money.then(Commands.literal("reappro").executes(c -> {
            EcoData d = EcoData.get(c.getSource().getServer());
            d.root.add("stock", new JsonObject()); d.setDirty();
            c.getSource().sendSuccess(() -> Component.literal("Boutiques de bord réapprovisionnées."), true);
            return 1;
        }));
        e.getDispatcher().register(Commands.literal("rebirth").requires(s -> s.hasPermission(2)).then(money));
    }

    private static int bonus(CommandSourceStack src, Collection<ServerPlayer> ps, long v, String why) {
        return each(src, ps, (p, id) -> {
            if (!add(p.server, id, v, why)) return nameOf(p.server, id) + " : plafond du compte atteint.";
            tell(p, "+" + fmt(v) + " · " + why, true);
            return nameOf(p.server, id) + " : +" + fmt(v) + " (" + why + ")";
        });
    }

    /** Auto-test : un virement conserve l'argent, un compte ne passe jamais sous zéro. */
    public static String selfTest(MinecraftServer s) {
        String a = "00000000-0000-0000-0000-00000000e001", b = "00000000-0000-0000-0000-00000000e002";
        EcoData d = EcoData.get(s);
        try {
            long t0 = balance(s, a) + balance(s, b);
            if (!move(s, a, b, 300, "t", "t") || balance(s, a) + balance(s, b) != t0) return "virement";
            if (move(s, a, b, MAX, "t", "t") || add(s, a, -MAX, "t") || move(s, a, b, -5, "t", "t")) return "découvert accepté";
            if (balance(s, a) != EcoConfig.start - 300) return "solde";
            if (EcoConfig.tiers.size() != 6) return "niveaux " + EcoConfig.tiers.size();
            EcoData r = EcoData.load(d.save(new net.minecraft.nbt.CompoundTag(), s.registryAccess()), s.registryAccess());
            if (!r.accounts().has(a)) return "sauvegarde";
            return null;
        } finally { d.accounts().remove(a); d.accounts().remove(b); }
    }
}
