package com.example.quizmod.client;

import com.example.quizmod.network.AnswerPayload;
import com.example.quizmod.network.QuestionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Layar kuis: kategori, pertanyaan (otomatis dibungkus), 2-4 tombol jawaban, dan bar waktu. */
public class QuizScreen extends Screen {
    private static final int PANEL_BORDER = 0xFF000000;
    private static final int PANEL_BG = 0xFF1B1B2B;
    private static final int HEADER_BG = 0xFF3B3B63;
    private static final int GOLD = 0xFFFFD34D;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BAR_BG = 0xFF3A3A3A;

    private static final int BUTTON_HEIGHT = 22;
    private static final int GAP = 5;
    private static final int PAD = 12;
    private static final int HEADER_HEIGHT = 22;

    private final QuestionPayload data;
    private final long deadlineMs;
    private boolean answered = false;
    private boolean drawingBackground = false;

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int questionTop;
    private int barTop;
    private List<FormattedCharSequence> questionLines = List.of();

    public QuizScreen(QuestionPayload data) {
        super(Component.literal("Kuis"));
        this.data = data;
        this.deadlineMs = System.currentTimeMillis() + data.remainingMs();
    }

    @Override
    protected void init() {
        this.panelWidth = Math.min(this.width - 30, 340);
        this.questionLines = this.font.split(Component.literal(data.question()), panelWidth - PAD * 2);

        int lineHeight = this.font.lineHeight + 2;
        int questionHeight = questionLines.size() * lineHeight;
        int optionCount = data.options().size();

        this.panelHeight = HEADER_HEIGHT + PAD + questionHeight + PAD
                + optionCount * (BUTTON_HEIGHT + GAP) + 6 + 10 + this.font.lineHeight + PAD;
        this.panelLeft = (this.width - panelWidth) / 2;
        this.panelTop = Math.max(6, (this.height - panelHeight) / 2);
        this.questionTop = panelTop + HEADER_HEIGHT + PAD;

        int y = questionTop + questionHeight + PAD;
        for (int i = 0; i < optionCount; i++) {
            final int index = i;
            Component label = Component.literal((char) ('A' + i) + ".  " + data.options().get(i));
            this.addRenderableWidget(Button.builder(label, button -> choose(index))
                    .pos(panelLeft + PAD, y)
                    .size(panelWidth - PAD * 2, BUTTON_HEIGHT)
                    .build());
            y += BUTTON_HEIGHT + GAP;
        }
        this.barTop = y + 4;
    }

    private void choose(int index) {
        if (answered) {
            return;
        }
        answered = true;
        ClientPlayNetworking.send(new AnswerPayload(index));
        this.minecraft.gui.setScreen(null);
    }

    // Tanpa @Override supaya tetap aman kalau nama method berubah antar versi: game tidak boleh pause saat kuis.
    public boolean isPauseScreen() {
        return false;
    }

    // Latar gelap sederhana tanpa blur. Blur bawaan hanya boleh dipanggil sekali per frame dan
    // bikin crash ("Can only blur once per frame"), jadi pemanggilan dari luar diabaikan.
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (drawingBackground) {
            graphics.fill(0, 0, this.width, this.height, 0xA0000000);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        drawingBackground = true;
        this.extractBackground(graphics, mouseX, mouseY, delta);
        drawingBackground = false;

        // Panel
        graphics.fill(panelLeft - 2, panelTop - 2, panelLeft + panelWidth + 2, panelTop + panelHeight + 2, PANEL_BORDER);
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight, PANEL_BG);
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + HEADER_HEIGHT, HEADER_BG);
        graphics.centeredText(this.font, "KUIS: " + data.category(), this.width / 2, panelTop + 7, GOLD);

        // Pertanyaan
        int y = questionTop;
        for (FormattedCharSequence line : questionLines) {
            graphics.text(this.font, line, panelLeft + PAD, y, WHITE, true);
            y += this.font.lineHeight + 2;
        }

        // Bar waktu
        long remaining = Math.max(0L, deadlineMs - System.currentTimeMillis());
        float fraction = data.totalMs() <= 0 ? 0f : Math.min(1f, remaining / (float) data.totalMs());
        int barLeft = panelLeft + PAD;
        int barRight = panelLeft + panelWidth - PAD;
        int fillRight = barLeft + (int) ((barRight - barLeft) * fraction);
        int color = fraction > 0.5f ? 0xFF55FF55 : (fraction > 0.25f ? 0xFFFFD34D : 0xFFFF5555);
        graphics.fill(barLeft, barTop, barRight, barTop + 8, BAR_BG);
        graphics.fill(barLeft, barTop, fillRight, barTop + 8, color);
        int seconds = (int) Math.ceil(remaining / 1000.0);
        graphics.centeredText(this.font, "Sisa waktu: " + seconds + " detik", this.width / 2, barTop + 12, WHITE);

        // Tombol
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }
}
