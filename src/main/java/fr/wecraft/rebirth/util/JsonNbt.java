package fr.wecraft.rebirth.util;

import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * Gros objets JSON dans une sauvegarde. Une chaîne NBT est limitée à 65 535 octets : au-delà, Minecraft écrit une chaîne
 * vide et tout est perdu. On garde donc les octets ; les anciennes sauvegardes (chaîne) restent lisibles.
 */
public final class JsonNbt {
    private JsonNbt() {}

    public static void put(CompoundTag tag, JsonObject o) { tag.putByteArray("json", o.toString().getBytes(StandardCharsets.UTF_8)); }

    /** Objet lu, complété par les clés absentes de {@code fresh} ; {@code fresh} si rien n'est lisible. */
    public static JsonObject get(CompoundTag tag, JsonObject fresh) {
        try {
            String s = tag.contains("json", Tag.TAG_BYTE_ARRAY) ? new String(tag.getByteArray("json"), StandardCharsets.UTF_8) : tag.getString("json");
            if (s.isEmpty()) return fresh;
            JsonObject o = JsonParser.parseString(s).getAsJsonObject();
            for (String k : fresh.keySet()) if (!o.has(k)) o.add(k, fresh.get(k));
            return o;
        } catch (Exception e) {
            fr.wecraft.rebirth.RebirthMod.LOGGER.warn("Données illisibles, remises à neuf : {}", e.toString());
            return fresh;
        }
    }
}
