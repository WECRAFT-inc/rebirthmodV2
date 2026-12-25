package fr.wecraft.rebirth.coroner;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.health.BodyPart;
import fr.wecraft.rebirth.health.BodyState;
import fr.wecraft.rebirth.health.Diseases;
import fr.wecraft.rebirth.health.Health;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * Autopsie : à la mort, on relève tout ce qu'un médecin légiste pourrait retrouver sur le corps. La table d'autopsie
 * en tire un rapport complet (carnet signé) : identité génétique (qui peut contredire la puce portée), heure et cause
 * du décès, lésions par région, perte de sang, pathologies (même non diagnostiquées), toxicologie, conditions
 * ambiantes, objets retrouvés.
 */
public final class Autopsy {
    private Autopsy() {}

    /** Relevé au moment de la mort. */
    static CompoundTag capture(ServerPlayer p, DamageSource src) {
        CompoundTag t = new CompoundTag();
        t.putString("real", fr.wecraft.rebirth.meridian.MeridianService.displayName(p));
        BodyState b = Health.body(p);
        ListTag parts = new ListTag();
        for (BodyPart part : BodyPart.VALUES) {
            CompoundTag x = new CompoundTag();
            x.putString("n", part.label);
            x.putFloat("f", b.frac(part));
            x.putBoolean("frac", b.fracture[part.ordinal()]);
            x.putInt("bleed", b.bleed[part.ordinal()]);
            parts.add(x);
        }
        t.put("parts", parts);
        t.putFloat("blood", b.blood / BodyState.BLOOD_MAX);
        ListTag inf = new ListTag();
        for (Map.Entry<String, BodyState.Infection> e : b.infections.entrySet()) {
            var d = Diseases.def(e.getKey());
            inf.add(StringTag.valueOf((d != null && !d.name.isEmpty() ? d.name : e.getKey()) + " — stade " + (e.getValue().stage + 1) + (e.getValue().diagnosed ? "" : " (non diagnostiquée)")));
        }
        t.put("inf", inf);
        ListTag tox = new ListTag();
        for (MobEffectInstance m : p.getActiveEffects()) tox.add(StringTag.valueOf(m.getEffect().value().getDisplayName().getString() + (m.getAmplifier() > 0 ? " (forte dose)" : "")));
        if (b.morphine > 0) tox.add(StringTag.valueOf("Morphine"));
        t.put("tox", tox);
        t.putInt("air", p.getAirSupply());
        t.putString("src", src.getMsgId());
        if (p.level() instanceof ServerLevel sl) {
            Compartment c = CompartmentManager.get(sl).at(p.blockPosition());
            if (c == null) c = CompartmentManager.get(sl).at(p.blockPosition().above());
            if (c != null) { t.putDouble("kpa", c.pressureKPa()); t.putDouble("o2", c.o2KPa()); t.putDouble("temp", c.temperature()); }
            else t.putBoolean("vac", CompartmentManager.isVacuumDimension(sl));
            try { t.putString("room", fr.wecraft.rebirth.power.ShipPlace.of(sl, p.blockPosition()).room()); } catch (RuntimeException ignored) {}
        }
        return t;
    }

    private static String pct(double f) { return Math.round(f * 100) + " %"; }

    private static String delay(long ms) {
        long m = ms / 60000;
        return m < 60 ? m + " min" : m < 48 * 60 ? (m / 60) + " h " + (m % 60) + " min" : (m / 1440) + " jours";
    }

