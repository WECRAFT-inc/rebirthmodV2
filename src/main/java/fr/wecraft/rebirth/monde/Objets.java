package fr.wecraft.rebirth.monde;

import java.util.List;

import fr.wecraft.rebirth.nav.NavCatalog;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.suit.SuitKind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Ce que les mondes permettent de fabriquer : peu de choses, mais chacune change la suite du voyage. */
public final class Objets {
    private Objets() {}
    private abstract static class Objet extends Item {
        private final String[] texte;
        Objet(Properties p, String... texte) { super(p); this.texte = texte; }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { for (String t : texte) l.add(Component.literal(t).withStyle(ChatFormatting.GRAY)); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) { ItemStack s = p.getItemInHand(h); if (p instanceof ServerPlayer sp) agir(sp, s); return InteractionResultHolder.sidedSuccess(s, l.isClientSide); }
        abstract void agir(ServerPlayer p, ItemStack s);
    }

    /** Il pose le petit au sol, ou le rappelle d'où qu'il soit. */
    public static final class Sifflet extends Objet {
        public Sifflet(Properties p) { super(p, "Clic droit : votre compagnon descend de l'épaule, ou y revient."); }
        @Override void agir(ServerPlayer p, ItemStack s) { p.serverLevel().playSound(null, p, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 0.8f, 1.8f); p.getCooldowns().addCooldown(this, 20); Compagnon.siffler(p); }
    }

    /** Cousue dans le torse d'une combinaison : le chaud et le froid extrêmes l'usent deux fois et demie moins vite. */
    public static final class Doublure extends Objet {
        public Doublure(Properties p) { super(p, "Clic droit, combinaison portée : cousue dans le torse, pour de bon.", "Chaud et froid extrêmes l'usent deux fois et demie moins vite."); }
        @Override
        void agir(ServerPlayer p, ItemStack s) {
            ItemStack t = p.getItemBySlot(EquipmentSlot.CHEST);
            if (SuitKind.of(t) == null) { Lois.info(p, "Portez d'abord le torse d'une combinaison."); return; }
            if (LoisNeuves.doublee(t)) { Lois.info(p, "Cette combinaison est déjà doublée."); return; }
            CustomData.update(DataComponents.CUSTOM_DATA, t, d -> d.putBoolean(LoisNeuves.DOUBLURE, true)); s.consume(1, p);
            p.playNotifySound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1f, 0.8f); Lois.info(p, "Doublure thermique cousue : " + fr.wecraft.rebirth.util.Noms.de(t) + ".");
        }
    }

    /** Relève les systèmes à deux sauts : on choisit sa route en sachant. */
    public static final class Sonde extends Objet {
        private static final int DUREE = 3600;
        public Sonde(Properties p) { super(p, "Clic droit : part relever les systèmes à deux sauts d'ici.", "Trois minutes plus tard, la carte dit quels mondes sont habitables, et à quel prix."); }
        @Override
        void agir(ServerPlayer p, ItemStack s) {
            long r = Navigation.probeLeft(p.server); if (r > 0) { Lois.info(p, "Une sonde est déjà en route : " + Lois.sec(r) + "."); return; }
            List<NavCatalog.StarSystem> l = Navigation.probeTargets(); if (l.isEmpty()) { Lois.info(p, "Tout ce qui est à portée d'une sonde est déjà connu."); return; }
            Navigation.probe(p.server, l.stream().map(q -> q.id).toList(), DUREE); s.consume(1, p);
            p.serverLevel().playSound(null, p, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.2f, 0.7f); p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.FIREWORK, p.getX(), p.getEyeY() + 0.4, p.getZ(), 40, 0.1, 0.8, 0.1, 0.12);
            p.server.getPlayerList().broadcastSystemMessage(Component.literal("Sonde de relevé lancée vers " + String.join(", ", l.stream().map(q -> q.name).toList()) + ". Retour dans trois minutes.").withStyle(ChatFormatting.AQUA), false);
        }
    }

    /** Dans le condenseur, il double ce que rendent seize cristaux d'exotite. */
    public static final class Catalyseur extends Objet {
        public static final int CHARGES = 16;
        public Catalyseur(Properties p) { super(p, "Clic droit sur le condenseur de matière noire.", "Les " + CHARGES + " cristaux d'exotite suivants rendent le double."); }
        @Override void agir(ServerPlayer p, ItemStack s) { Lois.info(p, "Il se place dans un condenseur de matière noire."); }
    }
}
