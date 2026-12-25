package fr.wecraft.rebirth.health;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.power.PowerNode;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Un appareil de labo. L'écran montre la recherche en cours ({@link MedBase}) et ce que cet appareil permet : observer un
 * prélèvement et en reconnaître la famille (microscope), établir un rapport (analyseur), faire pousser une culture dans le
 * bon milieu (incubateur), chercher les trois agents (banc d'essais), produire traitements et vaccins (synthétiseur).
 */
public class LabBlockEntity extends BlockEntity implements PowerNode {
    ItemStack input = ItemStack.EMPTY, output = ItemStack.EMPTY;
    double progress;
    String operator = "";
    /** Travail lancé : milieu (incubateur), « a,b,c » (banc), « med:id » ou « vac:id » (synthétiseur) ; vide : à l'arrêt. */
    String job = "";
    /** Pathogène suivi sur cet appareil, dernier message affiché, essais restants de la culture en place. */
    String target = "", note = "";
    int charges;
    private long wrongUntil;
    private final Set<UUID> viewers = new HashSet<>();
    private String sent = "";

    public LabBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.LAB.get(), pos, state); }

    LabBlock.Kind kind() { return getBlockState().getBlock() instanceof LabBlock b ? b.kind : LabBlock.Kind.MICROSCOPE; }
    boolean busy() { return output.isEmpty() && (kind() == LabBlock.Kind.ANALYZER ? !input.isEmpty() : !job.isEmpty()); }
    int seconds() { return job.startsWith("vac") ? 90 : kind().seconds; }

    @Override public double powerDemand() { return busy() || kind() == LabBlock.Kind.MICROSCOPE && !input.isEmpty() ? kind().watts : 15; }
    @Override public String powerLabel() { return kind().label; }

    static CompoundTag tag(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }
    static boolean sample(ItemStack s) { return s.is(ModItems.BLOOD_SAMPLE.get()) || s.is(ModItems.SWAB_SAMPLE.get()); }

    /** Pathogènes d'un prélèvement ou d'une culture. */
    static List<String> agents(ItemStack s) {
        List<String> l = new ArrayList<>();
        for (Tag x : tag(s).getList("inf", Tag.TAG_STRING)) { String id = x.getAsString().split(":")[0]; if (Diseases.def(id) != null) l.add(id); }
        return l;
    }

    /** Ce que l'appareil accepte. */
    boolean accepts(ItemStack s) {
        return switch (kind()) {
            case MICROSCOPE, INCUBATOR -> sample(s);
            case ANALYZER -> s.is(ModItems.BLOOD_SAMPLE.get());
            case BENCH -> s.is(ModItems.CULTURE.get());
            case SYNTHESIZER -> s.is(ModItems.ANALYSIS_REPORT.get());
        };
    }

    /* ============================================================ gestes */

    boolean insert(ServerLevel l, ServerPlayer p, ItemStack st) {
        if (!accepts(st)) { if (st.getItem() instanceof MedicalItem) { open(p); return true; } return false; }
        if (kind() == LabBlock.Kind.SYNTHESIZER) { String d = tag(st).getString("disease"); if (!d.isEmpty()) target = d; }
        else if (busy()) note = "Appareil en marche : attendez la fin.";
        else {
            if (!output.isEmpty()) collect(p);
            if (!input.isEmpty()) eject(p);
            input = st.split(1); progress = 0; job = ""; note = ""; operator = fr.wecraft.rebirth.identity.Identity.shipName(p);
            List<String> in = agents(input);
            if (kind() == LabBlock.Kind.BENCH) charges = Math.max(1, tag(input).contains("left") ? tag(input).getInt("left") : 6);
            MedBase base = MedBase.get(l.getServer());
            for (String id : in) base.seen(id);
            target = in.stream().filter(id -> !base.entry(id).known).findFirst().orElse(in.isEmpty() ? "" : in.get(0));
            l.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 1.2f);
        }
        changed(l);
        open(p);
        return true;
    }

    void collect(ServerPlayer p) { if (!output.isEmpty()) { give(p, output); output = ItemStack.EMPTY; setChanged(); } }

    void eject(ServerPlayer p) {
        collect(p);
        if (!input.isEmpty() && !busy() || kind() == LabBlock.Kind.ANALYZER && !input.isEmpty()) {
            if (kind() == LabBlock.Kind.BENCH) { CompoundTag t = tag(input); t.putInt("left", charges); input.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); }
            give(p, input); input = ItemStack.EMPTY; progress = 0; job = "";
        }
        changed((ServerLevel) level);
    }

    static void give(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }

    void open(ServerPlayer p) {
        viewers.add(p.getUUID());
        PacketDistributor.sendToPlayer(p, new LabPayloads.State(worldPosition, json(p).toString(), true));
    }

    static int count(ServerPlayer p, Item i) { int n = 0; for (ItemStack s : p.getInventory().items) if (s.is(i)) n += s.getCount(); return n; }
    /** Retire un objet de l'inventaire ; toujours vrai en créatif. */
    static boolean spend(ServerPlayer p, Item i) {
        if (p.isCreative()) return true;
        for (ItemStack s : p.getInventory().items) if (s.is(i)) { s.shrink(1); return true; }
        return false;
    }

    public static void onAct(ServerPlayer p, LabPayloads.Act a) {
        if (p.distanceToSqr(a.pos().getCenter()) > 64 || !(p.level().getBlockEntity(a.pos()) instanceof LabBlockEntity be)) return;
        try { be.act(p, JsonParser.parseString(a.json()).getAsJsonObject()); } catch (RuntimeException ignored) {}
    }

    private void act(ServerPlayer p, JsonObject a) {
        ServerLevel l = p.serverLevel();
        MedBase base = MedBase.get(l.getServer());
        String op = a.get("op").getAsString();
        switch (op) {
            case "close" -> { viewers.remove(p.getUUID()); return; }
            case "slot" -> { int i = a.get("i").getAsInt(); if (i >= 0 && i < p.getInventory().items.size() && accepts(p.getInventory().items.get(i))) insert(l, p, p.getInventory().items.get(i)); return; }
            case "eject" -> { if (busy() && kind() != LabBlock.Kind.ANALYZER) note = "Appareil en marche : attendez la fin."; else eject(p); }
            case "take" -> collect(p);
            case "target" -> target = a.get("id").getAsString();
            case "family" -> family(l, p, base, a.get("id").getAsString(), a.get("f").getAsInt());
            case "medium" -> { if (ready(l, p) && !input.isEmpty()) { job = String.valueOf(a.get("m").getAsInt()); progress = 0; note = ""; } }
            case "try" -> {
                if (input.isEmpty() || !ready(l, p)) break;
                int x = a.get("a").getAsInt(), y = a.get("b").getAsInt(), z = a.get("c").getAsInt();
                if (x == y || y == z || x == z || Math.min(x, Math.min(y, z)) < 0 || Math.max(x, Math.max(y, z)) > 5) { note = "Choisissez trois agents différents."; break; }
                if (!spend(p, ModItems.REAGENT.get())) { note = "Il faut une dose de réactifs dans l'inventaire."; break; }
                job = x + "," + y + "," + z; progress = 0; note = "";
            }
            case "make" -> {
                String id = a.get("id").getAsString();
                boolean vac = a.get("vac").getAsBoolean();
                if (!ready(l, p) || Diseases.def(id) == null) break;
                if (!base.entry(id).solved) { note = "Formule inconnue pour cette souche : passez d'abord par le banc d'essais."; break; }
                if (!output.isEmpty()) collect(p);
                if (!p.isCreative() && (count(p, Items.GLASS_BOTTLE) < 1 || count(p, ModItems.REAGENT.get()) < 1 || vac && count(p, ModItems.CULTURE.get()) < 1)) { note = vac ? "Il faut une fiole vide, des réactifs et une culture." : "Il faut une fiole vide et des réactifs."; break; }
                if (vac) { if (!takeCulture(p, id)) { note = "La culture doit être celle de ce pathogène."; break; } }
                spend(p, Items.GLASS_BOTTLE); spend(p, ModItems.REAGENT.get());
                job = (vac ? "vac:" : "med:") + id; progress = 0; note = ""; target = id;
            }
            default -> {}
        }
        changed(l);
    }

    private static boolean takeCulture(ServerPlayer p, String id) {
        if (p.isCreative()) return true;
        for (ItemStack s : p.getInventory().items) if (s.is(ModItems.CULTURE.get()) && agents(s).contains(id)) { s.shrink(1); return true; }
        return false;
    }

    private boolean ready(ServerLevel l, ServerPlayer p) {
        if (busy()) { note = "Appareil en marche : attendez la fin."; return false; }
        if (PowerGrid.get(l.getServer()).linkOf(l, worldPosition) == null) { note = "Appareil non branché : reliez-le au panneau électrique avec la trousse à outils."; return false; }
        operator = fr.wecraft.rebirth.identity.Identity.shipName(p);
        return true;
    }

    /** Microscope : le joueur dit à quelle famille ressemble ce qu'il voit. */
    private void family(ServerLevel l, ServerPlayer p, MedBase base, String id, int f) {
        if (!agents(input).contains(id) || f < 0 || f > 5) return;
        MedBase.Entry e = base.seen(id);
        if (e.known) return;
        if (l.getGameTime() < wrongUntil) { note = "Refaites la mise au point avant de conclure (" + (wrongUntil - l.getGameTime()) / 20 + " s)."; return; }
        MedBase.Family real = MedBase.family(id), said = MedBase.Family.values()[f];
        if (real != said) {
            wrongUntil = l.getGameTime() + 160;
            note = "Ce n'est pas ça. " + said.label + " : " + said.look.toLowerCase() + ". Comparez encore.";
            l.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.7f, 0.7f);
            return;
        }
        e.known = true; e.by = fr.wecraft.rebirth.identity.Identity.shipName(p); base.setDirty();
        note = "Identifié : " + base.name(id) + ".";
        l.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8f, 1.5f);
        MedBase.news(l, worldPosition, e.by + " a identifié " + base.name(id) + " (" + real.label.toLowerCase() + ").");
    }

    void dropAll(Level l) {
        Containers.dropItemStack(l, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, input);
        Containers.dropItemStack(l, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, output);
    }

    /* ============================================================ marche */

    public static void serverTick(Level level, BlockPos pos, BlockState state, LabBlockEntity be) {
        if (!(level instanceof ServerLevel l)) return;
        if (l.getGameTime() % 10 == 0 && !be.viewers.isEmpty()) be.push(l);
        if (l.getGameTime() % 20 != 0) return;
        boolean lit = (be.busy() || be.kind() == LabBlock.Kind.MICROSCOPE && !be.input.isEmpty()) && PowerGrid.get(l.getServer()).powered(l, pos);
        if (state.getValue(LabBlock.LIT) != lit) l.setBlock(pos, state.setValue(LabBlock.LIT, lit), Block.UPDATE_CLIENTS);
        if (!be.busy()) return;
        be.progress += PowerGrid.get(l.getServer()).fraction(l, pos);
        if (lit && l.getGameTime() % 60 == 0) l.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.25f, 1.8f);
        if (be.progress < be.seconds()) { be.setChanged(); return; }
        be.finish(l);
    }

    private void changed(ServerLevel l) { setChanged(); sent = ""; push(l); }

    /** Écrans ouverts : renvoyés quand quelque chose change. */
    private void push(ServerLevel l) {
        viewers.removeIf(u -> { var p = l.getServer().getPlayerList().getPlayer(u); return p == null || p.level() != l || p.distanceToSqr(worldPosition.getCenter()) > 100; });
        for (UUID u : viewers) {
            ServerPlayer p = l.getServer().getPlayerList().getPlayer(u);
            String j = json(p).toString();
            if (viewers.size() == 1 && j.equals(sent)) continue;
            sent = j;
            PacketDistributor.sendToPlayer(p, new LabPayloads.State(worldPosition, j, false));
        }
    }

    JsonObject json(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        PowerGrid grid = PowerGrid.get(l.getServer());
        JsonObject o = new JsonObject();
        o.addProperty("k", kind().name()); o.addProperty("label", kind().label);
        o.addProperty("link", grid.linkOf(l, worldPosition) != null); o.addProperty("on", grid.powered(l, worldPosition));
        o.addProperty("busy", busy()); o.addProperty("p", Math.min(1, progress / seconds())); o.addProperty("left", (int) Math.ceil(Math.max(0, seconds() - progress)));
        o.addProperty("note", note); o.addProperty("target", target); o.addProperty("job", job); o.addProperty("charges", charges);
        if (!input.isEmpty()) {
            JsonObject i = new JsonObject();
            i.addProperty("item", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(input.getItem()).toString()); i.addProperty("who", tag(input).getString("who"));
            JsonArray ag = new JsonArray(); agents(input).forEach(ag::add); i.add("inf", ag);
            o.add("in", i);
        }
        if (!output.isEmpty()) { JsonObject i = new JsonObject(); i.addProperty("item", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(output.getItem()).toString()); i.addProperty("n", output.getCount()); i.addProperty("label", fr.wecraft.rebirth.util.Noms.de(output)); o.add("out", i); }
        JsonArray inv = new JsonArray();
        for (int i = 0; i < p.getInventory().items.size(); i++) {
            ItemStack s = p.getInventory().items.get(i);
            if (s.isEmpty() || !accepts(s)) continue;
            JsonObject x = new JsonObject();
            x.addProperty("i", i); x.addProperty("item", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString()); x.addProperty("label", fr.wecraft.rebirth.util.Noms.de(s)); x.addProperty("who", tag(s).getString("who"));
            inv.add(x);
        }
        o.add("inv", inv);
        o.addProperty("reagents", p.isCreative() ? 99 : count(p, ModItems.REAGENT.get())); o.addProperty("bottles", p.isCreative() ? 99 : count(p, Items.GLASS_BOTTLE)); o.addProperty("cultures", p.isCreative() ? 99 : count(p, ModItems.CULTURE.get()));
        o.add("base", MedBase.get(l.getServer()).json(l.getServer()));
        return o;
    }

    void finish(ServerLevel l) {
        MedBase base = MedBase.get(l.getServer());
        boolean good = true;
        switch (kind()) {
            case MICROSCOPE -> {}
            case ANALYZER -> { output = report(l, base); input = ItemStack.EMPTY; note = "Rapport imprimé."; }
            case INCUBATOR -> {
                int m = Integer.parseInt(job);
                List<String> grown = agents(input).stream().filter(id -> MedBase.family(id).medium == m).toList();
                if (grown.isEmpty()) {
                    good = false;
                    note = agents(input).isEmpty() ? "Rien n'a poussé : ce prélèvement est sain." : "Rien n'a poussé dans ce milieu. Chaque famille a le sien : le microscope vous dira laquelle.";
                } else {
                    String id = grown.get(0);
                    ItemStack c = new ItemStack(ModItems.CULTURE.get(), 2);
                    CompoundTag t = new CompoundTag(); ListTag inf = new ListTag(); inf.add(StringTag.valueOf(id + ":0")); t.put("inf", inf); t.putString("who", base.name(id));
                    c.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                    output = c;
                    if (!base.seen(id).cult) { base.entry(id).cult = true; base.setDirty(); MedBase.news(l, worldPosition, "Première culture de " + base.name(id) + "."); }
                    note = "La culture a pris : deux boîtes prêtes."; target = id;
                }
            }
            case BENCH -> {
                String[] s = job.split(",");
                String id = agents(input).isEmpty() ? "" : agents(input).get(0);
                if (!id.isEmpty()) {
                    int[] r = base.test(id, Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2]));
                    good = r[0] == 3;
                    note = good ? "Formule trouvée." : r[0] + " à la bonne place, " + r[1] + " à déplacer, " + (3 - r[0] - r[1]) + " sans effet.";
                    if (good) { base.entry(id).by = operator; MedBase.news(l, worldPosition, operator + " a trouvé la formule contre " + base.name(id) + (base.entry(id).variant > 0 ? " (souche mutée)" : "") + "."); }
                }
                if (--charges <= 0) { input = ItemStack.EMPTY; note += " Culture épuisée."; }
            }
            case SYNTHESIZER -> {
                String id = job.substring(4);
                boolean vac = job.startsWith("vac");
                ItemStack med = new ItemStack(vac ? ModItems.VACCINE.get() : ModItems.MEDICINE.get(), vac ? 2 : 3);
                CompoundTag t = new CompoundTag();
                t.putString("disease", id); t.putString("name", base.name(id)); t.putInt("variant", base.entry(id).variant);
                med.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                String n = (vac ? "Vaccin — " : "Traitement — ") + base.name(id);
                med.set(DataComponents.CUSTOM_NAME, Component.literal(n).withStyle(x -> x.withItalic(false)));
                output = med;
                if (vac && !base.entry(id).vaccine) { base.entry(id).vaccine = true; base.setDirty(); MedBase.news(l, worldPosition, "Premier vaccin contre " + base.name(id) + "."); }
                note = med.getCount() + " doses prêtes.";
            }
        }
        job = ""; progress = 0;
        l.playSound(null, worldPosition, good ? SoundEvents.NOTE_BLOCK_CHIME.value() : SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8f, good ? 1.5f : 0.9f);
        changed(l);
    }

    /** Analyse de sang : volume, pathogènes (nom de code s'ils ne sont pas encore identifiés) et leur stade. */
    private ItemStack report(ServerLevel l, MedBase base) {
        CompoundTag in = tag(input);
        StringBuilder sb = new StringBuilder(String.format("Volume sanguin : %d mL", in.getInt("blood")));
        String found = "";
        UUID uuid = null;
        try { uuid = UUID.fromString(in.getString("uuid")); } catch (IllegalArgumentException ignored) {}
        for (Tag x : in.getList("inf", Tag.TAG_STRING)) {
            String[] s = x.getAsString().split(":");
            Diseases.Def d = Diseases.def(s[0]);
            if (d == null) continue;
            MedBase.Entry e = base.seen(d.id);
            int stg = Integer.parseInt(s[1]);
            sb.append("\nPositif : ").append(base.name(d.id));
            if (e.known) sb.append(" (").append(d.pathogen).append(") — stade ").append(stg + 1).append("/").append(d.stages.size()).append(" : ").append(d.stages.get(Math.min(stg, d.stages.size() - 1)).name);
            else sb.append(" — à observer au microscope");
            if (found.isEmpty()) found = d.id;
            if (uuid != null) {
                ServerPlayer pat = l.getServer().getPlayerList().getPlayer(uuid);
                if (pat != null) { BodyState.Infection inf = Health.body(pat).infections.get(d.id); if (inf != null && !inf.diagnosed && e.known) { inf.diagnosed = true; Health.body(pat).dirty = true; } }
            }
            var svc = fr.wecraft.rebirth.meridian.MeridianService.get();
            if (svc != null && svc.link() != null) svc.link().event("Médical", "Diagnostic : " + in.getString("who") + " — " + base.name(d.id) + " (stade " + (stg + 1) + ")", "medical");
        }
        if (found.isEmpty()) sb.append("\nAucun pathogène détecté.");
        ItemStack rep = new ItemStack(ModItems.ANALYSIS_REPORT.get());
        CompoundTag t = new CompoundTag();
        t.putString("who", in.getString("who")); t.putString("uuid", in.getString("uuid")); t.putString("text", sb.toString());
        t.putString("disease", found); t.putString("name", found.isEmpty() ? "" : base.name(found)); t.putString("by", operator);
        rep.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(worldPosition.getCenter()) < 64) p.displayClientMessage(Component.literal("Analyse terminée : " + in.getString("who") + (found.isEmpty() ? " — négatif." : " — " + base.name(found) + ".")).withStyle(ChatFormatting.AQUA), true);
        target = found;
        return rep;
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        if (!input.isEmpty()) t.put("in", input.save(r));
        if (!output.isEmpty()) t.put("out", output.save(r));
        t.putDouble("p", progress); t.putString("op", operator); t.putString("job", job); t.putString("tg", target); t.putInt("ch", charges);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        input = t.contains("in") ? ItemStack.parseOptional(r, t.getCompound("in")) : ItemStack.EMPTY;
        output = t.contains("out") ? ItemStack.parseOptional(r, t.getCompound("out")) : ItemStack.EMPTY;
        progress = t.getDouble("p"); operator = t.getString("op"); job = t.getString("job"); target = t.getString("tg"); charges = t.getInt("ch");
        // appareils d'avant l'écran : un rapport resté dans le synthétiseur est rendu
        if (kind() == LabBlock.Kind.SYNTHESIZER && !input.isEmpty()) { if (output.isEmpty()) output = input; input = ItemStack.EMPTY; }
    }
}
