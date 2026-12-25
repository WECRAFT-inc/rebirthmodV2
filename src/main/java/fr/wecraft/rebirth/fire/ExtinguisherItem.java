package fr.wecraft.rebirth.fire;

import java.util.List;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.blockentity.GasTankBlockEntity;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.gasnet.Holders;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Extincteur à CO₂ : maintenir le clic droit pour souffler un jet de 5 blocs qui éteint les foyers et les flammes
 * des personnes visées. Le CO₂ part dans la pièce. Se recharge sur une cuve de gaz contenant du CO₂ (accroupi, clic droit).
 */
public class ExtinguisherItem extends Item {
    /** CO₂ d'une charge pleine (mol) ; une charge dure 8 s de jet. */
    public static final double CHARGE_MOL = 12;
    public static final int MAX = 160;

    public ExtinguisherItem(Properties p) { super(p.durability(MAX)); }

    private static boolean empty(ItemStack s) { return s.getDamageValue() >= s.getMaxDamage() - 1; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (empty(s)) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("info.rebirth.extinguisher.empty").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(s);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72000; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (empty(stack)) { user.releaseUsingItem(); return; }
        Vec3 eye = user.getEyePosition(), look = user.getLookAngle();
        // Propulsion : en l'air, le jet pousse en sens inverse (très fort en apesanteur). Le mouvement du joueur est
        // calculé chez lui : la poussée s'applique côté client, et le serveur oublie la hauteur de chute.
        if (!user.onGround() && !user.isPassenger()) {
            double g = fr.wecraft.rebirth.gravitycore.api.GravityChangerAPI.getGravityStrength(user);
            double thrust = g < 0.05 ? 0.09 : g < 0.5 ? 0.06 : 0.032;
            if (level.isClientSide && user instanceof Player pl && pl.isLocalPlayer()) {
                Vec3 v = user.getDeltaMovement().subtract(look.scale(thrust));
                double max = g < 0.05 ? 2.6 : 1.4;
                if (v.length() > max) v = v.normalize().scale(max);
                user.setDeltaMovement(v);
                user.hurtMarked = true;
            }
            user.fallDistance = 0;
        }
        if (level.isClientSide) {
            for (int i = 0; i < 5; i++) {
                double sp = 0.5 + level.random.nextDouble() * 0.4;
                level.addParticle(ParticleTypes.CLOUD, eye.x + look.x * 0.6, eye.y - 0.25 + look.y * 0.6, eye.z + look.z * 0.6,
                        look.x * sp + (level.random.nextDouble() - 0.5) * 0.15, look.y * sp + (level.random.nextDouble() - 0.5) * 0.15, look.z * sp + (level.random.nextDouble() - 0.5) * 0.15);
            }
            return;
        }
        ServerLevel sl = (ServerLevel) level;
        if (remaining % 4 == 0) sl.playSound(null, user.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.35f, 1.6f);
        // Le jet : on éteint tout ce qui brûle sur 5 blocs, dans un petit cône
        for (double d = 1; d <= 5; d += 0.5) {
            Vec3 p = eye.add(look.scale(d));
            int r = d > 3 ? 1 : 0;
            BlockPos c = BlockPos.containing(p);
            for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -1 - r, -r), c.offset(r, r, r)))
                if (ShipFires.isFire(sl.getBlockState(q))) ShipFires.extinguish(sl, q.immutable(), true);
        }
        for (Entity e : sl.getEntities(user, new AABB(eye, eye.add(look.scale(5))).inflate(0.8))) e.clearFire();
        user.clearFire();
        // Le CO₂ part dans la pièce
        CompartmentManager cm = CompartmentManager.get(sl);
        Compartment room = cm.at(user.blockPosition());
        if (room != null) {
            var h = Holders.compartment(room, cm);
            h.gas().add(Substance.CO2, CHARGE_MOL / MAX);
            h.changed();
        }
        stack.setDamageValue(Math.min(stack.getMaxDamage() - 1, stack.getDamageValue() + 1));
    }

    /** Recharge sur une cuve contenant du CO₂. */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player p = ctx.getPlayer();
        if (p == null || !p.isShiftKeyDown()) return InteractionResult.PASS;
        var grande = fr.wecraft.rebirth.giant.Cuves.gaz(ctx.getLevel(), ctx.getClickedPos()); Holders.Buffer tank = grande != null ? grande.buffer() : ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof GasTankBlockEntity t ? t.buffer() : null; if (tank == null) return InteractionResult.PASS;
        if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
        ItemStack s = ctx.getItemInHand();
        double need = CHARGE_MOL * s.getDamageValue() / (double) MAX;
        double got = tank.gas().take(Substance.CO2, need);
        tank.changed();
        int back = (int) Math.floor(got / CHARGE_MOL * MAX);
        s.setDamageValue(Math.max(0, s.getDamageValue() - back));
        p.displayClientMessage(Component.translatable(back > 0 ? "info.rebirth.extinguisher.refilled" : "info.rebirth.extinguisher.no_co2"), true);
        if (back > 0) ctx.getLevel().playSound(null, ctx.getClickedPos(), SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6f, 1.5f);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        int pct = Math.round(100f * (stack.getMaxDamage() - 1 - stack.getDamageValue()) / (stack.getMaxDamage() - 1));
        lines.add(Component.translatable("info.rebirth.extinguisher.charge", pct).withStyle(pct > 20 ? ChatFormatting.AQUA : ChatFormatting.RED));
        lines.add(Component.translatable("info.rebirth.extinguisher.hint").withStyle(ChatFormatting.GRAY));
    }
}
