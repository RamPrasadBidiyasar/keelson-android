package com.keelson.app.ui.screen;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.data.Bank;
import com.keelson.app.data.BankStore;
import com.keelson.app.data.Format;
import com.keelson.app.data.Paper;
import com.keelson.app.data.Question;
import com.keelson.app.data.Subjects;
import com.keelson.app.exam.MockInsights;
import com.keelson.app.exam.MockSession;
import com.keelson.app.exam.Scoring;
import com.keelson.app.exam.Stats;
import com.keelson.app.store.Progress;
import com.keelson.app.ui.Anim;
import com.keelson.app.ui.BaseActivity;
import com.keelson.app.ui.Guide;
import com.keelson.app.ui.Nav;
import com.keelson.app.ui.QuestionView;
import com.keelson.app.ui.UI;
import com.keelson.app.ui.widget.BarView;
import com.keelson.app.ui.widget.LineChartView;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A submitted test's result: marks against the qualifying and cut-off lines, trend, lessons, marks by subject or topic,
 * accuracy by type of question, and all solutions.
 */
public class MockAnalysisActivity extends BaseActivity {

    /** Least share of the total marks needed to qualify (general category). */
    static final double QUALIFYING_PERCENT = 40;
    /** Least share for SC and ST candidates, from the 2024 advertisements. */
    private static final double QUALIFYING_PERCENT_SC_ST = 36;
    /** General cut-offs of 2024 out of 200: 139.94 for Programmer and 150.33 for ACP, as percentages. */
    private static final double PROGRAMMER_CUTOFF = 69.97, ACP_CUTOFF = 75.17;
    /** The same cut-offs in marks, for the total of both papers of a mock. */
    private static final double PROGRAMMER_CUTOFF_MARKS = 139.94, ACP_CUTOFF_MARKS = 150.33;
    /** An answer given faster than this was hardly read; the exam allows 72 seconds a question. */
    private static final int HURRIED_SECONDS = 15;
    /** A part is called slow from this many times the average time. */
    private static final double SLOW_FACTOR = 1.5;
    private static final int SHOW_WRONG = 0, SHOW_LEFT_OUT = 1, SHOW_ALL = 2;

    private LinearLayout body;
    private Paper paper;
    private MockSession session;
    /** The questions as they were when the test was taken, see {@link Bank#asTaken}. */
    private List<Question> questions;
    private MockInsights insights;
    private LinearLayout solutions;
    private int solutionFilter;

    @Override
    protected void onCreate(final Bundle state) {
        super.onCreate(state);
        String paperId = getIntent().getStringExtra(MocksActivity.EXTRA_PAPER);
        paper = BankStore.get(this).paper(paperId);
        session = progress().mocks.get(paperId);
        body = UI.col(this);
        UI.pad(body, 18, 16, 18, 24);
        setScreen(body, -1, true);
        if (paper == null || session == null || !session.submitted) {
            finish();
            return;
        }
        questions = BankStore.get(this).asTaken(paperId, session.questionIds);
        insights = new MockInsights(questions, session);
        render();
    }

    private void render() {
        LinearLayout head = UI.row(this);
        head.addView(UI.backLink(this, ""));
        LinearLayout titles = UI.col(this);
        titles.addView(UI.text(this, paper.title, 19, UI.INK, UI.BOLD));
        LocalDate day = Instant.ofEpochMilli(session.submittedAt).atZone(progress().zone).toLocalDate();
        String allowed = session.minutes + (paper.isWhole() ? " + " + paper.extraMinutes : "");
        titles.addView(UI.text(this, UI.weekdayDate(day) + " · " + session.elapsed(session.submittedAt) / 60_000 + " of " + allowed + " min",
                12, UI.MUTED, UI.REG));
        LinearLayout.LayoutParams titlesParams = UI.lpW(1);
        titlesParams.leftMargin = UI.dp(this, 4);
        head.addView(titles, titlesParams);
        UI.add(body, head, 0);

        View partTable = partTable();
        View[] cards = {scoreCard(), linesCard(), trendCard(), lessonsCard(), partTable, formatCard()};
        for (View card : cards) {
            UI.add(body, card, 14);
        }
        Anim.stagger(80, cards);
        Guide.show(this, "analysis", Guide.step(partTable, "Where the marks went",
                "Tap a row to practise that part. The wrong answers of this test are already in revision."));
        addActions();
    }

    private LinearLayout card() {
        LinearLayout card = UI.card(this, 18);
        UI.pad(card, 16, 14, 16, 14);
        return card;
    }

