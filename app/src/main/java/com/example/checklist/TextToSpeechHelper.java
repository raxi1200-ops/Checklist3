package com.example.checklist;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;

import java.util.Locale;

/**
 * Utilidad de Text-to-Speech (TTS) 100% offline para reproducir en voz alta
 * el contenido de las notas y tareas creadas por el usuario.
 */
public class TextToSpeechHelper {
    private static TextToSpeech tts;
    private static boolean isInitialized = false;

    public static void speak(Context context, String text) {
        if (text == null || text.trim().isEmpty()) return;

        Context appContext = context.getApplicationContext();
        if (tts == null) {
            tts = new TextToSpeech(appContext, status -> {
                if (status == TextToSpeech.SUCCESS) {
                    int result = tts.setLanguage(Locale.forLanguageTag("es-ES"));
                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts.setLanguage(Locale.getDefault());
                    }
                    isInitialized = true;
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
                } else {
                    Toast.makeText(appContext, "No se pudo iniciar el reproductor de voz", Toast.LENGTH_SHORT).show();
                }
            });
        } else if (isInitialized) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
        }
    }

    public static void stop() {
        if (tts != null) {
            tts.stop();
        }
    }

    public static void shutdown() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
            isInitialized = false;
        }
    }
}
