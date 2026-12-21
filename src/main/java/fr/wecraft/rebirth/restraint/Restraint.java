package fr.wecraft.rebirth.restraint;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Contrainte des personnes : paralysie du taser (au sol, figé quelques secondes) et menottes (ni outils, ni inventaire,
 * ni machines ; laisse vers celui qui le tient ou attaché à un poteau, une barrière, un mur). Une clé de menottes,
 * même au fond de l'inventaire, libère ; sinon, frapper comme pour casser un bloc use les menottes jusqu'à ce qu'elles
 * cèdent. L'état des menottes est gardé dans les données du joueur (déconnexion comprise).
 */
public final class Restraint {
    public static final Restraint INSTANCE = new Restraint();
    private Restraint() {}

    private static final String TAG = "rebirth_cuffs";
    private static final long NO_POST = Long.MIN_VALUE;
    private static final Map<UUID, Long> STUN_UNTIL = new HashMap<>();

    /* ------------------------------------------------------------------ état */

    public static boolean stunned(Player p) {
        Long t = STUN_UNTIL.get(p.getUUID());
        return t != null && p.level().getGameTime() < t;
    }

    @Nullable private static CompoundTag cuffs(Player p) {
        CompoundTag t = p.getPersistentData();
        return t.contains(TAG) ? t.getCompound(TAG) : null;
    }

    public static boolean cuffed(Player p) { return cuffs(p) != null; }
    public static boolean restrained(Player p) { return cuffed(p) || stunned(p); }

    private static int wearLimit() { return Math.max(20, RebirthConfig.HANDCUFF_BREAK_SECONDS.get() * 20); }

