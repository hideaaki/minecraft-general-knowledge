package com.example.quizmod;

import java.util.List;

/** answer = index (mulai dari 0) pilihan yang benar di {@code options}. */
public record Question(String category, String question, List<String> options, int answer) {}
