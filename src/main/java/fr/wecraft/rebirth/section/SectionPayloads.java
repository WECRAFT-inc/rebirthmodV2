package fr.wecraft.rebirth.section;

import java.util.ArrayList;
import java.util.List;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Paquets serveur → client des sections pivotées. */
public final class SectionPayloads {

    /** Liste complète des sections de la dimension du joueur. */
    public record Definitions(List<Section> sections) implements CustomPacketPayload {
        public static final Type<Definitions> TYPE = new Type<>(RebirthMod.id("section_defs"));
        public static final StreamCodec<FriendlyByteBuf, Definitions> CODEC = StreamCodec.ofMember(Definitions::write, Definitions::read);

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(sections.size());
            for (Section s : sections) s.write(buf);
        }

        private static Definitions read(FriendlyByteBuf buf) {
            int n = buf.readVarInt();
            List<Section> list = new ArrayList<>(n);
            for (int i = 0; i < n; i++) list.add(Section.read(buf));
            return new Definitions(list);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Contenu complet d'une section (identifiants d'états de blocs, ordre {@link Section#index}). */
    public record Snapshot(int sectionId, int[] states) implements CustomPacketPayload {
        public static final Type<Snapshot> TYPE = new Type<>(RebirthMod.id("section_snapshot"));
        public static final StreamCodec<FriendlyByteBuf, Snapshot> CODEC = StreamCodec.ofMember(Snapshot::write, Snapshot::read);

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(sectionId);
            buf.writeVarIntArray(states);
        }

        private static Snapshot read(FriendlyByteBuf buf) {
            return new Snapshot(buf.readVarInt(), buf.readVarIntArray());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Blocs modifiés depuis le dernier envoi. */
    public record Delta(int sectionId, int[] indices, int[] states) implements CustomPacketPayload {
        public static final Type<Delta> TYPE = new Type<>(RebirthMod.id("section_delta"));
        public static final StreamCodec<FriendlyByteBuf, Delta> CODEC = StreamCodec.ofMember(Delta::write, Delta::read);

        private void write(FriendlyByteBuf buf) {
            buf.writeVarInt(sectionId);
            buf.writeVarIntArray(indices);
            buf.writeVarIntArray(states);
        }

        private static Delta read(FriendlyByteBuf buf) {
            return new Delta(buf.readVarInt(), buf.readVarIntArray(), buf.readVarIntArray());
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private SectionPayloads() {}
}
