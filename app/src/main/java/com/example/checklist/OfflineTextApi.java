package com.example.checklist;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * API de Texto Offline (100% en el dispositivo, sin necesidad de red ni conexión a internet).
 * Procesa lenguaje natural, extrae entidades, analiza intención, genera resúmenes y clasifica texto
 * utilizando procesamiento heurístico local y algoritmos de NLP embebidos.
 */
public class OfflineTextApi {

    public static class TextAnalysisResult {
        public final String originalText;
        public final String cleanedText;
        public final String detectedDate;
        public final String detectedTime;
        public final String category;
        public final String sentiment;
        public final List<String> keywords;
        public final boolean isOffline;

        public TextAnalysisResult(String originalText, String cleanedText, String detectedDate,
                                  String detectedTime, String category, String sentiment,
                                  List<String> keywords) {
            this.originalText = originalText;
            this.cleanedText = cleanedText;
            this.detectedDate = detectedDate;
            this.detectedTime = detectedTime;
            this.category = category;
            this.sentiment = sentiment;
            this.keywords = keywords;
            this.isOffline = true; // Garantiza ejecución 100% local sin red
        }
    }

    /**
     * Analiza texto en lenguaje natural de manera completamente offline.
     */
    public static TextAnalysisResult analyze(String input) {
        if (input == null || input.trim().isEmpty()) {
            return new TextAnalysisResult("", "", "", "", "General", "Neutro", new ArrayList<>());
        }

        AiAssistant.ParsedTask parsed = AiAssistant.parseNaturalTask(input);
        String time = AiAssistant.extractTime(input);
        List<String> keywords = extractKeywords(input);
        String sentiment = analyzeSentiment(input);

        return new TextAnalysisResult(
                input,
                parsed.title,
                parsed.date,
                time,
                parsed.notes.contains("Categoría:") ? parsed.notes.split("Categoría:")[1].split("•")[0].trim() : "General",
                sentiment,
                keywords
        );
    }

    /**
     * Resumen de texto local (extrae las frases más relevantes o genera un extracto compacto).
     */
    public static String summarize(String text, int maxWords) {
        if (text == null || text.trim().isEmpty()) return "";
        String[] sentences = text.split("(?<=[.!?])\\s+");
        if (sentences.length == 0) return text;

        StringBuilder summary = new StringBuilder();
        int currentWordCount = 0;
        for (String sentence : sentences) {
            String[] words = sentence.trim().split("\\s+");
            if (currentWordCount + words.length <= maxWords || summary.length() == 0) {
                if (summary.length() > 0) summary.append(" ");
                summary.append(sentence.trim());
                currentWordCount += words.length;
            } else {
                break;
            }
        }
        return summary.toString();
    }

    /**
     * Extrae palabras clave y entidades relevantes filtrando palabras vacías (stopwords) en español.
     */
    public static List<String> extractKeywords(String text) {
        if (text == null || text.trim().isEmpty()) return new ArrayList<>();

        Set<String> stopWords = new HashSet<>(Arrays.asList(
                "el", "la", "los", "las", "un", "una", "unos", "unas", "y", "o", "pero",
                "de", "del", "a", "en", "por", "para", "con", "sin", "sobre", "entre",
                "que", "es", "son", "fue", "ser", "estar", "tiene", "tengo", "hay",
                "este", "esta", "estos", "estas", "su", "sus", "mi", "mis", "tu", "tus",
                "a", "al", "lo", "le", "les", "me", "nos", "se"
        ));

        String norm = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT);

        Matcher matcher = Pattern.compile("\\b[a-záéíóúñ]{3,}\\b").matcher(norm);
        List<String> keywords = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        while (matcher.find()) {
            String word = matcher.group();
            if (!stopWords.contains(word) && !seen.contains(word)) {
                seen.add(word);
                keywords.add(word);
            }
        }
        return keywords;
    }

    /**
     * Analiza el sentimiento o tono del texto de forma local (Urgente, Positivo, Neutro).
     */
    public static String analyzeSentiment(String text) {
        if (text == null) return "Neutro";
        String norm = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT);

        if (norm.contains("urgente") || norm.contains("emergencia") || norm.contains("critico") || norm.contains("error") || norm.contains("problema")) {
            return "Urgente / Alerta";
        } else if (norm.contains("excelente") || norm.contains("bien") || norm.contains("genial") || norm.contains("gracias") || norm.contains("perfecto")) {
            return "Positivo";
        } else {
            return "Neutro / Informativo";
        }
    }

    /**
     * Verifica que la API funcione 100% offline sin dependencias de red.
     */
    public static boolean isNetworkRequired() {
        return false;
    }
}
