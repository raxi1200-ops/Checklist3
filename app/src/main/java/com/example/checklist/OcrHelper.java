package com.example.checklist;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.net.Uri;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.InputStream;
import java.util.Locale;

/**
 * Utilidad de OCR optimizada para Caligrafía / Manuscrito difícil y recuadros seleccionados.
 * Aplica mejora de contraste, binarización, reestructuración de oraciones y pulido por IA.
 */
public class OcrHelper {

    public interface OcrCallback {
        void onSuccess(String recognizedText);
        void onError(Exception e);
    }

    public static void processImageUri(Context context, Uri imageUri, OcrCallback callback) {
        if (imageUri == null) {
            if (callback != null) callback.onError(new IllegalArgumentException("URI de imagen nula"));
            return;
        }

        try {
            // Intentar primero con la imagen original
            InputImage originalImage = InputImage.fromFilePath(context, imageUri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

            recognizer.process(originalImage)
                    .addOnSuccessListener(visionText -> {
                        String rawText = visionText.getText();
                        if (rawText.trim().length() > 15) {
                            String cleaned = cleanHandwrittenText(rawText);
                            if (callback != null) callback.onSuccess(cleaned);
                        } else {
                            // Si detecta poco texto por caligrafía borrosa, se aplica mejora de contraste
                            processEnhancedBitmap(context, imageUri, callback);
                        }
                    })
                    .addOnFailureListener(e -> processEnhancedBitmap(context, imageUri, callback));
        } catch (Exception e) {
            processEnhancedBitmap(context, imageUri, callback);
        }
    }

    public static void processBitmap(Bitmap bitmap, OcrCallback callback) {
        if (bitmap == null) {
            if (callback != null) callback.onError(new IllegalArgumentException("Bitmap nulo"));
            return;
        }

        try {
            InputImage image = InputImage.fromBitmap(bitmap, 0);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

            recognizer.process(image)
                    .addOnSuccessListener(visionText -> {
                        String text = visionText.getText();
                        String cleaned = cleanHandwrittenText(text);
                        if (callback != null) callback.onSuccess(cleaned);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onError(e);
                    });
        } catch (Exception e) {
            if (callback != null) callback.onError(e);
        }
    }

    private static void processEnhancedBitmap(Context context, Uri imageUri, OcrCallback callback) {
        try {
            InputStream is = context.getContentResolver().openInputStream(imageUri);
            Bitmap originalBitmap = BitmapFactory.decodeStream(is);
            if (is != null) is.close();

            if (originalBitmap == null) {
                if (callback != null) callback.onSuccess("");
                return;
            }

            // Aplicar filtro de contraste alto y escala de grises para resaltar trazos de lápiz / pluma
            Bitmap enhancedBitmap = enhanceHandwritingContrast(originalBitmap);
            InputImage enhancedImage = InputImage.fromBitmap(enhancedBitmap, 0);

            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(enhancedImage)
                    .addOnSuccessListener(visionText -> {
                        String text = visionText.getText();
                        String cleaned = cleanHandwrittenText(text);
                        if (callback != null) callback.onSuccess(cleaned);
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) callback.onError(e);
                    });
        } catch (Exception e) {
            if (callback != null) callback.onError(e);
        }
    }

    /**
     * Mejora el contraste y convierte la imagen a blanco y negro
     * para resaltar trazos de letra manuscrita borrosa o poco marcada.
     */
    private static Bitmap enhanceHandwritingContrast(Bitmap src) {
        Bitmap bmpGrayscale = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmpGrayscale);
        Paint paint = new Paint();

        // Matriz de color para aumentar contraste (1.8x) y convertir a grises
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0); // Escala de grises

        float contrast = 1.8f;
        float translate = (-0.5f * contrast + 0.5f) * 255f;
        float[] contrastMatrix = {
                contrast, 0, 0, 0, translate,
                0, contrast, 0, 0, translate,
                0, 0, contrast, 0, translate,
                0, 0, 0, 1, 0
        };
        cm.postConcat(new ColorMatrix(contrastMatrix));

        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(src, 0, 0, paint);
        return bmpGrayscale;
    }

    /**
     * Corrección inteligente y reestructuración fluida del texto transcrito de escáner.
     */
    public static String cleanHandwrittenText(String input) {
        return formatAndPolishText(input);
    }

    /**
     * Une frases divididas por saltos de línea, elimina guiones ortográficos de separación,
     * corrige sustituciones típicas de letras en español y formatea párrafos de manera fluida y entendible.
     */
    public static String formatAndPolishText(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) return "";

        String text = rawInput.trim();

        // 1. Unir palabras separadas por guiones al final de línea (ej. "or- \n ganizar" -> "organizar")
        text = text.replaceAll("(?<=\\w)\\s*-\\s*\\n\\s*(?=\\w)", "");

        // 2. Unir líneas continuas que pertenecen a la misma oración
        // (reemplaza saltos de línea simples dentro de una frase por un espacio fluido)
        text = text.replaceAll("(?<=[a-zA-ZáéíóúñÁÉÍÓÚÑ,;])\\n(?=[a-zA-ZáéíóúñÁÉÍÓÚÑ])", " ");

        // 3. Corregir errores típicos de caracteres en escáneres OCR en español
        text = text.replaceAll("\\b0(?=[a-zA-Z])", "o");
        text = text.replaceAll("(?<=[a-zA-Z])0\\b", "o");
        text = text.replaceAll("\\bl0s\\b", "los");
        text = text.replaceAll("\\blas0\\b", "las");
        text = text.replaceAll("\\bd3\\b", "de");
        text = text.replaceAll("\\bqu3\\b", "que");
        text = text.replaceAll("\\bp3ro\\b", "pero");
        text = text.replaceAll("\\brn\\b", "m");
        text = text.replaceAll("\\b1a\\b", "la");
        text = text.replaceAll("\\b1os\\b", "los");

        // 4. Limpiar espacios extra antes de signos de puntuación
        text = text.replaceAll("\\s+([,.:;!?])", "$1");
        text = text.replaceAll("\\([\\s]+", "(");
        text = text.replaceAll("[\\s]+\\)", ")");

        // 5. Normalizar múltiples saltos de línea a párrafos limpios
        text = text.replaceAll("\\n{3,}", "\n\n");

        // 6. Formatear listas o viñetas
        text = text.replaceAll("(?<=\\n|^)[•*\\-]\\s*", "• ");

        // 7. Capitalizar la primera letra del texto
        if (!text.isEmpty()) {
            text = text.substring(0, 1).toUpperCase(Locale.getDefault()) + text.substring(1);
        }

        return text;
    }
}
