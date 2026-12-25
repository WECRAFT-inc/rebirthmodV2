package fr.wecraft.rebirth.monde.terrain;

import java.util.List;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Les biomes d'une planète, dans l'ordre de sa fiche. */
public final class MondeBiomes extends BiomeSource {
    public static final MapCodec<MondeBiomes> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("monde").forGetter(b -> b.monde),
            Biome.CODEC.listOf().fieldOf("biomes").forGetter(b -> b.biomes)).apply(i, MondeBiomes::new));

    private final String monde;
    private final List<Holder<Biome>> biomes;
    /** Colonnes déjà vues par ce fil : le jeu demande chaque colonne quatre-vingt-seize fois. */
    private final ThreadLocal<long[]> vus = ThreadLocal.withInitial(() -> { long[] t = new long[64]; java.util.Arrays.fill(t, Long.MIN_VALUE); return t; });
    private final ThreadLocal<byte[]> quoi = ThreadLocal.withInitial(() -> new byte[64]);

    public MondeBiomes(String monde, List<Holder<Biome>> biomes) { this.monde = monde; this.biomes = biomes; }

    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return biomes.stream(); }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler s) {
        var g = Planete.de(monde).g; int bx = (x << 2) + 2, bz = (z << 2) + 2, n;
        String f = g.forme();
        if (f.equals("iles") || f.equals("etages") || f.equals("cathedrale")) n = g.biome(bx, (y << 2) + 2, bz);
        else { long k = (long) x << 32 | z & 0xFFFFFFFFL; int i = (x & 7) << 3 | z & 7; long[] v = vus.get(); byte[] q = quoi.get(); if (v[i] != k) { q[i] = (byte) g.biome(bx, bz); v[i] = k; } n = q[i]; }
        return biomes.get(Math.min(n, biomes.size() - 1));
    }
}
