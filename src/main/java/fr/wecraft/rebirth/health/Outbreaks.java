package fr.wecraft.rebirth.health;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.brigadier.arguments.StringArgumentType;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Foyers de maladie à bord, sans intervention du staff : selon l'état du vaisseau (pièces bondées, air vicié, corps sans
 * sépulture…), quelqu'un tombe malade de temps en temps. Le labo a ainsi toujours de quoi faire, et un vaisseau bien tenu
 * en a moins. Fréquence : config « foyersParHeure » (0 : aucun).
 */
public final class Outbreaks {
    private Outbreaks() {}

    private static int ticks;

    public static void onTick(ServerTickEvent.Post e) {
        if (++ticks % 20 == 0 && (!HOT.isEmpty() || !WATCH.isEmpty())) hotTick(e.getServer());
        if (ticks % 1200 != 0) return;
        MinecraftServer s = e.getServer();
        double rate = RebirthConfig.OUTBREAKS_PER_HOUR.get();
        List<ServerPlayer> crew = crew(s);
        if (rate <= 0 || crew.size() < RebirthConfig.OUTBREAK_MIN_PLAYERS.get()) return;
        long sick = crew.stream().filter(p -> !Health.body(p).infections.isEmpty()).count();
        if (sick * 4 >= crew.size()) return;   // un quart de l'équipage malade : assez de travail comme ça
        if (s.overworld().random.nextDouble() < rate / 60) start(s, null);
    }

    private static List<ServerPlayer> crew(MinecraftServer s) {
        List<ServerPlayer> l = new ArrayList<>();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (!p.isCreative() && !p.isSpectator() && p.isAlive() && !fr.wecraft.rebirth.nav.PlanetEnv.isPlanet(p.serverLevel())) l.add(p);
        return l;
    }

    /** Ouvre un foyer (maladie choisie selon l'état du bord si {@code id} est nul) ; renvoie ce qui s'est passé. */
    static String start(MinecraftServer s, @javax.annotation.Nullable String id) {
        List<ServerPlayer> crew = crew(s);
        if (crew.isEmpty()) return "Personne à contaminer à bord (les joueurs en créatif sont épargnés).";
        RandomSource r = s.overworld().random;
        ServerPlayer victim = crew.get(r.nextInt(crew.size()));
        if (id == null) {
            Map<Compartment, List<ServerPlayer>> rooms = new HashMap<>();
            ServerPlayer foul = null, dead = null;
            for (ServerPlayer p : crew) {
                Compartment c = CompartmentManager.get(p.serverLevel()).at(p.blockPosition());
                if (c != null) { rooms.computeIfAbsent(c, k -> new ArrayList<>()).add(p); if (fr.wecraft.rebirth.atmosphere.Environment.at(p.serverLevel(), p.blockPosition()).co2KPa() > 1.0) foul = p; }
                if (!p.serverLevel().getEntitiesOfClass(fr.wecraft.rebirth.coroner.CorpseEntity.class, p.getBoundingBox().inflate(12)).isEmpty()) dead = p;
            }
            List<ServerPlayer> crowd = rooms.values().stream().max(java.util.Comparator.comparingInt(List::size)).orElse(List.of());
            Map<String, Double> w = new LinkedHashMap<>();
            w.put("promiscuite", 0.4 + Math.max(0, crowd.size() - 4) * 0.5); w.put("air", foul != null ? 2.0 : 0.25); w.put("eau", 0.4); w.put("nourriture", 0.5);
            w.put("serre", 0.3); w.put("cryo", 0.15); w.put("cadavre", dead != null ? 3.0 : 0.0);
            String src = pick(w, r);
            List<Diseases.Def> l = Diseases.all().values().stream().filter(d -> d.bord.equals(src)).toList();
            if (l.isEmpty()) return "Aucune maladie pour cette source.";
            id = l.get(r.nextInt(l.size())).id;
            if (src.equals("air") && foul != null) victim = foul; else if (src.equals("cadavre")) victim = dead; else if (src.equals("promiscuite") && crowd.size() > 4) victim = crowd.get(r.nextInt(crowd.size()));
        }
        return Diseases.infect(victim, id, "foyer") ? Diseases.def(id).name + " : " + fr.wecraft.rebirth.identity.Identity.shipName(victim) + " vient de la contracter." : "Personne déjà malade ou immunisée, rien ne s'est déclaré.";
    }

    /* ---- « Virus à bord » (console) : une pièce contaminée, la première personne qui s'y trouve ou y entre l'attrape */
    private record Hot(java.util.UUID room, String disease) {}
    private static final List<Hot> HOT = new ArrayList<>();
    /** Maladies ouvertes par la console : la console apprend quand plus personne n'est malade. */
    private static final java.util.Set<String> WATCH = new java.util.HashSet<>();

    /** Contamine une pièce d'un virus pris au hasard (on), ou guérit tout le monde de ces virus. Renvoie un refus, ou null. */
    @javax.annotation.Nullable
    public static String virus(MinecraftServer s, @javax.annotation.Nullable Compartment room, boolean on) {
        if (!on) {
            HOT.clear();
            for (ServerPlayer p : s.getPlayerList().getPlayers()) if (Health.body(p).infections.keySet().removeAll(WATCH)) { Health.body(p).dirty = true; Health.sync(p); }
            WATCH.clear();
            return null;
        }
        if (room == null) return "Choisissez une pièce.";
        List<String> l = new ArrayList<>();
        for (Diseases.Def d : Diseases.all().values()) if (d.pathogen.equals("virus") && !d.bord.isEmpty() && !WATCH.contains(d.id)) l.add(d.id);
        if (l.isEmpty()) for (Diseases.Def d : Diseases.all().values()) if (d.pathogen.equals("virus")) l.add(d.id);
        if (l.isEmpty()) return "Aucun virus au catalogue.";
        String id = l.get(s.overworld().random.nextInt(l.size()));
        HOT.add(new Hot(room.id, id)); WATCH.add(id);
        return null;
    }

