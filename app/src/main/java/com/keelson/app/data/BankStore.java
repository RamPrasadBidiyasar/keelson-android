package com.keelson.app.data;

import android.content.Context;
import android.util.Log;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/** The one {@link Bank} for the app, read from assets/bank.tsv and papers.tsv on a background thread. */
public final class BankStore {
    private BankStore() {}

    private static Bank bank;
    private static Thread loader;

    public static synchronized void preload(final Context c) {
        if (bank != null || loader != null) return;
        final Context app = c.getApplicationContext();
        loader = new Thread(new Runnable() {
            @Override
            public void run() {
                Bank b = read(app);
                synchronized (BankStore.class) {
                    bank = b;
                    BankStore.class.notifyAll();
                }
            }
        }, "bank-loader");
        loader.start();
    }

    /** Returns the bank, waiting for the background read if it has not finished. */
    public static synchronized Bank get(Context c) {
        if (bank == null) preload(c);
        while (bank == null) {
            try {
                BankStore.class.wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return bank;
    }

    private static Bank read(final Context context) {
        try (Reader questionFile = open(context, "bank.tsv"); Reader paperFile = open(context, "papers.tsv")) {
            List<Question> questions = BankParser.parseQuestions(questionFile);
            return new Bank(questions, BankParser.parsePapers(paperFile, questions));
        } catch (IOException ex) {
            Log.e("KeelsonBank", "could not read the question files", ex);
            return new Bank(Collections.<Question>emptyList(), Collections.<Paper>emptyList());
        }
    }

    private static Reader open(final Context context, final String asset) throws IOException {
        return new InputStreamReader(context.getAssets().open(asset), StandardCharsets.UTF_8);
    }
}
