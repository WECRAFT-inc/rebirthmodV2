package fr.wecraft.rebirth.power;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Bloc qui se raccorde à d'autres avec la trousse à outils (diffuseur → tuyau, panneau de sas → portes et bouches).
 * Renvoie un message, ou null si la cible ne convient pas.
 */
public interface ToolLinkable {
    String toolLink(ServerLevel level, BlockPos target);
    /** Cibles déjà reliées (pour les afficher). */
    List<BlockPos> toolLinks();
    String toolHint();
}
