package com.example.fittrack.chatbot;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittrack.BuildConfig;
import com.example.fittrack.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatBotBottomSheetFragment extends BottomSheetDialogFragment {

    // API Key lấy từ BuildConfig (không hard-code)
    private static final String GEMINI_API_KEY = BuildConfig.GEMINI_API_KEY;

    // Sử dụng biến static để lưu lịch sử trong phiên làm việc (Session)
    // Dữ liệu này sẽ mất khi tắt hẳn ứng dụng (Kill App)
    private static final List<ChatAdapter.ChatMessage> sessionMessages = new ArrayList<>();

    private EditText etInput;
    private ImageButton btnSend;
    private ImageView btnClose;
    private RecyclerView rvHistory;
    private ChatAdapter chatAdapter;

    private GeminiApiService apiService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.layout_chat_bottom_sheet, container, false);

        apiService = RetrofitClient.getService();

        etInput = view.findViewById(R.id.etChatInput);
        btnSend = view.findViewById(R.id.btnSendChat);
        btnClose = view.findViewById(R.id.btnCloseChat);
        rvHistory = view.findViewById(R.id.rvChatHistory);

        chatAdapter = new ChatAdapter();
        rvHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        rvHistory.setAdapter(chatAdapter);

        // --- LOGIC LỊCH SỬ PHIÊN LÀM VIỆC ---
        // Nếu danh sách trống (lần đầu mở app), thêm tin nhắn chào mừng
        if (sessionMessages.isEmpty()) {
            ChatAdapter.ChatMessage welcome = new ChatAdapter.ChatMessage("Xin chào! Tôi là trợ lý sức khỏe AI. Bạn đang cảm thấy thế nào?", false);
            sessionMessages.add(welcome);
        }

        // Đổ dữ liệu từ bộ nhớ tạm (sessionMessages) vào Adapter để hiển thị
        for (ChatAdapter.ChatMessage msg : sessionMessages) {
            chatAdapter.addMessage(msg);
        }
        // -------------------------------------

        btnSend.setOnClickListener(v -> {
            String message = etInput.getText().toString().trim();
            if (!message.isEmpty()) {
                sendMessage(message);
                etInput.setText("");
            }
        });

        btnClose.setOnClickListener(v -> dismiss());

        // Cuộn xuống cuối sau khi load
        rvHistory.post(() -> scrollToBottom());

        return view;
    }

    private void sendMessage(String userMessage) {
        // 1. Hiển thị và lưu tin nhắn người dùng
        addUserMessage(userMessage);

        if (GEMINI_API_KEY == null || GEMINI_API_KEY.isEmpty()) {
            addBotMessage("Chưa cấu hình API key. Vui lòng thêm GEMINI_API_KEY trong build.gradle.");
            return;
        }

        // 2. Gọi API qua Retrofit
        callGeminiApi(userMessage);
    }

    private void addUserMessage(String message) {
        ChatAdapter.ChatMessage chatMessage = new ChatAdapter.ChatMessage(message, true);
        chatAdapter.addMessage(chatMessage);    // Hiện lên màn hình
        sessionMessages.add(chatMessage);       // Lưu vào bộ nhớ tạm
        scrollToBottom();
    }

    private void addBotMessage(String message) {
        // Đảm bảo cập nhật UI trên Main Thread
        new Handler(Looper.getMainLooper()).post(() -> {
            ChatAdapter.ChatMessage chatMessage = new ChatAdapter.ChatMessage(message, false);
            chatAdapter.addMessage(chatMessage); // Hiện lên màn hình
            sessionMessages.add(chatMessage);    // Lưu vào bộ nhớ tạm
            scrollToBottom();
        });
    }

    private void scrollToBottom() {
        if (chatAdapter.getItemCount() > 0) {
            rvHistory.smoothScrollToPosition(chatAdapter.getItemCount() - 1);
        }
    }

    private void callGeminiApi(String userPrompt) {
        // Tạo Prompt
        String systemInstruction = "Bạn là một trợ lý y tế AI thân thiện. Hãy trả lời ngắn gọn, súc tích về các vấn đề sức khỏe. ";
        String fullText = systemInstruction + "Người dùng hỏi: " + userPrompt;

        // Tạo Request Object sử dụng Model đã định nghĩa
        GeminiModels.Part part = new GeminiModels.Part(fullText);
        GeminiModels.Content content = new GeminiModels.Content("user", Collections.singletonList(part));
        GeminiModels.GeminiRequest requestBody = new GeminiModels.GeminiRequest(Collections.singletonList(content));

        // Gọi API
        apiService.generateContent(GEMINI_API_KEY, requestBody).enqueue(new Callback<GeminiModels.GeminiResponse>() {
            @Override
            public void onResponse(@NonNull Call<GeminiModels.GeminiResponse> call, @NonNull Response<GeminiModels.GeminiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        List<GeminiModels.Candidate> candidates = response.body().candidates;
                        if (candidates != null && !candidates.isEmpty()) {
                            GeminiModels.Content content = candidates.get(0).content;
                            if (content != null && content.parts != null && !content.parts.isEmpty()) {
                                String aiText = content.parts.get(0).text;
                                addBotMessage(aiText);
                            } else {
                                addBotMessage("AI không có câu trả lời.");
                            }
                        } else {
                            addBotMessage("Không tìm thấy phản hồi từ AI.");
                        }
                    } catch (Exception e) {
                        addBotMessage("Lỗi xử lý dữ liệu: " + e.getMessage());
                    }
                } else {
                    addBotMessage("Lỗi API (" + response.code() + "): " + response.message());
                }
            }

            @Override
            public void onFailure(@NonNull Call<GeminiModels.GeminiResponse> call, @NonNull Throwable t) {
                addBotMessage("Lỗi kết nối: " + t.getMessage());
            }
        });
    }
}