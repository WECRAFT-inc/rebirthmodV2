package fr.wecraft.rebirth.atlas;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.GiantSpec;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Noyau A.T.L.A.S. (3 × 3 × 2) : l'œil de l'ordinateur de bord et ses six modules mémoire, à retirer pour l'éteindre. */
public class AtlasCore extends GiantCoreBlockEntity {
    public static final GiantSpec SPEC = new GiantSpec("atlas_core", 3, 3, 2);
    /** Centre des modules sur la façade, en pixels : x vers la droite, y vers le haut. */
    public static final float[][] AT = {{-17, 36}, {17, 36}, {-17, 25}, {17, 25}, {-17, 14}, {17, 14}};
    public static final java.util.Set<AtlasCore> LOADED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** Client : glissement affiché de chaque module, 0 en place, 1 sorti ; ouverture de l'iris. */
    public final float[] slide = new float[Atlas.MODULES], slideO = new float[Atlas.MODULES];
    public float iris = 1, irisO = 1;

    /** Manœuvre en cours, par joueur : module, premier et dernier clic. */
    private final Map<UUID, int[]> hands = new HashMap<>();

    public AtlasCore(BlockPos p, BlockState s) { super(ModBlockEntities.ATLAS_CORE.get(), p, s); running = true; intensity = 1; }

    @Override public GiantSpec spec() { return SPEC; }
    @Override public double powerDemand() { return 4000; }
    @Override public boolean vitalPower() { return true; }
    @Override public String runSound() { return Atlas.down() ? null : "giant.hum"; }
    @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel) LOADED.add(this); }
    @Override public void setRemoved() { super.setRemoved(); LOADED.remove(this); }

    /** Point du monde en face d'un point de la façade (pixels). */
    private Vec3 front(double x, double y, double z) {
        var f = facing(); var r = f.getCounterClockWise();
        return Vec3.atBottomCenterOf(worldPosition).add(r.getStepX() * x / 16 + f.getStepX() * z / 16, y / 16, r.getStepZ() * x / 16 + f.getStepZ() * z / 16);
    }
    Vec3 module(int i) { return front(AT[i][0], AT[i][1], 10); }
    Vec3 eye() { return front(0, 26, 12); }

    /** Module visé par ce joueur, ou -1. */
    private int aimed(Player p) {
        HitResult h = p.pick(6, 1, false);
        if (h.getType() != HitResult.Type.BLOCK) return -1;
        Vec3 d = h.getLocation().subtract(Vec3.atBottomCenterOf(worldPosition));
        var f = facing(); var r = f.getCounterClockWise();
        double x = (d.x * r.getStepX() + d.z * r.getStepZ()) * 16, y = d.y * 16, z = (d.x * f.getStepX() + d.z * f.getStepZ()) * 16;
        if (z < 0) return -1;   // par l'arrière, rien à saisir
        for (int i = 0; i < AT.length; i++) if (Math.abs(x - AT[i][0]) < 7.5 && Math.abs(y - AT[i][1]) < 5.4) return i;
        return -1;
    }

    @Override
    public InteractionResult use(Player player) {
        if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.PASS;
        int i = aimed(p), now = p.server.getTickCount();
        int[] h = hands.get(p.getUUID());
        if (h == null || h[0] != i || now - h[2] > 9) { if (h != null && h[0] >= 0) Atlas.get(p.server).release(h[0]); h = new int[]{i, now, now, 0}; }
        h[2] = now;
        hands.put(p.getUUID(), h);
        int held = h[3] == 1 ? 0 : now - h[1];   // après une manœuvre, il faut relâcher
        Component c = h[3] == 1 ? null : Atlas.get(p.server).handle(p, this, i, held);
        if (i >= 0 && held >= 44) h[3] = 1;
        if (c != null) p.displayClientMessage(c, true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void serverTick(ServerLevel l) {
        running = !Atlas.down(); intensity = !running ? 0 : fr.wecraft.rebirth.power.PowerGrid.get(l.getServer()).isOn(l, worldPosition) ? 1 : 0.35f;   // interrupteur levé : batteries de secours
        if (ticks % 5 == 0) hands.values().removeIf(h -> { if (l.getServer().getTickCount() - h[2] <= 9) return false; if (h[0] >= 0) Atlas.get(l.getServer()).release(h[0]); return true; });
    }

    /** Client : état lu dans le dernier message du serveur (modules sortis, ouverture de l'œil). */
    public static java.util.function.IntFunction<Float> want = i -> 0f;
    public static java.util.function.Supplier<Float> open = () -> 1f;

    @Override
    protected void clientTick() {
        super.clientTick();
        for (int i = 0; i < slide.length; i++) { slideO[i] = slide[i]; slide[i] += (want.apply(i) - slide[i]) * 0.22f; }
        irisO = iris; iris += (open.get() - iris) * 0.12f;
    }

    @Override
    protected void info(List<Component> l) { if (level != null && level.getServer() != null) l.add(Atlas.get(level.getServer()).status()); }
}
