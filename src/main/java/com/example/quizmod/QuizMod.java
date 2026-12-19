package com.example.quizmod;

import com.example.quizmod.network.AnswerPayload;
import com.example.quizmod.network.CloseQuizPayload;
import com.example.quizmod.network.QuestionPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class QuizMod implements ModInitializer {
    public static final String MOD_ID = "quizmod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static QuizConfig config = new QuizConfig();

    public static QuizConfig config() {
        return config;
    }

    @Override
    public void onInitialize() {
        config = QuizConfig.load();
        QuestionBank.load();

        // Paket jaringan (server -> client: tampilkan/tutup kuis, client -> server: jawaban)
        PayloadTypeRegistry.clientboundPlay().register(QuestionPayload.TYPE, QuestionPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CloseQuizPayload.TYPE, CloseQuizPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AnswerPayload.TYPE, AnswerPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AnswerPayload.TYPE,
                (payload, context) -> QuizManager.answer(context.player(), payload.index()));

        QuizManager.registerEvents();
        QuizCommand.register();
        LOGGER.info("Quiz Mod aktif dengan {} soal", QuestionBank.size());
    }
}
