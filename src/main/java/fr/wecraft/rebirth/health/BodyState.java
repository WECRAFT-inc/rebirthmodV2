package fr.wecraft.rebirth.health;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/** État médical d'un joueur : parties du corps, saignements, fractures, sang, maladies. */
public class BodyState implements INBTSerializable<CompoundTag> {
    public static final float BLOOD_MAX = 5000;

    public final float[] hp = new float[BodyPart.VALUES.length];
    public final int[] bleed = new int[BodyPart.VALUES.length];
    public final boolean[] fracture = new boolean[BodyPart.VALUES.length], splint = new boolean[BodyPart.VALUES.length];
    /** Secondes restantes avant consolidation d'une fracture attelée. */
    public final int[] heal = new int[BodyPart.VALUES.length];
    public float blood = BLOOD_MAX;
    /** Secondes d'antalgique restantes. */
    public int morphine;
    public final Map<String, Infection> infections = new LinkedHashMap<>();
    public final Set<String> immune = new HashSet<>();
    /** Souche la plus récente contre laquelle on est protégé (absente : la première). */
    public final Map<String, Integer> immuneVar = new java.util.HashMap<>();
    public int immuneTo(String id) { return immuneVar.getOrDefault(id, 0); }
    public void immunize(String id, int variant) { immune.add(id); if (variant > 0) immuneVar.merge(id, variant, Math::max); }
    /** Modifié depuis le dernier envoi au client. */
    public transient boolean dirty = true;

    public static final class Infection {
        public int stage, seconds, treated, cureProgress, variant;
        /** weak : traitement d'une souche plus ancienne, deux fois moins efficace. */
        public boolean diagnosed, weak;
        CompoundTag save() { CompoundTag t = new CompoundTag(); t.putInt("st", stage); t.putInt("s", seconds); t.putInt("tr", treated); t.putInt("cp", cureProgress); t.putBoolean("dg", diagnosed); t.putInt("v", variant); t.putBoolean("w", weak); return t; }
        static Infection load(CompoundTag t) { Infection i = new Infection(); i.stage = t.getInt("st"); i.seconds = t.getInt("s"); i.treated = t.getInt("tr"); i.cureProgress = t.getInt("cp"); i.diagnosed = t.getBoolean("dg"); i.variant = t.getInt("v"); i.weak = t.getBoolean("w"); return i; }
    }

    public BodyState() { for (BodyPart p : BodyPart.VALUES) hp[p.ordinal()] = p.max; }

    public float hp(BodyPart p) { return hp[p.ordinal()]; }
    public float frac(BodyPart p) { return hp[p.ordinal()] / p.max; }
    public float total() { float t = 0; for (float v : hp) t += v; return t; }
    public boolean dead() { for (BodyPart p : BodyPart.VALUES) if (p.vital && hp[p.ordinal()] <= 0.001f) return true; return blood <= 1200; }
    public int bleeding() { int b = 0; for (int v : bleed) b += v; return b; }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag();
        for (BodyPart p : BodyPart.VALUES) {
            int i = p.ordinal();
            CompoundTag c = new CompoundTag();
            c.putFloat("hp", hp[i]); c.putInt("b", bleed[i]); c.putBoolean("f", fracture[i]); c.putBoolean("s", splint[i]); c.putInt("h", heal[i]);
            t.put(p.name(), c);
        }
        t.putFloat("blood", blood); t.putInt("morphine", morphine);
        CompoundTag inf = new CompoundTag();
        for (var e : infections.entrySet()) inf.put(e.getKey(), e.getValue().save());
        t.put("inf", inf);
        ListTag im = new ListTag(); for (String s : immune) im.add(StringTag.valueOf(s)); t.put("immune", im);
        CompoundTag iv = new CompoundTag(); immuneVar.forEach(iv::putInt); t.put("immuneVar", iv);
        return t;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider r, CompoundTag t) {
        for (BodyPart p : BodyPart.VALUES) {
            int i = p.ordinal();
            if (!t.contains(p.name())) continue;
            CompoundTag c = t.getCompound(p.name());
            hp[i] = c.getFloat("hp"); bleed[i] = c.getInt("b"); fracture[i] = c.getBoolean("f"); splint[i] = c.getBoolean("s"); heal[i] = c.getInt("h");
        }
        blood = t.contains("blood") ? t.getFloat("blood") : BLOOD_MAX; morphine = t.getInt("morphine");
        infections.clear();
        CompoundTag inf = t.getCompound("inf");
        for (String k : inf.getAllKeys()) infections.put(k, Infection.load(inf.getCompound(k)));
        immune.clear();
        for (Tag x : t.getList("immune", Tag.TAG_STRING)) immune.add(x.getAsString());
        immuneVar.clear();
        CompoundTag iv = t.getCompound("immuneVar"); for (String k : iv.getAllKeys()) immuneVar.put(k, iv.getInt(k));
        dirty = true;
    }
}
