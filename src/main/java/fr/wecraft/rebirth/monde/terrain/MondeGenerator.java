package fr.wecraft.rebirth.monde.terrain;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import fr.wecraft.rebirth.monde.gen.Genese;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/** Terrain d'une planète, calculé par {@link Genese}. Aucune passe de surface ni de grotte : le tronçon sort fini. */
public final class MondeGenerator extends ChunkGenerator {
    public static final MapCodec<MondeGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("monde").forGetter(g -> g.monde),
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)).apply(i, MondeGenerator::new));
    private static final ThreadLocal<short[]> TAMPON = ThreadLocal.withInitial(() -> new short[256 * Genese.H]);

    private final String monde;
    public MondeGenerator(String monde, BiomeSource biomes) { super(biomes); this.monde = monde; }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender b, RandomState r, StructureManager m, ChunkAccess c) {
        return CompletableFuture.supplyAsync(() -> { remplir(c); return c; }, Util.backgroundExecutor());
    }

    private void remplir(ChunkAccess c) {
        Planete p = Planete.de(monde); short[] v = TAMPON.get(); Arrays.fill(v, (short) 0); ChunkPos q = c.getPos(); int haut = p.g.tranche(q.x, q.z, v); BlockState[] e = p.etats();
        for (int i = 0; i < c.getSectionsCount(); i++) {
            int y0 = SectionPos.sectionToBlockCoord(c.getSectionYFromSectionIndex(i)); if (y0 < 0 || y0 > haut || y0 + 16 > Genese.H) continue;
            LevelChunkSection s = c.getSection(i); s.acquire();
            try { for (int y = 0; y < 16; y++) for (int z = 0, k = (y0 + y) << 8; z < 16; z++) for (int x = 0; x < 16; x++, k++) if (v[k] != 0) s.setBlockState(x, y, z, e[v[k]], false); }
            finally { s.release(); }
        }
        Heightmap.primeHeightmaps(c, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
    }

    @Override public void buildSurface(WorldGenRegion l, StructureManager m, RandomState r, ChunkAccess c) {}
    @Override public void applyCarvers(WorldGenRegion l, long graine, RandomState r, BiomeManager b, StructureManager m, ChunkAccess c, GenerationStep.Carving etape) {}
    @Override public void spawnOriginalMobs(WorldGenRegion l) {}
    @Override public int getGenDepth() { return Genese.H; }
    @Override public int getSeaLevel() { return Planete.de(monde).g.mer; }
    @Override public int getMinY() { return 0; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor l, RandomState r) {
        Genese g = Planete.de(monde).g; int s = Math.max(0, g.sol(x, z)); return (t == Heightmap.Types.OCEAN_FLOOR || t == Heightmap.Types.OCEAN_FLOOR_WG ? s : Math.max(s, g.mer)) + 1;
    }
    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor l, RandomState r) {
        Genese g = Planete.de(monde).g; int s = Math.max(0, g.sol(x, z)); BlockState[] c = new BlockState[Math.max(s, g.mer) + 1]; for (int y = 0; y < c.length; y++) c[y] = (y <= s ? Blocks.STONE : Blocks.WATER).defaultBlockState(); return new NoiseColumn(0, c);
    }
    @Override
    public void addDebugScreenInfo(List<String> l, RandomState r, BlockPos p) { Genese g = Planete.de(monde).g; l.add("Planète " + monde + " · " + g.biomes.get(g.biome(p.getX(), p.getY(), p.getZ())).id + " · sol " + g.sol(p.getX(), p.getZ())); }
}
