package fr.wecraft.rebirth.coroner;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import fr.wecraft.rebirth.health.BodyState;
import fr.wecraft.rebirth.health.Diseases;
import fr.wecraft.rebirth.health.Health;
import fr.wecraft.rebirth.meridian.MeridianService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** Service du coroner : corps à la mort, rapport, sépulture spatiale par les sas, journal Meridian. */
public final class Coroner {
    private Coroner() {}

    public static void log(String text) {
        MeridianService svc = MeridianService.get();
        if (svc != null && svc.link() != null && svc.link().online()) svc.link().event("CORONER", text, "info");
    }

    static String diseasesOf(ServerPlayer p) {
        BodyState b = Health.body(p);
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, BodyState.Infection> e : b.infections.entrySet()) {
            var d = Diseases.def(e.getKey());
            out.add((d != null && !d.name.isEmpty() ? d.name : e.getKey()) + " (stade " + (e.getValue().stage + 1) + ")");
        }
        if (b.blood < BodyState.BLOOD_MAX * 0.4f) out.add("hémorragie massive");
        return String.join(", ", out);
    }

    /** À la mort d'un joueur : le corps reste sur place, avec ses affaires (sauf règle « keepInventory »). */
    public static void onDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel sl)) return;
        CorpseEntity c = CorpseEntity.of(p, e.getSource());
        int i = 0;
        for (ItemEntity it : e.getDrops()) if (i < c.items.getContainerSize()) c.items.setItem(i++, it.getItem().copy());
        if (i > 0) e.getDrops().clear();
        sl.addFreshEntity(c);
        log("Décès de " + c.name() + " : " + c.cause + (c.diseases.isEmpty() ? "" : " · pathologies : " + c.diseases) + ".");
    }

    /** Rapport du coroner (papier avec les constats). */
    static ItemStack report(CompoundTag t, String coroner) {
        ItemStack r = new ItemStack(Items.PAPER);
        r.set(DataComponents.CUSTOM_NAME, Component.literal("Rapport du coroner · " + t.getString("name")).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.WHITE)));
        String when = t.getLong("t") > 0 ? new SimpleDateFormat("dd/MM HH:mm").format(new Date(t.getLong("t"))) : "inconnue";
        List<Component> lore = new ArrayList<>();
        lore.add(Component.literal("Défunt : " + t.getString("name")).withStyle(ChatFormatting.GRAY));
        lore.add(Component.literal("Heure du décès : " + when).withStyle(ChatFormatting.GRAY));
        lore.add(Component.literal("Cause : " + t.getString("cause")).withStyle(ChatFormatting.GRAY));
        lore.add(Component.literal("Pathologies : " + (t.getString("diseases").isEmpty() ? "aucune décelée" : t.getString("diseases"))).withStyle(ChatFormatting.GRAY));
        lore.add(Component.literal("Établi par " + coroner).withStyle(ChatFormatting.DARK_GRAY));
        r.set(DataComponents.LORE, new ItemLore(lore));
        log("Rapport du coroner établi pour " + t.getString("name") + " par " + coroner + ".");
        return r;
    }

    /** Sépulture spatiale : les corps (housses ou non) présents dans la chambre d'un sas qui s'ouvre sur le vide. */
    public static int eject(ServerLevel level, AABB chamber, String airlock) {
        int n = 0;
        for (Entity e : level.getEntities((Entity) null, chamber, x -> x instanceof CorpseEntity || x instanceof ItemEntity ie && BodyBagItem.full(ie.getItem()))) {
            String name = e instanceof CorpseEntity c ? c.name() : BodyBagItem.name(((ItemEntity) e).getItem());
            level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 0.3, e.getZ(), 20, 0.4, 0.3, 0.4, 0.15);
            level.playSound(null, BlockPos.containing(e.position()), SoundEvents.ELYTRA_FLYING, SoundSource.BLOCKS, 1.2f, 0.8f);
            e.discard();
            log("Sépulture spatiale : le corps de " + name + " a été confié au vide par le sas " + airlock + ".");
            for (var pl : level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, chamber.inflate(16)))
                pl.displayClientMessage(Component.literal("Le corps de " + name + " a été confié au vide.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
            n++;
        }
        return n;
    }
}
