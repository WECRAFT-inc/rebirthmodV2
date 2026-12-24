package fr.wecraft.rebirth.health;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Base médicale du vaisseau : ce que le labo sait de chaque pathogène, partagé par tous les appareils. Une recherche suit
 * toujours les mêmes étapes : prélever, observer au microscope (famille), cultiver dans le milieu de cette famille, trouver
 * au banc d'essais la suite de trois agents qui l'arrête, produire traitement et vaccin. La formule est propre à chaque
 * monde ; une souche qui a beaucoup circulé mute, et l'un de ses trois agents est à retrouver.
 */
public final class MedBase extends SavedData {
    /** Familles : id, milieu de culture, agent toujours présent dans la formule, ce qu'on voit au microscope. */
    public enum Family {
        VIRUS("virus", "Virus", 0, 0, "Minuscules boules hérissées, par paquets"),
        BACTERIE("bactérie", "Bactérie", 1, 1, "Bâtonnets ou billes, en chaînes, qui nagent"),
        CHAMPIGNON("champignon", "Champignon", 2, 2, "Filaments ramifiés et spores rondes"),
        PARASITE("parasite", "Parasite", 3, 3, "Un long corps annelé qui ondule"),
        PRION("prion", "Prion", 4, 4, "Des tuiles empilées, rien ne bouge"),
        NANITE("nanite", "Nanite", 5, 5, "Étoiles de métal reliées entre elles");
        public final String id, label, look; public final int medium, agent;
        Family(String i, String l, int m, int a, String k) { id = i; label = l; medium = m; agent = a; look = k; }
        public static Family of(String s) { for (Family f : values()) if (f.id.equals(s)) return f; return VIRUS; }
    }
    public static final String[] MEDIA = {"Cellules vivantes", "Gélose nutritive", "Bouillon sucré", "Sang frais", "Protéines pures", "Poudre de métal"};
    public static final String[] AGENTS = {"Virostat", "Cyclane", "Fongistat", "Vermicide", "Chaperon", "Chélateur"};
    /** Personnes infectées avant qu'une souche ne mute. */
    public static final int MUTATION = 14;

    public static final class Entry {
        public boolean seen, known, cult;
        public int variant, cases, since;
        /** Essais de la souche actuelle : trois agents, bien placés, mal placés. */
        public final List<int[]> tries = new ArrayList<>();
        public boolean solved, vaccine;
        public String by = "";
        /** Numéro d'ordre de découverte : nom de code tant que la famille n'est pas connue. */
        public int code;
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private long seed;
    private int next = 1;

    public static MedBase get(MinecraftServer s) {
        MedBase b = s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(MedBase::new, MedBase::load, null), "rebirth_medical");
        b.seed = s.overworld().getSeed();
        return b;
    }

    public Entry entry(String id) { return entries.computeIfAbsent(id, k -> new Entry()); }
    public Map<String, Entry> all() { return entries; }

    /** Première rencontre au labo : le pathogène entre dans la base sous un nom de code. */
    public Entry seen(String id) {
        Entry e = entry(id);
        if (!e.seen) { e.seen = true; e.code = next++; setDirty(); }
        return e;
    }

    public String name(String id) {
        Diseases.Def d = Diseases.def(id);
        Entry e = entries.get(id);
        return e != null && e.known && d != null ? d.name : "Agent inconnu PX-" + String.format("%02d", e == null ? 0 : e.code);
    }

    public static Family family(String id) { Diseases.Def d = Diseases.def(id); return Family.of(d == null ? "virus" : d.pathogen); }

    /* ============================================================ formule */

    /** Les trois agents, dans l'ordre d'administration, qui arrêtent cette souche. */
    public int[] formula(String id, int variant) {
        Random r = new Random(seed * 31 + id.hashCode() * 0x9E3779B97F4A7C15L);
        r.nextInt();
        int lead = family(id).agent, at = r.nextInt(3);
        int[] f = {-1, -1, -1};
        f[at] = lead;
        for (int i = 0; i < 3; i++) if (f[i] < 0) { int a; do a = r.nextInt(6); while (has(f, a)); f[i] = a; }
        for (int v = 0; v < variant; v++) {   // mutation : un agent autre que celui de la famille est remplacé
            int slot; do slot = r.nextInt(3); while (slot == at);
            int a; do a = r.nextInt(6); while (has(f, a));
            f[slot] = a;
        }
        return f;
    }

