package com.bunary.vocab.media.dto;

public record ProcessedImage(
        byte[] bytes,
        int width,
        int height,
        long sizeBytes,
        String mimeType,
        String formatExtension
) {
}

