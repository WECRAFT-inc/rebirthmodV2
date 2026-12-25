package fr.wecraft.rebirth.pa.voice;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.meridian.MeridianService;
import fr.wecraft.rebirth.pa.IntercomFilter;
import fr.wecraft.rebirth.pa.PaVoice;
import fr.wecraft.rebirth.pa.PublicAddress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Pont avec Simple Voice Chat (chargé par SVC seulement s'il est installé) : la voix des joueurs à l'antenne
 * et les messages enregistrés passent par le filtre intercom, puis sont rediffusés depuis chaque haut-parleur.
 */
@ForgeVoicechatPlugin
public class RebirthVoicePlugin implements VoicechatPlugin, PaVoice {
    private static final float RANGE = 48f;
    private VoicechatServerApi api;
    /** Une session par joueur à l'antenne : décodeur, filtre, encodeur. */
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    /** Un canal sonore par haut-parleur. */
    private final Map<String, LocationalAudioChannel> channels = new ConcurrentHashMap<>();
    private final Map<String, short[]> audio = new ConcurrentHashMap<>();

    private static final class Session {
        OpusDecoder dec;
        OpusEncoder enc;
        final IntercomFilter filter = new IntercomFilter();
        long last;
    }

    @Override
    public String getPluginId() {
        return RebirthMod.MODID;
    }

    @Override
    public void initialize(VoicechatApi api) {
    }

    @Override
    public void registerEvents(EventRegistration reg) {
        reg.registerEvent(VoicechatServerStartedEvent.class, e -> {
            api = e.getVoicechat();
            PublicAddress.voice = this;
            RebirthMod.LOGGER.info("Diffusion : Simple Voice Chat détecté, micros et messages actifs");
        });
        reg.registerEvent(VoicechatServerStoppedEvent.class, e -> {
            PublicAddress.voice = null;
            channels.clear();
            sessions.clear();
            castChannels.clear(); robots.clear();
            api = null;
        });
        reg.registerEvent(MicrophonePacketEvent.class, this::onMic);
        // côté client : les voix proches passent par le même filtre que les autres sons (cloisons, air raréfié)
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) reg.registerEvent(de.maxhenkel.voicechat.api.events.OpenALSoundEvent.Post.class, e -> {
            var at = e.getPosition();
            if (at != null) fr.wecraft.rebirth.client.sound.Muffle.applyVoice(e.getSource(), at.getX(), at.getY(), at.getZ());
        });
    }

    private LocationalAudioChannel channel(String speakerId, ServerLevel level, Vec3 pos) {
        return channels.computeIfAbsent(speakerId + "|" + level.dimension().location(), k -> {
            UUID id = UUID.nameUUIDFromBytes(("rebirth-pa-" + k).getBytes());
            LocationalAudioChannel c = api.createLocationalAudioChannel(id, api.fromServerLevel(level), api.createPosition(pos.x, pos.y, pos.z));
            c.setDistance(RANGE);
            return c;
        });
    }

    /** Appels de puce : la voix part, filtrée façon téléphone, vers l'interlocuteur seul. */
    private final Map<UUID, Session> phones = new ConcurrentHashMap<>();
    private final Map<String, de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel> phoneChannels = new ConcurrentHashMap<>();

    private void phone(UUID who, UUID peer, byte[] data) {
        if (data == null || data.length == 0) return;
        VoicechatConnection to = api.getConnectionOf(peer);
        if (to == null) return;
        Session s = phones.computeIfAbsent(who, k -> { Session n = new Session(); n.dec = api.createDecoder(); n.enc = api.createEncoder(); return n; });
        s.last = System.currentTimeMillis();
        byte[] out = s.enc.encode(s.filter.process(s.dec.decode(data)));
        de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel ch = phoneChannels.computeIfAbsent(who + ">" + peer, k -> {
            de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel c = api.createStaticAudioChannel(UUID.nameUUIDFromBytes(("rebirth-phone-" + who + ">" + peer).getBytes()), to.getPlayer().getServerLevel(), to);
            return c;
        });
        if (ch != null) ch.send(out);
    }

    /** Ordinateur de bord à l'antenne : sa voix, à peine robotique, pour tous ceux qui reçoivent la diffusion. */
    private static final class Robot { OpusDecoder dec; OpusEncoder enc; final fr.wecraft.rebirth.pa.RobotFilter filter = new fr.wecraft.rebirth.pa.RobotFilter(); }
    private final Map<UUID, Robot> robots = new ConcurrentHashMap<>();
    private final Map<String, de.maxhenkel.voicechat.api.audiochannel.StaticAudioChannel> castChannels = new ConcurrentHashMap<>();

    private void cast(UUID who, byte[] data) {
        if (data == null || data.length == 0) return;
        Robot r = robots.computeIfAbsent(who, k -> { Robot n = new Robot(); n.dec = api.createDecoder(); n.enc = api.createEncoder(); return n; });
        r.filter.fade = fr.wecraft.rebirth.atlas.Atlas.fading();
        byte[] out = r.enc.encode(r.filter.process(r.dec.decode(data)));
        fr.wecraft.rebirth.identity.ShipAi.voice(who, r.filter.level);
        for (UUID to : fr.wecraft.rebirth.identity.ShipAi.hearers()) {
            if (to.equals(who)) continue;
            VoicechatConnection c = api.getConnectionOf(to);
            if (c == null) continue;
            var ch = castChannels.computeIfAbsent(who + ">" + to, k -> api.createStaticAudioChannel(UUID.nameUUIDFromBytes(("rebirth-ia-" + k).getBytes()), c.getPlayer().getServerLevel(), c));
            if (ch == null) continue;
            if (ch.isClosed()) castChannels.remove(who + ">" + to); else ch.send(out);
        }
    }

    private void onMic(MicrophonePacketEvent e) {
        if (api == null) return;
        VoicechatConnection con = e.getSenderConnection();
        if (con == null) return;
        UUID who = con.getPlayer().getUuid();
        if (fr.wecraft.rebirth.atlas.Atlas.frozen(who)) { e.cancel(); return; }   // ordinateur de bord éteint
        if (!e.getPacket().isWhispering()) fr.wecraft.rebirth.monde.LoisNeuves.entendre(who);
        if (fr.wecraft.rebirth.identity.ShipAi.live(who)) {
            try { cast(who, e.getPacket().getOpusEncodedData()); } catch (Exception ex) { castChannels.keySet().removeIf(k -> k.startsWith(who + ">")); }
            e.cancel();   // sinon ses voisins l'entendraient deux fois
            return;
        }
        Robot old = robots.remove(who);
        if (old != null) {
            castChannels.keySet().removeIf(k -> k.startsWith(who + ">"));
            try { old.dec.close(); old.enc.close(); } catch (Exception ignored) { }
        }
        UUID peer = fr.wecraft.rebirth.chip.ChipService.peerOf(who);
        if (peer != null) {
            // Brouillage : la voix passe par à-coups. Anomalie : quelqu'un d'autre entend aussi.
            boolean drop = fr.wecraft.rebirth.damage.SystemFaults.jammed() && ((System.currentTimeMillis() / 350) % 3 == 0 || java.util.concurrent.ThreadLocalRandom.current().nextInt(4) == 0);
            if (!drop) {
                try { phone(who, peer, e.getPacket().getOpusEncodedData()); } catch (Exception ex) { phoneChannels.remove(who + ">" + peer); }
                UUID ear = fr.wecraft.rebirth.damage.SystemFaults.crosstalk(who);
                if (ear != null) try { phone(who, ear, e.getPacket().getOpusEncodedData()); } catch (Exception ex) { phoneChannels.remove(who + ">" + ear); }
            }
        } else {
            Session ps = phones.remove(who);
            if (ps != null) close(ps);
            phoneChannels.keySet().removeIf(k -> k.startsWith(who + ">"));
        }
        String mic = PublicAddress.onAirMic(who);
        if (mic == null) {
            Session s = sessions.remove(who);
            if (s != null) close(s);
            return;
        }
        Session s = sessions.computeIfAbsent(who, k -> {
            Session n = new Session();
            n.dec = api.createDecoder();
            n.enc = api.createEncoder();
            return n;
        });
        s.last = System.currentTimeMillis();
        byte[] data = e.getPacket().getOpusEncodedData();
        if (data == null || data.length == 0) return;
        short[] pcm = s.dec.decode(data);
        byte[] out = s.enc.encode(s.filter.process(pcm));
        List<Object[]> spk = PublicAddress.positions(PublicAddress.micSpeakers(mic));
        for (Object[] sp : spk) channel((String) sp[2], (ServerLevel) sp[0], (Vec3) sp[1]).send(out);
    }

    private static void close(Session s) {
        try { s.dec.close(); } catch (Exception ignored) { }
        try { s.enc.close(); } catch (Exception ignored) { }
    }

    @Override
    public void prefetch(String audioId) {
        if (audio.containsKey(audioId)) return;
        MeridianService svc = MeridianService.get();
        if (svc == null || svc.link() == null) return;
        svc.link().requestAudio(audioId).thenAccept(b64 -> {
            byte[] raw = Base64.getDecoder().decode(b64);
            short[] s16 = new short[raw.length / 2];
            for (int i = 0; i < s16.length; i++) s16[i] = (short) ((raw[2 * i] & 0xFF) | (raw[2 * i + 1] << 8));
            audio.put(audioId, new IntercomFilter().process(IntercomFilter.upsample3(s16)));
        }).exceptionally(t -> {
            RebirthMod.LOGGER.warn("Diffusion : message {} introuvable ({})", audioId, t.getMessage());
            return null;
        });
    }

    @Override
    public void playMessage(String audioId, List<Object[]> speakers) {
        short[] pcm = audio.get(audioId);
        if (pcm == null) {
            prefetch(audioId);
            return;
        }
        List<AudioPlayer> players = new ArrayList<>();
        for (Object[] sp : speakers) {
            LocationalAudioChannel c = channel((String) sp[2], (ServerLevel) sp[0], (Vec3) sp[1]);
            AudioPlayer p = api.createAudioPlayer(c, api.createEncoder(), pcm);
            players.add(p);
        }
        players.forEach(AudioPlayer::startPlaying);
    }
}
