package com.example.quizmod.client;

import com.example.quizmod.network.CloseQuizPayload;
import com.example.quizmod.network.QuestionPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public class QuizModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(QuestionPayload.TYPE,
                (payload, context) -> context.client().gui.setScreen(new QuizScreen(payload)));

        ClientPlayNetworking.registerGlobalReceiver(CloseQuizPayload.TYPE, (payload, context) -> {
            Minecraft client = context.client();
            if (client.gui.screen() instanceof QuizScreen) {
                client.gui.setScreen(null);
            }
        });
    }
}
