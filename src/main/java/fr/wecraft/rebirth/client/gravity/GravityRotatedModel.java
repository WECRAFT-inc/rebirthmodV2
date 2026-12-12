package fr.wecraft.rebirth.client.gravity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.wecraft.rebirth.gravity.GravityShapes;
import fr.wecraft.rebirth.gravity.GravityZone;
import fr.wecraft.rebirth.network.ClientGravityZones;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/**
 * Zones de gravité : le modèle d'un bloc placé dans une zone est tourné (géométrie, textures, normales et faces
 * masquées) pour que son bas regarde le nouveau sol. Passe par les données de modèle NeoForge, donc fonctionne
 * aussi avec Sodium / Embeddium, qui ne passent pas par le rendu vanilla des blocs.
 */
public class GravityRotatedModel extends BakedModelWrapper<BakedModel> {
    public static final ModelProperty<Direction> DOWN = new ModelProperty<>();
    private static final int STRIDE = 8; // format BLOCK : position(3) couleur uv(2) lumière normale
    private static final Map<BakedQuad, BakedQuad[]> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    public GravityRotatedModel(BakedModel original) {
        super(original);
    }

    /** Nouveau bas du bloc en pos d'après les zones reçues du serveur, ou null. */
    @Nullable
    public static Direction downAt(BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return null;
        GravityZone z = ClientGravityZones.zoneAt(level.dimension().location(), Vec3.atCenterOf(pos));
        if (z == null) return null;
        Direction d = z.axisDirection();
        return d == Direction.DOWN ? null : d;
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        ModelData d = super.getModelData(level, pos, state, data);
        Direction down = downAt(pos);
        return down == null ? d : d.derive().with(DOWN, down).build();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data, @Nullable RenderType type) {
        Direction down = data.get(DOWN);
        if (down == null) return super.getQuads(state, side, rand, data, type);
        Quaternionf q = GravityShapes.rotation(down);
        Direction from = side == null ? null : rotate(new Quaternionf(q).conjugate(), side);
        List<BakedQuad> src = super.getQuads(state, from, rand, data, type);
        if (src.isEmpty()) return src;
        List<BakedQuad> out = new ArrayList<>(src.size());
        for (BakedQuad bq : src) out.add(rotated(bq, down, q));
        return out;
    }

    private static Direction rotate(Quaternionf q, Direction d) {
        Vector3f v = q.transform(new Vector3f(d.getStepX(), d.getStepY(), d.getStepZ()));
        return Direction.getNearest(v.x, v.y, v.z);
    }

    private static BakedQuad rotated(BakedQuad bq, Direction down, Quaternionf q) {
        BakedQuad[] slot = CACHE.computeIfAbsent(bq, k -> new BakedQuad[6]);
        BakedQuad r = slot[down.ordinal()];
        if (r != null) return r;
        int[] v = bq.getVertices().clone();
        Vector3f p = new Vector3f();
        for (int i = 0; i + STRIDE <= v.length; i += STRIDE) {
            p.set(Float.intBitsToFloat(v[i]) - 0.5f, Float.intBitsToFloat(v[i + 1]) - 0.5f, Float.intBitsToFloat(v[i + 2]) - 0.5f);
            q.transform(p);
            v[i] = Float.floatToRawIntBits(p.x + 0.5f);
            v[i + 1] = Float.floatToRawIntBits(p.y + 0.5f);
            v[i + 2] = Float.floatToRawIntBits(p.z + 0.5f);
            int n = v[i + 7];
            if (n != 0) {
                p.set((byte) n / 127f, (byte) (n >> 8) / 127f, (byte) (n >> 16) / 127f);
                q.transform(p);
                v[i + 7] = (n & 0xFF000000) | ((Math.round(p.z * 127) & 0xFF) << 16) | ((Math.round(p.y * 127) & 0xFF) << 8) | (Math.round(p.x * 127) & 0xFF);
            }
        }
        r = new BakedQuad(v, bq.getTintIndex(), rotate(q, bq.getDirection()), bq.getSprite(), bq.isShade(), bq.hasAmbientOcclusion());
        slot[down.ordinal()] = r;
        return r;
    }
}
