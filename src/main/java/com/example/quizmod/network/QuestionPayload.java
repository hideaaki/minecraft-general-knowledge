package com.example.quizmod.network;

import com.example.quizmod.QuizMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Server -> client: buka layar kuis. */
public record QuestionPayload(String category, String question, List<String> options, int remainingMs, int totalMs)
        implements CustomPacketPayload {
    public static final Type<QuestionPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(QuizMod.MOD_ID, "question"));
    public static final StreamCodec<FriendlyByteBuf, QuestionPayload> CODEC =
            StreamCodec.ofMember(QuestionPayload::write, QuestionPayload::read);

    private static QuestionPayload read(FriendlyByteBuf buf) {
        String category = buf.readUtf();
        String question = buf.readUtf();
        int size = buf.readVarInt();
        List<String> options = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            options.add(buf.readUtf());
        }
        return new QuestionPayload(category, question, options, buf.readVarInt(), buf.readVarInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(category);
        buf.writeUtf(question);
        buf.writeVarInt(options.size());
        for (String option : options) {
            buf.writeUtf(option);
        }
        buf.writeVarInt(remainingMs);
        buf.writeVarInt(totalMs);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
