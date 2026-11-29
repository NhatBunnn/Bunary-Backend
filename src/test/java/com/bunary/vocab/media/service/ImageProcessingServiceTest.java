package com.bunary.vocab.media.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.media.dto.ProcessedImage;
import com.bunary.vocab.media.model.enums.MediaUsageType;

class ImageProcessingServiceTest {

    private final ImageProcessingService service = new ImageProcessingService();

    @Test
    void validateAndProcess_resizesAndConvertsPngToWebp() throws Exception {
        BufferedImage img = new BufferedImage(1024, 512, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, 1024, 512);
        g.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);

        MockMultipartFile file = new MockMultipartFile(
                "avatarFile",
                "avatar.png",
                "image/png",
                baos.toByteArray()
        );

        ProcessedImage result = service.validateAndProcess(file, MediaUsageType.AVATAR);

        assertEquals("image/webp", result.mimeType());
        assertEquals("webp", result.formatExtension());
        assertEquals(512, result.width());
        assertEquals(256, result.height());
        assertTrue(result.bytes().length > 12);
        assertEquals('R', (char) result.bytes()[0]);
        assertEquals('W', (char) result.bytes()[8]);
    }

    @Test
    void validateAndProcess_doesNotUpscaleSmallAvatar() throws Exception {
        BufferedImage img = new BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);

        MockMultipartFile file = new MockMultipartFile(
                "avatarFile",
                "small.png",
                "image/png",
                baos.toByteArray()
        );

        ProcessedImage result = service.validateAndProcess(file, MediaUsageType.AVATAR);

        assertEquals("image/webp", result.mimeType());
        assertEquals(300, result.width());
        assertEquals(200, result.height());
    }

    @Test
    void validateAndProcess_rejectsNonImageBytesEvenWithImageContentType() {
        MockMultipartFile fakeFile = new MockMultipartFile(
                "avatarFile",
                "evil.png",
                "image/png",
                "not a real image payload".getBytes()
        );

        ApiException ex = assertThrows(ApiException.class,
                () -> service.validateAndProcess(fakeFile, MediaUsageType.AVATAR));
        assertEquals(ErrorCode.INVALID_IMAGE_FILE.getErrorCode(), ex.getErrorCode());
    }
}

