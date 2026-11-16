package fr.wecraft.rebirth.client.camera;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;

import fr.wecraft.rebirth.camera.CamTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.network.PacketDistributor;

/** Répond aux demandes de textures du serveur : échantillons 16 × 16 des faces d'un bloc, teinte comprise. */
public final class CamTexClient {
    private CamTexClient() {}

    private static final Map<ResourceLocation, int[]> SPRITES = new HashMap<>();

    public static void onNeed(CamTextures.Need n) {
        Minecraft mc = Minecraft.getInstance();
        for (String s : n.ids()) {
            ResourceLocation id = ResourceLocation.tryParse(s);
            if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) continue;
            Block b = BuiltInRegistries.BLOCK.get(id);
            int[] px = new int[768];
            try {
                BlockState st = b.defaultBlockState();
                BakedModel m = mc.getBlockRenderer().getBlockModel(st);
                face(mc, st, m, Direction.UP, px, 0);
                face(mc, st, m, Direction.DOWN, px, 256);
                face(mc, st, m, Direction.NORTH, px, 512);
            } catch (RuntimeException ignored) {}
            PacketDistributor.sendToServer(new CamTextures.Data(s, px));
        }
    }

    private static void face(Minecraft mc, BlockState st, BakedModel m, Direction d, int[] out, int off) {
        RandomSource r = RandomSource.create(42);
        List<BakedQuad> qs = new ArrayList<>(m.getQuads(st, d, r, ModelData.EMPTY, null));
        if (qs.isEmpty()) for (BakedQuad q : m.getQuads(st, null, RandomSource.create(42), ModelData.EMPTY, null)) if (q.getDirection() == d) qs.add(q);
        if (qs.isEmpty()) {
            for (Direction o : Direction.values()) { qs.addAll(m.getQuads(st, o, RandomSource.create(42), ModelData.EMPTY, null)); if (!qs.isEmpty()) break; }
        }
        if (qs.isEmpty()) { paint(mc, st, m.getParticleIcon(ModelData.EMPTY), -1, out, off); return; }
        for (BakedQuad q : qs) paint(mc, st, q.getSprite(), q.isTinted() ? mc.getBlockColors().getColor(st, null, null, q.getTintIndex()) : -1, out, off);
    }

    private static void paint(Minecraft mc, BlockState st, TextureAtlasSprite sp, int tint, int[] out, int off) {
        int[] src = sprite(mc, sp.contents().name());
        if (src == null) return;
        for (int i = 0; i < 256; i++) {
            int c = src[i];
            if ((c >>> 24) < 128) continue;
            if (tint != -1) {
                int r = ((c >> 16) & 255) * ((tint >> 16) & 255) / 255, g = ((c >> 8) & 255) * ((tint >> 8) & 255) / 255, b = (c & 255) * (tint & 255) / 255;
                c = 0xFF000000 | r << 16 | g << 8 | b;
            }
            out[off + i] = c | 0xFF000000;
        }
    }

    /** Première image de la texture, ramenée à 16 × 16, en ARVB. */
    private static int[] sprite(Minecraft mc, ResourceLocation name) {
        return SPRITES.computeIfAbsent(name, n -> {
            ResourceLocation file = ResourceLocation.fromNamespaceAndPath(n.getNamespace(), "textures/" + n.getPath() + ".png");
            try (InputStream in = mc.getResourceManager().open(file); NativeImage img = NativeImage.read(in)) {
                int w = img.getWidth(), h = Math.min(img.getHeight(), w);
                int[] o = new int[256];
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int c = img.getPixelRGBA(x * w / 16, y * h / 16);       // ABVR
                    o[y * 16 + x] = (c & 0xFF000000) | (c & 0xFF) << 16 | (c & 0xFF00) | ((c >> 16) & 0xFF);
                }
                return o;
            } catch (Exception e) { return null; }
        });
    }
}
