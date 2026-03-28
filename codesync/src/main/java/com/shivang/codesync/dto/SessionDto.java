package com.shivang.codesync.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

public class SessionDto {

    @Data
    public static class CreateSessionRequest {
        @NotBlank(message = "Language is required")
        private String language;

        private String initialContent = "";
    }

    @Data
    public static class SessionResponse {
        private String sessionId;
        private String language;
        private String content;
        private String ownerUsername;
        private String createdAt;

        public SessionResponse(String sessionId, String language, String content,
                               String ownerUsername, String createdAt) {
            this.sessionId = sessionId;
            this.language = language;
            this.content = content;
            this.ownerUsername = ownerUsername;
            this.createdAt = createdAt;
        }
    }
}
