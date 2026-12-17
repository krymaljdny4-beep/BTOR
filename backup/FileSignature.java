package com.btor.app;

import java.io.InputStream;
import java.io.IOException;

public class FileSignature {

    public static String detect(InputStream in) throws IOException {
        if (in == null) return "غير معروف";

        byte[] b = new byte[32];
        int n = 0;
        while (n < b.length) {
            int r = in.read(b, n, b.length - n);
            if (r < 0) break;
            n += r;
        }

        if (n >= 8 &&
            b[0] == (byte)0x89 && b[1] == 'P' &&
            b[2] == 'N' && b[3] == 'G') return "PNG";

        if (n >= 3 &&
            b[0] == (byte)0xFF && b[1] == (byte)0xD8 &&
            b[2] == (byte)0xFF) return "JPEG";

        if (n >= 6 &&
            b[0] == 'G' && b[1] == 'I' &&
            b[2] == 'F') return "GIF";

        if (n >= 12 &&
            b[0] == 'R' && b[1] == 'I' &&
            b[2] == 'F' && b[3] == 'F' &&
            b[8] == 'W' && b[9] == 'E' &&
            b[10] == 'B' && b[11] == 'P') return "WEBP";

        if (n >= 2 && b[0] == 'B' && b[1] == 'M')
            return "BMP";

        if (n >= 4 && b[0] == 'I' && b[1] == 'I' &&
            b[2] == 42 && b[3] == 0) return "TIFF";

        if (n >= 4 && b[0] == 'M' && b[1] == 'M' &&
            b[2] == 0 && b[3] == 42) return "TIFF";

        if (n >= 16 && b[4] == 'f' && b[5] == 't' &&
            b[6] == 'y' && b[7] == 'p') return "ISO-BMFF/HEIF/MP4";

        if (n >= 16 && b[0] == 'S' && b[1] == 'Q' &&
            b[2] == 'L' && b[3] == 'i') return "SQLite";

        if (n >= 4 && b[0] == 'P' && b[1] == 'K')
            return "ZIP/ملف مضغوط";

        if (n >= 5 && b[0] == '%' && b[1] == 'P' &&
            b[2] == 'D' && b[3] == 'F') return "PDF";

        return "صيغة غير معروفة";
    }
}
