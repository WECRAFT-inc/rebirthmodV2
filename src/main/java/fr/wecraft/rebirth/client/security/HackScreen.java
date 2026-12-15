package fr.wecraft.rebirth.client.security;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.google.gson.JsonObject;

import fr.wecraft.rebirth.client.identity.MeridianPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;

/**
 * Piratage au boîtier d'intrusion : trois sortes d'épreuves enchaînées selon la difficulté — accorder une onde
 * (fréquence et phase), répéter une séquence flashée, verrouiller un curseur dans une fenêtre — puis l'injection,
 * qui dure tant que le boîtier n'a pas fini de travailler. Trois erreurs : le dispositif rejette le boîtier.
 */
public class HackScreen extends MeridianPanel {
    private final BlockPos pos;
    private final int seconds, level;
    private final Random rnd;
    private final long started = System.currentTimeMillis();
    private final List<Integer> stages = new ArrayList<>();
    private int stage, errors;
    private boolean done, sent;

    // Onde
    private int tf, tp, f, phase;
    // Séquence
    private final List<Integer> seq = new ArrayList<>();
    private int seqPos;
    private long seqShowUntil;
    // Synchro
    private int hits;
    private float zoneA, zoneB;

    public HackScreen(BlockPos pos, JsonObject o) {
        super("Boîtier d'intrusion");
        this.pos = pos;
        seconds = o.get("seconds").getAsInt();
        level = Math.max(1, Math.min(3, o.get("level").getAsInt()));
        rnd = new Random(o.get("seed").getAsLong());
        tag = o.has("title") ? o.get("title").getAsString() : "";
        pw = 360; ph = 250;
        int[] order = {0, 1, 2, 1, 0};
        for (int i = 0; i < 1 + level; i++) stages.add(order[(i + rnd.nextInt(3)) % order.length]);
        setupStage();
    }

    private void setupStage() {
        if (stage >= stages.size()) { done = true; return; }
        switch (stages.get(stage)) {
            case 0 -> { tf = 2 + rnd.nextInt(5); tp = rnd.nextInt(8); f = 1 + rnd.nextInt(7); phase = rnd.nextInt(8); if (f == tf && phase == tp) f = tf % 7 + 1; }
            case 1 -> {
                seq.clear();
                for (int i = 0; i < 3 + level + stage; i++) seq.add(rnd.nextInt(6));
                seqPos = 0;
                seqShowUntil = System.currentTimeMillis() + 900L * seq.size() + 600;
            }
            case 2 -> { hits = 0; newZone(); }
            default -> { }
        }
    }

    private void newZone() {
        float w = 0.22f - 0.05f * level;
        zoneA = 0.1f + rnd.nextFloat() * (0.8f - w);
        zoneB = zoneA + w;
    }

