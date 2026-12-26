import fr.wecraft.rebirth.monde.gen.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Points d'arrivée calculés comme en jeu : java Arrivees <dossier genese> <voit.txt> <x> <z> [monde…] ; une ligne par monde. */
public class Arrivees {
    public static void main(String[] a) throws Exception {
        Path d = Path.of(a[0]), act = d.resolve("actifs"); double X = Double.parseDouble(a[2]), Z = Double.parseDouble(a[3]); Map<String, Double> voit = new HashMap<>(); for (String l : Files.readAllLines(Path.of(a[1]))) voit.put(l.split(" ")[0], Double.parseDouble(l.split(" ")[1]));
        for (int i = 4; i < a.length; i++) {
            Genese g = new Genese(Files.readString(d.resolve(a[i] + ".json")), q -> { try { return Files.readAllBytes(act.resolve(q + ".act")); } catch (IOException e) { throw new UncheckedIOException(e); } });
            if (System.getenv("CHAUD") != null) { Arrivee.autour(g, X + 3000, Z, a[i].equals("venus"), 180.); } long t = System.nanoTime(); List<Arrivee.Lieu> l = Arrivee.autour(g, X, Z, a[i].equals("venus"), voit.getOrDefault(a[i], 180.)); double ms = (System.nanoTime() - t) / 1e6; if (l.isEmpty()) { System.out.println(a[i] + " aucun"); continue; } Arrivee.Lieu q = l.get(0);
            System.out.printf(Locale.ROOT, "%s %d %d %d %.1f %.1f %.0f %.0f %s%n", a[i], q.x(), q.y(), q.z(), q.cap(), q.pente(), q.note(), ms, q.vise() == null ? "horizon" : "geant" + q.vise()[3]);
        }
    }
}
