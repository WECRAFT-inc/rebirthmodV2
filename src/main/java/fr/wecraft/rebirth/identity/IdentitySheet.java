package fr.wecraft.rebirth.identity;

import com.google.gson.JsonObject;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Fiche d'identité remplie à la première connexion (avant le réglage du son) : prénom, nom, sexe, âge, taille,
 * corpulence, lieu de naissance. La taille change vraiment la stature (et la hauteur des yeux), la corpulence la
 * carrure ; bornes : 1,50 à 2,00 m, trois corpulences. Elle donne le nom à bord et la carte d'identité.
 */
public final class IdentitySheet {
    private IdentitySheet() {}

    public static final String TAG = "rebirth_idsheet";
    public static final int MIN_CM = 150, MAX_CM = 200, MIN_AGE = 18, MAX_AGE = 80, SEX_MAX = 15;
    private static final ResourceLocation HEIGHT_MOD = fr.wecraft.rebirth.RebirthMod.id("identity_height");

    public static boolean has(ServerPlayer p) { return p.getPersistentData().contains(TAG); }
    public static CompoundTag get(ServerPlayer p) { return p.getPersistentData().getCompound(TAG); }

    /** Mention portée sur les papiers : H, F, ou le texte choisi. */
    public static String sexLabel(CompoundTag t) {
        return switch (t.getString("sex")) { case "F" -> "F"; case "A" -> t.getString("sexText").isEmpty() ? "Autre" : t.getString("sexText"); default -> "H"; };
    }

    /** Taille → échelle du joueur (le modèle de base fait 1,80 m). */
    public static double scale(int cm) { return Math.max(MIN_CM, Math.min(MAX_CM, cm)) / 180.0; }

    public static void apply(ServerPlayer p) {
        if (!has(p)) return;
        AttributeInstance a = p.getAttribute(Attributes.SCALE);
        if (a == null) return;
        a.removeModifier(HEIGHT_MOD);
        double s = scale(get(p).getInt("height"));
        a.addPermanentModifier(new AttributeModifier(HEIGHT_MOD, s - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        apply(p);
        if (!has(p) && !fr.wecraft.rebirth.debug.SelfTest.enabled()) open(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) apply(p);
    }

    public static void open(ServerPlayer p) {
        JsonObject o = new JsonObject();
        String name = fr.wecraft.rebirth.meridian.MeridianService.displayName(p);
        int sp = name.indexOf(' ');
        o.addProperty("first", sp > 0 ? name.substring(0, sp) : name);
        o.addProperty("last", sp > 0 ? name.substring(sp + 1) : "");
        o.addProperty("minCm", MIN_CM); o.addProperty("maxCm", MAX_CM);
        o.addProperty("minAge", MIN_AGE); o.addProperty("maxAge", MAX_AGE);
        PacketDistributor.sendToPlayer(p, new IdPayloads.Panel("idsheet", o.toString()));
    }

    private static String clean(JsonObject o, String k, int max) {
        String s = o.has(k) ? o.get(k).getAsString().replaceAll("[\\p{Cntrl}§]", "").trim() : "";
        return s.length() > max ? s.substring(0, max) : s;
    }

    /** Fiche envoyée par le joueur (une seule fois : ensuite elle ne se change plus, sauf par le staff). */
    public static void submit(ServerPlayer p, JsonObject o) {
        if (has(p) && !p.hasPermissions(2)) { p.sendSystemMessage(Component.literal("Votre fiche est déjà enregistrée.").withStyle(ChatFormatting.GOLD)); return; }
        String first = clean(o, "first", 20), last = clean(o, "last", 24), place = clean(o, "place", 40);
        if (first.isEmpty() || last.isEmpty()) { open(p); p.sendSystemMessage(Component.literal("Prénom et nom sont obligatoires.").withStyle(ChatFormatting.RED)); return; }
        int age = Math.max(MIN_AGE, Math.min(MAX_AGE, o.get("age").getAsInt()));
        int cm = Math.max(MIN_CM, Math.min(MAX_CM, o.get("height").getAsInt()));
        int build = Math.max(0, Math.min(2, o.get("build").getAsInt()));
        String sex = o.has("sex") ? o.get("sex").getAsString() : "H", other = clean(o, "sexText", SEX_MAX);
        sex = "F".equals(sex) || "A".equals(sex) && !other.isEmpty() ? sex : "H";
        boolean firstTime = !has(p);
        CompoundTag t = new CompoundTag();
        t.putString("first", first); t.putString("last", last); t.putString("place", place);
        t.putInt("age", age); t.putInt("height", cm); t.putInt("build", build); t.putString("sex", sex);
        if (sex.equals("A")) t.putString("sexText", other);
        int number = has(p) ? get(p).getInt("number") : 100000 + p.getRandom().nextInt(900000);
        t.putInt("number", number);
        t.putString("issued", java.time.LocalDate.now().toString());
        p.getPersistentData().put(TAG, t);
        apply(p);
        // nom à bord
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(), "meridian nom " + first + " " + last);
        // carte d'identité
        p.getInventory().placeItemBackInInventory(card(p));
        p.sendSystemMessage(Component.literal("[REGISTRE] ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal("Identité enregistrée : " + first + " " + last + ", n° " + number + ". Votre carte d'identité vous a été remise.").withStyle(ChatFormatting.WHITE)));
        Corpulence.broadcast(p);
    }

    /** Carte d'identité à son nom. */
    public static ItemStack card(ServerPlayer p) {
        ItemStack st = new ItemStack(fr.wecraft.rebirth.registry.ModItems.ID_CARD.get());
        CompoundTag t = get(p).copy();
        t.putUUID("owner", p.getUUID());
        st.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(t));
        return st;
    }
}