    private void click(float pitch) {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.35f));
    }

    private void error() {
        errors++;
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f, 0.8f));
        if (errors >= 3) { send(false); onClose(); return; }
        setupStage();
    }

    private void next() {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.6f, 0.6f));
        stage++;
        setupStage();
        rebuildWidgets();
    }

    private void send(boolean ok) {
        if (sent) return;
        sent = true;
        JsonObject o = new JsonObject();
        o.addProperty("op", "hack");
        o.addProperty("ok", ok);
        ClientSecurity.send(pos, o);
    }

    @Override
    protected void init() {
        super.init();
        int x = px + 14, y = py + ph - 64;
        if (done) { button("Abandonner", px + pw - 100, py + ph - 28, 88, Style.GHOST, this::onClose); return; }
        switch (stages.get(stage)) {
            case 0 -> {
                button("Fréq. −", x, y, 70, () -> { f = Math.max(1, f - 1); click(1.2f); check0(); });
                button("Fréq. +", x + 74, y, 70, () -> { f = Math.min(8, f + 1); click(1.4f); check0(); });
                button("Phase −", x + 170, y, 70, () -> { phase = (phase + 7) % 8; click(1.1f); check0(); });
                button("Phase +", x + 244, y, 70, () -> { phase = (phase + 1) % 8; click(1.3f); check0(); });
            }
            case 1 -> {
                for (int i = 0; i < 6; i++) {
                    final int k = i;
                    button(String.valueOf("ΑΒΓΔΣΩ".charAt(i)), x + i * 54, y, 48, Style.PRIMARY, () -> pick(k));
                }
            }
            case 2 -> button("Verrouiller", px + pw / 2 - 60, y, 120, Style.SOLID, this::lockCursor);
            default -> { }
        }
        button("Abandonner", px + pw - 100, py + ph - 28, 88, Style.GHOST, this::onClose);
    }

    private void check0() { if (f == tf && phase == tp) next(); }

    private void pick(int k) {
        if (System.currentTimeMillis() < seqShowUntil) return;
        click(0.8f + k * 0.15f);
        if (seq.get(seqPos) != k) { error(); rebuildWidgets(); return; }
        if (++seqPos >= seq.size()) next();
    }

    private float cursor() {
        double t = (System.currentTimeMillis() - started) / (900.0 - 180 * level);
        return (float) (0.5 + 0.5 * Math.sin(t * Math.PI));
    }

    private void lockCursor() {
        float c = cursor();
        if (c >= zoneA && c <= zoneB) {
            click(1.8f);
            if (++hits >= 3) next(); else newZone();
        } else { error(); rebuildWidgets(); }
    }

    @Override
    public void tick() {
        if (done && !sent && elapsed() >= seconds) { send(true); onClose(); }
    }

    private int elapsed() { return (int) ((System.currentTimeMillis() - started) / 1000); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = px + 14, w = pw - 28;
        // progression et temps
        label(g, "Épreuve " + Math.min(stage + 1, stages.size()) + "/" + stages.size() + "  ·  erreurs " + errors + "/3", x, py + 30);
        int el = elapsed();
        String time = "Boîtier : " + Math.min(el, seconds) + " / " + seconds + " s";
        g.drawString(font, time, px + pw - 14 - font.width(time), py + 30, el >= seconds ? OK : AMB, false);
        card(g, x, py + 44, w, ph - 118, null);
        int cy = py + 44 + (ph - 118) / 2;
        if (done) {
            float k = Math.min(1f, el / (float) seconds);
            g.drawCenteredString(font, "INJECTION DU CONTOURNEMENT", px + pw / 2, cy - 18, CY);
            g.fill(x + 20, cy, x + w - 20, cy + 8, 0xFF0B1E27);
            g.fill(x + 20, cy, x + 20 + (int) ((w - 40) * k), cy + 8, OK);
            g.drawCenteredString(font, "Restez à côté du dispositif.", px + pw / 2, cy + 16, MU);
            return;
        }
        switch (stages.get(stage)) {
            case 0 -> {
                g.drawCenteredString(font, "Accordez l'onde sur la porteuse", px + pw / 2, py + 50, MU);
                wave(g, x + 10, cy, w - 20, tf, tp, 0x6043D9A8);
                wave(g, x + 10, cy, w - 20, f, phase, CY);
            }
            case 1 -> {
                boolean show = System.currentTimeMillis() < seqShowUntil;
                g.drawCenteredString(font, show ? "Mémorisez la séquence" : "Répétez la séquence (" + seqPos + "/" + seq.size() + ")", px + pw / 2, py + 50, MU);
                if (show) {
                    long i = (seqShowUntil - System.currentTimeMillis() - 600) / 900;
                    int idx = (int) (seq.size() - 1 - i);
                    if (idx >= 0 && idx < seq.size())
                        g.drawCenteredString(font, String.valueOf("ΑΒΓΔΣΩ".charAt(seq.get(idx))), px + pw / 2, cy - 4, AMB);
                } else for (int i = 0; i < seq.size(); i++)
                    g.fill(px + pw / 2 - seq.size() * 7 + i * 14, cy, px + pw / 2 - seq.size() * 7 + i * 14 + 10, cy + 4, i < seqPos ? OK : LINE);
            }
            case 2 -> {
                g.drawCenteredString(font, "Verrouillez dans la fenêtre (" + hits + "/3)", px + pw / 2, py + 50, MU);
                int bx = x + 20, bw = w - 40;
                g.fill(bx, cy, bx + bw, cy + 10, 0xFF0B1E27);
                g.fill(bx + (int) (bw * zoneA), cy, bx + (int) (bw * zoneB), cy + 10, 0xA043D9A8);
                int cx = bx + (int) (bw * cursor());
                g.fill(cx - 1, cy - 4, cx + 2, cy + 14, CY);
            }
            default -> { }
        }
    }

    private void wave(GuiGraphics g, int x, int cy, int w, int freq, int phase, int color) {
        int prev = 0;
        for (int i = 0; i < w; i++) {
            double a = i / (double) w * Math.PI * 2 * freq / 2 + phase * Math.PI / 4;
            int y = cy + (int) (Math.sin(a) * 22);
            if (i > 0) g.fill(x + i, Math.min(prev, y), x + i + 1, Math.max(prev, y) + 1, color);
            prev = y;
        }
    }

    @Override
    public void onClose() {
        if (!sent) send(false);
        super.onClose();
    }
}
