package com.example.planit.api;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/";

    private static Retrofit retrofit = null;
    private static GeminiApiService geminiApiService = null;

    public static GeminiApiService getGeminiApiService() {
        if (geminiApiService == null) {
            retrofit = new Retrofit.Builder()
                    .baseUrl(GEMINI_BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
            geminiApiService = retrofit.create(GeminiApiService.class);
        }
        return geminiApiService;
    }
}
