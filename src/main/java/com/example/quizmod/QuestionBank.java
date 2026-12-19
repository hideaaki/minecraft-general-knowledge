package com.example.quizmod;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Bank soal. Saat pertama jalan, soal bawaan disalin ke config/quizmod_questions.json.
 * Edit file itu untuk menambah / mengubah soal.
 */
public final class QuestionBank {
    private static final String RESOURCE = "/quizmod_questions.json";
    private static final List<Question> ALL = new ArrayList<>();
    private static final Deque<Question> BAG = new ArrayDeque<>();

    private QuestionBank() {}

    public static void load() {
        ALL.clear();
        BAG.clear();
        Path file = FabricLoader.getInstance().getConfigDir().resolve("quizmod_questions.json");
        try {
            if (!Files.exists(file)) {
                try (InputStream in = QuestionBank.class.getResourceAsStream(RESOURCE)) {
                    if (in != null) {
                        Files.write(file, in.readAllBytes());
                    }
                }
            }
            readFrom(file);
        } catch (IOException | JsonParseException e) {
            QuizMod.LOGGER.warn("Gagal membaca soal dari config, pakai soal bawaan", e);
            ALL.clear();
        }
        if (ALL.isEmpty()) {
            try (InputStream in = QuestionBank.class.getResourceAsStream(RESOURCE)) {
                if (in == null) {
                    throw new IllegalStateException("quizmod_questions.json tidak ditemukan di dalam mod");
                }
                add(new Gson().fromJson(new java.io.InputStreamReader(in, StandardCharsets.UTF_8), Question[].class));
            } catch (IOException e) {
                throw new IllegalStateException("Gagal membaca soal bawaan", e);
            }
        }
    }

    private static void readFrom(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            add(new Gson().fromJson(reader, Question[].class));
        }
    }

    private static void add(Question[] questions) {
        if (questions == null) {
            return;
        }
        for (Question q : questions) {
            boolean valid = q != null && q.question() != null && !q.question().isBlank()
                    && q.options() != null && q.options().size() >= 2 && q.options().size() <= 4
                    && q.answer() >= 0 && q.answer() < q.options().size();
            if (valid) {
                ALL.add(q);
            } else {
                QuizMod.LOGGER.warn("Soal dilewati (format salah): {}", q);
            }
        }
    }

    public static int size() {
        return ALL.size();
    }

    /** Ambil soal dari kantong acak (tidak berulang sampai semua keluar); urutan pilihan juga diacak. */
    public static Question next() {
        if (BAG.isEmpty()) {
            List<Question> copy = new ArrayList<>(ALL);
            Collections.shuffle(copy);
            BAG.addAll(copy);
        }
        Question q = BAG.poll();
        String correct = q.options().get(q.answer());
        List<String> opts = new ArrayList<>(q.options());
        Collections.shuffle(opts);
        return new Question(q.category() == null ? "Umum" : q.category(), q.question(), opts, opts.indexOf(correct));
    }
}
