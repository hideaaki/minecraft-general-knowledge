package com.example.quizmod.network;

import com.example.quizmod.QuizMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> server: pilihan jawaban (index mulai dari 0). */
public record AnswerPayload(int index) implements CustomPacketPayload {
    public static final Type<AnswerPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(QuizMod.MOD_ID, "answer"));
    public static final StreamCodec<FriendlyByteBuf, AnswerPayload> CODEC =
            StreamCodec.ofMember(AnswerPayload::write, AnswerPayload::read);

    private static AnswerPayload read(FriendlyByteBuf buf) {
        return new AnswerPayload(buf.readVarInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(index);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
