package com.example.checklist;

import android.content.Context;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Motor de consultas inteligentes por IA (100% offline).
 * Permite buscar, filtrar y estructurar notas y tareas mediante preguntas en lenguaje natural
 * (ej. "dime las notas urgentes del 24 de diciembre", "¿qué tengo hoy?", etc.).
 */
public class AiQueryEngine {

    public static class QueryResult {
        public final String answerText;
        public final List<Task> matchingTasks;

        public QueryResult(String answerText, List<Task> matchingTasks) {
            this.answerText = answerText;
            this.matchingTasks = matchingTasks;
        }
    }

    public static QueryResult queryTasks(Context context, String userQuery) {
        if (userQuery == null || userQuery.trim().isEmpty()) {
            return new QueryResult("Por favor, dime qué notas o fechas quieres que busque.", new ArrayList<>());
        }

        List<Task> allTasks = TaskStorage.loadTasks(context);
        if (allTasks.isEmpty()) {
            return new QueryResult("No tienes ninguna nota creada todavía.", new ArrayList<>());
        }

        String queryLower = userQuery.toLowerCase(Locale.ROOT);

        // Parseamos fecha y urgencia
        AiAssistant.ParsedTask parsedQuery = AiAssistant.parseNaturalTask(userQuery);
        String targetDate = parsedQuery.date;

        boolean isAskingForUrgent = queryLower.contains("urgente")
                || queryLower.contains("alta")
                || queryLower.contains("importante")
                || queryLower.contains("critico");

        boolean isAskingForToday = queryLower.contains("hoy");
        boolean isAskingForTomorrow = queryLower.contains("mañana") || queryLower.contains("manana");

        String effectiveDate = targetDate;
        if (isAskingForToday) {
            effectiveDate = TaskStorage.getTodayFormatted();
        } else if (isAskingForTomorrow) {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_YEAR, 1);
            effectiveDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(cal.getTime());
        }

        // Si el usuario especificó un mes por nombre (ej. "24 de diciembre"), AiAssistant ya detecta la fecha correcta.
        List<Task> matching = new ArrayList<>();
        for (Task t : allTasks) {
            boolean matchesDate = (effectiveDate == null || effectiveDate.isEmpty() || t.getDate().equals(effectiveDate));
            boolean matchesPriority = (!isAskingForUrgent || t.getPriorityColor() == TaskDialogHelper.COLOR_HIGH);

            // Si el texto menciona explícitamente la fecha o prioridad
            if (matchesDate && matchesPriority) {
                matching.add(t);
            }
        }

        // Si no encontró coincidencia estricta pero el usuario buscaba urgentes generales
        if (matching.isEmpty() && isAskingForUrgent) {
            for (Task t : allTasks) {
                if (t.getPriorityColor() == TaskDialogHelper.COLOR_HIGH) {
                    matching.add(t);
                }
            }
        }

        StringBuilder answer = new StringBuilder();
        if (matching.isEmpty()) {
            answer.append("No encontré notas ");
            if (isAskingForUrgent) answer.append("urgentes ");
            if (effectiveDate != null && !effectiveDate.isEmpty()) {
                answer.append("para la fecha ").append(effectiveDate);
            } else {
                answer.append("que coincidan con tu búsqueda");
            }
            answer.append(".");
        } else {
            answer.append("Encontré ").append(matching.size()).append(matching.size() == 1 ? " nota" : " notas");
            if (isAskingForUrgent) answer.append(" urgentes");
            if (effectiveDate != null && !effectiveDate.isEmpty()) {
                answer.append(" para el ").append(effectiveDate);
            }
            answer.append(":\n");

            int idx = 1;
            for (Task t : matching) {
                answer.append("\n").append(idx++).append(". ").append(t.getTitle());
                if (t.getTime() != null && !t.getTime().trim().isEmpty()) {
                    answer.append(" a las ").append(t.getTime());
                }
                if (t.getDescription() != null && !t.getDescription().trim().isEmpty()) {
                    answer.append(" (").append(t.getDescription()).append(")");
                }
            }
        }

        return new QueryResult(answer.toString(), matching);
    }
}
