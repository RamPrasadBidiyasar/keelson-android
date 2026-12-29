package com.keelson.app.sched;

/** How well the user remembered a card. The hint is the plain-words meaning shown on the button. */
public enum Rating {
    AGAIN("Again", "Forgot it"),
    HARD("Hard", "Struggled"),
    GOOD("Good", "Knew it"),
    EASY("Easy", "Too easy");

    public final String label;
    public final String hint;

    Rating(String label, String hint) {
        this.label = label;
        this.hint = hint;
    }
}
