package com.example.planit.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.planit.BuildConfig;

public class Constants {
    private static final String PREF_NAME = "planit_prefs";
    private static final String KEY_GEMINI_API = "gemini_api_key";

    public static String GEMINI_API_KEY = "";

    public static void loadApiKey(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String savedKey = prefs.getString(KEY_GEMINI_API, "");

        if (savedKey != null && !savedKey.isEmpty()) {
            GEMINI_API_KEY = savedKey;
        } else if (BuildConfig.GEMINI_API_KEY != null && !BuildConfig.GEMINI_API_KEY.isEmpty()) {
            GEMINI_API_KEY = BuildConfig.GEMINI_API_KEY;
        }
    }

    public static void saveApiKey(Context context, String apiKey) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_GEMINI_API, apiKey).apply();
        GEMINI_API_KEY = apiKey;
    }

    public static String getApiKey(Context context) {
        if (GEMINI_API_KEY == null || GEMINI_API_KEY.isEmpty()) {
            loadApiKey(context);
        }
        return GEMINI_API_KEY;
    }

    public static boolean isApiKeySet() {
        return GEMINI_API_KEY != null && !GEMINI_API_KEY.isEmpty();
    }

    public static boolean isApiKeySet(Context context) {
        if (GEMINI_API_KEY == null || GEMINI_API_KEY.isEmpty()) {
            loadApiKey(context);
        }
        return GEMINI_API_KEY != null && !GEMINI_API_KEY.isEmpty();
    }
}
