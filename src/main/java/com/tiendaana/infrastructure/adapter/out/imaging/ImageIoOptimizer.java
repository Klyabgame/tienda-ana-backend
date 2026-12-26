package com.tiendaana.infrastructure.adapter.out.imaging;

import com.tiendaana.application.port.out.ImageOptimizerPort;
import com.tiendaana.application.result.OptimizedImage;
import com.tiendaana.domain.exception.InvalidImageException;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.stereotype.Component;

@Component
public class ImageIoOptimizer implements ImageOptimizerPort {

    static final int MAX_SIDE = 1600;
    static final long MAX_PIXELS = 40_000_000L;
    static final float JPEG_QUALITY = 0.80f;
    private static final String JPEG = "jpeg";
    private static final String JPEG_TYPE = "image/jpeg";
    private static final String JPEG_EXTENSION = "jpg";
    private static final String UNSUPPORTED_FORMAT = "Formato no admitido: solo se aceptan imágenes JPEG o PNG";
    private static final String UNREADABLE_IMAGE = "La imagen está dañada o no se puede leer";
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};

    @Override
    public OptimizedImage optimize(byte[] content) {
        String format = detectFormat(content);
        BufferedImage source = decode(content, format);
        BufferedImage oriented = JPEG.equals(format)
                ? orient(source, ExifOrientation.readFromJpeg(content))
                : flatten(source);
        BufferedImage resized = shrink(oriented);
        return new OptimizedImage(encodeJpeg(resized), JPEG_TYPE, JPEG_EXTENSION);
    }

    private static String detectFormat(byte[] content) {
        if (content.length >= 3 && (content[0] & 0xFF) == 0xFF && (content[1] & 0xFF) == 0xD8
                && (content[2] & 0xFF) == 0xFF) {
            return JPEG;
        }
        if (content.length >= PNG_SIGNATURE.length) {
            for (int index = 0; index < PNG_SIGNATURE.length; index++) {
                if (content[index] != PNG_SIGNATURE[index]) {
                    throw new InvalidImageException(UNSUPPORTED_FORMAT);
                }
            }
            return "png";
        }
        throw new InvalidImageException(UNSUPPORTED_FORMAT);
    }

    private static BufferedImage decode(byte[] content, String format) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName(format);
            if (input == null || !readers.hasNext()) {
                throw new InvalidImageException(UNREADABLE_IMAGE);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels <= 0 || pixels > MAX_PIXELS) {
                    throw new InvalidImageException("Las dimensiones de la imagen no son válidas o son demasiado grandes");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (InvalidImageException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            throw new InvalidImageException(UNREADABLE_IMAGE);
        }
    }

    private static BufferedImage orient(BufferedImage source, int orientation) {
        int width = source.getWidth();
        int height = source.getHeight();
        AffineTransform transform = switch (orientation) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, width, 0);
            case 3 -> new AffineTransform(-1, 0, 0, -1, width, height);
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, height);
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
            case 6 -> new AffineTransform(0, 1, -1, 0, height, 0);
            case 7 -> new AffineTransform(0, -1, -1, 0, height, width);
            case 8 -> new AffineTransform(0, -1, 1, 0, 0, width);
            default -> null;
        };
        if (transform == null) {
            return flatten(source);
        }
        boolean swapsSides = orientation >= 5;
        BufferedImage target = new BufferedImage(
                swapsSides ? height : width, swapsSides ? width : height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = whiteCanvas(target);
        graphics.drawImage(source, transform, null);
        graphics.dispose();
        return target;
    }

    private static BufferedImage flatten(BufferedImage source) {
        BufferedImage target = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = whiteCanvas(target);
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        return target;
    }

    private static BufferedImage shrink(BufferedImage source) {
        int longestSide = Math.max(source.getWidth(), source.getHeight());
        if (longestSide <= MAX_SIDE) {
            return source;
        }
        double scale = (double) MAX_SIDE / longestSide;
        BufferedImage current = source;
        int targetWidth = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int targetHeight = Math.max(1, (int) Math.round(source.getHeight() * scale));
        while (current.getWidth() / 2 > targetWidth && current.getHeight() / 2 > targetHeight) {
            current = scaleTo(current, current.getWidth() / 2, current.getHeight() / 2);
        }
        return scaleTo(current, targetWidth, targetHeight);
    }

    private static BufferedImage scaleTo(BufferedImage source, int width, int height) {
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = whiteCanvas(target);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.drawImage(source, 0, 0, width, height, null);
        graphics.dispose();
        return target;
    }

    private static Graphics2D whiteCanvas(BufferedImage target) {
        Graphics2D graphics = target.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, target.getWidth(), target.getHeight());
        return graphics;
    }

    private static byte[] encodeJpeg(BufferedImage image) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName(JPEG).next();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
                MemoryCacheImageOutputStream stream = new MemoryCacheImageOutputStream(output)) {
            ImageWriteParam parameters = writer.getDefaultWriteParam();
            parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            parameters.setCompressionQuality(JPEG_QUALITY);
            writer.setOutput(stream);
            writer.write(null, new IIOImage(image, null, null), parameters);
            stream.flush();
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("No se pudo codificar la imagen", exception);
        } finally {
            writer.dispose();
        }
    }
}
