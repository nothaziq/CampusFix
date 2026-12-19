package com.example.campusfix;

import android.app.Application;

import com.example.campusfix.ui.common.SystemBars;

/** The application object: sets up what every screen shares. */
public class CampusFixApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        SystemBars.install(this);
    }
}