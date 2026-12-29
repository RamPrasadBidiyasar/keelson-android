package com.keelson.app;

import android.app.Application;
import com.keelson.app.data.BankStore;

/** Starts reading the question bank in the background as soon as the app process starts. */
public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        BankStore.preload(this);
        com.keelson.app.alarm.Reminder.schedule(this);
    }
}
