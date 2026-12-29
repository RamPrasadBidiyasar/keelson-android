package com.keelson.app.ui.screen;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.keelson.app.data.Bank;
import com.keelson.app.data.BankStore;
import com.keelson.app.data.Paper;
import com.keelson.app.data.Subjects;
import com.keelson.app.exam.MockPlan;
import com.keelson.app.exam.MockSession;
import com.keelson.app.exam.Scoring;
import com.keelson.app.store.Progress;
import com.keelson.app.ui.BaseActivity;
import com.keelson.app.ui.Guide;
import com.keelson.app.ui.Nav;
import com.keelson.app.ui.TabBar;
import com.keelson.app.ui.UI;
import com.keelson.app.ui.widget.FlowRow;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Tests tab: the next test with its day and the choice of app or OMR mode, then the mocks, the full past papers or
 * the tests by subject, and the marking rules.
 */
public class MocksActivity extends BaseActivity {

    /** Extra of the live and result screens: id of the test. */
    static final String EXTRA_PAPER = "paper";
    private static final String NOTE_OMR = "Like the real exam: read on the screen, fill the circles on the app's OMR sheet.";
    private static final String NOTE_APP = "Tap an option to answer. Easier for daily use; take some tests in OMR mode before the exam.";
    private static final String MOCKS_NOTE = "Take the papers of a mock on the same day. The dates move when you miss a mock or take one early. "
            + "Mocks 6 to 15 get fresh current affairs before the exam.";
    private static final int KIND_MOCK = 0, KIND_FULL = 1, KIND_SUBJECT = 2;
    private static final String[] KIND_LABELS = {"Mocks", "Full past papers", "By subject"};
    private static final String[] KIND_NOTES = {MOCKS_NOTE, "Real RPSC papers taken whole, with the time and marking of 2024.",
            "The part of a real paper on one subject."};

    private LinearLayout body;
    private MockPlan mockPlan;
    private String selectedId;
    private int shownKind = KIND_MOCK;
    private boolean isRulesOpen;