    private static boolean has(int[] f, int a) { return f[0] == a || f[1] == a || f[2] == a; }

    /** Essai au banc : {bien placés, présents mais mal placés}. */
    public int[] test(String id, int a, int b, int c) {
        Entry e = entry(id);
        int[] f = formula(id, e.variant), g = {a, b, c};
        int ok = 0, off = 0;
        for (int i = 0; i < 3; i++) if (g[i] == f[i]) ok++; else if (has(f, g[i])) off++;
        e.tries.add(new int[]{a, b, c, ok, off});
        if (e.tries.size() > 24) e.tries.remove(0);
        if (ok == 3) e.solved = true;
        setDirty();
        return new int[]{ok, off};
    }

    /** Une contamination de plus ; au-delà du seuil la souche mute. Renvoie vrai si elle vient de muter. */
    public boolean infected(String id) {
        Entry e = entry(id);
        e.cases++; e.since++;
        setDirty();
        if (e.since < MUTATION || !e.solved) return false;
        e.since = 0; e.variant++; e.solved = false; e.vaccine = false; e.tries.clear();
        return true;
    }

    /* ============================================================ pour les écrans */

    /** Ce qu'il reste à faire pour ce pathogène, en une phrase. */
    public String next(String id) {
        Entry e = entry(id);
        if (!e.known) return "Mettez un prélèvement au microscope et reconnaissez sa famille.";
        if (!e.cult) return "Mettez un prélèvement à l'incubateur, dans le milieu « " + MEDIA[family(id).medium] + " ».";
        if (!e.solved) return e.variant > 0 ? "La souche a muté : un agent sur trois a changé. Reprenez les essais avec une culture." : "Placez une culture au banc d'essais et cherchez les trois agents.";
        return "Formule connue : produisez traitements et vaccins au synthétiseur.";
    }

