package fr.wecraft.rebirth.giant;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.Thermal;
import fr.wecraft.rebirth.chem.Chemistry;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.gasnet.GasHolder;
import fr.wecraft.rebirth.gasnet.Holders;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import fr.wecraft.rebirth.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.damage.Damage;

/**
 * Les machines centrales : quelques grosses installations qui font vivre tout le vaisseau. Elles ne sont plus reliées
 * par des tuyaux : toutes puisent et versent dans les réserves centrales ({@link ShipStores}).
 */
public final class Machines {
    private Machines() {}

    public static final GiantSpec FUSION = new GiantSpec("fusion_reactor", 7, 5, 7);
    public static final GiantSpec FUEL_CELL = new GiantSpec("fuel_cell", 3, 3, 2);
    public static final GiantSpec BATTERY = new GiantSpec("battery_bank", 3, 3, 2);
    public static final GiantSpec ELECTROLYZER = new GiantSpec("industrial_electrolyzer", 3, 4, 3);
    public static final GiantSpec RECYCLER = new GiantSpec("atmo_recycler", 3, 3, 3);
    public static final GiantSpec HVAC = new GiantSpec("hvac", 3, 3, 2);
    public static final GiantSpec WATER_TANK = new GiantSpec("water_tank", 3, 4, 3);

    static String w(double watts) { return PowerGrid.fmt(watts); }
    static String f(String fmt, Object... a) { return String.format(Locale.ROOT, fmt, a); }
    static double kPa(GasHolder h, Substance s) { return h.gas().kPa(s, h.volume()); }

    /** Tampon de gaz d'un port. */
    static Holders.Buffer buffer(GiantCoreBlockEntity be, double m3) { return new Holders.Buffer(m3, be::setChanged); }

    static void saveBuf(CompoundTag t, String k, Holders.Buffer b) { t.put(k, b.gas().save()); }
    static void loadBuf(CompoundTag t, String k, Holders.Buffer b) { if (t.contains(k)) { b.gas().clear(); b.gas().addAll(fr.wecraft.rebirth.chem.GasMix.load(t.getCompound(k))); } }

    /* ===================================================================== Réacteur à fusion */
    /**
     * Réacteur à fusion « Prométhée » : brûle le deutérium de la réserve d'hydrogène dans un tore magnétique.
     * Puissance réglable de 0 à 120 % (au-delà de 100 % : plus de chaleur et risque de perte de confinement).
     * Démarrage : 20 s de montée en régime.
     */
    public static class Fusion extends GiantCoreBlockEntity {
        final Holders.Buffer h2 = buffer(this, 4.0);   // ancien tampon (anciennes sauvegardes) : reversé dans la réserve
        double spool; // 0..1
        /** Consigne de puissance (0..1,2). */
        double throttle = 1.0;

        /* ---- surchauffe : la boucle de refroidissement a lâché, il faut purger par les quatre vannes de la dalle */
        /** Vannes de purge, repère de la machine en pixels : x, z, et l'angle de leur face. */
        public static final int[][] VALVES = {{-29, -3, 0}, {49, -48, 90}, {0, -97, 180}, {-49, -48, -90}};
        public static final String[] VALVE_NAMES = {"Avant", "Droite", "Arrière", "Gauche"};
        private static final int VALVE_TICKS = 40, VALVE_OPEN = 1000;
        boolean hot;
        /** Température au-dessus de la normale : 0 → 1 (rupture). */
        double heat;
        /** Ticks d'ouverture restants de chaque vanne. */
        final int[] valve = new int[4];
        /** Manœuvre en cours, par joueur : vanne, premier et dernier clic. */
        private final java.util.Map<java.util.UUID, int[]> hands = new java.util.HashMap<>();
        /** Client : volant de chaque vanne, 0 fermée, 1 ouverte. */
        public final float[] wheel = new float[4], wheelO = new float[4];
        private int openMask; public float clientHeat;
        public boolean hot() { return hot; }
        public double heat() { return heat; }

