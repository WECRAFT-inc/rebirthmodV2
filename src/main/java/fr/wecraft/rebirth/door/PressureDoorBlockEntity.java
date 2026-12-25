package fr.wecraft.rebirth.door;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModBlocks;
import fr.wecraft.rebirth.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Case de porte pressurisée. La case de référence (en bas à gauche vue de face) porte tout l'état de la porte :
 * numéro, taille, orientation, ouverture, verrou, scellé, animation.
 */
public class PressureDoorBlockEntity extends BlockEntity implements fr.wecraft.rebirth.power.PowerNode {
    /** Hors tension : le moteur ne peut plus ouvrir la porte (fermer reste possible, par gravité et ressort). */
    private boolean unpowered;
    @Override public double powerDemand() { return !isController() ? 0 : (open ? progress < 1 : progress > 0) ? (isBig() ? 6000 : 1500) : 25; }
    @Override public boolean vitalPower() { return true; }
    @Override public String powerLabel() { return "Porte pressurisée"; }
    private BlockPos ctrl;
    // Référence seulement
    private String doorId = "";
    private int w = 1, h = 1;
    private Direction normal = Direction.SOUTH, right = Direction.EAST, up = Direction.UP;
    private boolean open, locked, lockdown, powered;
    private float progress, prevProgress;
    transient boolean destroying;

