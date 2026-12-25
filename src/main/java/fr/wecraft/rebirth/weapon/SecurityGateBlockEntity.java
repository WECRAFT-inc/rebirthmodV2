package fr.wecraft.rebirth.weapon;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class SecurityGateBlockEntity extends BlockEntity {
    /** Ce que le portique détecte : armes, munitions, pièces d'armes, armes blanches, boîtier d'intrusion. */
    public static final TagKey<Item> DETECTABLE = TagKey.create(Registries.ITEM, RebirthMod.id("detectable"));
    private final Set<UUID> inside = new HashSet<>();
    private int alert, tick;

    public SecurityGateBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.SECURITY_GATE.get(), pos, state); }

    void tick() {
        if (!(level instanceof ServerLevel sl)) return;
        if (alert > 0 && --alert == 0) setAlert(false);
        if (++tick % 4 != 0) return;
        boolean ns = getBlockState().getValue(SecurityGateBlock.FACING).getAxis() == Direction.Axis.Z;
        BlockPos p = worldPosition;
        AABB box = ns ? new AABB(p.getX() + 0.16, p.getY(), p.getZ() + 0.1, p.getX() + 0.84, p.getY() + 2, p.getZ() + 0.9)
                : new AABB(p.getX() + 0.1, p.getY(), p.getZ() + 0.16, p.getX() + 0.9, p.getY() + 2, p.getZ() + 0.84);
        Set<UUID> now = new HashSet<>();
        for (ServerPlayer pl : sl.getEntitiesOfClass(ServerPlayer.class, box, e -> !e.isSpectator())) {
            now.add(pl.getUUID());
            if (inside.contains(pl.getUUID())) continue;
            List<String> found = scan(pl);
            if (!found.isEmpty()) trigger(sl, pl, found);
        }
        inside.retainAll(now);
        inside.addAll(now);
    }

    private static List<String> scan(ServerPlayer pl) {
        List<String> out = new ArrayList<>();
        var inv = pl.getInventory();
        for (List<ItemStack> l : List.of(inv.items, inv.armor, inv.offhand))
            for (ItemStack s : l) if (!s.isEmpty() && s.is(DETECTABLE)) {
                String n = fr.wecraft.rebirth.util.Noms.de(s);
                if (!out.contains(n)) out.add(n);
            }
        return out;
    }

    private void trigger(ServerLevel sl, ServerPlayer pl, List<String> found) {
        sl.playSound(null, worldPosition.above(), net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(RebirthMod.id("gate.alarm")), SoundSource.BLOCKS, 1.6f, 1f);
        alert = 50;
        setAlert(true);
        var svc = fr.wecraft.rebirth.meridian.MeridianService.get();
        if (svc != null && svc.link() != null) {
            String what = String.join(", ", found.subList(0, Math.min(3, found.size()))) + (found.size() > 3 ? "…" : "");
            svc.link().event("Portique de sécurité", "Arme détectée sur " + fr.wecraft.rebirth.meridian.MeridianService.displayName(pl) + " (" + what + ").", "security");
        }
    }

    private void setAlert(boolean on) {
        if (level == null) return;
        BlockState s = getBlockState();
        if (s.getValue(SecurityGateBlock.ALERT) == on) return;
        level.setBlock(worldPosition, s.setValue(SecurityGateBlock.ALERT, on), 3);
        BlockState up = level.getBlockState(worldPosition.above());
        if (up.getBlock() instanceof SecurityGateBlock) level.setBlock(worldPosition.above(), up.setValue(SecurityGateBlock.ALERT, on), 3);
    }
}
