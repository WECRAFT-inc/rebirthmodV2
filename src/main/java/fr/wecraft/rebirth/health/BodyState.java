package fr.wecraft.rebirth.health;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/** Corps d'un joueur : vie, saignement et fracture de chaque partie, et les deux jauges critiques (asphyxie, surpression). */
public class BodyState implements INBTSerializable<CompoundTag> {
    private static final int N = BodyPart.VALUES.length;
    public final float[] hp = new float[N];
    public final boolean[] bleed = new boolean[N], fracture = new boolean[N], splint = new boolean[N];
    /** Partie tombée à zéro : elle ne guérit plus seule, il lui faut un bandage ou une trousse. */
    public final boolean[] hs = new boolean[N];
    /** Secondes avant qu'une fracture attelée soit consolidée ; vie que le pansement rendra encore, petit à petit. */
    public final int[] heal = new int[N];
    public final float[] soin = new float[N];
    /** Jauges critiques, 0 à 1. Pleines, elles tuent en quelques secondes. */
    public float asphyxie, pression;
    /** Secondes d'antalgique restantes. */
    public int morphine;
    /** Dernière montée de chaque jauge (tick du joueur) ; vie Minecraft posée par le corps au dernier passage. */
    public transient int tAsphyxie = -1000, tPression = -1000;
    public transient float pose = -1;
    /** Modifié depuis le dernier envoi au client. */
    public transient boolean dirty = true;

    public BodyState() { for (BodyPart p : BodyPart.VALUES) hp[p.ordinal()] = p.max; }

    public float hp(BodyPart p) { return hp[p.ordinal()]; }
    public float frac(BodyPart p) { return hp[p.ordinal()] / p.max; }
    public float total() { float t = 0; for (float v : hp) t += v; return t; }
    public boolean dead() { for (BodyPart p : BodyPart.VALUES) if (p.vital && hp[p.ordinal()] <= 0.001f) return true; return false; }
    /** Rien à signaler : rien à montrer. */
    public boolean sain() {
        for (BodyPart p : BodyPart.VALUES) { int i = p.ordinal(); if (hp[i] < p.max - 0.05f || bleed[i] || fracture[i]) return false; }
        return asphyxie < 0.01f && pression < 0.01f;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag();
        for (BodyPart p : BodyPart.VALUES) {
            int i = p.ordinal(); CompoundTag c = new CompoundTag();
            c.putFloat("hp", hp[i]); c.putInt("b", bleed[i] ? 1 : 0); c.putBoolean("f", fracture[i]); c.putBoolean("s", splint[i]); c.putInt("h", heal[i]); c.putBoolean("hs", hs[i]); c.putFloat("so", soin[i]);
            t.put(p.name(), c);
        }
        t.putFloat("asphyxie", asphyxie); t.putFloat("pression", pression); t.putInt("morphine", morphine);
        return t;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider r, CompoundTag t) {
        for (BodyPart p : BodyPart.VALUES) {
            int i = p.ordinal(); if (!t.contains(p.name())) continue;
            CompoundTag c = t.getCompound(p.name());
            hp[i] = Math.max(0, Math.min(p.max, c.getFloat("hp"))); bleed[i] = c.getInt("b") > 0; fracture[i] = c.getBoolean("f"); splint[i] = c.getBoolean("s"); heal[i] = c.getInt("h"); hs[i] = c.getBoolean("hs"); soin[i] = c.getFloat("so");
        }
        asphyxie = t.getFloat("asphyxie"); pression = t.getFloat("pression"); morphine = t.getInt("morphine");
        dirty = true;
    }
}