    private static void hotTick(MinecraftServer s) {
        HOT.removeIf(h -> {
            for (ServerPlayer p : crew(s)) {
                Compartment c = CompartmentManager.get(p.serverLevel()).at(p.blockPosition());
                if (c != null && c.id.equals(h.room()) && Diseases.infect(p, h.disease(), "virus à bord")) return true;
            }
            return false;
        });
        if (WATCH.isEmpty()) return;
        java.util.Set<String> live = new java.util.HashSet<>();
        for (Hot h : HOT) live.add(h.disease());
        for (ServerPlayer p : s.getPlayerList().getPlayers()) live.addAll(Health.body(p).infections.keySet());
        if (s.getPlayerList().getPlayers().isEmpty()) return;
        if (WATCH.removeIf(d -> !live.contains(d))) fr.wecraft.rebirth.damage.ConsoleFaults.done(s, "bio.pathogen", null, "plus personne n'est contaminé");
    }

    private static String pick(Map<String, Double> w, RandomSource r) {
        double t = w.values().stream().mapToDouble(d -> d).sum(), x = r.nextDouble() * t;
        for (var e : w.entrySet()) if ((x -= e.getValue()) <= 0) return e.getKey();
        return "promiscuite";
    }

    /** Microbes qu'un écouvillon ramasse sur ce bloc. */
    static List<String> swab(ServerLevel l, BlockPos at, RandomSource r) {
        List<String> out = new ArrayList<>();
        if (fr.wecraft.rebirth.nav.PlanetEnv.isPlanet(l)) return onPlanet(l, r, 0.4);
        BlockState st = l.getBlockState(at);
        String p = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
        String src = p.matches(".*(vent|duct|filter|grille|hvac|purifier|recycler).*") ? "air" : p.matches(".*(water|tap|sink|toilet|shower|cauldron).*") ? "eau"
                : p.matches(".*(crop|farm|wheat|carrot|potato|beet|dirt|compost|leaves|sapling|hydro|moss).*") ? "serre" : p.matches(".*(furnace|smoker|barrel|oven|kitchen|ration|table|compactor).*") ? "nourriture" : p.matches(".*(cryo|bed|pod).*") ? "cryo" : "promiscuite";
        for (Diseases.Def d : Diseases.all().values()) if (d.bord.equals(src) && r.nextDouble() < 0.3) out.add(d.id);
        return out;
    }

    static List<String> onPlanet(ServerLevel l, RandomSource r, double chance) {
        List<String> out = new ArrayList<>();
        for (Diseases.Def d : Diseases.all().values()) if (Diseases.onPlanet(d, l) && r.nextDouble() < chance) out.add(d.id);
        return out;
    }

    /* ============================================================ staff */

    public static void register(RegisterCommandsEvent e) {
        com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> ids = (c, b) -> SharedSuggestionProvider.suggest(Diseases.all().keySet(), b);
        e.getDispatcher().register(Commands.literal("maladie").requires(c -> c.hasPermission(2))
                .then(Commands.literal("liste").executes(c -> {
                    MedBase base = MedBase.get(c.getSource().getServer());
                    for (Diseases.Def d : Diseases.all().values()) {
                        MedBase.Entry m = base.entry(d.id);
                        int[] f = base.formula(d.id, m.variant);
                        say(c.getSource(), d.id + " · " + d.name + " (" + d.pathogen + ") · formule " + MedBase.AGENTS[f[0]] + " › " + MedBase.AGENTS[f[1]] + " › " + MedBase.AGENTS[f[2]] + (m.solved ? " · trouvée" : m.known ? " · identifiée" : ""));
                    }
                    return 1;
                }))
                .then(Commands.literal("foyer").executes(c -> say(c.getSource(), start(c.getSource().getServer(), null)))
                        .then(Commands.argument("maladie", StringArgumentType.word()).suggests(ids).executes(c -> say(c.getSource(), start(c.getSource().getServer(), StringArgumentType.getString(c, "maladie"))))))
                .then(Commands.literal("infecter").then(Commands.argument("joueur", EntityArgument.player()).then(Commands.argument("maladie", StringArgumentType.word()).suggests(ids).executes(c ->
                        say(c.getSource(), Diseases.infect(EntityArgument.getPlayer(c, "joueur"), StringArgumentType.getString(c, "maladie"), "commande") ? "Contaminé." : "Maladie inconnue, déjà présente, ou joueur immunisé.")))))
                .then(Commands.literal("guerir").then(Commands.argument("joueur", EntityArgument.player()).executes(c -> {
                    ServerPlayer p = EntityArgument.getPlayer(c, "joueur");
                    Health.body(p).infections.clear(); Health.body(p).dirty = true; Health.sync(p);
                    return say(c.getSource(), "Guéri.");
                }))));
    }

    private static int say(CommandSourceStack s, String m) { s.sendSuccess(() -> Component.literal(m).withStyle(ChatFormatting.AQUA), false); return 1; }

    public static void init() {
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(Outbreaks::onTick);
        bus.addListener(Outbreaks::register);
        RebirthMod.LOGGER.debug("Foyers de maladie actifs.");
    }
}