    private View scoreCard() {
        Scoring.Result result = insights.result;
        LinearLayout card = UI.col(this);
        card.setBackground(UI.rr(this, UI.NAVY, 18));
        UI.pad(card, 16, 14, 16, 14);
        card.addView(UI.text(this, "Marks", 13, UI.NAVY_SOFT, UI.REG));
        SpannableStringBuilder marks = new SpannableStringBuilder(Scoring.marksText(result.marks()));
        int end = marks.length();
        marks.append(" / ").append(String.valueOf(result.questions())).append(" · ").append(String.valueOf(Math.round(result.percent()))).append("%");
        marks.setSpan(new AbsoluteSizeSpan(18, true), end, marks.length(), 0);
        marks.setSpan(new ForegroundColorSpan(UI.NAVY_SOFT), end, marks.length(), 0);
        TextView score = UI.text(this, marks, 44, UI.ON_NAVY, UI.BOLD);
        score.setIncludeFontPadding(false);
        card.addView(score);
        LinearLayout counts = UI.row(this);
        counts.addView(count(String.valueOf(result.right), "Right"), UI.lpW(1));
        counts.addView(count(String.valueOf(result.wrong), "Wrong"), UI.lpW(1));
        counts.addView(count(String.valueOf(result.notAttempted), "Circle E"), UI.lpW(1));
        counts.addView(count(String.valueOf(result.blank), "Blank"), UI.lpW(1));
        counts.addView(count(Stats.accuracy(result.right, result.right + result.wrong), "Accuracy"), UI.lpW(1));
        UI.add(card, counts, 10);
        return card;
    }

    private View count(String value, String label) {
        LinearLayout column = UI.col(this);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.addView(UI.text(this, value, 20, UI.ON_NAVY, UI.BOLD));
        column.addView(UI.text(this, label, 12, UI.NAVY_SOFT, UI.REG));
        return column;
    }

    /**
     * The result against the lines that matter: qualifying marks and the cut-offs of 2024. These apply to the total of
     * both papers, so a mock paper is shown with its partner once both are taken; any other test alone.
     */
    private View linesCard() {
        LinearLayout card = card();
        card.addView(UI.text(this, "Against the exam", 15, UI.INK, UI.BOLD));
        if (paper.isMock()) {
            addMockTotal(card, Subjects.PROGRAMMER, "Programmer", PROGRAMMER_CUTOFF_MARKS);
            addMockTotal(card, Subjects.ACP, "ACP", ACP_CUTOFF_MARKS);
        } else {
            double percent = insights.result.percent();
            UI.add(card, examLine("Qualifying marks", QUALIFYING_PERCENT, percent), 8);
            if (!Subjects.ACP.equals(progress().exam)) {
                UI.add(card, examLine("Programmer 2024 cut-off (general)", PROGRAMMER_CUTOFF, percent), 6);
            }
            if (!Subjects.PROGRAMMER.equals(progress().exam)) {
                UI.add(card, examLine("ACP 2024 cut-off (general)", ACP_CUTOFF, percent), 6);
            }
        }
        if (insights.result.isDisqualified()) {
            UI.add(card, UI.lines(UI.text(this, "More than 10% of the questions had no circle. In the exam this means disqualification.", 13, UI.WRONG_INK, UI.SEMI), 1.35f), 8);
        }
        return card;
    }

    /**
     * Adds the total of both papers of this mock for one exam, or a hint to take the other paper first. Nothing is added
     * for an exam the learner does not prepare or the paper does not belong to.
     */
    private void addMockTotal(final LinearLayout card, final String exam, final String name, final double cutoffMarks) {
        Paper partner = BankStore.get(this).mockPartner(paper, exam);
        if (partner == null || !(Subjects.BOTH.equals(progress().exam) || exam.equals(progress().exam))) {
            return;
        }
        MockSession partnerSession = progress().mocks.get(partner.id);
        if (partnerSession == null || !partnerSession.submitted) {
            UI.add(card, UI.lines(UI.text(this, "Take " + partner.title + " to see your " + name + " total against the cut-off.",
                    13, UI.INK2, UI.REG), 1.35f), 8);
            return;
        }
        Scoring.Result other = Scoring.score(BankStore.get(this).asTaken(partner.id, partnerSession.questionIds), partnerSession.answers);
        double total = insights.result.marks() + other.marks();
        int outOf = insights.result.questions() + other.questions();
        UI.add(card, UI.text(this, name + ", both papers: " + Scoring.marksText(total) + " / " + outOf, 14, UI.INK, UI.SEMI), 10);
        UI.add(card, marksLine("Qualifying marks (general)", QUALIFYING_PERCENT * outOf / 100, total), 6);
        UI.add(card, marksLine("Qualifying marks (SC/ST)", QUALIFYING_PERCENT_SC_ST * outOf / 100, total), 6);
        UI.add(card, marksLine(name + " 2024 cut-off (general)", cutoffMarks, total), 6);
    }