    public PressureDoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRESSURE_DOOR.get(), pos, state);
        ctrl = pos;
    }

    /* ------------------------------------------------------------ accès */

    public boolean isController() {
        return ctrl.equals(worldPosition);
    }

    @Nullable
    public PressureDoorBlockEntity controller() {
        if (isController()) return this;
        return level != null && level.getBlockEntity(ctrl) instanceof PressureDoorBlockEntity c ? c : null;
    }

    public String doorId() { return doorId; }

    /* ---------------- Lecteurs de carte (door/reader) ---------------- */
    /** Cartes d'accès liées à cette porte (valables sur tous ses lecteurs). */
    private final java.util.Set<String> cards = new java.util.HashSet<>();
    /** Lecteurs liés : position → administré (vrai) ou délié (faux). */
    private final java.util.Map<Long, Boolean> readers = new java.util.HashMap<>();

    public boolean hasReaders() { return !readers.isEmpty(); }
    /** Un lecteur délié coupe la porte du système d'administration. */
    public boolean standalone() { return readers.containsValue(false); }
    public java.util.Set<Long> readerPositions() { return java.util.Collections.unmodifiableSet(readers.keySet()); }
    public void addReader(BlockPos p, boolean managed) { readers.put(p.asLong(), managed); setChanged(); Doors.changed(); }
    public void removeReader(BlockPos p) { if (readers.remove(p.asLong()) != null) { setChanged(); Doors.changed(); } }
    public boolean cardOk(String id) { return id != null && !id.isEmpty() && cards.contains(id); }
    public int cardCount() { return cards.size(); }
    public boolean toggleCard(String id) { boolean now = !cards.remove(id); if (now) cards.add(id); setChanged(); return now; }

    /** Passage par un lecteur : carte reconnue, ou (lecteur administré, sans carte) puce autorisée. */
    public void useByReader(ServerPlayer p, boolean byCard, boolean ok) {
        if (!gate.isEmpty()) { useBy(p); return; }
        if (breached) { p.displayClientMessage(Component.literal("Porte " + doorId + " détruite : réparez-la (trousse à outils + pièces de rechange, accroupi).").withStyle(ChatFormatting.RED), true); return; }
        if (lockdown) { p.displayClientMessage(Component.translatable("door.rebirth.sealed", doorId).withStyle(ChatFormatting.RED), true); deny(); return; }
        if (locked) { p.displayClientMessage(Component.translatable("door.rebirth.locked", doorId).withStyle(ChatFormatting.GOLD), true); deny(); return; }
        if (!ok) { p.displayClientMessage(Component.literal(byCard ? "Carte non reconnue." : "Accès refusé : présentez une carte d'accès.").withStyle(ChatFormatting.RED), true); deny(); return; }
        if (level != null) level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.6f, 1.8f);
        Doors.logPass(p, doorId);
        setOpen(!open);
    }
    public int width() { return w; }
    public int height() { return h; }
    public Direction normal() { return normal; }
    public Direction right() { return right; }
    public Direction up() { return up; }
    public boolean isOpen() { return open; }
    public boolean isLocked() { return locked; }
    public boolean isLockedDown() { return lockdown; }
    /** Style d'habillage ; -1 = celui de la taille. */
    private int style = -1;
    public DoorStyle style() { return style < 0 ? DoorStyle.auto(w, h, doorId) : DoorStyle.byIndex(style); }
    /** Module détecteur de mouvement monté sur la porte. */
    private boolean motion;
    private int motionIdle;
    public boolean hasMotion() { return motion; }
    public void setMotion(boolean m) { motion = m; motionIdle = 0; sync(); }

    /** Détruite à la thermite : battants arrachés, ouverte et inutilisable jusqu'à réparation. */
    private boolean breached;
    /** Réparation en cours (0..3 passes de trousse). */
    private int repair;
    public boolean breached() { return breached; }

    /** Thermite : verrous détruits, battants arrachés (porte bloquée ouverte, plus étanche). */
    public void breach() {
        locked = false;
        lockdown = false;
        setOpen(true);
        breached = true;
        repair = 0;
        sync();
        Doors.changed();
    }

    /** Une passe de réparation (trousse + pièces). Renvoie le message à afficher. */
    public String repairStep() {
        if (!breached) return "La porte " + doorId + " n'est pas endommagée.";
        repair++;
        if (repair < 3) { sync(); return "Porte " + doorId + " : réparation " + repair + "/3…"; }
        breached = false; repair = 0;
        setOpen(false);
        sync();
        Doors.changed();
        return "Porte " + doorId + " réparée : battants remontés, serrure neuve.";
    }

    /** Sas mal verrouillé (avarie) : le verrou lâche et la porte s'entrouvre seule de temps en temps, jusqu'à resserrage. */
    private boolean loose;
    private int looseIn, tight;
    public boolean loose() { return loose; }
    public void setLoose(boolean v) {
        if (loose == v) return;
        loose = v; tight = 0; looseIn = 60;
        if (!v && open) setOpen(false);
        sync();
    }

    private void looseTick(net.minecraft.server.level.ServerLevel l) {
        Vec3 c = box().getCenter();
        AABB b = box();
        if (l.getGameTime() % 7 == 0) l.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, c.x, b.maxY - .15, c.z, 2, b.getXsize() * .3, .04, b.getZsize() * .3, .06);
        if (lockdown || --looseIn > 0) return;   // scellée, elle tient : on peut la condamner en attendant
        if (open) { setOpen(false); looseIn = 300 + l.random.nextInt(400); return; }
        l.playSound(null, c.x, c.y, c.z, ModSounds.GATE_ALARM.get(), SoundSource.BLOCKS, 1.2f, 1.1f);
        l.playSound(null, c.x, c.y, c.z, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1f, .5f);
        for (int i = 0; i < 24; i++) l.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, b.minX + l.random.nextDouble() * b.getXsize(), b.minY + l.random.nextDouble() * b.getYsize(), b.minZ + l.random.nextDouble() * b.getZsize(), 0, normal.getStepX() * .12, .05, normal.getStepZ() * .12, 1);
        locked = false;
        setOpen(true);
        looseIn = 70 + l.random.nextInt(60);
    }

    /** Une passe de resserrage à la trousse. Renvoie le message à afficher. */
    public String tighten(ServerPlayer p) {
        if (tight == 0 && !fr.wecraft.rebirth.damage.Damage.takeParts(p, 1)) return "Il faut un lot de pièces de rechange.";
        if (level != null) level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .6f, 1.4f);
        if (++tight < 3) { sync(); return "Verrou de la porte " + doorId + " : " + tight + " passe" + (tight > 1 ? "s" : "") + " sur 3"; }
        setLoose(false);
        if (level != null && level.getServer() != null) {
            String who = fr.wecraft.rebirth.identity.Identity.shipName(p);
            fr.wecraft.rebirth.damage.Damage.event(level.getServer(), "Verrou de la porte " + doorId + " resserré par " + who + ".", "power");
            fr.wecraft.rebirth.damage.ConsoleFaults.done(level.getServer(), "airlock.open", doorId, "réparé par " + who);
        }
        return "Verrou de la porte " + doorId + " resserré.";
    }

    /** La personne passerait-elle les lecteurs de cette porte ? (détecteur de mouvement) */
    private boolean motionAllowed(ServerPlayer p) {
        if (lockdown || locked) return false;
        if (readers.isEmpty()) return Doors.canOpen(p, doorId);
        for (net.minecraft.world.item.ItemStack st : p.getInventory().items) {
            if (st.getItem() instanceof fr.wecraft.rebirth.door.reader.AccessCardItem && cardOk(fr.wecraft.rebirth.door.reader.AccessCardItem.id(st, p.getRandom()))) return true;
            if (st.getItem() instanceof fr.wecraft.rebirth.door.reader.CardHolderItem)
                for (String id : fr.wecraft.rebirth.door.reader.CardHolderItem.ids(st)) if (cardOk(id)) return true;
        }
        for (var e : readers.entrySet()) {
            BlockPos rp = BlockPos.of(e.getKey());
            if (e.getValue() && Doors.canOpen(p, doorId)) return true;
            if (level != null && level.getBlockEntity(rp) instanceof fr.wecraft.rebirth.security.SecurityReaderBlockEntity r) {
                var lk = r.lock();
                long now = level.getGameTime();
                if (lk.burnt || now < lk.bypassUntil) return true;
                if (lk.has(fr.wecraft.rebirth.security.SecurityLock.BIO) && lk.fingerprint(p)
                        && (!lk.requireAll || lk.modes == fr.wecraft.rebirth.security.SecurityLock.BIO)) return true;
            }
        }
        return false;
    }

    private void motionTick() {
        if (!(level instanceof net.minecraft.server.level.ServerLevel sl)) return;
        AABB zone = box().inflate(normal.getAxis() == Direction.Axis.X ? 2.5 : 0.2, normal.getAxis() == Direction.Axis.Y ? 2.5 : 0.2, normal.getAxis() == Direction.Axis.Z ? 2.5 : 0.2);
        boolean someone = false;
        for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, zone, pl -> !pl.isSpectator()))
            if (motionAllowed(p)) { someone = true; break; }
        if (someone) { motionIdle = 0; if (!open) setOpen(true); }
        else if (open && ++motionIdle >= 4) { motionIdle = 0; setOpen(false); }
    }

    /** Modèle 3D repris de NTM Doors (vide = habillage dessiné par le mod), et son habillage (couleur). */
    private String ntm = "";
    private int skin;
    @org.jetbrains.annotations.Nullable
    public NtmDoorData.Decl ntm() { return ntm.isEmpty() ? null : NtmDoorData.byId(ntm); }
    public int skin() { return skin; }

    /** Styles proposés pour cette taille : les nôtres, puis les modèles NTM de la même taille. */
    public java.util.List<String> styleChoices() {
        java.util.List<String> l = new java.util.ArrayList<>();
        for (DoorStyle d : DoorStyle.values()) if (d.fits(w, h)) l.add(d.name());
        for (NtmDoorData.Decl d : NtmDoorData.ALL) if (d.w() == w && d.h() == h) l.add("ntm:" + d.id());
        return l;
    }

    public String styleKey() { return ntm.isEmpty() ? style().name() : "ntm:" + ntm; }

    /** Libellé du style actuel (avec l'habillage pour les modèles NTM). */
    public String styleLabel() {
        NtmDoorData.Decl d = ntm();
        if (d != null) return d.name() + (d.skins().size() > 1 ? " — habillage " + (skin + 1) + "/" + d.skins().size() : "");
        return style().label;
    }

    /** Applique un style par sa clé (« COURSIVE », « ntm:vault_door »). */
    public void applyStyle(String key) {
        if (key.startsWith("ntm:")) {
            NtmDoorData.Decl d = NtmDoorData.byId(key.substring(4));
            if (d == null) return;
            ntm = d.id(); skin = 0;
        } else {
            try { style = DoorStyle.valueOf(key).ordinal(); ntm = ""; } catch (IllegalArgumentException ignored) { return; }
        }
        sync();
    }

    /** Outil de configuration : style suivant (ou précédent) parmi ceux de la taille. */
    public String cycleStyle(int dir) {
        java.util.List<String> l = styleChoices();
        if (l.isEmpty()) return styleLabel();
        int i = l.indexOf(styleKey());
        applyStyle(l.get(Math.floorMod((i < 0 ? -1 : i) + dir, l.size())));
        return styleLabel();
    }

    /** Outil de configuration : habillage suivant (modèles NTM à plusieurs couleurs). */
    public String cycleSkin() {
        NtmDoorData.Decl d = ntm();
        if (d == null || d.skins().size() < 2) return styleLabel();
        skin = (skin + 1) % d.skins().size();
        sync();
        return styleLabel();
    }

    public float progress(float partial) {
        return prevProgress + (progress - prevProgress) * partial;
    }

    public BlockPos part(int u, int v) {
        return worldPosition.relative(right, u).relative(up, v);
    }

    /** Volume complet de la porte (pour le rendu et les obstacles). */
    public AABB box() {
        return new AABB(worldPosition).minmax(new AABB(part(w - 1, h - 1)));
    }

    /** Durée de l'animation (ticks) : plus la porte est grande, plus elle est lente. */
    private int duration() {
        NtmDoorData.Decl d = ntm();
        if (d != null) return Math.max(4, open ? d.openTicks() : d.closeTicks());
        return 14 + 3 * Math.max(w, h);
    }

    /** Son d'un modèle NTM (enregistré « rebirth:ntm.<nom> »). */
    private void ntmSound(String name) {
        if (level == null || level.isClientSide) return;
        NtmDoorData.Decl d = ntm();
        if (d != null && d.base() != null && name.equals("door_transition_seal")) name += "_" + d.openTicks();   // copie réduite : montage à sa durée
        var ev = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(fr.wecraft.rebirth.RebirthMod.id("ntm." + name));
        if (ev == null) return;
        Vec3 c = box().getCenter();
        level.playSound(null, c.x, c.y, c.z, ev, SoundSource.BLOCKS, 1.6f * (d != null ? d.volume() : 1f), 1f);
    }

    /** Coupe les sons longs du modèle (manœuvre inversée en route, ou finie avant le son). */
    private void hushNtm() {
        NtmDoorData.Decl d = ntm();
        if (d == null || d.openTicks() < 90 || !(level instanceof net.minecraft.server.level.ServerLevel sl)) return;
        String n = d.openSounds()[0];
        if (n == null) return;
        if (d.base() != null && n.equals("door_transition_seal")) n += "_" + d.openTicks();
        var pkt = new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(fr.wecraft.rebirth.RebirthMod.id("ntm." + n), SoundSource.BLOCKS);
        for (net.minecraft.server.level.ServerPlayer p : sl.players()) p.connection.send(pkt);
    }
    private boolean midway;

    /** Sons de fin de course et sons programmés des modèles NTM. */
    private void ntmTickSounds(float before, float after) {
        NtmDoorData.Decl d = ntm();
        if (d == null) return;
        int ticks = duration();
        for (NtmDoorData.Cue cue : d.cues()) {
            if (open ? !cue.onOpen() : !cue.onClose()) continue;
            float at = cue.tick() / (float) ticks;
            float a = open ? before : 1 - before, b = open ? after : 1 - after;
            if (a < at && b >= at && cue.sound() != null) ntmSound(cue.sound());
        }
        boolean ended = open ? after >= 1 && before < 1 : after <= 0 && before > 0;
        if (ended) {
            if (midway) hushNtm();
            midway = false;
            String[] ss = open ? d.openSounds() : d.closeSounds();
            if (ss[2] != null) ntmSound(ss[2]);
        }
    }

    /** Le son des grandes portes s'arrête quand les panneaux sont en butée. */
    private void stopBigSound() {
        if (!isBig() || !(level instanceof net.minecraft.server.level.ServerLevel sl)) return;
        var pkt = new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(ModSounds.BIG_DOOR.getId(), SoundSource.BLOCKS);
        Vec3 c = box().getCenter();
        for (net.minecraft.server.level.ServerPlayer p : sl.players()) if (p.distanceToSqr(c) < 64 * 64) p.connection.send(pkt);
    }

    public boolean isBig() {
        return w * h >= 12;
    }

    /* ------------------------------------------------------------ mise en place */

    /* ---------------- Plaque de nom / fonction (portes 1×2 à 3×3) ---------------- */
    @Nullable private fr.wecraft.rebirth.sign.SignData plate;
    @Nullable private java.util.UUID plateOwner;
    @Nullable public fr.wecraft.rebirth.sign.SignData plate() { return plate; }
    @Nullable public java.util.UUID plateOwner() { return plateOwner; }
    public void setPlate(@Nullable fr.wecraft.rebirth.sign.SignData d, @Nullable java.util.UUID owner) { plate = d; plateOwner = d == null ? null : owner; sync(); }

    /** Porte fictive hors du monde (icône 3D de l'objet) : fermée, vue de face. */
    public static PressureDoorBlockEntity preview(int w, int h, @Nullable String preset) {
        PressureDoorBlockEntity be = new PressureDoorBlockEntity(BlockPos.ZERO, fr.wecraft.rebirth.registry.ModBlocks.PRESSURE_DOOR.get().defaultBlockState());
        be.setupController("icone", w, h, Direction.SOUTH, Direction.EAST, Direction.UP);
        if (preset != null) be.applyStyle(preset);
        return be;
    }

    void setupController(String id, int w, int h, Direction normal, Direction right, Direction up) {
        this.doorId = id;
        this.w = w;
        this.h = h;
        this.normal = normal;
        this.right = right;
        this.up = up;
        this.ctrl = worldPosition;
        sync();
    }

    void setController(BlockPos ctrl) {
        this.ctrl = ctrl.immutable();
        setChanged();
    }

    /* ------------------------------------------------------------ manœuvre */

    /** Clic d'un joueur sur la porte. */
    /** Porte d'un sas préfabriqué (type de porte, voir airlock.GateType) : seul le boîtier de commande la manœuvre. */
    private String gate = "";
    public String gate() { return gate; }
    public void setupGate(String type, DoorStyle st) {
        gate = type;
        style = st.ordinal();
        locked = true;
        sync();
    }

    void useBy(ServerPlayer p) {
        if (breached) { p.displayClientMessage(Component.literal("Porte " + doorId + " détruite : réparez-la (trousse à outils + pièces de rechange, accroupi).").withStyle(ChatFormatting.RED), true); return; }
        if (!gate.isEmpty()) {
            p.displayClientMessage(Component.literal("Porte de sas : elle se manœuvre depuis le panneau de sas.").withStyle(ChatFormatting.GOLD), true);
            deny();
            return;
        }
        if (hasReaders()) {
            p.displayClientMessage(Component.literal("Cette porte s'ouvre avec son lecteur de carte.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (lockdown) {
            p.displayClientMessage(Component.translatable("door.rebirth.sealed", doorId).withStyle(ChatFormatting.RED), true);
            deny();
            return;
        }
        if (locked) {
            p.displayClientMessage(Component.translatable("door.rebirth.locked", doorId).withStyle(ChatFormatting.GOLD), true);
            deny();
            return;
        }
        if (!Doors.canOpen(p, doorId)) {
            p.displayClientMessage(Component.translatable("door.rebirth.denied", doorId).withStyle(ChatFormatting.RED), true);
            deny();
            return;
        }
        Doors.logPass(p, doorId);
        setOpen(!open);
    }

    private void deny() {
        if (level != null) level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8f, 0.6f);
    }

    /** Ouvre ou ferme (refusé si scellée, sauf pour fermer). */
    public boolean setOpen(boolean want) {
        if (want == open) return true;
        if (!want && breached) return false;
        if (want && lockdown) return false;
        // Les portes marchent même sans électricité (secours mécanique) : pas de refus faute de courant.
        open = want;
        Level lvl = level;
        NtmDoorData.Decl nd = ntm();
        if (lvl != null && nd != null) {
            // sons du modèle : début (ou boucle) au départ, fin en butée (voir tick)
            if (!lvl.isClientSide) { if (midway = progress > 0 && progress < 1) hushNtm(); }
            String[] ss = want ? nd.openSounds() : nd.closeSounds();
            String first = ss[0] != null ? ss[0] : ss[1];
            if (first != null) ntmSound(first);
        } else if (lvl != null) {
            Vec3 c = box().getCenter();
            if (isBig()) lvl.playSound(null, c.x, c.y, c.z, ModSounds.BIG_DOOR.get(), SoundSource.BLOCKS, 2.5f, 1f);
            else lvl.playSound(null, c.x, c.y, c.z, want ? ModSounds.DOOR_SLIDE_OPEN.get() : ModSounds.DOOR_SLIDE_CLOSE.get(), SoundSource.BLOCKS, 0.7f, 0.7f);
            lvl.playSound(null, c.x, c.y, c.z, want ? ModSounds.DOOR_OPEN.get() : ModSounds.DOOR_CLOSE.get(), SoundSource.BLOCKS, 0.6f, 0.6f);
        }
        sync();
        Doors.changed();
        return true;
    }

    public void setLocked(boolean v) {
        if (breached && v) return;
        locked = v;
        sync();
    }

    /** Scellé : la porte se ferme et ne s'ouvre plus. */
    public void setLockdown(boolean v) {
        lockdown = v;
        if (v) setOpen(false);
        sync();
    }

    void redstoneChanged() {
        if (level == null) return;
        boolean p = false;
        for (int u = 0; u < w && !p; u++) for (int v = 0; v < h && !p; v++) p = level.hasNeighborSignal(part(u, v));
        if (p == powered) return;
        powered = p;
        if (!lockdown && !locked) setOpen(p);
    }

    private void setPartsOpen(boolean o) {
        if (level == null) return;
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) {
            BlockPos q = part(u, v);
            BlockState s = level.getBlockState(q);
            if (s.is(ModBlocks.PRESSURE_DOOR.get()) && s.getValue(PressureDoorBlock.OPEN) != o) level.setBlock(q, s.setValue(PressureDoorBlock.OPEN, o), 3);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PressureDoorBlockEntity be) {
        if (!be.isController()) return;
        be.prevProgress = be.progress;
        float step = 1f / be.duration();
        float before = be.progress;
        if (be.open && be.progress < 1) {
            be.progress = Math.min(1, be.progress + step);
            if (be.progress >= 1) be.stopBigSound();
            // L'air passe dès que les panneaux s'écartent.
            if (be.progress >= 0.1f && !state.getValue(PressureDoorBlock.OPEN)) be.setPartsOpen(true);
        } else if (!be.open && be.progress > 0) {
            be.progress = Math.max(0, be.progress - step);
            if (be.progress == 0) be.stopBigSound();
            if (be.progress == 0) {
                // Sécurité : on ne se referme pas sur quelqu'un (sauf scellé d'urgence).
                boolean blocked = !level.getEntities((Entity) null, be.box().deflate(0.05), e -> e.isAlive() && !e.isSpectator() && !(e instanceof ItemEntity)).isEmpty();
                if (blocked && !be.lockdown) {
                    be.open = true;
                    be.sync();
                } else be.setPartsOpen(false);
            }
        }
        if (!be.open && be.progress == 0 && state.getValue(PressureDoorBlock.OPEN)) be.setPartsOpen(false);
        if (before != be.progress) be.ntmTickSounds(before, be.progress);
        if (be.loose && level instanceof net.minecraft.server.level.ServerLevel sl) be.looseTick(sl);
        if (be.motion && level.getGameTime() % 5 == 0) be.motionTick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, PressureDoorBlockEntity be) {
        if (!be.isController()) return;
        be.prevProgress = be.progress;
        float step = 1f / be.duration();
        be.progress = be.open ? Math.min(1, be.progress + step) : Math.max(0, be.progress - step);
    }

    /** Une case est cassée : toute la porte disparaît et rend un seul objet. */
    void destroy(BlockPos broken) {
        if (level == null) return;
        destroying = true;
        for (int u = 0; u < w; u++) for (int v = 0; v < h; v++) {
            BlockPos q = part(u, v);
            if (!q.equals(broken) && level.getBlockState(q).is(ModBlocks.PRESSURE_DOOR.get())) level.setBlock(q, Blocks.AIR.defaultBlockState(), 3 | Block.UPDATE_SUPPRESS_DROPS);
        }
        net.minecraft.world.item.Item item = gate.isEmpty() ? DoorSizes.item(w, h) : fr.wecraft.rebirth.airlock.AirlockGateItem.itemFor(gate);
        if (item != null) {
            net.minecraft.world.item.ItemStack drop = new net.minecraft.world.item.ItemStack(item);
            if (gate.isEmpty() && (style >= 0 || !ntm.isEmpty())) drop.set(fr.wecraft.rebirth.registry.ModDataComponents.DOOR_STYLE.get(), styleKey());
            Block.popResource(level, broken, drop);
        }
        Doors.forget(doorId);
    }

    /* ------------------------------------------------------------ sauvegarde et synchro */

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        if (level instanceof ServerLevel && isController()) Doors.register(level, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        write(tag);
    }

    private void write(CompoundTag tag) {
        tag.put("ctrl", NbtUtils.writeBlockPos(ctrl));
        if (!isController()) return;
        tag.putString("doorId", doorId);
        tag.putInt("w", w);
        tag.putInt("h", h);
        tag.putString("normal", normal.getName());
        tag.putString("right", right.getName());
        tag.putString("up", up.getName());
        tag.putBoolean("open", open);
        tag.putBoolean("locked", locked);
        tag.putBoolean("breached", breached); tag.putInt("repair", repair);
        tag.putBoolean("lockdown", lockdown);
        if (loose) { tag.putBoolean("loose", true); tag.putInt("tight", tight); }
        tag.putFloat("progress", progress);
        if (style >= 0) tag.putInt("style", style);
        if (!ntm.isEmpty()) { tag.putString("ntm", ntm); tag.putInt("skin", skin); }
        if (motion) tag.putBoolean("motion", true);
        if (!gate.isEmpty()) tag.putString("gate", gate);
        if (plate != null) { tag.put("plate", plate.save()); if (plateOwner != null) tag.putUUID("plateOwner", plateOwner); }
        if (!cards.isEmpty()) {
            net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
            for (String c : cards) l.add(net.minecraft.nbt.StringTag.valueOf(c));
            tag.put("cards", l);
        }
        if (!readers.isEmpty()) {
            CompoundTag r = new CompoundTag();
            for (var e : readers.entrySet()) r.putBoolean(Long.toString(e.getKey()), e.getValue());
            tag.put("readers", r);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ctrl = NbtUtils.readBlockPos(tag, "ctrl").orElse(worldPosition);
        if (!tag.contains("doorId")) return;
        doorId = tag.getString("doorId");
        w = Math.max(1, tag.getInt("w"));
        h = Math.max(1, tag.getInt("h"));
        normal = dir(tag.getString("normal"), Direction.SOUTH);
        right = dir(tag.getString("right"), Direction.EAST);
        up = dir(tag.getString("up"), Direction.UP);
        open = tag.getBoolean("open");
        locked = tag.getBoolean("locked");
        breached = tag.getBoolean("breached"); repair = tag.getInt("repair");
        lockdown = tag.getBoolean("lockdown");
        loose = tag.getBoolean("loose"); tight = tag.getInt("tight");
        style = tag.contains("style") ? tag.getInt("style") : -1;
        ntm = tag.getString("ntm");
        motion = tag.getBoolean("motion");
        skin = tag.getInt("skin");
        gate = tag.getString("gate");
        plate = tag.contains("plate") ? fr.wecraft.rebirth.sign.SignData.load(tag.getCompound("plate")) : null;
        plateOwner = tag.hasUUID("plateOwner") ? tag.getUUID("plateOwner") : null;
        cards.clear();
        for (var c : tag.getList("cards", 8)) cards.add(c.getAsString());
        readers.clear();
        CompoundTag rt = tag.getCompound("readers");
        for (String k : rt.getAllKeys()) try { readers.put(Long.parseLong(k), rt.getBoolean(k)); } catch (NumberFormatException ignored) {}
        float p = tag.getFloat("progress");
        // Côté client, on garde l'animation en cours au lieu de sauter à la valeur reçue.
        if (level == null || !level.isClientSide) progress = prevProgress = p;
    }

    private static Direction dir(String s, Direction def) {
        Direction d = Direction.byName(s);
        return d == null ? def : d;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel && isController() && !doorId.isEmpty()) Doors.register(level, this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        write(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
