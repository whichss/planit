package com.planit.app.util;

import com.planit.app.BuildConfig;

public class Constants {

    public static String getApiKey() {
        return BuildConfig.GEMINI_API_KEY;
    }

    public static boolean isApiKeySet() {
        return BuildConfig.GEMINI_API_KEY != null && !BuildConfig.GEMINI_API_KEY.isEmpty();
    }
}