    @Override
    protected void onCreate(final Bundle state) {
        super.onCreate(state);
        body = UI.col(this);
        UI.pad(body, 20, 14, 20, 16);
        setScreen(body, TabBar.MOCKS, true);
        if (state == null) {
            selectedId = getIntent().getStringExtra(EXTRA_PAPER);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Bank bank = BankStore.get(this);
        mockPlan = new MockPlan(bank, progress(), LocalDate.now(progress().zone));
        List<Paper> papers = bank.papers(progress().exam);
        if (selectedId == null || isSubmitted(progress().mocks.get(selectedId)) || !papers.contains(bank.paper(selectedId))) {
            selectedId = suggestedId(papers);
        }
        render();
    }

    /** The test to offer: one begun and not finished, else the next mock, else any test not taken; null when all are. */
    private String suggestedId(final List<Paper> papers) {
        String ofNextMock = null;
        String other = null;
        for (Paper paper : papers) {
            MockSession session = progress().mocks.get(paper.id);
            if (isSubmitted(session)) {
                continue;
            }
            if (isStarted(session)) {
                return paper.id;
            }
            if (paper.isMock() && paper.mockNumber() == mockPlan.nextNumber()) {
                ofNextMock = ofNextMock == null ? paper.id : ofNextMock;
            } else if (other == null) {
                other = paper.id;
            }
        }
        return ofNextMock != null ? ofNextMock : other;
    }

    private void render() {
        body.removeAllViews();
        Bank bank = BankStore.get(this);
        List<Paper> papers = bank.papers(progress().exam);
        int submitted = 0;
        for (Paper paper : papers) {
            submitted += isSubmitted(progress().mocks.get(paper.id)) ? 1 : 0;
        }
        UI.add(body, UI.titleRow(this, "Tests", submitted + " of " + papers.size() + " taken"), 0);
        View card = selectedId == null ? allDoneCard() : startCard(bank.paper(selectedId));
        UI.add(body, card, 14);
        UI.add(body, kindChips(), 20);
        UI.add(body, UI.lines(UI.text(this, KIND_NOTES[shownKind], 13, UI.MUTED, UI.REG), 1.35f), 10);
        UI.add(body, shownKind == KIND_MOCK ? mockList() : paperList(kind(papers, shownKind)), 10);
        UI.add(body, rules(), 20);
        Guide.show(this, "mocks", Guide.step(card, "Take a test",
                "Exam speed: 72 seconds a question, and one third of a mark off for a wrong answer. Mocks have new questions, the other tests real RPSC ones. You can stop and continue later."));
    }

    private View kindChips() {
        FlowRow chips = new FlowRow(this, UI.dp(this, 8), UI.dp(this, 8));
        for (int kind = KIND_MOCK; kind <= KIND_SUBJECT; kind++) {
            final int chosen = kind;
            TextView chip = UI.chip(this, KIND_LABELS[kind], kind == shownKind);
            chip.setSelected(kind == shownKind);
            chip.setMinHeight(UI.dp(this, 40));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(final View view) {
                    shownKind = chosen;
                    render();
                }
            });
            chips.addView(chip);
        }
        return chips;
    }

    private static List<Paper> kind(final List<Paper> papers, final int kind) {
        List<Paper> chosen = new ArrayList<>();
        for (Paper paper : papers) {
            int paperKind = paper.isMock() ? KIND_MOCK : paper.isWhole() ? KIND_FULL : KIND_SUBJECT;
            if (paperKind == kind) {
                chosen.add(paper);
            }
        }
        return chosen;
    }

    private static boolean isSubmitted(final MockSession session) {
        return session != null && session.submitted;
    }

    /** Whether a test was begun; one that was only opened can still change its mode and starts afresh. */
    private static boolean isStarted(final MockSession session) {
        return session != null && !session.untouched();
    }

    private View allDoneCard() {
        LinearLayout card = UI.card(this, 18);
        UI.pad(card, 16, 14, 16, 14);
        card.addView(UI.text(this, "All tests taken", 19, UI.INK, UI.BOLD));
        card.addView(UI.lines(UI.text(this, "Repeat your mistakes in Revision. Tap a test below to see its result.", 13, UI.INK2, UI.REG), 1.3f));
        return card;
    }

    private View startCard(final Paper paper) {
        LinearLayout card = UI.card(this, 18);
        UI.pad(card, 16, 14, 16, 14);
        if (paper.isMock()) {
            card.addView(UI.lines(UI.text(this, dateLine(paper.mockNumber()), 13, isLate(paper.mockNumber()) ? UI.SAFFRON_INK : UI.MUTED, UI.SEMI), 1.3f));
        }
        card.addView(UI.text(this, paper.title, 19, UI.INK, UI.BOLD));
        card.addView(UI.text(this, paper.questions.size() + " questions · " + timeText(paper, " minutes"), 13, UI.INK2, UI.REG));
        final MockSession session = progress().mocks.get(paper.id);
        final boolean isStarted = isStarted(session);
        String note;
        if (isStarted) {
            long minutesLeft = session.remainingWithExtraMs(System.currentTimeMillis(), paper.extraMinutes) / 60_000;
            note = "Not finished: about " + minutesLeft + " min left, " + session.answeredCount() + " answered.";
        } else {
            LinearLayout modes = UI.row(this);
            modes.setBackground(UI.rr(this, UI.CHIP_BG, 12));
            UI.pad(modes, 3, 3, 3, 3);
            modes.addView(modeButton("Tap in the app", MockSession.MODE_APP), UI.lpW(1));
            modes.addView(modeButton("On an OMR sheet", MockSession.MODE_OMR), UI.lpW(1));
            UI.add(card, modes, 12);
            note = MockSession.MODE_OMR.equals(progress().mockMode) ? NOTE_OMR : NOTE_APP;
        }
        UI.add(card, UI.lines(UI.text(this, note, 13, UI.BODY, UI.REG), 1.35f), 12);
        TextView start = UI.button(this, isStarted ? "Continue" : "Start", UI.INDIGO, UI.CARD);
        UI.withArrow(start);
        start.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                if (!isStarted) {
                    progress().mocks.remove(paper.id);
                }
                open("MockLiveActivity", paper.id);
            }
        });
        UI.add(card, start, 12);
        return card;
    }

    private View modeButton(final String label, final String mode) {
        boolean isOn = mode.equals(progress().mockMode);
        TextView button = UI.text(this, label, 14, isOn ? UI.INK : UI.INK2, UI.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(UI.dp(this, 40));
        button.setBackground(isOn ? UI.rr(this, UI.CARD, 9) : null);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                progress().mockMode = mode;
                render();
            }
        });
        return button;
    }

    private boolean isLate(final int mock) {
        return mock == mockPlan.nextNumber() && mockPlan.missedDate() != null && mockPlan.date(mock) != null;
    }

    /** When a mock is planned, and from which day it was moved. */
    private String dateLine(final int mock) {
        LocalDate date = mockPlan.date(mock);
        String start = mock == mockPlan.nextNumber() ? "Next mock: " : "";
        if (date == null) {
            return (start.isEmpty() ? "No" : start + "no") + " free day left before the exam";
        }
        if (isLate(mock)) {
            return start + "due today, was planned for " + UI.fullDate(mockPlan.missedDate());
        }
        LocalDate usual = progress().plan().mockDate(mock);
        String when = date.equals(LocalDate.now(progress().zone)) ? "due today" : "planned for " + UI.fullDate(date);
        if (start.isEmpty()) {
            when = Character.toUpperCase(when.charAt(0)) + when.substring(1);
        }
        return start + when + (date.equals(usual) ? "" : " (moved from " + UI.fullDate(usual) + ")");
    }

    private View mockList() {
        LinearLayout list = listCard();
        for (Map.Entry<Integer, List<Paper>> mock : mockPlan.papersByMock().entrySet()) {
            if (list.getChildCount() > 0) {
                list.addView(UI.divider(this, UI.LINE_SOFT));
            }
            list.addView(mockRow(mock.getKey(), mock.getValue()));
        }
        return list;
    }

    /** One mock: its number and day at the left, a cell for each of its papers at the right. */
    private View mockRow(final int number, final List<Paper> papers) {
        LinearLayout row = UI.row(this);
        UI.pad(row, 14, 8, 10, 8);
        LinearLayout names = UI.col(this);
        names.addView(UI.text(this, "Mock " + number, 15, UI.INK, UI.SEMI));
        LocalDate date = mockPlan.date(number);
        boolean isDone = true;
        for (Paper paper : papers) {
            isDone &= isSubmitted(progress().mocks.get(paper.id));
        }
        String when = isDone ? "taken" : date == null ? "no day left" : isLate(number) ? "due today" : UI.fullDate(date);
        names.addView(UI.text(this, when, 12, isLate(number) ? UI.SAFFRON_INK : UI.MUTED, UI.REG));
        row.addView(names, UI.lpW(papers.size() > 2 ? 1.3f : 1.6f));
        for (Paper paper : papers) {
            LinearLayout.LayoutParams cellParams = UI.lpW(1);
            cellParams.leftMargin = UI.dp(this, 6);
            row.addView(paperCell(paper), cellParams);
        }
        return row;
    }

    private View paperCell(final Paper paper) {
        MockSession session = progress().mocks.get(paper.id);
        boolean isNext = paper.mockNumber() == mockPlan.nextNumber();
        String status = isNext ? "Start" : "–";
        int background = paper.id.equals(selectedId) ? UI.INDIGO_SOFT : UI.CHIP_BG;
        int ink = isNext ? UI.INDIGO : UI.INK2;
        if (isSubmitted(session)) {
            double percent = percent(session);
            boolean isQualified = percent >= MockAnalysisActivity.QUALIFYING_PERCENT;
            status = Math.round(percent) + "%";
            background = isQualified ? UI.CORRECT_BG : UI.WRONG_BG;
            ink = isQualified ? UI.CORRECT_INK : UI.WRONG_INK;
        } else if (isStarted(session)) {
            status = "Resume";
            background = UI.SAFFRON_BG;
            ink = UI.SAFFRON_INK;
        }
        String label = "Paper I";
        if (!Subjects.BOTH.equals(paper.exam)) {
            label = !Subjects.BOTH.equals(progress().exam) ? "Paper II" : Subjects.ACP.equals(paper.exam) ? "II · ACP" : "II · Prog";
        }
        LinearLayout cell = UI.col(this);
        cell.setGravity(Gravity.CENTER);
        cell.setMinimumHeight(UI.dp(this, 48));
        UI.pad(cell, 2, 4, 2, 4);
        cell.setBackground(UI.press(this, UI.rr(this, background, 10), 10));
        for (TextView line : new TextView[] {UI.text(this, label, 11, UI.INK2, UI.REG), UI.text(this, status, 13, ink, UI.BOLD)}) {
            line.setGravity(Gravity.CENTER);
            cell.addView(UI.ellipsize(line, 1));
        }
        cell.setContentDescription(paper.title + ", " + ("–".equals(status) ? "not taken" : status));
        cell.setOnClickListener(openOrSelect(paper));
        return cell;
    }

    private double percent(final MockSession session) {
        return Scoring.score(BankStore.get(this).asTaken(session.paper, session.questionIds), session.answers).percent();
    }

    /** A tap on a test: its result when it was handed in, else it moves into the card at the top. */
    private View.OnClickListener openOrSelect(final Paper paper) {
        return new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                if (isSubmitted(progress().mocks.get(paper.id))) {
                    open("MockAnalysisActivity", paper.id);
                } else {
                    selectedId = paper.id;
                    render();
                    scroll.smoothScrollTo(0, 0);
                }
            }
        };
    }

    private LinearLayout listCard() {
        LinearLayout list = UI.card(this, 16);
        UI.pad(list, 0, 0, 0, 0);
        list.setClipToOutline(true);
        return list;
    }

    private View paperList(final List<Paper> papers) {
        LinearLayout list = listCard();
        for (Paper paper : papers) {
            if (list.getChildCount() > 0) {
                list.addView(UI.divider(this, UI.LINE_SOFT));
            }
            list.addView(paperRow(paper));
        }
        return list;
    }

    private View paperRow(final Paper paper) {
        MockSession session = progress().mocks.get(paper.id);
        String status = "";
        int statusColour = UI.MUTED;
        if (isSubmitted(session)) {
            double percent = percent(session);
            status = Math.round(percent) + "%";
            statusColour = percent >= MockAnalysisActivity.QUALIFYING_PERCENT ? UI.CORRECT_INK : UI.WRONG_INK;
        } else if (isStarted(session)) {
            status = "unfinished";
            statusColour = UI.SAFFRON_INK;
        }
        LinearLayout row = UI.row(this);
        UI.pad(row, 14, 10, 14, 10);
        row.setMinimumHeight(UI.dp(this, 48));
        row.setBackground(UI.press(this, UI.rr(this, paper.id.equals(selectedId) ? UI.INDIGO_BG : 0, 0), 0));
        LinearLayout names = UI.col(this);
        names.addView(UI.text(this, paper.title, 15, UI.INK, UI.SEMI));
        names.addView(UI.text(this, paper.questions.size() + " questions · " + timeText(paper, " min"), 12, UI.MUTED, UI.REG));
        row.addView(names, UI.lpW(1));
        row.addView(UI.text(this, status, 14, statusColour, UI.BOLD));
        row.setOnClickListener(openOrSelect(paper));
        return row;
    }

    /** "120 + 10 min" for a whole paper, whose extra minutes are for circle E only; "36 min" for a test of one subject. */
    private static String timeText(final Paper paper, final String unit) {
        return paper.minutes + (paper.isWhole() ? " + " + paper.extraMinutes : "") + unit;
    }

    private void open(final String screen, final String paperId) {
        Intent intent = Nav.intent(this, screen);
        intent.putExtra(EXTRA_PAPER, paperId);
        Nav.open(this, intent);
    }

    private View rules() {
        LinearLayout box = UI.card(this, 16);
        UI.pad(box, 14, 12, 14, 12);
        box.addView(UI.text(this, "Marking, as in 2024", 15, UI.INK, UI.BOLD));
        box.addView(UI.text(this, isRulesOpen ? "Tap to close" : "+1 right, −⅓ wrong, 0 for circle E · tap for all rules", 13, UI.MUTED, UI.REG));
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View view) {
                isRulesOpen = !isRulesOpen;
                render();
            }
        });
        if (!isRulesOpen) {
            return box;
        }
        String[][] rules = {{"+1", "right answer"}, {"−⅓", "wrong answer"}, {"0", "circle E, “Question not attempted”"},
                {"−⅓", "no circle filled"}};
        for (String[] rule : rules) {
            LinearLayout row = UI.row(this);
            row.addView(UI.text(this, rule[0], 14, UI.INK, UI.BOLD), new LinearLayout.LayoutParams(UI.sp(this, 40), -2));
            row.addView(UI.text(this, rule[1], 14, UI.INK2, UI.REG), UI.lpW(1));
            UI.add(box, row, 4);
        }
        UI.add(box, UI.lines(UI.text(this, "More than 10% of the questions without any circle: disqualified. "
                + "If you do not know, fill E. A whole paper has 2 hours, then 10 more minutes in which only E can be filled "
                + "on blank questions.", 13, UI.BODY, UI.REG), 1.35f), 8);
        return box;
    }
}
