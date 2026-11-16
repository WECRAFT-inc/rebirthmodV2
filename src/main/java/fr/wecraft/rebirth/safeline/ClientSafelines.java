package fr.wecraft.rebirth.safeline;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;

/** Câbles connus du client (id d'entité → poignée). Classe de données commune, sans code client. */
public final class ClientSafelines {
    public static final Map<Integer, BlockPos> TETHERS = new HashMap<>();

    public static void update(SafelinePayload p) {
        if (p.attached()) TETHERS.put(p.entityId(), p.anchor());
        else TETHERS.remove(p.entityId());
    }

    public static void clear() {
        TETHERS.clear();
    }

    private ClientSafelines() {}
}
