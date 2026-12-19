package com.example.quizmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Pengaturan mod. File: config/quizmod.json (dibuat otomatis saat pertama jalan). */
public class QuizConfig {
    /** Peluang sebuah aksi memunculkan kuis (0.0 sampai 1.0). 1.0 = setiap aksi. */
    public double chance = 0.25;
    /** Waktu menjawab (detik). Kalau habis, dianggap salah. */
    public int answerSeconds = 20;
    /** Setelah menjawab benar, bebas kuis selama ini (detik). */
    public int graceSeconds = 30;
    /** Jumlah item (1 item per kali) yang hilang dari inventory kalau salah / waktu habis. */
    public int itemsLostOnWrong = 1;

    public boolean triggerBlockBreak = true;
    public boolean triggerBlockUse = true;
    public boolean triggerItemUse = true;
    public boolean triggerMobKill = true;

    public enum Trigger { BLOCK_BREAK, BLOCK_USE, ITEM_USE, MOB_KILL }

    public boolean isEnabled(Trigger t) {
        return switch (t) {
            case BLOCK_BREAK -> triggerBlockBreak;
            case BLOCK_USE -> triggerBlockUse;
            case ITEM_USE -> triggerItemUse;
            case MOB_KILL -> triggerMobKill;
        };
    }

    private void sanitize() {
        chance = Math.max(0.0, Math.min(1.0, chance));
        answerSeconds = Math.max(5, Math.min(300, answerSeconds));
        graceSeconds = Math.max(0, Math.min(3600, graceSeconds));
        itemsLostOnWrong = Math.max(0, Math.min(36, itemsLostOnWrong));
    }

    public static QuizConfig load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path file = FabricLoader.getInstance().getConfigDir().resolve("quizmod.json");
        QuizConfig cfg = new QuizConfig();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                QuizConfig loaded = gson.fromJson(reader, QuizConfig.class);
                if (loaded != null) {
                    cfg = loaded;
                }
            } catch (IOException | JsonParseException e) {
                QuizMod.LOGGER.warn("quizmod.json tidak bisa dibaca, pakai pengaturan default", e);
            }
        }
        cfg.sanitize();
        try {
            Files.writeString(file, gson.toJson(cfg)); // tulis ulang supaya field baru muncul
        } catch (IOException e) {
            QuizMod.LOGGER.warn("Gagal menyimpan quizmod.json", e);
        }
        return cfg;
    }
}