    /** A line of the exam in marks, such as "139.94 · 11.61 to go", for a total of both papers. */
    private View marksLine(final String label, final double line, final double marks) {
        boolean isReached = marks >= line - 0.005;
        LinearLayout row = UI.row(this);
        row.addView(UI.text(this, label, 13, UI.INK2, UI.REG), UI.lpW(1));
        String text = Scoring.marksText(line) + " · " + (isReached ? "reached" : Scoring.marksText(line - marks) + " to go");
        row.addView(UI.text(this, text, 13, isReached ? UI.CORRECT_INK : UI.WRONG_INK, UI.BOLD));
        return row;
    }

    private View examLine(final String label, final double line, final double percent) {
        boolean isReached = percent >= line;
        LinearLayout row = UI.row(this);
        row.addView(UI.text(this, label, 13, UI.INK2, UI.REG), UI.lpW(1));
        String text = String.format(Locale.US, "%.0f%% · %s", line, isReached ? "reached" : String.format(Locale.US, "%.0f to go", Math.ceil(line - percent)));
        row.addView(UI.text(this, text, 13, isReached ? UI.CORRECT_INK : UI.WRONG_INK, UI.BOLD));
        return row;
    }

    private View trendCard() {
        LinearLayout card = card();
        Bank bank = BankStore.get(this);
        List<MockSession> submitted = progress().submittedMocks();
        List<Double> percents = new ArrayList<>();
        for (MockSession test : submitted) {
            if (bank.paper(test.paper) != null) {
                percents.add(Scoring.score(bank.asTaken(test.paper, test.questionIds), test.answers).percent());
            }
        }
        float[] values = new float[percents.size()];
        String[] labels = new String[percents.size()], valueLabels = new String[percents.size()];
        for (int index = 0; index < values.length; index++) {
            values[index] = percents.get(index).floatValue();
            labels[index] = "Test " + (index + 1);
            valueLabels[index] = Math.round(values[index]) + "%";
        }
        card.addView(UI.text(this, "Test by test", 15, UI.INK, UI.BOLD));
        LineChartView chart = new LineChartView(this);
        chart.setData(values, labels, valueLabels);
        LinearLayout.LayoutParams chartParams = new LinearLayout.LayoutParams(-1, UI.dp(this, 96));
        chartParams.topMargin = UI.dp(this, 6);
        card.addView(chart, chartParams);
        if (values.length == 1) {
            card.addView(UI.text(this, "A line appears here after your next test.", 12, UI.MUTED, UI.REG));
        }
        return card;
    }

    private View lessonsCard() {
        LinearLayout card = card();
        card.addView(UI.text(this, "What to learn from this test", 15, UI.INK, UI.BOLD));
        addAnswerLesson(card);
        addTimeLesson(card);
        List<String> weakest = insights.weakestParts(2);
        if (!weakest.isEmpty()) {
            String names = partName(weakest.get(0)) + (weakest.size() > 1 ? " and " + partName(weakest.get(1)) : "");
            UI.add(card, lesson(names + ".", " You lost the largest share of marks here. Start your practice with this."), 10);
        }
        return card;
    }

    private void addAnswerLesson(final LinearLayout card) {
        Scoring.Result result = insights.result;
        int[] hurried = insights.hurriedAnswers(HURRIED_SECONDS);
        if (result.blank > 0) {
            UI.add(card, lesson(result.blank + " left without a circle.", " Each one cost a third of a mark. Fill E when you do not answer."), 10);
        } else if (hurried[1] > 0) {
            UI.add(card, lesson(hurried[1] + " wrong in a hurry.", " You gave " + hurried[0] + " answers in under " + HURRIED_SECONDS
                    + " seconds. Read the whole question first."), 10);
        } else if (result.wrong > 0) {
            UI.add(card, lesson("Wrong answers cost " + Scoring.marksText(result.wrong / 3d) + " marks.",
                    " Guess only when you can rule out at least one option."), 10);
        }
    }

