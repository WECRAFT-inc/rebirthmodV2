package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.RebirthMod;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * Dépose le pack de shaders Rebirth dans {@code shaderpacks/Rebirth} (mis à jour avec le mod). S'il n'existe encore
 * aucun réglage Iris / Oculus, le pack est présélectionné (shaders éteints : la touche K les allume).
 */
public final class ShaderPackInstaller {
    private ShaderPackInstaller() {}

    public static void install() {
        try {
            var mf = ModList.get().getModFileById(RebirthMod.MODID);
            if (mf == null) return;
            Path src = mf.getFile().findResource("rebirth_shaderpack");
            if (src == null || !Files.isDirectory(src)) return;
            List<Path> files = new ArrayList<>();
            try (Stream<Path> w = Files.walk(src)) { w.filter(Files::isRegularFile).sorted().forEach(files::add); }
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            for (Path f : files) { md.update(src.relativize(f).toString().getBytes()); md.update(Files.readAllBytes(f)); }
            String hash = HexFormat.of().formatHex(md.digest());
            Path game = FMLPaths.GAMEDIR.get(), dst = game.resolve("shaderpacks").resolve("Rebirth"), stamp = dst.resolve("rebirth.version");
            if (Files.exists(stamp) && Files.readString(stamp).trim().equals(hash)) return;
            for (Path f : files) {
                Path out = dst.resolve(src.relativize(f).toString());
                Files.createDirectories(out.getParent());
                try (InputStream in = Files.newInputStream(f); OutputStream o = Files.newOutputStream(out)) { in.transferTo(o); }
            }
            Files.writeString(stamp, hash);
            preselect(game.resolve("config"));
            RebirthMod.LOGGER.info("Pack de shaders Rebirth installé dans {}", dst);
        } catch (Exception e) {
            RebirthMod.LOGGER.warn("Pack de shaders Rebirth non installé : {}", e.toString());
        }
    }

    /** Présélectionne le pack si Iris / Oculus n'a encore aucun pack choisi. */
    private static void preselect(Path config) throws IOException {
        for (String name : new String[]{"iris.properties", "oculus.properties"}) {
            Path p = config.resolve(name);
            Properties pr = new Properties();
            if (Files.exists(p)) try (InputStream in = Files.newInputStream(p)) { pr.load(in); }
            String cur = pr.getProperty("shaderPack", "");
            if (!cur.isEmpty() && !cur.equals("(internal)")) continue;
            pr.setProperty("shaderPack", "Rebirth");
            if (!pr.containsKey("enableShaders")) pr.setProperty("enableShaders", "false");
            Files.createDirectories(config);
            try (OutputStream o = Files.newOutputStream(p)) { pr.store(o, "Rebirth : pack de shaders présélectionné (touche K pour l'allumer)"); }
        }
    }
}
