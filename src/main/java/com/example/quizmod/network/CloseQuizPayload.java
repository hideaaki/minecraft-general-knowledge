package com.example.quizmod.network;

import com.example.quizmod.QuizMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server -> client: tutup layar kuis (misalnya waktu habis). */
public record CloseQuizPayload() implements CustomPacketPayload {
    public static final Type<CloseQuizPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(QuizMod.MOD_ID, "close"));
    public static final StreamCodec<FriendlyByteBuf, CloseQuizPayload> CODEC =
            StreamCodec.ofMember(CloseQuizPayload::write, CloseQuizPayload::read);

    private static CloseQuizPayload read(FriendlyByteBuf buf) {
        return new CloseQuizPayload();
    }

    private void write(FriendlyByteBuf buf) {
        // tidak ada data
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
