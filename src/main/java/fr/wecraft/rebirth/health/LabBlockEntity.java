package fr.wecraft.rebirth.health;

import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.power.PowerNode;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class LabBlockEntity extends BlockEntity implements PowerNode {
    ItemStack input = ItemStack.EMPTY, output = ItemStack.EMPTY;
    double progress;
    String operator = "";

    public LabBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.LAB.get(), pos, state); }

    LabBlock.Kind kind() { return getBlockState().getBlock() instanceof LabBlock b ? b.kind : LabBlock.Kind.MICROSCOPE; }
    boolean busy() { return !input.isEmpty() && output.isEmpty(); }

    @Override public double powerDemand() { return busy() ? kind().watts : 15; }
    @Override public String powerLabel() { return kind().label; }

    boolean insert(ServerLevel l, ServerPlayer p, ItemStack st) {
        if (!output.isEmpty()) { take(l, p); return true; }   // résultat prêt : on le récupère, quel que soit l'objet en main
        if (!input.isEmpty()) { p.displayClientMessage(Component.literal("Appareil en cours d'analyse : attendez la fin (accroupi + clic main vide pour retirer l'échantillon).").withStyle(ChatFormatting.GOLD), true); return true; }
        LabBlock.Kind k = kind();
        boolean ok = switch (k) {
            case MICROSCOPE, ANALYZER -> st.is(ModItems.BLOOD_SAMPLE.get());
            case SYNTHESIZER -> st.is(ModItems.ANALYSIS_REPORT.get());
        };
        if (!ok) {
            p.displayClientMessage(Component.literal(k == LabBlock.Kind.SYNTHESIZER ? "Le synthétiseur attend un rapport d'analyse." : "Placez un prélèvement sanguin.").withStyle(ChatFormatting.GRAY), true);
            return st.getItem() instanceof MedicalItem;
        }
        if (k == LabBlock.Kind.SYNTHESIZER) {
            CompoundTag t = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            if (t.getString("disease").isEmpty()) { p.displayClientMessage(Component.literal("Aucun pathogène identifié dans ce rapport : rien à synthétiser.").withStyle(ChatFormatting.GOLD), true); return true; }
            if (!p.isCreative() && !takeBottle(p)) { p.displayClientMessage(Component.literal("Il faut une fiole vide (flacon en verre) dans l'inventaire.").withStyle(ChatFormatting.GOLD), true); return true; }
        }
        if (PowerGrid.get(l.getServer()).linkOf(l, worldPosition) == null) {
            p.displayClientMessage(Component.literal("Appareil non branché : reliez-le au panneau électrique avec la trousse à outils.").withStyle(ChatFormatting.RED), true);
            return true;
        }
        input = st.split(1); progress = 0; operator = fr.wecraft.rebirth.identity.Identity.shipName(p);
        l.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 1.2f);
        setChanged();
        return true;
    }

    static boolean takeBottle(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Items.GLASS_BOTTLE)) { s.shrink(1); return true; }
        }
        return false;
    }

    void take(ServerLevel l, ServerPlayer p) {
        if (!output.isEmpty()) { give(p, output); output = ItemStack.EMPTY; setChanged(); return; }
        if (!input.isEmpty()) {
            boolean on = PowerGrid.get(l.getServer()).powered(l, worldPosition);
            p.displayClientMessage(Component.literal(kind().label + " : " + (on ? Math.round(100 * progress / kind().seconds) + " %" : "hors tension")
                    + " · accroupi + clic pour retirer l'échantillon").withStyle(on ? ChatFormatting.AQUA : ChatFormatting.RED), true);
            if (p.isShiftKeyDown()) { give(p, input); input = ItemStack.EMPTY; setChanged(); }
            return;
        }
        p.displayClientMessage(Component.literal(switch (kind()) {
            case MICROSCOPE -> "Microscope : placez un prélèvement sanguin pour l'observer.";
            case ANALYZER -> "Analyseur : placez un prélèvement sanguin (30 s) ; il imprime un rapport.";
            case SYNTHESIZER -> "Synthétiseur : placez un rapport d'analyse et ayez une fiole vide ; il produit le traitement.";
        }).withStyle(ChatFormatting.GRAY), true);
    }

    static void give(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }

    void dropAll(Level l) {
        Containers.dropItemStack(l, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, input);
        Containers.dropItemStack(l, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, output);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LabBlockEntity be) {
        if (!(level instanceof ServerLevel l) || l.getGameTime() % 20 != 0) return;
        boolean lit = be.busy() && PowerGrid.get(l.getServer()).powered(l, pos);
        if (state.getValue(LabBlock.LIT) != lit) l.setBlock(pos, state.setValue(LabBlock.LIT, lit), Block.UPDATE_CLIENTS);
        if (!be.busy()) return;
        be.progress += PowerGrid.get(l.getServer()).fraction(l, pos);
        if (lit && l.getGameTime() % 60 == 0) l.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.25f, 1.8f);
        if (be.progress < be.kind().seconds) { be.setChanged(); return; }
        be.finish(l);
    }

    void finish(ServerLevel l) {
        CompoundTag in = input.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        switch (kind()) {
            case MICROSCOPE -> {
                StringBuilder sb = new StringBuilder();
                for (Tag x : in.getList("inf", Tag.TAG_STRING)) {
                    String[] s = x.getAsString().split(":");
                    Diseases.Def d = Diseases.def(s[0]);
                    if (d != null && Integer.parseInt(s[1]) >= 0) sb.append("• ").append(d.pathogen).append(" : ").append(d.morphology.isEmpty() ? "forme inconnue" : d.morphology).append("\n");
                }
                say(l, "Microscope — prélèvement de " + in.getString("who") + " :\n" + (sb.length() == 0 ? "Rien d'anormal à l'observation." : sb.toString().trim()));
                output = input;   // l'échantillon est rendu
            }
            case ANALYZER -> {
                StringBuilder sb = new StringBuilder();
                sb.append(String.format("Volume sanguin : %d mL", in.getInt("blood")));
                String found = "", foundName = "";
                java.util.UUID uuid = null;
                try { uuid = java.util.UUID.fromString(in.getString("uuid")); } catch (IllegalArgumentException ignored) {}
                for (Tag x : in.getList("inf", Tag.TAG_STRING)) {
                    String[] s = x.getAsString().split(":");
                    Diseases.Def d = Diseases.def(s[0]);
                    if (d == null) continue;
                    int stg = Integer.parseInt(s[1]);
                    sb.append("\nPositif : ").append(d.name).append(" (").append(d.pathogen).append(") — stade ").append(stg + 1).append("/").append(d.stages.size())
                      .append(" : ").append(d.stages.get(Math.min(stg, d.stages.size() - 1)).name);
                    if (found.isEmpty()) { found = d.id; foundName = d.name; }
                    if (uuid != null) {
                        ServerPlayer pat = l.getServer().getPlayerList().getPlayer(uuid);
                        if (pat != null) { BodyState.Infection inf = Health.body(pat).infections.get(d.id); if (inf != null && !inf.diagnosed) { inf.diagnosed = true; Health.body(pat).dirty = true; } }
                    }
                    var svc = fr.wecraft.rebirth.meridian.MeridianService.get();
                    if (svc != null && svc.link() != null) svc.link().event("Médical", "Diagnostic : " + in.getString("who") + " — " + d.name + " (stade " + (stg + 1) + ")", "medical");
                }
                if (found.isEmpty()) sb.append("\nAucun pathogène détecté.");
                ItemStack rep = new ItemStack(ModItems.ANALYSIS_REPORT.get());
                CompoundTag t = new CompoundTag();
                t.putString("who", in.getString("who")); t.putString("uuid", in.getString("uuid")); t.putString("text", sb.toString());
                t.putString("disease", found); t.putString("name", foundName); t.putString("by", operator);
                rep.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                output = rep;
                say(l, "Analyse terminée : " + in.getString("who") + (found.isEmpty() ? " — négatif." : " — " + foundName + "."));
            }
            case SYNTHESIZER -> {
                ItemStack med = new ItemStack(ModItems.MEDICINE.get(), 3);
                CompoundTag t = new CompoundTag();
                t.putString("disease", in.getString("disease")); t.putString("name", in.getString("name"));
                med.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                med.set(DataComponents.CUSTOM_NAME, Component.literal("Traitement — " + in.getString("name")).withStyle(s -> s.withItalic(false)));
                output = med;
                say(l, "Synthèse terminée : 3 doses de traitement contre " + in.getString("name") + ".");
            }
        }
        input = ItemStack.EMPTY; progress = 0;
        l.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8f, 1.5f);
        setChanged();
    }

    void say(ServerLevel l, String text) {
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(worldPosition.getCenter()) < 64)
            for (String line : text.split("\n")) p.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.AQUA));
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        if (!input.isEmpty()) t.put("in", input.save(r));
        if (!output.isEmpty()) t.put("out", output.save(r));
        t.putDouble("p", progress); t.putString("op", operator);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        input = t.contains("in") ? ItemStack.parseOptional(r, t.getCompound("in")) : ItemStack.EMPTY;
        output = t.contains("out") ? ItemStack.parseOptional(r, t.getCompound("out")) : ItemStack.EMPTY;
        progress = t.getDouble("p"); operator = t.getString("op");
    }
}
