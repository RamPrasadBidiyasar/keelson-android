package com.keelson.app.ui;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import com.keelson.app.data.Question;

/**
 * The parts of a question that several screens show: where it comes from, its text, an option and the explanation.
 */
public final class QuestionView {

    /** Questions longer than this are shown in a lighter weight, which is easier to read. */
    private static final int LONG_TEXT = 160;

    private QuestionView() {
    }

    /**
     * Returns where a question comes from.
     *
     * @param question Question to describe
     * @return Text such as "ACP 2024, Paper I, Q41", "Mock 3, Paper I, Q17", or "Practice question"
     */
    public static String sourceLabel(final Question question) {
        return question.isPast() || question.isMock() ? question.back : "Practice question";
    }

    /**
     * Adds the question text with its code and tables.
     *
     * @param into     Column to add to
     * @param question Question to show
     * @param size     Text size in sp
     */
    public static void addText(final LinearLayout into, final Question question, final float size) {
        boolean isShort = question.text.length() <= LONG_TEXT && !question.text.contains("\n");
        RichText.add(into, question.text, isShort ? size : size - 1, isShort ? UI.BOLD : UI.SEMI);
    }

    /**
     * Makes the text of an option, without letter and frame.
     *
     * @param context  Context of the screen
     * @param question Question the option belongs to
     * @param option   Option index
     * @return The view
     */
    public static View option(final Context context, final Question question, final int option) {
        return UI.lines(UI.text(context, RichText.inline(question.options.get(option)), 15, UI.INK, UI.REG), 1.3f);
    }

    /**
     * Adds the explanation and, for a doubtful question, the note about its official key.
     *
     * @param into     Column to add to
     * @param question Question to explain
     */
    public static void addExplanation(final LinearLayout into, final Question question) {
        Context context = into.getContext();
        UI.add(into, UI.lines(UI.text(context, RichText.inline(question.explanation), 14, UI.BODY, UI.REG), 1.35f), 6);
        if (!question.note.isEmpty()) {
            View note = UI.lines(UI.text(context, "Note: " + question.note, 13, UI.SAFFRON_INK, UI.REG), 1.35f);
            note.setBackground(UI.rr(context, UI.SAFFRON_BG, 8));
            UI.pad(note, 10, 6, 10, 6);
            UI.add(into, note, 8);
        }
    }
}