    public JsonArray json(MinecraftServer s) {
        JsonArray out = new JsonArray();
        Map<String, Integer> sick = new java.util.HashMap<>();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) for (String k : Health.body(p).infections.keySet()) sick.merge(k, 1, Integer::sum);
        entries.forEach((id, e) -> {
            Diseases.Def d = Diseases.def(id);
            if (!e.seen || d == null) return;
            JsonObject o = new JsonObject();
            o.addProperty("id", id); o.addProperty("name", name(id)); o.addProperty("look", d.pathogen); o.addProperty("seed", id.hashCode());
            o.addProperty("known", e.known); o.addProperty("cult", e.cult); o.addProperty("solved", e.solved); o.addProperty("vac", e.vaccine); o.addProperty("variant", e.variant);
            o.addProperty("next", next(id)); o.addProperty("by", e.by);
            JsonArray tr = new JsonArray();
            for (int[] t : e.tries) { JsonArray x = new JsonArray(); for (int v : t) x.add(v); tr.add(x); }
            o.add("tries", tr);
            if (e.solved) { JsonArray f = new JsonArray(); for (int v : formula(id, e.variant)) f.add(v); o.add("formula", f); }
            if (e.known) {
                o.addProperty("desc", d.description); o.addProperty("cases", e.cases); o.addProperty("sick", sick.getOrDefault(id, 0)); o.addProperty("lethal", d.lethal);
                o.addProperty("trans", d.transmission());
                JsonArray sy = new JsonArray();
                java.util.Set<String> all = new java.util.LinkedHashSet<>();
                for (Diseases.Stage st : d.stages) all.addAll(st.symptoms);
                for (String x : all) sy.add(Diseases.SYMPTOMS.getOrDefault(x, x));
                o.add("sym", sy);
            }
            out.add(o);
        });
        return out;
    }

    /** Nouvelle du labo : à toutes les personnes proches, et à la passerelle. */
    static void news(net.minecraft.server.level.ServerLevel l, net.minecraft.core.BlockPos at, String text) {
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(at.getCenter()) < 256) p.sendSystemMessage(Component.literal("[Labo] " + text).withStyle(ChatFormatting.AQUA));
        var svc = fr.wecraft.rebirth.meridian.MeridianService.get();
        if (svc != null && svc.link() != null) svc.link().event("Médical", text, "medical");
    }

    /* ============================================================ sauvegarde */

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        CompoundTag all = new CompoundTag();
        entries.forEach((id, e) -> {
            CompoundTag c = new CompoundTag();
            c.putBoolean("seen", e.seen); c.putBoolean("known", e.known); c.putBoolean("cult", e.cult); c.putBoolean("ok", e.solved); c.putBoolean("vac", e.vaccine);
            c.putInt("v", e.variant); c.putInt("n", e.cases); c.putInt("s", e.since); c.putInt("code", e.code); c.putString("by", e.by);
            ListTag l = new ListTag();
            for (int[] x : e.tries) l.add(new net.minecraft.nbt.IntArrayTag(x));
            c.put("tries", l);
            all.put(id, c);
        });
        t.put("base", all); t.putInt("next", next);
        return t;
    }

    static MedBase load(CompoundTag t, HolderLookup.Provider r) {
        MedBase b = new MedBase();
        b.next = Math.max(1, t.getInt("next"));
        CompoundTag all = t.getCompound("base");
        for (String id : all.getAllKeys()) {
            CompoundTag c = all.getCompound(id);
            Entry e = b.entry(id);
            e.seen = c.getBoolean("seen"); e.known = c.getBoolean("known"); e.cult = c.getBoolean("cult"); e.solved = c.getBoolean("ok"); e.vaccine = c.getBoolean("vac");
            e.variant = c.getInt("v"); e.cases = c.getInt("n"); e.since = c.getInt("s"); e.code = c.getInt("code"); e.by = c.getString("by");
            for (Tag x : c.getList("tries", Tag.TAG_INT_ARRAY)) e.tries.add(((net.minecraft.nbt.IntArrayTag) x).getAsIntArray());
        }
        return b;
    }

    /** Auto-test : formules valides, retrouvables, mutation d'un seul agent, sauvegarde. */
    public static String selfTest(MinecraftServer s) {
        MedBase b = new MedBase();
        b.seed = 42;
        if (Diseases.all().size() < 15) return "maladies intégrées absentes (" + Diseases.all().size() + ")";
        for (String id : Diseases.all().keySet()) {
            int[] f = b.formula(id, 0), g = b.formula(id, 1);
            if (f[0] == f[1] || f[1] == f[2] || f[0] == f[2] || !has(f, family(id).agent)) return "formule " + id;
            int same = 0; for (int i = 0; i < 3; i++) if (f[i] == g[i]) same++;
            if (same != 2) return "mutation " + id;
            for (Diseases.Stage st : Diseases.def(id).stages) for (String y : st.symptoms) if (!Diseases.SYMPTOMS.containsKey(y)) return "symptôme inconnu " + y;
        }
        String id = "grippe_quart";
        b.seen(id);
        int[] f = b.formula(id, 0);
        if (b.test(id, f[1], f[0], f[2])[0] != 1 || b.entry(id).solved) return "essai faux";
        if (b.test(id, f[0], f[1], f[2])[0] != 3 || !b.entry(id).solved) return "essai juste";
        MedBase c = load(b.save(new CompoundTag(), s.registryAccess()), s.registryAccess());
        if (!c.entry(id).solved || c.entry(id).tries.size() != 2) return "sauvegarde";
        for (int i = 0; i < MUTATION - 1; i++) if (b.infected(id)) return "mutation trop tôt";
        return b.infected(id) && b.entry(id).variant == 1 && !b.entry(id).solved ? null : "mutation";
    }
}
