package fr.wecraft.rebirth.health;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Maladies paramétrables depuis le site (page « Maladies ») et posées sur des planètes : on les attrape blessé par un
 * être vivant de la planète (bête ou plante), en respirant son air sans casque, ou au contact d'un malade contagieux.
 * Chaque maladie a ses stades (durée, symptômes, contagiosité) et un traitement mis au point au labo.
 */
public final class Diseases {
    private Diseases() {}

    public static final class Stage {
        public String name = "";
        public int duration = 600;
        public final List<String> symptoms = new ArrayList<>();
        /** Chance de contaminer un voisin non protégé (≤ 3 blocs), toutes les 20 s. */
        public double contagion;
    }

    public static final class Def {
        public String id, name = "", pathogen = "virus", morphology = "", description = "";
        /** Ce qui la fait naître à bord : promiscuite, eau, air, nourriture, serre, cryo, cadavre ; vide : seulement sur ses planètes. */
        public String bord = "";
        public final List<String> planets = new ArrayList<>();
        /** Chances : par blessure d'un être vivant de la planète, par minute d'air respiré sans protection, par contact. */
        public double wound = 0.1, air = 0.02, contact = 1;
        public final List<Stage> stages = new ArrayList<>();
        /** Mortelle au terme du dernier stade si non traitée ; sinon guérison spontanée (avec immunité). */
        public boolean lethal;
        /** Secondes de traitement pour guérir. */
        public int cure = 300;

        /** Comment on l'attrape, en clair. */
        public String transmission() {
            List<String> l = new ArrayList<>();
            double c = 0;
            for (Stage s : stages) c = Math.max(c, s.contagion * contact);
            if (c >= 0.06) l.add("très contagieuse d'une personne à l'autre"); else if (c >= 0.02) l.add("contagieuse au contact"); else l.add("ne passe pas d'une personne à l'autre");
            if (air > 0) l.add("dans l'air de sa planète");
            if (wound > 0) l.add("par morsure ou griffure");
            switch (bord) {
                case "promiscuite" -> l.add("naît dans une pièce bondée"); case "eau" -> l.add("naît dans l'eau des réserves"); case "air" -> l.add("naît dans l'air vicié et les gaines");
                case "nourriture" -> l.add("naît des repas mal conservés"); case "serre" -> l.add("naît dans les cultures"); case "cryo" -> l.add("naît d'un mauvais réveil de cryogénie");
                case "cadavre" -> l.add("naît près des corps sans sépulture"); default -> {}
            }
            return String.join(", ", l);
        }
    }

    /** Symptômes reconnus et leur libellé. */
    public static final Map<String, String> SYMPTOMS = new LinkedHashMap<>();
    static {
        SYMPTOMS.put("toux", "Toux"); SYMPTOMS.put("fievre", "Fièvre"); SYMPTOMS.put("fatigue", "Fatigue");
        SYMPTOMS.put("faiblesse", "Faiblesse musculaire"); SYMPTOMS.put("nausee", "Nausées"); SYMPTOMS.put("vertiges", "Vertiges");
        SYMPTOMS.put("hemorragie", "Hémorragies"); SYMPTOMS.put("douleur", "Douleurs"); SYMPTOMS.put("hallucinations", "Hallucinations");
        SYMPTOMS.put("dyspnee", "Essoufflement"); SYMPTOMS.put("eruption", "Éruption cutanée");
        SYMPTOMS.put("frissons", "Frissons"); SYMPTOMS.put("somnolence", "Somnolence"); SYMPTOMS.put("crampes", "Crampes"); SYMPTOMS.put("acouphenes", "Bourdonnements d'oreille");
        SYMPTOMS.put("luminescence", "Peau luminescente"); SYMPTOMS.put("rouille", "Peau qui se métallise"); SYMPTOMS.put("euphorie", "Euphorie"); SYMPTOMS.put("cecite", "Vue voilée"); SYMPTOMS.put("faim", "Faim insatiable");
        SYMPTOMS.put("mort", "Défaillance");
    }

    private static volatile Map<String, Def> defs = defaults();

    public static Def def(String id) { return defs.get(id); }
    public static Map<String, Def> all() { return defs; }

