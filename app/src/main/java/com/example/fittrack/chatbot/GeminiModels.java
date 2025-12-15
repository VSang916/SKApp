package com.example.fittrack.chatbot;

import java.util.List;

public class GeminiModels {

    // 1. Request Body (Gửi đi)
    public static class GeminiRequest {
        public List<Content> contents;

        public GeminiRequest(List<Content> contents) {
            this.contents = contents;
        }
    }

    public static class Content {
        public String role;
        public List<Part> parts;

        public Content(String role, List<Part> parts) {
            this.role = role;
            this.parts = parts;
        }
    }

    public static class Part {
        public String text;

        public Part(String text) {
            this.text = text;
        }
    }

    // 2. Response Body (Nhận về)
    public static class GeminiResponse {
        public List<Candidate> candidates;
    }

    public static class Candidate {
        public Content content;
    }
}