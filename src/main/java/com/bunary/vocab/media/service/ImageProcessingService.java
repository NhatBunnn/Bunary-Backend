package com.bunary.vocab.media.service;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Map;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.media.dto.ProcessedImage;
import com.bunary.vocab.media.model.enums.MediaUsageType;

@Service
public class ImageProcessingService {

    private static final int MAX_INPUT_WIDTH = 4096;
    private static final int MAX_INPUT_HEIGHT = 4096;
    private static final float DEFAULT_WEBP_QUALITY = 0.70f;
    private static final float BUN_SNAP_WEBP_QUALITY = 0.80f;

    private record ResizePreset(long maxInputBytes, int maxWidth, int maxHeight, float webpQuality) {
    }

    private static final Map<MediaUsageType, ResizePreset> PRESETS = Map.of(
            MediaUsageType.AVATAR, new ResizePreset(5L * 1024 * 1024, 512, 512, DEFAULT_WEBP_QUALITY),
            MediaUsageType.BANNER, new ResizePreset(5L * 1024 * 1024, 512, 512, DEFAULT_WEBP_QUALITY),
            MediaUsageType.THUMBNAIL, new ResizePreset(5L * 1024 * 1024, 640, 360, DEFAULT_WEBP_QUALITY),
            MediaUsageType.POST_IMAGE, new ResizePreset(10L * 1024 * 1024, 1920, 1920, DEFAULT_WEBP_QUALITY),
            MediaUsageType.ATTACHMENT, new ResizePreset(10L * 1024 * 1024, 1920, 1920, DEFAULT_WEBP_QUALITY),
            MediaUsageType.BUN_SNAP, new ResizePreset(10L * 1024 * 1024, 720, 720, BUN_SNAP_WEBP_QUALITY));

    /**
     * Validates an uploaded image, strips EXIF/GPS metadata, resizes according to
     * usage preset,
     * and encodes it as WebP.
     */
    public ProcessedImage validateAndProcess(MultipartFile file, MediaUsageType usageType) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_IMAGE_FILE);
        }

        ResizePreset preset = PRESETS.getOrDefault(usageType, PRESETS.get(MediaUsageType.POST_IMAGE));
        if (file.getSize() > preset.maxInputBytes()) {
            throw new ApiException(ErrorCode.IMAGE_TOO_LARGE);
        }

        byte[] rawBytes;
        try {
            rawBytes = file.getBytes();
        } catch (IOException e) {
            throw new ApiException(ErrorCode.INVALID_IMAGE_FILE);
        }

        if (!isSupportedImageMagicBytes(rawBytes)) {
            throw new ApiException(ErrorCode.INVALID_IMAGE_FILE);
        }

        BufferedImage decoded = decodeAndCheckDimensions(rawBytes);
        BufferedImage source = usageType == MediaUsageType.BUN_SNAP ? centerCropSquare(decoded) : decoded;
        BufferedImage resizedAndClean = resizeAndStripMetadata(source, preset.maxWidth(), preset.maxHeight());
        byte[] webpBytes = encodeToWebP(resizedAndClean, preset.webpQuality());

        return new ProcessedImage(
                webpBytes,
                resizedAndClean.getWidth(),
                resizedAndClean.getHeight(),
                webpBytes.length,
                "image/webp",
                "webp");
    }

    private boolean isSupportedImageMagicBytes(byte[] bytes) {
        if (bytes == null || bytes.length < 12) {
            return false;
        }
        boolean isJpeg = (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
        boolean isPng = (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
        boolean isGif = bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8';
        boolean isWebP = bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';

        return isJpeg || isPng || isGif || isWebP;
    }

    private BufferedImage decodeAndCheckDimensions(byte[] rawBytes) {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(rawBytes))) {
            if (iis == null) {
                throw new ApiException(ErrorCode.INVALID_IMAGE_FILE);
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new ApiException(ErrorCode.INVALID_IMAGE_FILE);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0) {
                    throw new ApiException(ErrorCode.INVALID_IMAGE_FILE);
                }
                if (width > MAX_INPUT_WIDTH || height > MAX_INPUT_HEIGHT) {
                    throw new ApiException(ErrorCode.IMAGE_DIMENSIONS_EXCEEDED);
                }
                BufferedImage image = reader.read(0);
                if (image == null) {
                    throw new ApiException(ErrorCode.INVALID_IMAGE_FILE);
                }
                return image;
            } finally {
                reader.dispose();
            }
        } catch (ApiException e) {
            throw e;
        } catch (IOException e) {
            throw new ApiException(ErrorCode.INVALID_IMAGE_FILE);
        }
    }

    private BufferedImage centerCropSquare(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        if (width == height) {
            return source;
        }
        int size = Math.min(width, height);
        int x = (width - size) / 2;
        int y = (height - size) / 2;
        return source.getSubimage(x, y, size, size);
    }

    /**
     * Draws pixels onto a clean BufferedImage, scaling down proportionally if
     * needed.
     * Drawing into a new BufferedImage strips all EXIF, GPS, and embedded metadata.
     */
    private BufferedImage resizeAndStripMetadata(BufferedImage source, int maxWidth, int maxHeight) {
        int srcWidth = source.getWidth();
        int srcHeight = source.getHeight();

        double scale = Math.min(1.0, Math.min((double) maxWidth / srcWidth, (double) maxHeight / srcHeight));
        int targetWidth = Math.max(1, (int) Math.round(srcWidth * scale));
        int targetHeight = Math.max(1, (int) Math.round(srcHeight * scale));

        int imageType = source.getColorModel().hasAlpha()
                ? BufferedImage.TYPE_INT_ARGB
                : BufferedImage.TYPE_INT_RGB;

        BufferedImage output = new BufferedImage(targetWidth, targetHeight, imageType);
        Graphics2D g2d = output.createGraphics();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            g2d.dispose();
        }
        return output;
    }

    private byte[] encodeToWebP(BufferedImage image, float quality) {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByMIMEType("image/webp");
        if (!writers.hasNext()) {
            throw new ApiException(ErrorCode.IMAGE_PROCESSING_FAILED);
        }

        ImageWriter writer = writers.next();
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam writeParam = writer.getDefaultWriteParam();
            if (writeParam.canWriteCompressed()) {
                writeParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                String[] compressionTypes = writeParam.getCompressionTypes();
                if (compressionTypes != null && compressionTypes.length > 0) {
                    writeParam.setCompressionType(compressionTypes[0]);
                }
                writeParam.setCompressionQuality(quality);
            }
            writer.write(null, new IIOImage(image, null, null), writeParam);
            ios.flush();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new ApiException(ErrorCode.IMAGE_PROCESSING_FAILED);
        } finally {
            writer.dispose();
        }
    }
}
