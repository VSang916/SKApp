package com.example.fittrack.chatbot;

import com.example.fittrack.chatbot.GeminiModels;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface GeminiApiService {
    @POST("v1beta/models/gemini-2.5-flash:generateContent")
    Call<GeminiModels.GeminiResponse> generateContent(
            @Header("x-goog-api-key") String apiKey,
            @Body GeminiModels.GeminiRequest request
    );
}