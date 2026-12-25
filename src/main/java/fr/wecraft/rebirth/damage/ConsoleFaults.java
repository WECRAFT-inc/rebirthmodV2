package fr.wecraft.rebirth.damage;

import javax.annotation.Nullable;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.meridian.MeridianService;
import net.minecraft.server.MinecraftServer;

/** Avarie de la console réglée en jeu : la console la marque résolue sans attendre le staff. */
public final class ConsoleFaults {
    private ConsoleFaults() {}

    /** @param target pièce ou porte visée (null : la plus récente de ce type) ; {@code how} : « réparé par … », pour le journal. */
    public static void done(MinecraftServer s, String key, @Nullable String target, String how) {
        MeridianService svc = MeridianService.get();
        if (svc == null || svc.link() == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("type", "fault.done"); o.addProperty("key", key); if (target != null) o.addProperty("target", target);
        o.addProperty("how", how);
        svc.link().send(o);
    }
}
