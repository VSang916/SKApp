package com.example.fittrack.chatbot;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittrack.R;

import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {

    private final List<ChatMessage> messages = new ArrayList<>();

    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatMessage message = messages.get(position);

        // Tạo background bằng code để khỏi cần tạo file xml drawable
        GradientDrawable userBg = new GradientDrawable();
        userBg.setColor(Color.parseColor("#2196F3")); // Màu xanh
        userBg.setCornerRadius(16f);

        GradientDrawable botBg = new GradientDrawable();
        botBg.setColor(Color.parseColor("#E0E0E0")); // Màu xám
        botBg.setCornerRadius(16f);

        if (message.isUser) {
            holder.tvUser.setVisibility(View.VISIBLE);
            holder.tvBot.setVisibility(View.GONE);
            holder.tvUser.setText(message.text);
            holder.tvUser.setBackground(userBg);
        } else {
            holder.tvUser.setVisibility(View.GONE);
            holder.tvBot.setVisibility(View.VISIBLE);
            holder.tvBot.setText(message.text);
            holder.tvBot.setBackground(botBg);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        TextView tvUser, tvBot;

        public ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUser = itemView.findViewById(R.id.tvUserMessage);
            tvBot = itemView.findViewById(R.id.tvBotMessage);
        }
    }

    // Class dữ liệu tin nhắn đơn giản
    public static class ChatMessage {
        public String text;
        public boolean isUser;

        public ChatMessage(String text, boolean isUser) {
            this.text = text;
            this.isUser = isUser;
        }
    }
}