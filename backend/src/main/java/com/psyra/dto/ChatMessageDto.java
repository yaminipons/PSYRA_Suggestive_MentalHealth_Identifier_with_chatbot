package com.psyra.dto;

import com.psyra.entity.ChatSender;

import java.time.Instant;

public record ChatMessageDto(
    String messageId,
    ChatSender sender,
    String content,
    Instant createdAt
) {
}
