import fr.wecraft.rebirth.monde.gen.Genese;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.IntStream;

/** Écrit un morceau de planète pour le voir sans lancer le jeu : java Apercu <monde.json> <dossier des actifs> <x> <z> <côté> <sortie>. */
public class Apercu {
    public static void main(String[] a) throws Exception {
        Path act = Path.of(a[1]); int x0 = Integer.parseInt(a[2]) >> 4, z0 = Integer.parseInt(a[3]) >> 4, n = Integer.parseInt(a[4]) >> 4;
        Genese g = new Genese(Files.readString(Path.of(a[0])), q -> { try { return Files.readAllBytes(act.resolve(q + ".act")); } catch (IOException e) { throw new UncheckedIOException(e); } });
        int S = n * 16; short[] v = new short[S * S * 256 / 256 * Genese.H]; int[] haut = {0}; long t0 = System.nanoTime();
        IntStream.range(0, n * n).parallel().forEach(i -> { short[] o = new short[256 * Genese.H]; int cx = i % n, cz = i / n, t = g.tranche(x0 + cx, z0 + cz, o); synchronized (haut) { haut[0] = Math.max(haut[0], t); }
            for (int y = 0; y < Genese.H; y++) for (int z = 0; z < 16; z++) System.arraycopy(o, y << 8 | z << 4, v, ((y * S) + cz * 16 + z) * S + cx * 16, 16); });
        double ms = (System.nanoTime() - t0) / 1e6; int H = Math.min(Genese.H, haut[0] + 3); ByteBuffer b = ByteBuffer.allocate(H * S * S * 2).order(ByteOrder.LITTLE_ENDIAN); b.asShortBuffer().put(v, 0, H * S * S);
        Files.write(Path.of(a[5] + ".raw"), b.array()); StringBuilder p = new StringBuilder(); p.append(S).append(' ').append(H).append('\n'); for (String e : g.palette()) p.append(e).append('\n'); Files.writeString(Path.of(a[5] + ".txt"), p.toString());
        // sol et biomes, pour choisir un point de vue
        ByteBuffer s = ByteBuffer.allocate(S * S * 8).order(ByteOrder.LITTLE_ENDIAN); for (int z = 0; z < S; z++) for (int x = 0; x < S; x++) { int X = x0 * 16 + x, Z = z0 * 16 + z, bas = g.sol(X, Z), h = g.sol(X, Z, 1); s.putShort((short) bas); s.putShort((short) g.biome(X, bas, Z)); s.putShort((short) h); s.putShort((short) (h > 0 ? g.biome(X, h, Z) : -1)); } Files.write(Path.of(a[5] + ".sol"), s.array());
        System.out.printf(Locale.ROOT, "%s : %d tronçons, %.1f ms par tronçon et par fil, hauteur %d, %d états, biomes %s%n", g.id, n * n, ms * 2 / (n * n), H, g.palette().size(), g.biomes.stream().map(q -> q.id).toList());
    }
}
