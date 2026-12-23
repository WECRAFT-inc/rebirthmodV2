package fr.wecraft.rebirth.identity;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.chip.ChipData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Étiquettes devant le nom dans le chat et les canaux : écusson du service (pastille colorée et symbole, d'après le
 * métier), écusson d'unité porté, grade (abréviation, couleur de l'insigne) et métier. Glyphes de la police
 * rebirth:chat (tools/chat_font.py) ; au survol, le détail en clair.
 */
public final class ChatTags {
    private ChatTags() {}

    public static final ResourceLocation FONT = RebirthMod.id("chat");
    /** Services, dans l'ordre des symboles de la police. */
    public static final String[] DEPTS = {"Commandement", "Passerelle", "Communications et drones", "Ingénierie et techniciens", "Sécurité intérieure",
            "Administration et justice", "Navettes", "Soute", "Science et exploration", "Personnel de bord", "État-major", "Défense du vaisseau",
            "Opérations extérieures", "Santé", "Secours", "Agriculture et cuisine", "Extraction", "Habitat et construction", "Éducation et information",
            "Vie sociale et économie", "Aménagement et avenir", "Relève", "Autre"};
    private static final int[] COLORS = {0xC9A13A, 0x2F64C8, 0x7A4FC8, 0xD9822B, 0xB8323A, 0x5D6B7A, 0x2A9BB8, 0x8A6A3A, 0x2BA38A, 0x6B8FA8, 0x6E7B3A,
            0x55602A, 0x3E6E4A, 0xE04B5A, 0xE07A2B, 0x4E9A3A, 0x7A6A5A, 0xA0783A, 0x3A7AC8, 0xC8A23A, 0x3AA0A0, 0x6AC84E, 0x7A8796};
    private static final String[] SHAPES = {"shield", "circle", "square", "diamond"};
    private static final String[] ICONS = {"star", "gear", "cross", "wings", "compass", "sprout", "atom", "skull", "anchor", "bolt", "eye", "planet", "sword", "wrench", "flame"};
    private static final String NEG = "\ue1f0", GAP = "\ue1f1";
    private static Map<String, Integer> jobs;

    static String norm(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private static Map<String, Integer> jobs() {
        if (jobs != null) return jobs;
        jobs = new HashMap<>();
        try (var in = ChatTags.class.getResourceAsStream("/data/rebirth/posts.json")) {
            if (in != null) for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                JsonArray a = e.getAsJsonArray();
                String dept = a.get(1).getAsString();
                int i = java.util.Arrays.asList(DEPTS).indexOf(dept.equals("Représentation et justice") ? "Administration et justice" : dept);
                jobs.put(norm(a.get(2).getAsString()), i < 0 ? DEPTS.length - 1 : i);
            }
        } catch (Exception ex) {
            RebirthMod.LOGGER.warn("Liste des métiers illisible : {}", ex.toString());
        }
        return jobs;
    }

    /** Service d'un métier (comme postOf de la console : nom exact, sinon mêmes deux premiers mots). */
    public static int dept(String job) {
        String j = norm(job);
        if (j.isEmpty()) return -1;
        Integer d = jobs().get(j);
        if (d != null) return d;
        for (Map.Entry<String, Integer> e : jobs().entrySet()) {
            String[] w = e.getKey().split(" ");
            String head = w.length >= 2 ? w[0] + " " + w[1] : w[0];
            if (j.startsWith(head)) return e.getValue();
        }
        return DEPTS.length - 1;
    }

    private static Style font(int rgb) { return Style.EMPTY.withFont(FONT).withColor(TextColor.fromRgb(rgb)); }

    /** Écusson seul d'un service (listes et canaux de la puce). */
    public static MutableComponent badge(int d) {
        return Component.literal("\ue100").withStyle(font(COLORS[Math.max(0, Math.min(COLORS.length - 1, d))]))
                .append(Component.literal(NEG).withStyle(font(0xFFFFFF)))
                .append(Component.literal(String.valueOf((char) (0xE110 + d))).withStyle(font(0xFFFFFF)));
    }

    public static String job(ServerPlayer p) {
        UUID id = Identity.shipIdentity(p);
        if (id == null) return "";
        JsonObject me = ChipData.person(id.toString());
        return ChipData.str(me, "job", "");
    }

    /** Étiquettes à mettre devant le nom (vide si la personne n'a ni métier, ni grade, ni écusson). */
    public static MutableComponent prefix(ServerPlayer p) {
        MutableComponent out = Component.empty();
        String job = job(p);
        JsonObject spec = Uniforms.spec(p.getUUID());
        String grade = spec != null && spec.has("g") ? spec.get("g").getAsString() : "";
        int gcol = 0xC9D3D8;
        try { if (spec != null && spec.has("c")) gcol = Integer.parseInt(spec.get("c").getAsString().replace("#", ""), 16); } catch (NumberFormatException ignored) {}
        int d = dept(job);
        StringBuilder hover = new StringBuilder();
        if (d >= 0) {
            out.append(Component.literal("\ue100").withStyle(font(COLORS[d])))
               .append(Component.literal(NEG).withStyle(font(0xFFFFFF)))
               .append(Component.literal(String.valueOf((char) (0xE110 + d))).withStyle(font(0xFFFFFF)))
               .append(Component.literal(GAP).withStyle(font(0xFFFFFF)));
            hover.append(DEPTS[d]);
        }
        String patch = p.getPersistentData().getString(Uniforms.PATCH);
        String[] pp = patch.split(";", -1);
        if (pp.length >= 6) {
            int shape = Math.max(0, java.util.Arrays.asList(SHAPES).indexOf(pp[0])), icon = Math.max(0, java.util.Arrays.asList(ICONS).indexOf(pp[3]));
            int bg = hex(pp[1], 0x13233B), fg = hex(pp[4], 0xE0B94A);
            out.append(Component.literal(String.valueOf((char) (0xE101 + shape))).withStyle(font(bg)))
               .append(Component.literal(NEG).withStyle(font(0xFFFFFF)))
               .append(Component.literal(String.valueOf((char) (0xE140 + icon))).withStyle(font(fg)))
               .append(Component.literal(GAP).withStyle(font(0xFFFFFF)));
            if (!pp[5].isEmpty()) hover.append(hover.isEmpty() ? "" : " · ").append("Unité ").append(pp[5]);
        }
        if (!grade.isEmpty()) {
            out.append(Component.literal(" " + grade).withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(gcol))));
        }
        if (!job.isEmpty()) {
            out.append(Component.literal(" " + job).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x9AA8B6))));
            hover.insert(0, job + (hover.isEmpty() ? "" : " · "));
        }
        if (out.getSiblings().isEmpty()) return out;
        out.append(Component.literal(" "));
        if (!hover.isEmpty()) out.withStyle(s -> s.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover.toString()))));
        return out;
    }

    private static int hex(String s, int def) {
        try { return Integer.parseInt(s, 16); } catch (Exception e) { return def; }
    }
}
