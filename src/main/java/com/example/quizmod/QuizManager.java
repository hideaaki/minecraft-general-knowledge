package com.example.quizmod;

import com.example.quizmod.QuizConfig.Trigger;
import com.example.quizmod.network.CloseQuizPayload;
import com.example.quizmod.network.QuestionPayload;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class QuizManager {
    private static final class Pending {
        final Question question;
        final long startedMs;
        final long deadlineMs;
        final boolean gui;
        long lastSentMs;

        Pending(Question question, long startedMs, long deadlineMs, boolean gui) {
            this.question = question;
            this.startedMs = startedMs;
            this.deadlineMs = deadlineMs;
            this.gui = gui;
            this.lastSentMs = startedMs;
        }
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, Long> GRACE_UNTIL = new HashMap<>();

    private QuizManager() {}

    public static void registerEvents() {
        // 1) Hancurkan block
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer sp && !sp.isSpectator()) {
                return gate(sp, Trigger.BLOCK_BREAK);
            }
            return true;
        });

        // 2) Interaksi block (klik kanan block)
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp && !sp.isSpectator()) {
                return gate(sp, Trigger.BLOCK_USE) ? InteractionResult.PASS : InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        // 3) Interaksi item (klik kanan pakai item)
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp && !sp.isSpectator()
                    && !player.getItemInHand(hand).isEmpty()) {
                return gate(sp, Trigger.ITEM_USE) ? InteractionResult.PASS : InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        // 4) Bunuh mob: kuis muncul tepat di pukulan yang mematikan
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof Mob && source.getEntity() instanceof ServerPlayer sp && !sp.isSpectator()) {
                if (entity.getHealth() - amount > 0f) {
                    return true; // belum mati
                }
                return gate(sp, Trigger.MOB_KILL);
            }
            return true;
        });

        // Waktu habis dicek tiap tick
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (PENDING.isEmpty()) {
                return;
            }
            long now = System.currentTimeMillis();
            List<UUID> expired = new ArrayList<>();
            for (Map.Entry<UUID, Pending> e : PENDING.entrySet()) {
                if (now >= e.getValue().deadlineMs) {
                    expired.add(e.getKey());
                }
            }
            for (UUID id : expired) {
                Pending p = PENDING.remove(id);
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp != null && p != null) {
                    fail(sp, p, true);
                }
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> {
            UUID id = listener.getPlayer().getUUID();
            PENDING.remove(id);
            GRACE_UNTIL.remove(id);
        });
    }

    /** @return true = aksi boleh lanjut, false = diblokir. */
    private static boolean gate(ServerPlayer sp, Trigger trigger) {
        QuizConfig cfg = QuizMod.config();
        if (!cfg.isEnabled(trigger) || QuestionBank.size() == 0) {
            return true;
        }
        UUID id = sp.getUUID();
        long now = System.currentTimeMillis();

        Pending pending = PENDING.get(id);
        if (pending != null) {
            remind(sp, pending, now);
            return false;
        }
        if (now < GRACE_UNTIL.getOrDefault(id, 0L)) {
            return true;
        }
        if (ThreadLocalRandom.current().nextDouble() >= cfg.chance) {
            return true;
        }

        Question q = QuestionBank.next();
        boolean gui = ServerPlayNetworking.canSend(sp, QuestionPayload.TYPE);
        Pending p = new Pending(q, now, now + cfg.answerSeconds * 1000L, gui);
        PENDING.put(id, p);
        if (gui) {
            sendQuestion(sp, p, now);
        } else {
            askInChat(sp, p, reason(trigger));
        }
        return false;
    }

    private static String reason(Trigger t) {
        return switch (t) {
            case BLOCK_BREAK -> "menghancurkan block";
            case BLOCK_USE -> "berinteraksi dengan block";
            case ITEM_USE -> "memakai item";
            case MOB_KILL -> "membunuh mob";
        };
    }

    private static void sendQuestion(ServerPlayer sp, Pending p, long now) {
        p.lastSentMs = now;
        int remaining = (int) Math.max(0, p.deadlineMs - now);
        int total = (int) (p.deadlineMs - p.startedMs);
        ServerPlayNetworking.send(sp, new QuestionPayload(
                p.question.category(), p.question.question(), p.question.options(), remaining, total));
    }

    /** Pemain mencoba beraksi lagi saat kuis belum dijawab. */
    private static void remind(ServerPlayer sp, Pending p, long now) {
        if (p.gui) {
            if (now - p.lastSentMs > 1000) {
                sendQuestion(sp, p, now); // buka lagi layar kalau ditutup (waktu tetap berjalan)
            }
        } else {
            sp.sendSystemMessage(Component.literal("Jawab dulu! Ketik /jawab <A-D>").withStyle(ChatFormatting.YELLOW), true);
        }
    }

    private static void askInChat(ServerPlayer sp, Pending p, String reason) {
        Question q = p.question;
        sp.sendSystemMessage(Component.literal("===== KUIS: " + q.category() + " =====")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        sp.sendSystemMessage(Component.literal("Kamu mau " + reason + ". Jawab dalam "
                + QuizMod.config().answerSeconds + " detik!").withStyle(ChatFormatting.YELLOW));
        sp.sendSystemMessage(Component.literal(q.question()).withStyle(ChatFormatting.WHITE));
        for (int i = 0; i < q.options().size(); i++) {
            final char letter = (char) ('A' + i);
            MutableComponent line = Component.literal("  " + letter + ". " + q.options().get(i))
                    .withStyle(s -> s.withColor(ChatFormatting.AQUA)
                            .withClickEvent(new ClickEvent.RunCommand("/jawab " + letter)));
            sp.sendSystemMessage(line);
        }
    }

    /** Jawaban dari GUI (index) atau dari /jawab. @return true kalau ada kuis yang diproses. */
    public static boolean answer(ServerPlayer sp, int index) {
        UUID id = sp.getUUID();
        Pending p = PENDING.get(id);
        if (p == null) {
            return false;
        }
        PENDING.remove(id);
        if (System.currentTimeMillis() >= p.deadlineMs) {
            fail(sp, p, true);
            return true;
        }
        if (index == p.question.answer()) {
            long grace = QuizMod.config().graceSeconds * 1000L;
            GRACE_UNTIL.put(id, System.currentTimeMillis() + grace);
            sp.sendSystemMessage(Component.literal("Benar! Silakan ulangi aksimu. Aman dari kuis "
                    + QuizMod.config().graceSeconds + " detik.").withStyle(ChatFormatting.GREEN));
        } else {
            fail(sp, p, false);
        }
        return true;
    }

    private static void fail(ServerPlayer sp, Pending p, boolean timedOut) {
        char right = (char) ('A' + p.question.answer());
        sp.sendSystemMessage(Component.literal((timedOut ? "Waktu habis! " : "Salah! ")
                + "Jawaban yang benar: " + right + ". " + p.question.options().get(p.question.answer()))
                .withStyle(ChatFormatting.RED));
        loseRandomItems(sp, QuizMod.config().itemsLostOnWrong);
        if (timedOut && p.gui && ServerPlayNetworking.canSend(sp, CloseQuizPayload.TYPE)) {
            ServerPlayNetworking.send(sp, new CloseQuizPayload());
        }
    }

    /** Hapus 1 item (dari tumpukan acak) di inventory utama + hotbar, sebanyak {@code count} kali. */
    private static void loseRandomItems(ServerPlayer sp, int count) {
        Inventory inv = sp.getInventory();
        int size = Math.min(36, inv.getContainerSize());
        for (int n = 0; n < count; n++) {
            List<Integer> filled = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                if (!inv.getItem(i).isEmpty()) {
                    filled.add(i);
                }
            }
            if (filled.isEmpty()) {
                sp.sendSystemMessage(Component.literal("Untung inventory-mu kosong, tidak ada item yang hilang.")
                        .withStyle(ChatFormatting.GRAY));
                return;
            }
            int slot = filled.get(ThreadLocalRandom.current().nextInt(filled.size()));
            ItemStack removed = inv.removeItem(slot, 1);
            sp.sendSystemMessage(Component.literal("Kamu kehilangan 1x ").withStyle(ChatFormatting.RED)
                    .append(removed.getHoverName()));
        }
    }
}