    /** Rapport d'autopsie à partir des données d'une housse mortuaire. */
    static ItemStack report(CompoundTag bag, ItemContainerContents belongings, String doctor) {
        CompoundTag a = bag.getCompound("autopsy");
        String declared = bag.getString("name"), real = a.getString("real");
        long died = bag.getLong("t");
        List<String> pages = new ArrayList<>();
        StringBuilder p1 = new StringBuilder();
        p1.append("RAPPORT D'AUTOPSIE\nMédecine légale · A.T.L.A.S.\n\n");
        p1.append("Identité portée (puce) :\n").append(declared).append("\n\n");
        p1.append("Identité génétique :\n").append(real.isEmpty() ? "non établie" : real).append("\n");
        if (!real.isEmpty() && !real.equalsIgnoreCase(declared)) p1.append("\n⚠ DISCORDANCE : la puce ne correspond pas au défunt.\n");
        p1.append("\nDécès : ").append(died > 0 ? new SimpleDateFormat("dd/MM HH:mm").format(new Date(died)) : "inconnu");
        if (died > 0) p1.append("\nIl y a ").append(delay(System.currentTimeMillis() - died));
        if (a.contains("room")) p1.append("\nLieu : ").append(a.getString("room"));
        pages.add(p1.toString());

        StringBuilder p2 = new StringBuilder("CAUSE ET LÉSIONS\n\n");
        p2.append(bag.getString("cause")).append("\n\n");
        for (Tag t : a.getList("parts", Tag.TAG_COMPOUND)) {
            CompoundTag x = (CompoundTag) t;
            float f = x.getFloat("f");
            if (f >= 0.999f && !x.getBoolean("frac") && x.getInt("bleed") == 0) continue;
            p2.append("· ").append(x.getString("n")).append(" : ").append(f <= 0.001f ? "détruite" : "intègre à " + pct(f));
            if (x.getBoolean("frac")) p2.append(", fracture");
            if (x.getInt("bleed") > 0) p2.append(", hémorragie");
            p2.append("\n");
        }
        if (a.contains("blood")) p2.append("\nVolume sanguin : ").append(pct(a.getFloat("blood"))).append(a.getFloat("blood") < 0.45f ? " (choc hémorragique)" : "");
        pages.add(p2.toString());

        StringBuilder p3 = new StringBuilder("PATHOLOGIES\n\n");
        ListTag inf = a.getList("inf", Tag.TAG_STRING);
        if (inf.isEmpty()) p3.append("Aucune infection décelée.\n");
        for (Tag t : inf) p3.append("· ").append(t.getAsString()).append("\n");
        p3.append("\nTOXICOLOGIE\n");
        ListTag tox = a.getList("tox", Tag.TAG_STRING);
        if (tox.isEmpty()) p3.append("Rien à signaler.\n");
        for (Tag t : tox) p3.append("· ").append(t.getAsString()).append("\n");
        if (a.contains("air") && a.getInt("air") <= 0) p3.append("\nPoumons : signes d'asphyxie.");
        pages.add(p3.toString());

        StringBuilder p4 = new StringBuilder("CONDITIONS ET EFFETS\n\n");
        if (a.contains("kpa")) p4.append(String.format(Locale.ROOT, "Pièce : %.0f kPa, O₂ %.1f kPa, %.0f °C\n", a.getDouble("kpa"), a.getDouble("o2"), a.getDouble("temp")));
        else if (a.getBoolean("vac")) p4.append("Corps exposé au vide spatial.\n");
        int n = 0;
        List<String> chips = new ArrayList<>();
        for (ItemStack s : belongings.nonEmptyItems()) {
            n++;
            if (s.is(fr.wecraft.rebirth.registry.ModItems.CHIP.get())) chips.add(fr.wecraft.rebirth.util.Noms.de(s));
        }
        p4.append("\nEffets personnels : ").append(n).append(n > 1 ? " objets" : " objet").append("\n");
        for (String c : chips) p4.append("· Puce : ").append(c).append("\n");
        p4.append("\nÉtabli par ").append(doctor).append(".");
        pages.add(p4.toString());

        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> comp = new ArrayList<>();
        for (String s : pages) comp.add(Filterable.passThrough(Component.literal(s)));
        String title = ("Autopsie · " + declared);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title.length() > 32 ? title.substring(0, 32) : title), doctor, 0, comp, true));
        MutableComponent summary = Component.literal("Autopsie de " + declared + (real.isEmpty() || real.equalsIgnoreCase(declared) ? "" : " (identité réelle : " + real + ")")
                + " par " + doctor + " : " + bag.getString("cause") + (inf.isEmpty() ? "" : " · " + inf.size() + " pathologie(s)") + ".");
        var svc = fr.wecraft.rebirth.meridian.MeridianService.get();
        if (svc != null && svc.link() != null && svc.link().online()) svc.link().event("MÉDECINE LÉGALE", summary.getString(), "crew");
        return book;
    }
}