    private void addTimeLesson(final LinearLayout card) {
        String slowest = insights.slowestPart();
        if (slowest == null) {
            return;
        }
        int seconds = insights.secondsByPart().get(slowest), total = 0;
        for (int spent : session.secs) {
            total += spent;
        }
        double perQuestion = seconds / (double) insights.parts.get(slowest).questions();
        double average = total / (double) questions.size();
        if (average < HURRIED_SECONDS) {
            return;
        }
        String text = String.format(Locale.US, " %.0f seconds a question, against %.0f on average.", perQuestion, average);
        if (perQuestion >= SLOW_FACTOR * average) {
            text += " Leave a long question and come back to it.";
        }
        UI.add(card, lesson("Most time: " + partName(slowest) + ".", text), 10);
    }

    private View lesson(final String bold, final String rest) {
        SpannableStringBuilder text = new SpannableStringBuilder(bold);
        text.setSpan(UI.boldSpan(), 0, text.length(), 0);
        text.append(rest);
        return UI.lines(UI.text(this, text, 14, UI.INK, UI.REG), 1.35f);
    }

    private String partName(final String part) {
        return insights.partsAreTopics() ? part : Subjects.name(part);
    }

    private View partTable() {
        LinearLayout card = UI.card(this, 18);
        UI.pad(card, 10, 12, 10, 8);
        TextView title = UI.text(this, insights.partsAreTopics() ? "By topic" : "By subject", 15, UI.INK, UI.BOLD);
        UI.pad(title, 6, 0, 6, 6);
        card.addView(title);
        card.addView(tableRow("", "Right", "Marks", "Min", UI.MUTED, UI.BOLD));
        Map<String, Integer> seconds = insights.secondsByPart();
        List<String> weakest = insights.weakestParts(2);
        for (Map.Entry<String, Scoring.Tally> entry : insights.parts.entrySet()) {
            final String part = entry.getKey();
            Scoring.Tally tally = entry.getValue();
            card.addView(UI.divider(this, UI.LINE_SOFT));
            View row = tableRow(partName(part), tally.right + "/" + tally.questions(), Scoring.marksText(tally.marks()),
                    String.valueOf(Math.round(seconds.get(part) / 60f)), weakest.contains(part) ? UI.WRONG_INK : UI.INK, UI.REG);
            row.setBackground(UI.press(this, UI.rr(this, 0, 8), 8));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(final View view) {
                    if (insights.partsAreTopics()) {
                        Nav.practice(MockAnalysisActivity.this, questions.get(0).subjectCode, part, null, null, null);
                    } else {
                        Nav.subject(MockAnalysisActivity.this, part);
                    }
                }
            });
            card.addView(row);
        }
        return card;
    }

    private View tableRow(final String name, final String right, final String marks, final String minutes, final int nameColour, final Typeface typeface) {
        LinearLayout row = UI.row(this);
        UI.pad(row, 6, 8, 6, 8);
        row.addView(UI.lines(UI.text(this, name, 13, nameColour, UI.SEMI), 1.3f), UI.lpW(1));
        row.addView(cell(right, typeface), new LinearLayout.LayoutParams(UI.sp(this, 52), -2));
        row.addView(cell(marks, typeface), new LinearLayout.LayoutParams(UI.sp(this, 56), -2));
        row.addView(cell(minutes, typeface), new LinearLayout.LayoutParams(UI.sp(this, 40), -2));
        return row;
    }

    private View cell(final String text, final Typeface typeface) {
        TextView cell = UI.text(this, text, 13, UI.INK, typeface);
        cell.setGravity(Gravity.END);
        cell.setSingleLine(true);
        return cell;
    }

    private View formatCard() {
        LinearLayout card = card();
        card.addView(UI.text(this, "Accuracy by type of question", 15, UI.INK, UI.BOLD));
        Map<Format, int[]> formats = insights.byFormat();
        for (Map.Entry<Format, int[]> entry : formats.entrySet()) {
            float accuracy = entry.getValue()[0] / (float) entry.getValue()[1];
            LinearLayout row = UI.row(this);
            row.addView(UI.lines(UI.text(this, entry.getKey().label, 13, UI.INK, UI.SEMI), 1.3f), new LinearLayout.LayoutParams(UI.sp(this, 104), -2));
            BarView bar = new BarView(this, UI.LINE_SOFT, UI.INDIGO);
            bar.set(accuracy, UI.INDIGO);
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(0, UI.dp(this, 8), 1);
            barParams.leftMargin = barParams.rightMargin = UI.dp(this, 10);
            row.addView(bar, barParams);
            row.addView(cell(entry.getValue()[0] + "/" + entry.getValue()[1], UI.BOLD), new LinearLayout.LayoutParams(UI.sp(this, 48), -2));
            UI.add(card, row, 9);
        }
        if (formats.isEmpty()) {
            UI.add(card, UI.text(this, "No question was answered.", 13, UI.MUTED, UI.REG), 9);
        }
        return card;
    }

    private void addActions() {
        final List<String> wrongIds = new ArrayList<>();
        for (int index = 0; index < questions.size(); index++) {
            if (Scoring.outcome(questions.get(index), session.answers[index]) == Scoring.Outcome.WRONG) {
                wrongIds.add(questions.get(index).id);
            }
        }
        solutionFilter = wrongIds.isEmpty() ? SHOW_ALL : SHOW_WRONG;
        if (!wrongIds.isEmpty()) {
            TextView redo = UI.button(this, wrongIds.size() + " wrong: solve again", UI.INDIGO, UI.CARD);
            redo.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(final View view) {
                    Nav.practice(MockAnalysisActivity.this, null, null, null, wrongIds.toArray(new String[0]), "Mistakes of this test");
                }
            });
            UI.add(body, redo, 14);
        }
        final TextView toggle = UI.outlineButton(this, "Show solutions", UI.INK);
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                boolean isShown = solutions.getVisibility() == View.VISIBLE;
                if (!isShown) {
                    showSolutions();
                }
                solutions.setVisibility(isShown ? View.GONE : View.VISIBLE);
                toggle.setText(isShown ? "Show solutions" : "Hide solutions");
            }
        });
        UI.add(body, toggle, 10);
        solutions = UI.col(this);
        solutions.setVisibility(View.GONE);
        UI.add(body, solutions, 14);
    }

    private void showSolutions() {
        solutions.removeAllViews();
        LinearLayout filters = UI.row(this);
        String[] names = {"Wrong", "Left out", "All"};
        for (int filter = 0; filter < names.length; filter++) {
            final int chosen = filter;
            TextView chip = UI.chip(this, names[filter], filter == solutionFilter);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(final View view) {
                    solutionFilter = chosen;
                    showSolutions();
                }
            });
            UI.add(filters, chip, 8);
        }
        UI.add(solutions, filters, 0);
        for (int index = 0; index < questions.size(); index++) {
            Scoring.Outcome outcome = Scoring.outcome(questions.get(index), session.answers[index]);
            boolean isLeftOut = outcome == Scoring.Outcome.BLANK || outcome == Scoring.Outcome.NOT_ATTEMPTED;
            if (solutionFilter == SHOW_ALL || (solutionFilter == SHOW_LEFT_OUT ? isLeftOut : outcome == Scoring.Outcome.WRONG)) {
                UI.add(solutions, solution(questions.get(index), session.answers[index], outcome), 10);
            }
        }
        if (solutions.getChildCount() == 1) {
            UI.add(solutions, UI.text(this, "No questions in this group.", 14, UI.MUTED, UI.REG), 14);
        }
    }

    private View solution(final Question question, final int answer, final Scoring.Outcome outcome) {
        LinearLayout card = card();
        String yours = outcome == Scoring.Outcome.BLANK ? "Blank" : outcome == Scoring.Outcome.NOT_ATTEMPTED ? "Circle E"
                : (outcome == Scoring.Outcome.RIGHT ? "Right: " : "Wrong: ") + Question.letter(answer);
        boolean isRight = outcome == Scoring.Outcome.RIGHT;
        LinearLayout top = UI.row(this);
        top.addView(UI.text(this, "Question " + question.number, 12, UI.MUTED, UI.BOLD), UI.lpW(1));
        top.addView(UI.tag(this, yours, isRight ? UI.CORRECT_BG : UI.WRONG_BG, isRight ? UI.CORRECT_INK : UI.WRONG_INK));
        card.addView(top);
        QuestionView.addText(card, question, 15);
        for (int option : question.rightOptions) {
            LinearLayout row = UI.row(this);
            row.setGravity(Gravity.TOP);
            row.addView(UI.lines(UI.text(this, Question.letter(option) + ".", 15, UI.CORRECT_INK, UI.BOLD), 1.3f));
            LinearLayout.LayoutParams optionParams = UI.lpW(1);
            optionParams.leftMargin = UI.dp(this, 6);
            row.addView(QuestionView.option(this, question, option), optionParams);
            UI.add(card, row, 8);
        }
        QuestionView.addExplanation(card, question);
        return card;
    }
}