    /** Définitions poussées par le site : elles s'ajoutent aux maladies intégrées et remplacent celles du même nom. */
    public static void configure(JsonObject o) {
        JsonObject d = o.has("defs") && o.get("defs").isJsonObject() ? o.getAsJsonObject("defs") : o;
        Map<String, Def> next = new LinkedHashMap<>(defaults());
        for (Map.Entry<String, JsonElement> e : d.entrySet()) {
            if (!e.getValue().isJsonObject()) continue;
            try { next.put(e.getKey(), parse(e.getKey(), e.getValue().getAsJsonObject())); } catch (RuntimeException ignored) {}
        }
        defs = next;
    }

    static Def parse(String id, JsonObject j) {
        Def d = new Def();
        d.id = id;
        d.name = str(j, "name", id); d.pathogen = str(j, "pathogen", "virus"); d.morphology = str(j, "morphology", ""); d.description = str(j, "description", "");
        if (j.has("planets")) j.getAsJsonArray("planets").forEach(x -> d.planets.add(x.getAsString()));
        d.wound = num(j, "wound", 0.1); d.air = num(j, "air", 0.02); d.contact = num(j, "contact", 1);
        d.bord = str(j, "bord", "");
        d.lethal = j.has("lethal") && j.get("lethal").getAsBoolean();
        d.cure = (int) num(j, "cure", 300);
        if (j.has("stages")) for (JsonElement se : j.getAsJsonArray("stages")) {
            JsonObject s = se.getAsJsonObject();
            Stage st = new Stage();
            st.name = str(s, "name", ""); st.duration = (int) Math.max(20, num(s, "duration", 600)); st.contagion = num(s, "contagion", 0);
            if (s.has("symptoms")) s.getAsJsonArray("symptoms").forEach(x -> st.symptoms.add(x.getAsString()));
            d.stages.add(st);
        }
        if (d.stages.isEmpty()) d.stages.add(new Stage());
        return d;
    }

