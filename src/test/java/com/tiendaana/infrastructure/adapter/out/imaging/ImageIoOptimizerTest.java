package com.tiendaana.infrastructure.adapter.out.imaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tiendaana.application.result.OptimizedImage;
import com.tiendaana.domain.exception.InvalidImageException;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class ImageIoOptimizerTest {

    private final ImageIoOptimizer optimizer = new ImageIoOptimizer();

    private static byte[] encode(BufferedImage image, String format) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, format, output);
        return output.toByteArray();
    }

    private static BufferedImage solid(int width, int height, int type, Color color) {
        BufferedImage image = new BufferedImage(width, height, type);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(color);
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        return image;
    }

    private static BufferedImage decode(OptimizedImage result) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(result.content()));
    }

    @Test
    void largePhotosAreReducedToTheMaximumSideKeepingTheRatio() throws IOException {
        OptimizedImage result = optimizer.optimize(encode(solid(4000, 3000, BufferedImage.TYPE_INT_RGB, Color.BLUE), "jpg"));

        BufferedImage image = decode(result);
        assertThat(image.getWidth()).isEqualTo(1600);
        assertThat(image.getHeight()).isEqualTo(1200);
        assertThat(result.contentType()).isEqualTo("image/jpeg");
        assertThat(result.extension()).isEqualTo("jpg");
    }

    @Test
    void smallImagesAreNeverUpscaled() throws IOException {
        BufferedImage image = decode(optimizer.optimize(
                encode(solid(300, 200, BufferedImage.TYPE_INT_RGB, Color.RED), "png")));

        assertThat(image.getWidth()).isEqualTo(300);
        assertThat(image.getHeight()).isEqualTo(200);
    }

    @Test
    void transparentPngsAreFlattenedOntoWhiteInsteadOfBlack() throws IOException {
        BufferedImage transparent = new BufferedImage(50, 50, BufferedImage.TYPE_INT_ARGB);

        BufferedImage image = decode(optimizer.optimize(encode(transparent, "png")));

        Color pixel = new Color(image.getRGB(25, 25));
        assertThat(pixel.getRed()).isGreaterThan(240);
        assertThat(pixel.getGreen()).isGreaterThan(240);
        assertThat(pixel.getBlue()).isGreaterThan(240);
    }

    @Test
    void rejectsFilesThatAreNotJpegOrPngWhateverTheirNameSays() {
        byte[] executable = {'M', 'Z', (byte) 0x90, 0x00, 0x03, 0x00, 0x00, 0x00, 0x04, 0x00};
        byte[] gif = "GIF89a....".getBytes();
        byte[] webp = "RIFF\0\0\0\0WEBPVP8 ".getBytes();

        for (byte[] content : new byte[][] {executable, gif, webp, {1}, {}}) {
            assertThatThrownBy(() -> optimizer.optimize(content))
                    .as(Arrays.toString(content))
                    .isInstanceOf(InvalidImageException.class)
                    .hasMessageContaining("JPEG o PNG");
        }
    }

    @Test
    void rejectsCorruptImagesWithAValidSignature() throws IOException {
        byte[] jpeg = encode(solid(200, 200, BufferedImage.TYPE_INT_RGB, Color.GREEN), "jpg");
        byte[] truncated = Arrays.copyOf(jpeg, 40);
        byte[] fakePng = new byte[64];
        System.arraycopy(new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}, 0, fakePng, 0, 8);

        assertThatThrownBy(() -> optimizer.optimize(truncated)).isInstanceOf(InvalidImageException.class);
        assertThatThrownBy(() -> optimizer.optimize(fakePng)).isInstanceOf(InvalidImageException.class);
    }

    @Test
    void rejectsImagesWithTooManyPixelsBeforeDecodingThem() throws IOException {
        byte[] huge = encode(new BufferedImage(8000, 8000, BufferedImage.TYPE_BYTE_BINARY), "png");

        assertThatThrownBy(() -> optimizer.optimize(huge))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("demasiado grandes");
    }

    @Test
    void exifOrientationIsAppliedBecauseTheMetadataIsDropped() throws IOException {
        byte[] landscape = encode(solid(200, 100, BufferedImage.TYPE_INT_RGB, Color.ORANGE), "jpg");

        for (int orientation = 1; orientation <= 8; orientation++) {
            BufferedImage image = decode(optimizer.optimize(withOrientation(landscape, orientation, false)));
            boolean swapped = orientation >= 5;
            assertThat(image.getWidth()).as("ancho con orientación " + orientation).isEqualTo(swapped ? 100 : 200);
            assertThat(image.getHeight()).as("alto con orientación " + orientation).isEqualTo(swapped ? 200 : 100);
        }
        BufferedImage bigEndian = decode(optimizer.optimize(withOrientation(landscape, 6, true)));
        assertThat(bigEndian.getWidth()).isEqualTo(100);
    }

    @Test
    void orientationSixRotatesClockwiseSoTheTopLeftMarkEndsTopRight() throws IOException {
        BufferedImage marked = solid(200, 100, BufferedImage.TYPE_INT_RGB, Color.WHITE);
        Graphics2D graphics = marked.createGraphics();
        graphics.setColor(Color.BLACK);
        graphics.fillRect(0, 0, 40, 40);
        graphics.dispose();

        BufferedImage image = decode(optimizer.optimize(withOrientation(encode(marked, "jpg"), 6, false)));

        assertThat(new Color(image.getRGB(image.getWidth() - 10, 10)).getRed()).isLessThan(60);
        assertThat(new Color(image.getRGB(10, 10)).getRed()).isGreaterThan(200);
    }

    @Test
    void malformedExifSegmentsAreIgnored() throws IOException {
        byte[] jpeg = encode(solid(200, 100, BufferedImage.TYPE_INT_RGB, Color.CYAN), "jpg");
        byte[] brokenExif = insertApp1(jpeg, new byte[] {'E', 'x', 'i', 'f', 0, 0, 'I', 'I'});

        BufferedImage image = decode(optimizer.optimize(brokenExif));

        assertThat(image.getWidth()).isEqualTo(200);
    }

    private static byte[] withOrientation(byte[] jpeg, int orientation, boolean bigEndian) {
        ByteArrayOutputStream tiff = new ByteArrayOutputStream();
        byte[] header = bigEndian ? new byte[] {'M', 'M', 0, 42, 0, 0, 0, 8} : new byte[] {'I', 'I', 42, 0, 8, 0, 0, 0};
        tiff.writeBytes(new byte[] {'E', 'x', 'i', 'f', 0, 0});
        tiff.writeBytes(header);
        byte[] entry = bigEndian
                ? new byte[] {0, 1, 0x01, 0x12, 0, 3, 0, 0, 0, 1, 0, (byte) orientation, 0, 0, 0, 0, 0, 0, 0, 0}
                : new byte[] {1, 0, 0x12, 0x01, 3, 0, 1, 0, 0, 0, (byte) orientation, 0, 0, 0, 0, 0, 0, 0, 0, 0};
        tiff.writeBytes(entry);
        return insertApp1(jpeg, tiff.toByteArray());
    }

    private static byte[] insertApp1(byte[] jpeg, byte[] payload) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        output.write(jpeg, 0, 2);
        int length = payload.length + 2;
        output.write(0xFF);
        output.write(0xE1);
        output.write(length >> 8);
        output.write(length & 0xFF);
        output.writeBytes(payload);
        output.write(jpeg, 2, jpeg.length - 2);
        return output.toByteArray();
    }
}