        /** Depuis la console : le refroidissement lâche (on) ou revient. */
        @Nullable
        public static String overheat(net.minecraft.server.MinecraftServer s, boolean on) {
            Fusion f = null;
            for (Fusion x : LOADED) if (!x.isRemoved() && (f == null || x.spool > f.spool)) f = x;
            if (!on) { for (Fusion x : LOADED) if (x.hot) x.cooled(); return null; }
            if (f == null) return "Aucun réacteur à fusion posé (ou chargé) à bord.";
            f.hot = true; f.heat = Math.max(f.heat, 0.3); java.util.Arrays.fill(f.valve, 0); f.sync();
            f.level.playSound(null, f.at(0, 2, -3), net.minecraft.sounds.SoundEvents.WARDEN_SONIC_CHARGE, net.minecraft.sounds.SoundSource.BLOCKS, 3f, 0.5f);
            Damage.event(s, "Réacteur en surchauffe : refroidissement perdu. Ouvrir les vannes de purge autour de la dalle.", "crit");
            return null;
        }
        /** Auto-test : la chaleur monte sans purge, une vanne ne suffit pas, quatre l'éteignent ; laissé seul, il se rompt. */
        public static String heatTest(ServerLevel l, BlockPos p) {
            var b = fr.wecraft.rebirth.registry.ModBlocks.FUSION_REACTOR.get();
            l.setBlock(p, b.defaultBlockState(), 2);
            if (!(l.getBlockEntity(p) instanceof Fusion f)) return "pas de réacteur";
            f.hot = true; f.heat = .3;
            for (int i = 0; i < 40; i++) { f.ticks = i * 20; f.heatTick(l); }
            double h = f.heat;
            if (!f.hot || h <= .3) return "ne chauffe pas " + h;
            for (int i = 0; i < 4000 && f.hot; i++) { f.ticks = i; for (int k = 0; k < 4; k++) f.valve[k] = 50; f.heatTick(l); }
            if (f.hot || f.heat != 0) return "ne refroidit pas " + f.heat;
            f.hot = true; f.heat = .995;
            for (int i = 0; i < 10 && f.hot; i++) { f.ticks = i * 20; f.heatTick(l); }
            boolean broke = Damage.get(l.getServer()).broken(l, p);
            Damage.get(l.getServer()).forget(l, p); l.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            return f.hot || !broke ? "pas de rupture" : null;
        }
        private void sync() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }
        private void cooled() { hot = false; heat = 0; java.util.Arrays.fill(valve, 0); sync(); hud(true); }
        private int open() { int n = 0; for (int v : valve) if (v > 0) n++; return n; }

        /** Point du monde, en pixels dans le repère de la machine. */
        private net.minecraft.world.phys.Vec3 px(double x, double y, double z) {
            var f = facing(); var r = f.getCounterClockWise();
            return net.minecraft.world.phys.Vec3.atBottomCenterOf(worldPosition).add((r.getStepX() * x + f.getStepX() * z) / 16, y / 16, (r.getStepZ() * x + f.getStepZ() * z) / 16);
        }

