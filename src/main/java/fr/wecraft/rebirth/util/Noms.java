package fr.wecraft.rebirth.util;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Noms français côté serveur : un serveur dédié ne charge que l'anglais, or ces noms partent en texte vers la console et les messages. */
public final class Noms {
    private Noms() {}
    private static Map<String, String> noms;

    private static synchronized Map<String, String> fr() {
        if (noms == null) try (var in = new InputStreamReader(Noms.class.getResourceAsStream("/assets/rebirth/lang/fr_fr.json"), StandardCharsets.UTF_8)) {
            noms = new Gson().fromJson(in, new TypeToken<Map<String, String>>() {}.getType());
        } catch (Exception e) { noms = Map.of(); RebirthMod.LOGGER.warn("Noms français illisibles : {}", e.toString()); }
        return noms;
    }
    /** Texte d'un nom : le français du mod s'il existe, sinon ce que le serveur connaît. */
    public static String de(Component c) {
        if (c.getContents() instanceof TranslatableContents t && t.getArgs().length == 0 && c.getSiblings().isEmpty()) { String s = fr().get(t.getKey()); if (s != null) return s; }
        return c.getString();
    }
    public static String de(BlockState s) { return de(s.getBlock().getName()); }
    public static String de(ItemStack s) { return de(s.getHoverName()); }
}
