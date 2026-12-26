package com.tiendaana.infrastructure.adapter.out.imaging;

final class ExifOrientation {

    static final int NORMAL = 1;
    private static final int SOI = 0xFFD8;
    private static final int APP1 = 0xE1;
    private static final int SOS = 0xDA;
    private static final int ORIENTATION_TAG = 0x0112;
    private static final int IFD_ENTRY_SIZE = 12;
    private static final int MAX_ORIENTATION = 8;
    private static final byte[] EXIF_HEADER = {'E', 'x', 'i', 'f', 0, 0};

    private ExifOrientation() {
    }

    static int readFromJpeg(byte[] jpeg) {
        if (jpeg.length < 4 || unsigned16(jpeg, 0, false) != SOI) {
            return NORMAL;
        }
        int offset = 2;
        while (offset + 4 <= jpeg.length && (jpeg[offset] & 0xFF) == 0xFF) {
            int marker = jpeg[offset + 1] & 0xFF;
            if (marker == SOS) {
                return NORMAL;
            }
            int length = unsigned16(jpeg, offset + 2, false);
            int segmentStart = offset + 4;
            int segmentEnd = offset + 2 + length;
            if (length < 2 || segmentEnd > jpeg.length) {
                return NORMAL;
            }
            if (marker == APP1 && hasExifHeader(jpeg, segmentStart, segmentEnd)) {
                return readTiff(jpeg, segmentStart + EXIF_HEADER.length, segmentEnd);
            }
            offset = segmentEnd;
        }
        return NORMAL;
    }

    private static boolean hasExifHeader(byte[] data, int start, int end) {
        if (end - start < EXIF_HEADER.length) {
            return false;
        }
        for (int index = 0; index < EXIF_HEADER.length; index++) {
            if (data[start + index] != EXIF_HEADER[index]) {
                return false;
            }
        }
        return true;
    }

    private static int readTiff(byte[] data, int tiff, int end) {
        if (end - tiff < 8) {
            return NORMAL;
        }
        boolean littleEndian = data[tiff] == 'I';
        long ifdOffset = unsigned32(data, tiff + 4, littleEndian);
        long ifd = tiff + ifdOffset;
        if (ifd + 2 > end) {
            return NORMAL;
        }
        int entries = unsigned16(data, (int) ifd, littleEndian);
        for (int index = 0; index < entries; index++) {
            long entry = ifd + 2L + (long) index * IFD_ENTRY_SIZE;
            if (entry + IFD_ENTRY_SIZE > end) {
                return NORMAL;
            }
            if (unsigned16(data, (int) entry, littleEndian) == ORIENTATION_TAG) {
                int value = unsigned16(data, (int) entry + 8, littleEndian);
                return value >= NORMAL && value <= MAX_ORIENTATION ? value : NORMAL;
            }
        }
        return NORMAL;
    }

    private static int unsigned16(byte[] data, int offset, boolean littleEndian) {
        int first = data[offset] & 0xFF;
        int second = data[offset + 1] & 0xFF;
        return littleEndian ? (second << 8) | first : (first << 8) | second;
    }

    private static long unsigned32(byte[] data, int offset, boolean littleEndian) {
        long low = unsigned16(data, offset, littleEndian);
        long high = unsigned16(data, offset + 2, littleEndian);
        return littleEndian ? (high << 16) | low : (low << 16) | high;
    }
}