        private void heatTick(ServerLevel l) {
            for (int i = 0; i < 4; i++) if (valve[i] > 0) {
                valve[i]--;
                var o = px(VALVES[i][0], 33, VALVES[i][1]); double a = Math.toRadians(VALVES[i][2]);
                var f = facing(); var r = f.getCounterClockWise(); double lx = Math.sin(a), lz = Math.cos(a), wx = r.getStepX() * lx + f.getStepX() * lz, wz = r.getStepZ() * lx + f.getStepZ() * lz;
                for (int k = 0; k < 2; k++) l.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, o.x + wx * .5, o.y, o.z + wz * .5, 0, wx * .3 + (l.random.nextDouble() - .5) * .08, .34, wz * .3 + (l.random.nextDouble() - .5) * .08, 1);
                if (ticks % 8 == 0) l.playSound(null, o.x, o.y, o.z, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, .7f, .5f + l.random.nextFloat() * .15f);
                if (valve[i] == 0) { l.playSound(null, o.x, o.y, o.z, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 1.2f, .5f); sync(); }
            }
            hands.values().removeIf(h -> ticks - h[2] > 9);
            if (ticks % 20 == 0) {
                double unit = 0.7 / RebirthConfig.REACTOR_MELTDOWN.get(); int n = open();
                heat += unit * (n == 0 ? 1 : n == 1 ? .3 : n == 2 ? -1.2 : n == 3 ? -2.6 : -4);
                Thermal.addJoules(l, worldPosition, heat * 60_000);
                setChanged();
                if (heat > .75) l.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA, at(0, 3, -3).getX() + .5, at(0, 3, -3).getY(), at(0, 3, -3).getZ() + .5, 6, 1.8, .4, 1.8, 0);
                if (ticks % (heat > .75 ? 20 : 60) == 0) l.playSound(null, at(0, 2, 0), ModSounds.GATE_ALARM.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1.4f, heat > .75 ? 1.2f : .9f);
            }
            if (heat <= 0) {
                cooled(); Damage.event(l.getServer(), "Réacteur refroidi : température normale, vannes refermées.", "power");
                fr.wecraft.rebirth.damage.ConsoleFaults.done(l.getServer(), "reactor.heat", null, "purgé");
                l.playSound(null, at(0, 2, 0), net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT, net.minecraft.sounds.SoundSource.BLOCKS, 1.6f, .8f);
            } else if (heat >= 1) meltdown(l);
            else if (ticks % 10 == 0) { hud(false); if (ticks % 40 == 0) sync(); }
        }

        /** Personne n'a purgé : arrêt d'urgence, plasma relâché, feux autour, réacteur à réparer. */
        private void meltdown(ServerLevel l) {
            var c = px(0, 38, -48);
            cooled(); spool = 0; intensity = 0; running = false;
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 3, 1.5, .6, 1.5, 0); l.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, c.x, c.y, c.z, 160, 2.2, .8, 2.2, .18);
            l.playSound(null, c.x, c.y, c.z, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.BLOCKS, 4f, .6f);
            for (net.minecraft.server.level.ServerPlayer p : l.players()) if (p.position().distanceToSqr(c) < 64) { p.igniteForSeconds(4); p.hurt(l.damageSources().onFire(), 5); }
            Damage.get(l.getServer()).inflict(l, worldPosition, Damage.Kind.BURNT, "surchauffe, rupture du confinement");
            Compartment room = null;
            for (int[] v : VALVES) { var q = px(v[0] * 1.4, 20, v[1] == -48 ? -48 : v[1] * 1.25 + 8); if (room == null) room = fr.wecraft.rebirth.atmosphere.CompartmentManager.get(l).at(BlockPos.containing(q)); }
            if (room != null) fr.wecraft.rebirth.fire.ShipFires.ignite(l, room, 5);
            Damage.event(l.getServer(), "Rupture au réacteur : arrêt d'urgence, incendie. Le réparer à la trousse avant de le relancer.", "crit");
            fr.wecraft.rebirth.damage.ConsoleFaults.done(l.getServer(), "reactor.heat", null, "rupture : réacteur grillé, à réparer");
        }

        /** Tableau affiché aux joueurs proches : température et vannes. */
        private void hud(boolean end) {
            if (!(level instanceof ServerLevel l)) return;
            com.google.gson.JsonObject o = new com.google.gson.JsonObject(); com.google.gson.JsonArray a = new com.google.gson.JsonArray();
            for (int v : valve) a.add(v);
            o.addProperty("on", !end); o.addProperty("heat", Math.round(heat * 1000) / 1000.0); o.add("v", a); o.addProperty("full", VALVE_OPEN);
            var c = px(0, 20, -48);
            for (net.minecraft.server.level.ServerPlayer p : l.players()) {
                if (p.position().distanceToSqr(c) > 26 * 26) continue;
                int[] h = hands.get(p.getUUID());
                o.addProperty("hand", h == null || h[3] == 1 ? -1 : h[0]); o.addProperty("k", h == null ? 0 : Math.min(1, (h[2] - h[1]) / (double) VALVE_TICKS));
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new fr.wecraft.rebirth.chip.ChipPayloads.App("reactor", o.toString()));
            }
        }

        /** Surchauffe : clic droit maintenu près d'une vanne pour l'ouvrir ; ailleurs, l'état de la machine. */
        @Override
        public InteractionResult use(Player player) {
            if (!hot || level == null || level.isClientSide || !(player instanceof net.minecraft.server.level.ServerPlayer p)) return super.use(player);
            var hit = p.pick(6, 1, false).getLocation(); int best = -1; double bd = 1.9 * 1.9;
            for (int i = 0; i < 4; i++) { double d = px(VALVES[i][0], 0, VALVES[i][1]).multiply(1, 0, 1).distanceToSqr(hit.multiply(1, 0, 1)); if (d < bd) { bd = d; best = i; } }
            if (best < 0) { p.displayClientMessage(Component.literal("Surchauffe : ouvrez les vannes rouges autour de la dalle, clic droit maintenu.").withStyle(ChatFormatting.GOLD), true); return InteractionResult.CONSUME; }
            if (valve[best] > VALVE_OPEN - 60) return InteractionResult.CONSUME;
            int[] h = hands.get(p.getUUID());
            if (h == null || h[0] != best || ticks - h[2] > 9) h = new int[]{best, ticks, ticks, 0};
            h[2] = ticks; hands.put(p.getUUID(), h);
            if (h[3] == 1) return InteractionResult.CONSUME;
            int held = ticks - h[1]; var o = px(VALVES[best][0], 15, VALVES[best][1]);
            if (held % 8 == 0) level.playSound(null, o.x, o.y, o.z, net.minecraft.sounds.SoundEvents.CHAIN_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1f, .6f + held * .012f);
            if (held >= VALVE_TICKS) { h[3] = 1; valve[best] = VALVE_OPEN; sync(); level.playSound(null, o.x, o.y, o.z, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, 1.2f, .6f); }
            hud(false);
            return InteractionResult.CONSUME;
        }

        @Override protected void saveClient(CompoundTag t) { int m = 0; for (int i = 0; i < 4; i++) if (valve[i] > 0) m |= 1 << i; t.putBoolean("hot", hot); t.putByte("vm", (byte) m); t.putFloat("heat", (float) heat); }
        @Override protected void loadClient(CompoundTag t) { hot = t.getBoolean("hot"); if (t.contains("vm")) openMask = t.getByte("vm"); clientHeat = t.getFloat("heat"); }
        /** Captures : surchauffe et vannes imposées. */
        public void demoHeat(int mask) { hot = true; clientHeat = .7f; openMask = mask; for (int i = 0; i < 4; i++) wheel[i] = wheelO[i] = mask >> i & 1; }
        @Override protected void clientTick() { super.clientTick(); for (int i = 0; i < 4; i++) { wheelO[i] = wheel[i]; wheel[i] += ((openMask >> i & 1) - wheel[i]) * .12f; } }
        public double throttle() { return throttle; }
        public void setThrottle(double t) { throttle = Math.max(0, Math.min(1.2, t)); setChanged(); }
        public double spool() { return spool; }

        public Fusion(BlockPos p, BlockState s) { super(ModBlockEntities.FUSION_REACTOR.get(), p, s); }
        @Override public GiantSpec spec() { return FUSION; }
        static double rated() { return RebirthConfig.FUSION_RATED_W.get(); }
        static double molPerJ() { return 1.0 / 2.5e6; }


        boolean fuel() { return level != null && level.getServer() != null && ShipStores.get(level.getServer()).h2 > 0.5; }
        @Override protected void serverTick(ServerLevel level) {
            if (h2.gas().get(Substance.H2) > 0) { ShipStores.get(level.getServer()).put(Substance.H2, h2.gas().get(Substance.H2)); h2.gas().clear(); }
            if (hot) heatTick(level);
            boolean on = fuel() && throttle > 0.01 && !Damage.get(level.getServer()).broken(level, worldPosition);
            spool = Math.max(0, Math.min(1, spool + (on ? 1.0 / 400 : -1.0 / 200)));
            if (ticks % 20 == 0) {
                Thermal.addJoules(level, worldPosition, intensity * rated() * (throttle > 1 ? 0.08 : 0.03));
                // surrégime : le confinement magnétique peut lâcher
                if (throttle > 1.0 && spool > 0.9 && level.random.nextDouble() < (throttle - 1.0) * RebirthConfig.FUSION_OVERDRIVE_FAULTS_PER_HOUR.get() * 5 / 3600.0)
                    Damage.get(level.getServer()).inflict(level, worldPosition, Damage.Kind.BURNT, "perte de confinement en surrégime");
            }
        }
        @Override public double powerOffer() { return fuel() ? rated() * spool * throttle * (hot ? 1 - heat * .6 : 1) : 0; }
        @Override public void powerResult(double fr, double producedW, double b) {
            double mol = producedW * 0.5 * molPerJ();
            if (level != null && level.getServer() != null) ShipStores.get(level.getServer()).take(Substance.H2, mol);
            intensity = (float) (producedW / rated());
            running = spool > 0.05;
        }
        @Override protected float spinSpeed() { return 9f; }
        @Override public String runSound() { return "giant.fusion"; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Consigne %.0f %% · régime %.0f %% · production %s / %s", throttle * 100, spool * 100, w(intensity * rated()), w(rated() * throttle))));
            if (hot) l.add(Component.literal(f("SURCHAUFFE %.0f %% : ouvrir les vannes de purge", heat * 100)).withStyle(ChatFormatting.RED));
            double st = level != null && level.getServer() != null ? ShipStores.get(level.getServer()).h2 : 0;
            l.add(Component.literal(f("Deutérium (réserve d'H₂) : %.0f mol", st)).withStyle(st < 100 ? ChatFormatting.RED : ChatFormatting.GRAY));
            l.add(Component.literal("Consigne : tableau électrique, console ou /rebirth reacteur <0-120>.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); saveBuf(t, "h2", h2); t.putDouble("spool", spool); t.putDouble("throttle", throttle); if (hot) { t.putBoolean("hot", true); t.putDouble("heatD", heat); } }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); loadBuf(t, "h2", h2); spool = t.getDouble("spool"); throttle = t.contains("throttle") ? t.getDouble("throttle") : 1.0; hot = t.getBoolean("hot"); heat = t.getDouble("heatD"); }
        /** Réacteurs chargés (consigne de puissance depuis le tableau, la console ou une commande). */
        public static final java.util.Set<Fusion> LOADED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
        @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel sl) { PowerGrid.get(sl.getServer()).addSource(sl, worldPosition); LOADED.add(this); } }
        @Override public void setRemoved() { super.setRemoved(); LOADED.remove(this); }
        /** Consigne commune à tous les réacteurs. */
        public static void setAll(double t) { for (Fusion f : new java.util.ArrayList<>(LOADED)) if (!f.isRemoved()) f.setThrottle(t); }
        public static double current() { for (Fusion f : LOADED) if (!f.isRemoved()) return f.throttle; return 1.0; }
    }

    /* ===================================================================== Pile à combustible */
    /** Pile à combustible de secours : H₂ + ½ O₂ → eau + 250 kW. Prend le relais quand la production principale manque. */
    public static class FuelCell extends GiantCoreBlockEntity {
        final Holders.Buffer h2 = buffer(this, 2.0), o2 = buffer(this, 2.0);
        public FuelCell(BlockPos p, BlockState s) { super(ModBlockEntities.FUEL_CELL.get(), p, s); }
        @Override public GiantSpec spec() { return FUEL_CELL; }
        static final double RATED = 250_000, J_PER_MOL = 140_000;
        ShipStores st() { return ShipStores.get(level.getServer()); }
        @Override protected void serverTick(ServerLevel level) { if (ticks % 20 == 0) Thermal.addJoules(level, worldPosition, intensity * RATED * 0.4); }
        @Override public int powerPriority() { return 1; }
        @Override public double powerOffer() { return level != null && level.getServer() != null && st().h2 > 1 && st().o2 > 1 ? RATED : 0; }
        @Override public void powerResult(double fr, double producedW, double b) {
            double mol = producedW * 0.5 / J_PER_MOL;
            if (level != null && level.getServer() != null) { st().take(Substance.H2, mol); st().take(Substance.O2, mol / 2); }
            intensity = (float) (producedW / RATED); running = producedW > 1;
        }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Production %s / %s (secours : sert après la production principale)", w(intensity * RATED), w(RATED))));
            l.add(Component.literal("Puise l'H₂ et l'O₂ dans les réserves centrales (attention : c'est aussi l'air de l'équipage).").withStyle(ChatFormatting.GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); saveBuf(t, "h2", h2); saveBuf(t, "o2", o2); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); loadBuf(t, "h2", h2); loadBuf(t, "o2", o2); }
        @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel sl) PowerGrid.get(sl.getServer()).addSource(sl, worldPosition); }
    }

    /* ===================================================================== Batteries */
    /** Banc de batteries : 200 kWh, ±400 kW. Se charge avec le surplus, alimente le secours. */
    public static class Battery extends GiantCoreBlockEntity implements PowerGrid.BatteryInfo {
        static final double CAP = 720e6, RATE = 400_000;
        double stored = CAP * 0.5;
        public Battery(BlockPos p, BlockState s) { super(ModBlockEntities.BATTERY_BANK.get(), p, s); }
        @Override public GiantSpec spec() { return BATTERY; }
        @Override protected void serverTick(ServerLevel level) {}
        @Override public double batteryDischarge() { return stored > 1000 ? Math.min(RATE, stored * 2) : 0; }
        @Override public double batteryCharge() { return stored < CAP ? RATE : 0; }
        @Override public void powerResult(double fr, double producedW, double batteryW) {
            stored = Math.max(0, Math.min(CAP, stored + batteryW * 0.5));
            intensity = (float) (stored / CAP); running = Math.abs(batteryW) > 100;
            setChanged();
        }
        @Override public double storedJ() { return stored; }
        @Override public double capacityJ() { return CAP; }
        @Override public String runSound() { return null; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Charge %.0f %% (%.0f / %.0f kWh)", stored / CAP * 100, stored / 3.6e6, CAP / 3.6e6)));
        }
        @Override protected void saveClient(CompoundTag t) { t.putDouble("st", stored); }
        @Override protected void loadClient(CompoundTag t) { if (t.contains("st")) stored = t.getDouble("st"); }
        @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel sl) PowerGrid.get(sl.getServer()).addSource(sl, worldPosition); }
    }

    /* ===================================================================== Électrolyseur industriel */
    /** Électrolyseur industriel : 1 mol/s d'eau → O₂ pour ~35 personnes. ~290 kW. Eau par le flanc gauche, O₂ en haut, H₂ flanc droit. */
    public static class Electrolyzer extends GiantCoreBlockEntity {
        final FluidTank water = new FluidTank(64_000, s -> s.getFluid().is(FluidTags.WATER)) { @Override protected void onContentsChanged() { setChanged(); } };
        final Holders.Buffer o2 = buffer(this, 4.0), h2 = buffer(this, 4.0);
        double waterDebt, want;
        public Electrolyzer(BlockPos p, BlockState s) { super(ModBlockEntities.INDUSTRIAL_ELECTROLYZER.get(), p, s); }
        @Override public GiantSpec spec() { return ELECTROLYZER; }
        static double rate() { return RebirthConfig.INDUSTRIAL_ELECTROLYZER_MOL_PER_SECOND.get(); }
        @Override public boolean vitalPower() { return true; }
        @Override public double powerDemand() { return want; }
        @Override protected void serverTick(ServerLevel level) {
            ShipStores st = ShipStores.get(level.getServer());
            // anciens tampons : reversés dans les réserves ; l'eau vient des citernes (et du petit réservoir interne)
            if (o2.gas().get(Substance.O2) > 0) { st.put(Substance.O2, o2.gas().get(Substance.O2)); o2.gas().clear(); }
            if (h2.gas().get(Substance.H2) > 0) { st.put(Substance.H2, h2.gas().get(Substance.H2)); h2.gas().clear(); }
            if (ticks % 20 == 0 && water.getSpace() > 4000) {
                int got = st.drainWater(level.getServer(), water.getSpace());
                if (got > 0) water.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, got), IFluidHandler.FluidAction.EXECUTE);
            }
            double mol = rate() / 20.0;
            if (fr.wecraft.rebirth.atmosphere.O2Boost.machineBoosted(worldPosition, level.getGameTime())) mol *= 2;
            boolean can = water.getFluidAmount() > mol * 18 + 1 && st.space(Substance.O2) > mol && !Damage.get(level.getServer()).broken(level, worldPosition);
            want = can ? mol * 20 * Chemistry.ELECTROLYSIS_KJ * 1000 : 2000;
            double fr = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
            double done = can ? mol * fr : 0;
            if (done > 0) {
                waterDebt += done * 18.015;
                int whole = (int) Math.floor(waterDebt);
                if (whole > 0) { water.drain(whole, IFluidHandler.FluidAction.EXECUTE); waterDebt -= whole; }
                st.lastProducedO2 += st.put(Substance.O2, done / 2); st.put(Substance.H2, done);
            }
            running = done > 0; intensity = (float) (done / Math.max(1e-9, mol));
            if (ticks % 20 == 0) Thermal.addJoules(level, worldPosition, want * fr * 0.15);
        }
        @Override protected float spinSpeed() { return 4f; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Débit %.0f %% de %.2f mol/s d'eau · eau %d / 64 000 mB", intensity * 100, rate(), water.getFluidAmount())));
            l.add(Component.literal("Eau puisée dans les citernes ; O₂ et H₂ versés dans les réserves centrales.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("water", water.writeToNBT(r, new CompoundTag())); saveBuf(t, "o2", o2); saveBuf(t, "h2", h2); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); water.readFromNBT(r, t.getCompound("water")); loadBuf(t, "o2", o2); loadBuf(t, "h2", h2); }
    }

    /* ===================================================================== Recycleur atmosphérique */
    /**
     * Recycleur atmosphérique : aspire le CO₂ de toutes les pièces reliées à sa prise d'air (dessus) par les tuyaux et
     * les bouches ; avec de l'H₂ (flanc droit), réaction de Sabatier : CO₂ + 4 H₂ → CH₄ + 2 H₂O. L'eau ressort au flanc
     * gauche, le méthane (ou le CO₂ faute d'H₂) à l'arrière.
     */
    public static class Recycler extends GiantCoreBlockEntity {
        final Holders.Buffer h2 = buffer(this, 2.0), exhaust = buffer(this, 4.0);
        final FluidTank water = new FluidTank(32_000) { @Override protected void onContentsChanged() { setChanged(); } };
        double want, waterDebt, deposit; int served;
        /** Cartouche filtrante : le carbone du CO₂ capté l'encrasse peu à peu ; encrassée, le recycleur s'arrête. */
        final net.neoforged.neoforge.items.ItemStackHandler filter = new net.neoforged.neoforge.items.ItemStackHandler(1) { @Override protected void onContentsChanged(int s) { setChanged(); } };
        public Recycler(BlockPos p, BlockState s) { super(ModBlockEntities.ATMO_RECYCLER.get(), p, s); filter.setStackInSlot(0, new ItemStack(fr.wecraft.rebirth.registry.ModItems.FILTER_CARTRIDGE.get())); }
        boolean filterOk() { return filter.getStackInSlot(0).is(fr.wecraft.rebirth.registry.ModItems.FILTER_CARTRIDGE.get()); }
        void clog(double co2Mol) {
            ItemStack f = filter.getStackInSlot(0);
            if (!filterOk()) return;
            deposit += co2Mol * RebirthConfig.RECYCLER_FILTER_FOULING.get();
            double perPoint = RebirthConfig.FILTER_CARTRIDGE_CARBON_MOL.get() / f.getMaxDamage();
            int pts = (int) Math.floor(deposit / perPoint);
            if (pts <= 0) return;
            deposit -= pts * perPoint;
            if (f.getDamageValue() + pts >= f.getMaxDamage()) { filter.setStackInSlot(0, new ItemStack(fr.wecraft.rebirth.registry.ModItems.CLOGGED_FILTER.get())); deposit = 0; }
            else { f = f.copy(); f.setDamageValue(f.getDamageValue() + pts); filter.setStackInSlot(0, f); }
        }
        @Override public InteractionResult use(Player player) {
            if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
            ItemStack hand = player.getMainHandItem();
            ItemStack cur = filter.getStackInSlot(0);
            if (hand.is(fr.wecraft.rebirth.registry.ModItems.FILTER_CARTRIDGE.get())) {
                filter.setStackInSlot(0, hand.split(1));
                if (!cur.isEmpty() && !player.getInventory().add(cur)) player.drop(cur, false);
                level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, .6f, 1.3f);
                player.displayClientMessage(Component.literal("Cartouche filtrante neuve en place.").withStyle(ChatFormatting.GREEN), true);
                return InteractionResult.CONSUME;
            }
            if (hand.isEmpty() && cur.is(fr.wecraft.rebirth.registry.ModItems.CLOGGED_FILTER.get())) {
                filter.setStackInSlot(0, ItemStack.EMPTY);
                if (!player.getInventory().add(cur)) player.drop(cur, false);
                player.displayClientMessage(Component.literal("Cartouche encrassée retirée : à nettoyer à la centrifugeuse.").withStyle(ChatFormatting.GOLD), true);
                return InteractionResult.CONSUME;
            }
            return super.use(player);
        }
        @Override protected void removed() { super.removed(); if (level != null && !filter.getStackInSlot(0).isEmpty()) net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), filter.getStackInSlot(0)); }
        @Override public GiantSpec spec() { return RECYCLER; }
        static double cap() { return RebirthConfig.RECYCLER_CO2_MOL_PER_SECOND.get(); }
        @Override public boolean vitalPower() { return true; }
        @Override public double powerDemand() { return want; }
        @Override public boolean hasGasPort(int lx, int ly, int lz) { return false; }
        @Override protected void serverTick(ServerLevel level) {
            if (ticks % 20 != 0) return;
            ShipStores st = ShipStores.get(level.getServer());
            served = st.ventilatedRooms().size();
            double fr = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
            boolean broken = Damage.maybe() != null && Damage.maybe().broken(level, worldPosition);
            double budget = filterOk() && !broken ? cap() * fr : 0;
            double removed = st.scrub(budget);
            want = 8000 + (removed > 0 ? cap() * 45_000 : 0);
            // Sabatier : CO₂ + 4 H₂ → CH₄ + 2 H₂O (l'eau repart aux citernes)
            double sab = Math.min(removed, st.h2 / 4 * 0.25);
            if (sab > 0) {
                st.take(Substance.H2, sab * 4);
                st.put(Substance.CH4, sab);
                waterDebt += sab * 2 * 18.015;
                int whole = (int) Math.floor(waterDebt);
                if (whole > 0) { st.fillWater(level.getServer(), whole); waterDebt -= whole; }
            }
            st.put(Substance.CO2, removed - sab);
            clog(removed);
            running = removed > 1e-4; intensity = (float) Math.min(1, removed / Math.max(1e-9, cap()));
            Thermal.addJoules(level, worldPosition, want * fr * 0.3);
        }
        @Override protected float spinSpeed() { return 12f; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("%d pièce(s) desservie(s) · captage %.0f %% de %.1f mol/s de CO₂", served, intensity * 100, cap())));

            ItemStack fs = filter.getStackInSlot(0);
            l.add(Component.literal(filterOk() ? f("Cartouche filtrante : usée à %d %%", Math.round(100.0 * fs.getDamageValue() / Math.max(1, fs.getMaxDamage())))
                    : fs.isEmpty() ? "⚠ Aucune cartouche filtrante : recycleur arrêté. Clic droit avec une cartouche." : "⚠ Cartouche encrassée : recycleur arrêté. Main vide pour la retirer, puis une neuve.")
                    .withStyle(filterOk() ? ChatFormatting.GRAY : ChatFormatting.RED));
            l.add(Component.literal("Capte le CO₂ de toutes les pièces ventilées (bouches en mode normal), sans tuyaux.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("water", water.writeToNBT(r, new CompoundTag())); saveBuf(t, "h2", h2); saveBuf(t, "ex", exhaust); t.put("filter", filter.serializeNBT(r)); t.putDouble("dep", deposit); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
            super.loadAdditional(t, r); water.readFromNBT(r, t.getCompound("water")); loadBuf(t, "h2", h2); loadBuf(t, "ex", exhaust);
            if (t.contains("filter")) filter.deserializeNBT(r, t.getCompound("filter"));
            deposit = t.getDouble("dep");
        }
    }

    /* ===================================================================== Climatisation */
    /** Climatiseur central : chauffe ou refroidit les pièces reliées à sa prise d'air vers leur consigne (21 °C par défaut). 300 kW thermiques. */
    public static class Hvac extends GiantCoreBlockEntity {
        static final double THERMAL_W = 300_000, COP = 3.0;
        double want; int served; double moved;
        public Hvac(BlockPos p, BlockState s) { super(ModBlockEntities.HVAC.get(), p, s); }
        @Override public GiantSpec spec() { return HVAC; }
        @Override public boolean vitalPower() { return true; }
        @Override public double powerDemand() { return want; }
        @Override public boolean hasGasPort(int lx, int ly, int lz) { return false; }
        @Override protected void serverTick(ServerLevel level) {
            if (ticks % 20 != 0) return;
            List<Compartment> rooms = ShipStores.get(level.getServer()).ventilatedRooms();
            served = rooms.size();
            double fr = PowerGrid.get(level.getServer()).fraction(level, worldPosition);
            double need = 0;
            for (Compartment c : rooms) need += Math.abs(Thermal.setpoint(c) - c.temperature()) * Thermal.capacity(c) * 0.05;
            double scale = need > THERMAL_W ? THERMAL_W / need : 1;
            moved = 0;
            for (Compartment c : rooms) {
                double j = (Thermal.setpoint(c) - c.temperature()) * Thermal.capacity(c) * 0.05 * scale * fr;
                Thermal.addJoules(c, j);
                moved += Math.abs(j);
            }
            want = 3000 + Math.min(need, THERMAL_W) / COP;
            running = moved > 100; intensity = (float) Math.min(1, moved / THERMAL_W);
        }
        @Override protected float spinSpeed() { return 14f; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("%d pièce(s) desservie(s) · %s thermiques échangés", served, w(moved))));
            l.add(Component.literal("Chauffe ou refroidit toutes les pièces ventilées, sans tuyaux. Consigne : console, page Environnement.").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /* ===================================================================== Citerne d'eau */
    /** Citerne de 256 m³… non : 256 seaux (256 000 mB). Raccords sur toutes les faces du bas et sur le dessus. */
    public static class WaterTank extends GiantCoreBlockEntity {
        final FluidTank water = new FluidTank(256_000, s -> s.getFluid().is(FluidTags.WATER)) { @Override protected void onContentsChanged() { setChanged(); } };
        public WaterTank(BlockPos p, BlockState s) { super(ModBlockEntities.WATER_TANK.get(), p, s); }
        @Override public GiantSpec spec() { return WATER_TANK; }
        @Nullable @Override public IFluidHandler fluidPort(int lx, int ly, int lz, Direction side) { return ly == 0 || side == Direction.UP ? water : null; }
        public IFluidHandler tank() { return water; }
        @Override protected void serverTick(ServerLevel level) { intensity = water.getFluidAmount() / 256_000f; running = false; }
        @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel sl) ShipStores.get(sl.getServer()).addTank(sl, worldPosition); }
        @Override public String runSound() { return null; }
        @Override protected void info(List<Component> l) {
            l.add(Component.literal(f("Eau : %d / 256 000 mB (%.0f %%)", water.getFluidAmount(), intensity * 100)));
            l.add(Component.literal("Réserve d'eau du vaisseau : l'électrolyseur y puise, le recycleur y reverse. Remplir au seau ou par tuyaux d'eau.").withStyle(ChatFormatting.DARK_GRAY));
        }
        @Override protected void saveClient(CompoundTag t) { t.putInt("w", water.getFluidAmount()); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("water", water.writeToNBT(r, new CompoundTag())); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); water.readFromNBT(r, t.getCompound("water")); }
    }
}
