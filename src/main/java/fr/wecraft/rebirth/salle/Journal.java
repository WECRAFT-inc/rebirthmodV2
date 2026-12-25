package fr.wecraft.rebirth.salle;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Journal technique du bord : les derniers messages du réseau et des avaries, lus dans les baies mémoire. */
public final class Journal extends SavedData {
    private static final int GARDE = 48;
    private final List<String> lignes = new ArrayList<>();

    private static Journal de(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Journal::new, Journal::charger), "rebirth_journal"); }
    public static void ajouter(MinecraftServer s, String texte) {
        if (s == null || !s.isSameThread() || s.overworld() == null) return;
        Journal j = de(s); var h = java.time.LocalTime.now(); String l = String.format(java.util.Locale.ROOT, "%02d:%02d · %s", h.getHour(), h.getMinute(), texte);
        if (!j.lignes.isEmpty() && j.lignes.get(j.lignes.size() - 1).endsWith(texte)) return;
        j.lignes.add(l); while (j.lignes.size() > GARDE) j.lignes.remove(0); j.setDirty();
    }
    public static List<String> lire(MinecraftServer s) { return List.copyOf(de(s).lignes); }

    private static Journal charger(CompoundTag t, HolderLookup.Provider r) { Journal j = new Journal(); for (Tag x : t.getList("l", Tag.TAG_STRING)) j.lignes.add(x.getAsString()); return j; }
    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) { ListTag l = new ListTag(); for (String s : lignes) l.add(StringTag.valueOf(s)); t.put("l", l); return t; }
}
