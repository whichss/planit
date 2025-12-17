package com.example.planit.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.planit.BuildConfig;

public class Constants {
    private static final String PREF_NAME = "planit_prefs";
    private static final String KEY_GEMINI_API = "gemini_api_key";

    // Static reference for API key
    public static String GEMINI_API_KEY = "";

    /**
     * API 키 로드 (우선순위: SharedPreferences > BuildConfig/local.properties)
     */
    public static void loadApiKey(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String savedKey = prefs.getString(KEY_GEMINI_API, "");

        // SharedPreferences에 저장된 키가 있으면 우선 사용
        if (savedKey != null && !savedKey.isEmpty()) {
            GEMINI_API_KEY = savedKey;
        }
        // 없으면 BuildConfig (local.properties)에서 로드
        else if (BuildConfig.GEMINI_API_KEY != null && !BuildConfig.GEMINI_API_KEY.isEmpty()) {
            GEMINI_API_KEY = BuildConfig.GEMINI_API_KEY;
        }
    }

    /**
     * API 키 저장 (SharedPreferences에 저장)
     */
    public static void saveApiKey(Context context, String apiKey) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_GEMINI_API, apiKey).apply();
        GEMINI_API_KEY = apiKey;
    }

    /**
     * API 키 가져오기
     */
    public static String getApiKey(Context context) {
        if (GEMINI_API_KEY == null || GEMINI_API_KEY.isEmpty()) {
            loadApiKey(context);
        }
        return GEMINI_API_KEY;
    }

    /**
     * API 키가 설정되었는지 확인
     */
    public static boolean isApiKeySet() {
        return GEMINI_API_KEY != null && !GEMINI_API_KEY.isEmpty();
    }

    /**
     * API 키가 설정되었는지 확인 (Context 사용)
     */
    public static boolean isApiKeySet(Context context) {
        if (GEMINI_API_KEY == null || GEMINI_API_KEY.isEmpty()) {
            loadApiKey(context);
        }
        return GEMINI_API_KEY != null && !GEMINI_API_KEY.isEmpty();
    }
}
