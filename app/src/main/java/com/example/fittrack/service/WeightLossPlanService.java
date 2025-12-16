package com.example.fittrack.service;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.fittrack.BuildConfig;
import com.example.fittrack.chatbot.GeminiApiService;
import com.example.fittrack.chatbot.GeminiModels;
import com.example.fittrack.chatbot.RetrofitClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class WeightLossPlanService {

    private final Context context;
    private final GeminiApiService apiService;
    private static final String GEMINI_API_KEY = BuildConfig.GEMINI_API_KEY;

    public interface PlanCallback {
        void onSuccess(JSONArray plan);
        void onError(String error);
    }

    public WeightLossPlanService(Context context) {
        this.context = context.getApplicationContext();
        this.apiService = RetrofitClient.getService();
    }

    public void generatePlan(float currentWeight, float height, float targetWeight, int days, PlanCallback callback) {
        // Kiểm tra API key
        String apiKey = GEMINI_API_KEY;
        if (apiKey == null || apiKey.isEmpty() || apiKey.equals("YOUR_API_KEY_HERE")) {
            callback.onError("API key chưa được cấu hình. Vui lòng kiểm tra build.gradle");
            return;
        }

        String prompt = buildPrompt(currentWeight, height, targetWeight, days);
        
        GeminiModels.Part part = new GeminiModels.Part(prompt);
        GeminiModels.Content content = new GeminiModels.Content("user", Collections.singletonList(part));
        GeminiModels.GeminiRequest request = new GeminiModels.GeminiRequest(Collections.singletonList(content));

        apiService.generateContent(apiKey, request).enqueue(new Callback<GeminiModels.GeminiResponse>() {
            @Override
            public void onResponse(Call<GeminiModels.GeminiResponse> call, Response<GeminiModels.GeminiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        List<GeminiModels.Candidate> candidates = response.body().candidates;
                        if (candidates != null && !candidates.isEmpty()) {
                            GeminiModels.Content content = candidates.get(0).content;
                            if (content != null && content.parts != null && !content.parts.isEmpty()) {
                                String aiText = content.parts.get(0).text;
                                JSONArray plan = parsePlanResponse(aiText, days);
                                callback.onSuccess(plan);
                            } else {
                                callback.onError("AI không có câu trả lời");
                            }
                        } else {
                            callback.onError("Không tìm thấy phản hồi từ AI");
                        }
                    } catch (Exception e) {
                        callback.onError("Lỗi xử lý dữ liệu: " + e.getMessage());
                    }
                } else {
                    // Xử lý lỗi 403 chi tiết hơn
                    String errorMsg = "Lỗi API (" + response.code() + ")";
                    if (response.code() == 403) {
                        errorMsg += ": API key không hợp lệ hoặc bị hạn chế. " +
                                "Vui lòng kiểm tra:\n" +
                                "1. API key đã được set trong build.gradle\n" +
                                "2. API key có quyền truy cập Gemini API\n" +
                                "3. API key không bị hạn chế IP/domain";
                    } else {
                        errorMsg += ": " + response.message();
                    }
                    
                    // Thử đọc error body nếu có
                    try {
                        ResponseBody errorBody = response.errorBody();
                        if (errorBody != null) {
                            String errorBodyStr = errorBody.string();
                            errorMsg += "\nChi tiết: " + errorBodyStr;
                        }
                    } catch (Exception e) {
                        errorMsg += "\nKhông thể đọc chi tiết lỗi";
                    }
                    
                    callback.onError(errorMsg);
                }
            }

            @Override
            public void onFailure(Call<GeminiModels.GeminiResponse> call, Throwable t) {
                callback.onError("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    private String buildPrompt(float currentWeight, float height, float targetWeight, int days) {
        float weightToLose = currentWeight - targetWeight;
        float dailyCalorieDeficit = (weightToLose * 7700) / days; // 1kg = 7700 kcal
        
        return String.format(Locale.US,
            "Bạn là chuyên gia dinh dưỡng và thể dục. Hãy tạo lộ trình giảm cân chi tiết theo ngày với các thông tin sau:\n" +
            "- Cân nặng hiện tại: %.1f kg\n" +
            "- Chiều cao: %.1f cm\n" +
            "- Cân nặng mục tiêu: %.1f kg\n" +
            "- Số ngày: %d ngày\n" +
            "- Cần giảm: %.1f kg\n" +
            "- Thâm hụt calo mỗi ngày: %.0f kcal\n\n" +
            "Hãy tạo lộ trình JSON array với format:\n" +
            "[\n" +
            "  {\"date\": \"yyyy-MM-dd\", \"target_calories\": số, \"target_distance_km\": số, \"notes\": \"ghi chú\"},\n" +
            "  ...\n" +
            "]\n\n" +
            "Lưu ý:\n" +
            "- Phân bổ thâm hụt calo hợp lý qua các ngày\n" +
            "- Tăng dần độ khó theo thời gian\n" +
            "- target_distance_km là quãng đường chạy/bộ mục tiêu\n" +
            "- Chỉ trả về JSON array, không có text thêm",
            currentWeight, height, targetWeight, days, weightToLose, dailyCalorieDeficit
        );
    }

    private JSONArray parsePlanResponse(String aiText, int days) throws Exception {
        // Tìm JSON array trong response
        String jsonStr = aiText.trim();
        int startIdx = jsonStr.indexOf("[");
        int endIdx = jsonStr.lastIndexOf("]") + 1;
        
        if (startIdx >= 0 && endIdx > startIdx) {
            jsonStr = jsonStr.substring(startIdx, endIdx);
        }
        
        JSONArray plan = new JSONArray(jsonStr);
        
        // Đảm bảo có đủ số ngày và format đúng
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        
        JSONArray finalPlan = new JSONArray();
        for (int i = 0; i < days; i++) {
            String date = sdf.format(cal.getTime());
            
            JSONObject dayPlan;
            if (i < plan.length()) {
                dayPlan = plan.getJSONObject(i);
                dayPlan.put("date", date);
            } else {
                // Tạo plan mặc định nếu thiếu
                dayPlan = new JSONObject();
                dayPlan.put("date", date);
                dayPlan.put("target_calories", 1500);
                dayPlan.put("target_distance_km", 3.0);
                dayPlan.put("notes", "Ngày " + (i + 1));
            }
            
            finalPlan.put(dayPlan);
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        
        return finalPlan;
    }
}

