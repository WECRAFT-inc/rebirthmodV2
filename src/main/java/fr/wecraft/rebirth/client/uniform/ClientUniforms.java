package fr.wecraft.rebirth.client.uniform;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.identity.Uniforms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * Uniformes vus par ce client. Les textures sont composées à la volée : modèle d'uniforme (deux calques au format
 * des armures) + insignes de grade aux épaules + ceinture à la couleur de l'armure portée.
 */
public final class ClientUniforms {
    private ClientUniforms() {}

    public record Spec(String template, String kind, int count, int color, String name, String unit) {}

    private static final Map<UUID, Spec> SPECS = new HashMap<>();
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();
    private static final Map<String, Integer> TIERS = Map.of(
            "leather", 0xFF7A4A2A, "chainmail", 0xFF9A9A9A, "iron", 0xFFDCDCDC, "gold", 0xFFE8C04A,
            "diamond", 0xFF4EE0E0, "netherite", 0xFF5A4A63, "turtle", 0xFF3FA34A);

    public static void onSync(Uniforms.Sync s) {
        SPECS.clear();
        try {
            JsonObject o = JsonParser.parseString(s.json()).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                JsonObject v = e.getValue().getAsJsonObject();
                int rgb = 0xC9D3D8;
                try { rgb = Integer.parseInt(v.get("c").getAsString().replace("#", ""), 16); } catch (Exception ignored) {}
                SPECS.put(UUID.fromString(e.getKey()), new Spec(v.get("t").getAsString(), v.has("k") ? v.get("k").getAsString() : "none", v.has("n") ? v.get("n").getAsInt() : 0, 0xFF000000 | rgb,
                        v.has("nm") ? v.get("nm").getAsString() : "", v.has("up") ? v.get("up").getAsString() : ""));
            }
        } catch (Exception ex) {
            RebirthMod.LOGGER.warn("Uniformes illisibles : {}", ex.toString());
        }
    }

    public static Spec get(UUID id) { return SPECS.get(id); }

    public static boolean active(UUID id) { return SPECS.containsKey(id); }

    public static void clear() { SPECS.clear(); }

    /** Vrai pour l'ordinateur de bord : le serveur ne lui ouvre la commande /ia qu'à lui. */
    public static boolean canCast(Minecraft mc) { return mc.getConnection() != null && mc.getConnection().getCommands().getRoot().getChild("ia") != null; }

    /** Après un rechargement des ressources (F3+T) : on recompose tout. */
    public static void reload() { BASES.clear(); TEXTURES.clear(); DECALS.clear(); HoloSkin.clear(); }

    /** Armure la plus marquante portée (plastron d'abord) : son matériau colore la ceinture. */
    public static String tier(LivingEntity e) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD}) {
            ItemStack st = e.getItemBySlot(slot);
            if (st.getItem() instanceof ArmorItem a) {
                String path = a.getMaterial().unwrapKey().map(k -> k.location().getPath()).orElse("");
                if (TIERS.containsKey(path)) return path;
                int def = a.getDefense();
                return def >= 8 ? "diamond" : def >= 6 ? "iron" : def >= 5 ? "chainmail" : "leather";
            }
        }
        return "none";
    }

    /** Partie de l'uniforme à dessiner. */
    public enum Part { RIGHT, LEFT, LEGS, PARTS }

    private static final Map<String, UniformPainter.Img> BASES = new HashMap<>();

    private static UniformPainter.Img base(String path) {
        return BASES.computeIfAbsent(path, k -> {
            NativeImage n = load(RebirthMod.id("textures/uniform/" + k + ".png"));
            if (n == null) return null;
            UniformPainter.Img im = new UniformPainter.Img(n.getWidth(), n.getHeight());
            for (int y = 0; y < im.h; y++) for (int x = 0; x < im.w; x++) im.px[y * im.w + x] = swap(n.getPixelRGBA(x, y));
            n.close();
            return im;
        });
    }

    /** Écusson dessiné à part, par-dessus tout le reste (texture, taille en texels 1/8 px). */
    public record Decal(ResourceLocation id, int w, int h) {}
    private static final Map<String, Decal> DECALS = new HashMap<>();

    /** "service:<modèle>", "mission" ou "unit:<dessin>". */
    @org.jetbrains.annotations.Nullable
    public static Decal decal(String key) {
        if (DECALS.containsKey(key)) return DECALS.get(key);
        UniformPainter.Img im = key.startsWith("unit:") ? UniformPainter.unitPatch(key.substring(5), 26, 30)
                : key.equals("mission") ? base("patch/mission") : base("patch/" + UniformPainter.servicePatch(key.substring(8)));
        Decal d = null;
        if (im != null) {
            NativeImage out = new NativeImage(im.w, im.h, true);
            for (int y = 0; y < im.h; y++) for (int x = 0; x < im.w; x++) out.setPixelRGBA(x, y, swap(im.px[y * im.w + x]));
            ResourceLocation id = RebirthMod.id("dynamic/patch/" + Integer.toHexString(key.hashCode()));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(out));
            d = new Decal(id, im.w, im.h);
        }
        DECALS.put(key, d);
        return d;
    }

    /** Combinaison EVA complète (les quatre pièces). */
    public static boolean eva(LivingEntity e) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            if (!(e.getItemBySlot(slot).getItem() instanceof fr.wecraft.rebirth.item.EvaSuitItem)) return false;
        return true;
    }

    /** Combinaison de protection sanitaire complète. */
    public static boolean hazmat(LivingEntity e) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            if (!(e.getItemBySlot(slot).getItem() instanceof fr.wecraft.rebirth.health.HazmatSuitItem)) return false;
        return true;
    }

    /** Combinaison portée : "eva", "hazmat" ou "" (uniforme seul). */
    public static String suit(LivingEntity e) { return eva(e) ? "eva" : hazmat(e) ? "hazmat" : ""; }

    public static ResourceLocation texture(Spec s, String tier, boolean eva, Part part) { return texture(s, tier, eva ? "eva" : "", part); }

    /** Texture composée : base du modèle (uniforme ou combinaison) + ce qui dépend du porteur. */
    public static ResourceLocation texture(Spec s, String tier, String suit, Part part) {
        boolean eva = !suit.isEmpty();
        String key = (eva ? suit + "|" : "") + s.template + "|" + s.kind + "|" + s.count + "|" + Integer.toHexString(s.color) + "|" + s.name + "|" + s.unit + "|"
                + (part == Part.PARTS || part == Part.LEGS || eva ? "" : tier) + "|" + part;
        ResourceLocation done = TEXTURES.get(key);
        if (done != null) return done;
        String t = s.template.equals("ia_holo") ? "ia_bord" : base(s.template + "_1") != null ? s.template : "equipage";   // hologramme en combinaison : celle de l'uniforme
        String pre = eva ? suit + "_" : "";
        UniformPainter.Img src = switch (part) {
            case RIGHT, LEFT -> base(pre + t + "_1");
            case LEGS -> base(pre + t + "_2");
            case PARTS -> base("parts/" + pre + t);
        };
        ResourceLocation id = RebirthMod.id("dynamic/uniform/" + Integer.toHexString(key.hashCode()) + "_" + part.name().toLowerCase(java.util.Locale.ROOT));
        if (src == null) { TEXTURES.put(key, id); return id; }
        UniformPainter.Img im = src.copy();
        switch (part) {
            case RIGHT -> UniformPainter.paintLayer1(im, t, s.kind, s.count, s.color, tier, s.name, null, false, "", eva);
            case LEFT -> UniformPainter.paintLayer1(im, t, s.kind, s.count, s.color, tier, s.name, null, true, "", eva);
            case PARTS -> { if (eva) UniformPainter.paintEvaParts(im, s.kind, s.count, s.color); else UniformPainter.paintParts(im, s.kind, s.count, s.color); }
            case LEGS -> { if (eva) UniformPainter.paintEvaLegs(im, s.kind, s.count, s.color); }
        }
        NativeImage out = new NativeImage(im.w, im.h, true);
        for (int y = 0; y < im.h; y++) for (int x = 0; x < im.w; x++) out.setPixelRGBA(x, y, swap(im.px[y * im.w + x]));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(out));
        TEXTURES.put(key, id);
        return id;
    }

    /** Couleur du métier sur la combinaison : celle du liseré de poitrine de sa texture. */
    public static int accent(Spec s, String suit) {
        String t = s.template.equals("ia_holo") ? "ia_bord" : s.template;
        UniformPainter.Img im = base(suit + "_" + t + "_1");
        if (im == null) im = base(suit + "_equipage_1");
        return im == null ? SuitGear.PLAIN : im.get(25 * im.w / 64, 21 * im.w / 64) & 0xFFFFFF;
    }

    /** ARGB <-> ABGR (format de NativeImage) : on échange le rouge et le bleu. */
    private static int swap(int c) { return (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16); }

    private static NativeImage load(ResourceLocation rl) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(rl)) {
            return NativeImage.read(in);
        } catch (Exception ex) {
            return null;
        }
    }

}
