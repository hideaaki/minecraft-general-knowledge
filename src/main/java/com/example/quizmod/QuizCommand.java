package com.example.quizmod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/** /jawab <A-D> : cadangan untuk pemain yang tidak memasang mod di client (jawab lewat chat). */
public final class QuizCommand {
    private QuizCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("jawab")
                        .then(Commands.argument("pilihan", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String s = StringArgumentType.getString(ctx, "pilihan").trim().toUpperCase();
                                    if (s.length() != 1 || s.charAt(0) < 'A' || s.charAt(0) > 'D') {
                                        return 0;
                                    }
                                    return QuizManager.answer(player, s.charAt(0) - 'A') ? 1 : 0;
                                }))));
    }
}