    private static String str(JsonObject o, String k, String def) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : def; }
    private static double num(JsonObject o, String k, double def) { return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsDouble() : def; }

    /** Maladies intégrées (data/rebirth/maladies.json, écrit par tools/maladies.py). */
    static Map<String, Def> defaults() {
        Map<String, Def> m = new LinkedHashMap<>();
        try (var in = Diseases.class.getResourceAsStream("/data/rebirth/maladies.json"); var r = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
            for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(r).getAsJsonObject().entrySet()) m.put(e.getKey(), parse(e.getKey(), e.getValue().getAsJsonObject()));
        } catch (Exception ex) { fr.wecraft.rebirth.RebirthMod.LOGGER.error("Maladies intégrées illisibles : {}", ex.toString()); }
        return m;
    }

    /* ------------------------------------------------------------ contamination */

    static boolean onPlanet(Def d, ServerLevel level) {
        String dim = level.dimension().location().toString();
        for (String p : d.planets) if (dim.equals(p) || dim.endsWith(p) || dim.endsWith("planet_" + p)) return true;
        return false;
    }

    /** Part des contaminations qui passent au travers de ce que porte cette personne (combinaison, état de celle-ci). */
    static double leak(Player p, boolean air) { return 1 - fr.wecraft.rebirth.suit.SuitKind.protection(p, air); }

    public static boolean infect(ServerPlayer p, String id, String how) {
        BodyState b = Health.body(p);
        Def d = defs.get(id);
        if (d == null || b.infections.containsKey(id)) return false;
        MedBase base = MedBase.get(p.server);
        int v = base.entry(id).variant;
        // immunisé (guérison ou vaccin) contre une souche plus ancienne : la protection n'est plus que de moitié
        if (b.immune.contains(id) && (b.immuneTo(id) >= v || p.getRandom().nextBoolean())) return false;
        BodyState.Infection inf = new BodyState.Infection();
        inf.variant = v;
        b.infections.put(id, inf);
        b.dirty = true;
        if (base.infected(id)) MedBase.news(p.serverLevel(), p.blockPosition(), "La souche de " + base.name(id) + " a muté : le traitement actuel n'agit plus qu'à moitié.");
        fr.wecraft.rebirth.RebirthMod.LOGGER.info("[Santé] {} contracte {} ({}).", p.getGameProfile().getName(), d.name, how);
        return true;
    }

    /** Blessure par un être vivant (ou une plante) de la planète. */
    static void onHurt(ServerPlayer p, DamageSource s) {
        boolean living = s.getEntity() instanceof LivingEntity && !(s.getEntity() instanceof Player);
        boolean plant = s.is(DamageTypes.CACTUS) || s.is(DamageTypes.SWEET_BERRY_BUSH);
        if (!living && !plant) {
            // un malade qui frappe transmet aussi
            if (s.getEntity() instanceof ServerPlayer src) for (var e : Health.body(src).infections.entrySet()) {
                Def d = defs.get(e.getKey()); if (d == null) continue;
                Stage st = d.stages.get(Math.min(e.getValue().stage, d.stages.size() - 1));
                if (st.contagion > 0 && p.getRandom().nextDouble() < st.contagion * 3 * d.contact * leak(p, false)) infect(p, d.id, "contact");
            }
            return;
        }
        ServerLevel l = p.serverLevel();
        for (Def d : defs.values()) if (onPlanet(d, l) && p.getRandom().nextDouble() < d.wound * leak(p, false)) infect(p, d.id, plant ? "plante" : "blessure");
    }

    /* ------------------------------------------------------------ évolution, chaque seconde */

    static void tick(ServerPlayer p, BodyState b) {
        RandomSource r = p.getRandom();
        ServerLevel l = p.serverLevel();
        // Air de la planète (toutes les 20 s), hors pièce pressurisée du vaisseau
        if (p.tickCount % 400 == 0) {
            for (Def d : defs.values()) if (d.air > 0 && onPlanet(d, l) && r.nextDouble() < d.air / 3 * leak(p, true)) infect(p, d.id, "air");
        }
        if (b.infections.isEmpty()) return;
        var it = b.infections.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Def d = defs.get(e.getKey());
            BodyState.Infection inf = e.getValue();
            if (d == null) { it.remove(); b.dirty = true; continue; }
            Stage st = d.stages.get(Math.min(inf.stage, d.stages.size() - 1));
            // Traitement : la maladie n'avance plus, puis recule
            if (inf.treated > 0) {
                inf.treated--; if (!inf.weak || p.tickCount % 40 == 0) inf.cureProgress++;
                if (inf.cureProgress >= d.cure) {
                    it.remove(); b.immunize(d.id, inf.variant); b.dirty = true;
                    p.displayClientMessage(Component.literal("Vous vous sentez guéri.").withStyle(ChatFormatting.GREEN), false);
                    continue;
                }
            } else if (++inf.seconds >= st.duration) {
                inf.seconds = 0;
                if (inf.stage + 1 < d.stages.size()) {
                    inf.stage++; b.dirty = true;
                    if (st.symptoms.isEmpty() && !d.stages.get(inf.stage).symptoms.isEmpty()) p.displayClientMessage(Component.literal("Vous ne vous sentez pas bien. L'infirmerie peut vous examiner.").withStyle(ChatFormatting.GOLD), false);
                }
                else if (d.lethal && st.symptoms.contains("mort")) {
                    p.hurt(p.damageSources().source(DamageTypes.WITHER), Float.MAX_VALUE);
                    return;
                } else { it.remove(); b.immunize(d.id, inf.variant); b.dirty = true; continue; }
            }
            boolean eased = inf.treated > 0;
            for (String sym : st.symptoms) symptom(p, b, sym, r, eased);
            // Contagion (toutes les 20 s)
            if (st.contagion > 0 && p.tickCount % 400 == 0) spread(p, d, st.contagion, 3);
        }
    }

    /** Contagion : proches, et plus faiblement toute la pièce (l'air y circule). */
    static void spread(ServerPlayer src, Def d, double chance, double radius) {
        var cm = fr.wecraft.rebirth.atmosphere.CompartmentManager.get(src.serverLevel());
        var room = cm.at(src.blockPosition());
        for (ServerPlayer o : src.serverLevel().players()) {
            if (o == src || o.isCreative() || o.isSpectator()) continue;
            if (o.distanceToSqr(src) > radius * radius) {
                if (room != null && d.contact > 0 && o.distanceToSqr(src) < 24 * 24 && cm.at(o.blockPosition()) == room && o.getRandom().nextDouble() < chance * d.contact * 0.2 * leak(o, true)) infect(o, d.id, "air de la pièce");
                continue;
            }
            if (o.getRandom().nextDouble() < chance * d.contact * leak(o, true)) infect(o, d.id, "contagion");
        }
    }

    static void symptom(ServerPlayer p, BodyState b, String s, RandomSource r, boolean eased) {
        float k = eased ? 0.4f : 1f;
        switch (s) {
            case "toux" -> {
                if (r.nextFloat() < 0.12f * k) {
                    p.level().playSound(null, p.blockPosition(), fr.wecraft.rebirth.registry.ModSounds.COUGH.get(), SoundSource.PLAYERS, 0.9f, 0.9f + r.nextFloat() * 0.2f);
                    p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.WHITE_ASH, p.getX(), p.getEyeY() - 0.1, p.getZ(), 12, 0.15, 0.1, 0.15, 0.02);
                    for (var e : b.infections.entrySet()) { Def d = defs.get(e.getKey()); if (d != null) { Stage st = d.stages.get(Math.min(e.getValue().stage, d.stages.size() - 1)); if (st.contagion > 0) spread(p, d, st.contagion * 0.5, 4); } }
                }
            }
            case "fievre" -> { Health.effect(p, MobEffects.HUNGER, 0); if (r.nextFloat() < 0.03f * k) Health.effect(p, MobEffects.CONFUSION, 0, 100); }
            case "fatigue" -> { if (!eased) Health.effect(p, MobEffects.MOVEMENT_SLOWDOWN, 0); Health.effect(p, MobEffects.DIG_SLOWDOWN, 0); }
            case "faiblesse" -> Health.effect(p, MobEffects.WEAKNESS, 0);
            case "nausee" -> { if (r.nextFloat() < 0.05f * k) { Health.effect(p, MobEffects.CONFUSION, 0, 160); p.getFoodData().setFoodLevel(Math.max(0, p.getFoodData().getFoodLevel() - 2)); } }
            case "vertiges" -> { if (r.nextFloat() < 0.04f * k) Health.effect(p, MobEffects.BLINDNESS, 0, 40); }
            case "hemorragie" -> { if (r.nextFloat() < 0.012f * k) { Health.bleedMore(b, BodyPart.VALUES[r.nextInt(BodyPart.VALUES.length)]); b.dirty = true; } }
            case "douleur" -> { if (r.nextFloat() < 0.05f * k && b.morphine <= 0) { Health.hit(b, BodyPart.TORSO, 0.3f); b.dirty = true; } }
            case "hallucinations" -> {
                if (r.nextFloat() < 0.04f * k) {
                    Health.effect(p, MobEffects.DARKNESS, 0, 120);
                    p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.Holder.direct(net.minecraft.sounds.SoundEvents.AMBIENT_CAVE.value()),
                            SoundSource.AMBIENT, p.getX() + r.nextInt(9) - 4, p.getY(), p.getZ() + r.nextInt(9) - 4, 0.8f, 0.7f, r.nextLong()));
                }
            }
            case "dyspnee" -> { p.setSprinting(false); if (!eased) Health.effect(p, MobEffects.MOVEMENT_SLOWDOWN, 0); if (r.nextFloat() < 0.1f) p.setAirSupply(Math.max(0, p.getAirSupply() - 40)); }
            case "eruption" -> { if (r.nextFloat() < 0.03f) p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY() + 1, p.getZ(), 6, 0.25, 0.4, 0.25, 0); }
            case "frissons" -> { if (r.nextFloat() < 0.5f * k) p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() - 5, p.getTicksFrozen() + 50)); }
            case "somnolence" -> { if (r.nextFloat() < 0.03f * k) { Health.effect(p, MobEffects.DARKNESS, 0, 90); Health.effect(p, MobEffects.MOVEMENT_SLOWDOWN, 3, 60); } }
            case "crampes" -> { if (r.nextFloat() < 0.05f * k) { p.setSprinting(false); Health.effect(p, MobEffects.MOVEMENT_SLOWDOWN, 4, 30); p.displayClientMessage(Component.literal("Une crampe vous cloue sur place.").withStyle(ChatFormatting.GRAY), true); } }
            case "acouphenes" -> { if (r.nextFloat() < 0.06f * k) p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.Holder.direct(net.minecraft.sounds.SoundEvents.BEACON_AMBIENT),
                    SoundSource.AMBIENT, p.getX() + r.nextInt(7) - 3, p.getEyeY(), p.getZ() + r.nextInt(7) - 3, 0.7f, 0.5f + r.nextFloat() * 0.3f, r.nextLong())); }
            case "luminescence" -> { if (!eased) Health.effect(p, MobEffects.GLOWING, 0, 60); if (r.nextFloat() < 0.2f) p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.GLOW, p.getX(), p.getY() + 1, p.getZ(), 3, 0.3, 0.5, 0.3, 0); }
            case "rouille" -> { Health.effect(p, MobEffects.MOVEMENT_SLOWDOWN, eased ? 0 : 1); if (!eased) Health.effect(p, MobEffects.DAMAGE_RESISTANCE, 0);
                if (r.nextFloat() < 0.05f) p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.COPPER_STEP, SoundSource.PLAYERS, 0.8f, 0.6f); }
            case "euphorie" -> { Health.effect(p, MobEffects.MOVEMENT_SPEED, 0); Health.effect(p, MobEffects.JUMP, 0); p.causeFoodExhaustion(0.25f * k); }
            case "cecite" -> { if (r.nextFloat() < 0.10f * k) Health.effect(p, MobEffects.DARKNESS, 0, 100); if (r.nextFloat() < 0.03f * k) Health.effect(p, MobEffects.BLINDNESS, 0, 50); }
            case "faim" -> { p.causeFoodExhaustion(0.35f * k); Health.effect(p, MobEffects.HUNGER, eased ? 0 : 1); }
            default -> {}
        }
    }

    /* ------------------------------------------------------------ affichage */

    /** Ce que ressent le patient (libellés). */
    public static List<String> symptoms(BodyState b) {
        Set<String> out = new LinkedHashSet<>();
        for (var e : b.infections.entrySet()) {
            Def d = defs.get(e.getKey()); if (d == null) continue;
            for (String s : d.stages.get(Math.min(e.getValue().stage, d.stages.size() - 1)).symptoms) out.add(SYMPTOMS.getOrDefault(s, s));
        }
        return new ArrayList<>(out);
    }

    public static double bodyTemp(BodyState b) {
        double t = 36.8;
        for (var e : b.infections.entrySet()) {
            Def d = defs.get(e.getKey()); if (d == null) continue;
            if (d.stages.get(Math.min(e.getValue().stage, d.stages.size() - 1)).symptoms.contains("fievre")) t = Math.max(t, e.getValue().treated > 0 ? 38.1 : 39.4);
        }
        if (b.blood < 2900) t -= 0.8;
        return Math.round(t * 10) / 10.0;
    }

    /** Ordres du site : disease.cure / disease.infect {uuid, disease}. */
    public static String command(JsonObject c) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return "Serveur indisponible";
        ServerPlayer p = server.getPlayerList().getPlayer(java.util.UUID.fromString(c.get("uuid").getAsString()));
        if (p == null) return "Joueur hors ligne";
        String id = c.has("disease") ? c.get("disease").getAsString() : "";
        BodyState b = Health.body(p);
        switch (c.get("type").getAsString()) {
            case "disease.cure" -> { if (id.isEmpty()) b.infections.clear(); else b.infections.remove(id); }
            case "disease.infect" -> { if (!infect(p, id, "ordre du site")) return "Maladie inconnue, déjà présente ou joueur immunisé"; }
            case "disease.immunity" -> { b.immune.remove(id); b.immuneVar.remove(id); }
            default -> { return "Commande inconnue"; }
        }
        b.dirty = true;
        Health.sync(p);
        return null;
    }

    /** Liste pour le site (catalogue des symptômes). */
    public static JsonArray symptomCatalog() {
        JsonArray a = new JsonArray();
        for (var e : SYMPTOMS.entrySet()) { JsonObject o = new JsonObject(); o.addProperty("id", e.getKey()); o.addProperty("name", e.getValue()); a.add(o); }
        return a;
    }
}