    /** Taser : au sol, paralysé ticks ticks. */
    public static void stun(ServerPlayer p, int ticks) {
        STUN_UNTIL.put(p.getUUID(), p.level().getGameTime() + ticks);
        p.setForcedPose(Pose.SWIMMING);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, false, false));
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1f, 1.4f);
        p.displayClientMessage(Component.literal("Décharge de taser : vous êtes au sol, paralysé.").withStyle(ChatFormatting.YELLOW), true);
        sync(p);
    }

    public static boolean cuff(ServerPlayer officer, ServerPlayer t) {
        if (cuffed(t)) return false;
        CompoundTag c = new CompoundTag();
        c.putInt("wear", 0);
        t.getPersistentData().put(TAG, c);
        t.level().playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1f, 1.2f);
        t.displayClientMessage(Component.literal("Vous êtes menotté par " + officer.getName().getString() + ".").withStyle(ChatFormatting.RED), false);
        officer.displayClientMessage(Component.literal(t.getName().getString() + " est menotté. Une laisse ou une chaîne en main : le faire suivre.").withStyle(ChatFormatting.AQUA), true);
        sync(t);
        return true;
    }

    public static void uncuff(ServerPlayer t, @Nullable ServerPlayer by, boolean broken) {
        if (!cuffed(t)) return;
        t.getPersistentData().remove(TAG);
        t.level().playSound(null, t.getX(), t.getY(), t.getZ(), broken ? SoundEvents.ITEM_BREAK : SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1f, 1f);
        if (!broken) {
            ServerPlayer to = by != null ? by : t;
            if (!to.isCreative()) to.getInventory().placeItemBackInInventory(new ItemStack(ModItems.HANDCUFFS.get()));
        }
        t.displayClientMessage(Component.literal(broken ? "Les menottes cèdent !" : "Menottes ouvertes.").withStyle(ChatFormatting.GREEN), true);
        sync(t);
    }

    @Nullable private static UUID leader(CompoundTag c) { return c.hasUUID("leader") ? c.getUUID("leader") : null; }
    private static long post(CompoundTag c) { return c.contains("post") ? c.getLong("post") : NO_POST; }

    /** Laisse : attache à ce joueur, ou la lui reprend s'il la tenait déjà. */
    public static void lead(ServerPlayer holder, ServerPlayer t) {
        CompoundTag c = cuffs(t);
        if (c == null) return;
        if (holder.getUUID().equals(leader(c))) { c.remove("leader"); holder.displayClientMessage(Component.literal("Vous lâchez la laisse.").withStyle(ChatFormatting.GRAY), true); }
        else { c.putUUID("leader", holder.getUUID()); c.remove("post"); holder.displayClientMessage(Component.literal(t.getName().getString() + " vous suit. Clic sur un poteau, une barrière ou un mur pour l'y attacher.").withStyle(ChatFormatting.AQUA), true); }
        holder.level().playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.PLAYERS, 1f, 1f);
        sync(t);
    }

    private static boolean postable(BlockState s) {
        return s.is(BlockTags.FENCES) || s.is(BlockTags.WALLS) || s.is(net.minecraft.world.level.block.Blocks.IRON_BARS) || s.is(net.minecraft.world.level.block.Blocks.CHAIN);
    }

    private static boolean leadItem(ItemStack s) { return s.is(Items.LEAD) || s.is(Items.CHAIN); }

    /* ------------------------------------------------------------------ synchro */

    public static void sync(ServerPlayer p) {
        CompoundTag c = cuffs(p);
        Long until = STUN_UNTIL.get(p.getUUID());
        int stun = until == null ? 0 : (int) Math.max(0, until - p.level().getGameTime());
        int leader = -1;
        if (c != null && leader(c) != null) {
            ServerPlayer l = p.server.getPlayerList().getPlayer(leader(c));
            if (l != null && l.level() == p.level()) leader = l.getId();
        }
        var pl = new RestraintPayloads.State(p.getId(), stun, c != null, leader, c == null ? NO_POST : post(c), c == null ? 0 : c.getInt("wear") / (float) wearLimit());
        PacketDistributor.sendToPlayersInDimension(p.serverLevel(), pl);
    }

    /* ------------------------------------------------------------------ événements */

    @SubscribeEvent
    public void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        long now = p.level().getGameTime();
        Long until = STUN_UNTIL.get(p.getUUID());
        if (until != null) {
            if (now >= until) { STUN_UNTIL.remove(p.getUUID()); p.setForcedPose(null); sync(p); }
            else { Vec3 v = p.getDeltaMovement(); p.setDeltaMovement(0, Math.min(0, v.y), 0); p.hurtMarked = true; }
        }
        CompoundTag c = cuffs(p);
        if (c == null) return;
        // laisse : on est tiré vers celui qui la tient, ou retenu près du poteau
        Vec3 anchor = null;
        double slack = 3.5;
        UUID lid = leader(c);
        if (lid != null) {
            ServerPlayer l = p.server.getPlayerList().getPlayer(lid);
            if (l != null && l.level() == p.level()) anchor = l.position();
            else if (l == null) { c.remove("leader"); sync(p); }
        } else if (post(c) != NO_POST) {
            BlockPos q = BlockPos.of(post(c));
            if (p.level().isLoaded(q) && !postable(p.level().getBlockState(q))) { c.remove("post"); sync(p); }
            else { anchor = Vec3.atBottomCenterOf(q); slack = 2.5; }
        }
        if (anchor != null) {
            Vec3 d = anchor.subtract(p.position());
            double len = d.length();
            if (len > 16) p.teleportTo(anchor.x, anchor.y, anchor.z);
            else if (len > slack) {
                Vec3 pull = d.normalize().scale(Math.min(1.2, (len - slack) * 0.3));
                p.setDeltaMovement(p.getDeltaMovement().scale(0.5).add(pull.x, Math.max(pull.y, 0) + (p.onGround() && pull.horizontalDistance() > 0.3 ? 0.1 : 0), pull.z));
                p.hurtMarked = true;
            }
        }
        if (now % 20 == 0) {
            sync(p);
            int pct = Math.round(100f * c.getInt("wear") / wearLimit());
            p.displayClientMessage(Component.literal("Menotté" + (pct > 0 ? " · menottes usées à " + pct + " %" : "") + " — frappez pour les forcer").withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** Frapper comme pour casser un bloc : rien ne casse, mais les menottes s'usent. */
    @SubscribeEvent
    public void breakSpeed(PlayerEvent.BreakSpeed e) {
        Player p = e.getEntity();
        if (!restrained(p)) return;
        e.setNewSpeed(0);
        if (p instanceof ServerPlayer sp && cuffed(sp)) {
            CompoundTag c = cuffs(sp);
            int w = c.getInt("wear") + 1;
            c.putInt("wear", w);
            if (w % 40 == 0) sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 0.6f, 0.8f + sp.getRandom().nextFloat() * 0.4f);
            if (w >= wearLimit()) uncuff(sp, null, true);
        }
    }

    @SubscribeEvent
    public void rightBlock(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        // celui qui tient une laisse l'attache à un poteau
        if (!restrained(p) && leadItem(e.getItemStack()) && postable(e.getLevel().getBlockState(e.getPos())) && p instanceof ServerPlayer sp) {
            for (ServerPlayer t : sp.server.getPlayerList().getPlayers()) {
                CompoundTag c = cuffs(t);
                if (c == null || !sp.getUUID().equals(leader(c))) continue;
                c.remove("leader");
                c.putLong("post", e.getPos().asLong());
                sp.level().playSound(null, e.getPos(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.PLAYERS, 1f, 1f);
                sp.displayClientMessage(Component.literal(t.getName().getString() + " est attaché.").withStyle(ChatFormatting.AQUA), true);
                sync(t);
                e.setCanceled(true);
                e.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        if (restrained(p)) { e.setCanceled(true); e.setCancellationResult(InteractionResult.FAIL); }
    }

    @SubscribeEvent
    public void rightItem(PlayerInteractEvent.RightClickItem e) {
        if (restrained(e.getEntity())) { e.setCanceled(true); e.setCancellationResult(InteractionResult.FAIL); }
    }

    @SubscribeEvent
    public void leftBlock(PlayerInteractEvent.LeftClickBlock e) {
        // le clic lui-même reste permis (il use les menottes via BreakSpeed) mais n'actionne rien
        if (restrained(e.getEntity()) && e.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) e.setUseItem(net.neoforged.neoforge.common.util.TriState.FALSE);
    }

    @SubscribeEvent
    public void entity(PlayerInteractEvent.EntityInteract e) {
        Player p = e.getEntity();
        if (restrained(p)) { e.setCanceled(true); e.setCancellationResult(InteractionResult.FAIL); return; }
        if (!(e.getTarget() instanceof ServerPlayer t) || !(p instanceof ServerPlayer sp)) return;
        if (cuffed(t) && leadItem(e.getItemStack())) {
            lead(sp, t);
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public void entitySpecific(PlayerInteractEvent.EntityInteractSpecific e) {
        if (restrained(e.getEntity())) { e.setCanceled(true); e.setCancellationResult(InteractionResult.FAIL); }
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent e) {
        if (restrained(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public void container(PlayerContainerEvent.Open e) {
        if (e.getEntity() instanceof ServerPlayer p && restrained(p)) p.closeContainer();
    }

    @SubscribeEvent
    public void toss(ItemTossEvent e) {
        if (restrained(e.getPlayer())) {
            e.getPlayer().getInventory().placeItemBackInInventory(e.getEntity().getItem());
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            sync(p);
            for (ServerPlayer o : p.server.getPlayerList().getPlayers()) if (o != p && restrained(o)) sync(o);
        }
    }

    @SubscribeEvent
    public void death(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            STUN_UNTIL.remove(p.getUUID());
            p.setForcedPose(null);
            if (cuffed(p)) { p.getPersistentData().remove(TAG); sync(p); }
        }
    }

    /** Le joueur menotté utilise une clé de son inventaire. */
    public static void useKey(ServerPlayer p) {
        if (!cuffed(p)) return;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(ModItems.HANDCUFF_KEY.get())) { uncuff(p, p, false); return; }
        p.displayClientMessage(Component.literal("Aucune clé de menottes sur vous.").withStyle(ChatFormatting.RED), true);
    }
}
