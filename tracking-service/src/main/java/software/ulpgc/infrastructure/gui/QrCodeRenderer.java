package software.ulpgc.infrastructure.gui;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.awt.image.BufferedImage;
import java.util.Map;

/** Draws a text as a QR code image (with ZXing). */
public class QrCodeRenderer {
    private static final int BLACK = 0x000000;
    private static final int WHITE = 0xFFFFFF;

    private final int size;

    public QrCodeRenderer(int size) {
        this.size = size;
    }

    public BufferedImage render(String text) {
        try {
            BitMatrix m = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 1));
            return toImage(m);
        } catch (WriterException e) {
            throw new IllegalArgumentException("No se puede generar el QR de: " + text, e);
        }
    }

    private static BufferedImage toImage(BitMatrix m) {
        BufferedImage img = new BufferedImage(m.getWidth(), m.getHeight(), BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < m.getWidth(); x++)
            for (int y = 0; y < m.getHeight(); y++)
                img.setRGB(x, y, m.get(x, y) ? BLACK : WHITE);
        return img;
    }
}
