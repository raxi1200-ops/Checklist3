package com.example.checklist;

import android.content.Context;

import java.text.Normalizer;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AiAssistant {

    private static final Map<String, Integer> SPANISH_MONTHS = new HashMap<>();
    static {
        SPANISH_MONTHS.put("enero", Calendar.JANUARY);
        SPANISH_MONTHS.put("ene", Calendar.JANUARY);
        SPANISH_MONTHS.put("febrero", Calendar.FEBRUARY);
        SPANISH_MONTHS.put("feb", Calendar.FEBRUARY);
        SPANISH_MONTHS.put("marzo", Calendar.MARCH);
        SPANISH_MONTHS.put("mar", Calendar.MARCH);
        SPANISH_MONTHS.put("abril", Calendar.APRIL);
        SPANISH_MONTHS.put("abr", Calendar.APRIL);
        SPANISH_MONTHS.put("mayo", Calendar.MAY);
        SPANISH_MONTHS.put("may", Calendar.MAY);
        SPANISH_MONTHS.put("junio", Calendar.JUNE);
        SPANISH_MONTHS.put("jun", Calendar.JUNE);
        SPANISH_MONTHS.put("julio", Calendar.JULY);
        SPANISH_MONTHS.put("jul", Calendar.JULY);
        SPANISH_MONTHS.put("agosto", Calendar.AUGUST);
        SPANISH_MONTHS.put("ago", Calendar.AUGUST);
        SPANISH_MONTHS.put("septiembre", Calendar.SEPTEMBER);
        SPANISH_MONTHS.put("setiembre", Calendar.SEPTEMBER);
        SPANISH_MONTHS.put("sept", Calendar.SEPTEMBER);
        SPANISH_MONTHS.put("sep", Calendar.SEPTEMBER);
        SPANISH_MONTHS.put("octubre", Calendar.OCTOBER);
        SPANISH_MONTHS.put("oct", Calendar.OCTOBER);
        SPANISH_MONTHS.put("noviembre", Calendar.NOVEMBER);
        SPANISH_MONTHS.put("nov", Calendar.NOVEMBER);
        SPANISH_MONTHS.put("diciembre", Calendar.DECEMBER);
        SPANISH_MONTHS.put("dic", Calendar.DECEMBER);
    }

    public static class ParsedTask {
        public final String title;
        public final String notes;
        public final int priorityColor;
        public final String priorityLabel;
        public final String date;
        public final String time;
        public final boolean isAppointment;
        public final boolean hasExplicitDate;
        public final String detectedSummary;

        public ParsedTask(String title, String notes, int priorityColor, String priorityLabel,
                          String date, String time, boolean isAppointment, boolean hasExplicitDate,
                          String detectedSummary) {
            this.title = title;
            this.notes = notes;
            this.priorityColor = priorityColor;
            this.priorityLabel = priorityLabel;
            this.date = date;
            this.time = time != null ? time : "";
            this.isAppointment = isAppointment;
            this.hasExplicitDate = hasExplicitDate;
            this.detectedSummary = detectedSummary;
        }

        public ParsedTask withTime(String newTime) {
            String cleanTime = newTime != null ? newTime.trim() : "";
            String updatedSummary = "Prioridad " + priorityLabel + " • " + date
                    + (cleanTime.isEmpty() ? "" : " • " + cleanTime);
            return new ParsedTask(title, notes, priorityColor, priorityLabel, date,
                    cleanTime, isAppointment, hasExplicitDate, updatedSummary);
        }
    }

    public static class Suggestion {
        public final String title;
        public final String description;
        public final int priorityColor;
        public final String chipLabel;
        public final String targetDate;
        public final boolean isRescheduleAction;

        public Suggestion(String title, String description, int priorityColor, String chipLabel,
                          String targetDate, boolean isRescheduleAction) {
            this.title = title;
            this.description = description;
            this.priorityColor = priorityColor;
            this.chipLabel = chipLabel;
            this.targetDate = targetDate;
            this.isRescheduleAction = isRescheduleAction;
        }
    }

    public static ParsedTask parseNaturalTask(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) {
            String today = TaskStorage.getTodayFormatted();
            return new ParsedTask("", "", TaskDialogHelper.COLOR_LOW, "Normal", today, "", false, false, "");
        }

        String original = rawInput.trim();
        String norm = normalize(original);

        // 1. Detectar fecha
        Calendar targetCal = Calendar.getInstance();
        String detectedDateLabel = "Hoy";
        boolean dateFound = false;

        if (norm.contains("pasado manana")) {
            targetCal.add(Calendar.DAY_OF_YEAR, 2);
            detectedDateLabel = "Pasado mañana";
            dateFound = true;
        } else if (norm.contains("manana")) {
            targetCal.add(Calendar.DAY_OF_YEAR, 1);
            detectedDateLabel = "Mañana";
            dateFound = true;
        } else if (norm.contains("hoy")) {
            detectedDateLabel = "Hoy";
            dateFound = true;
        }

        // Fecha con nombre de mes en español: ej. "24 de diciembre" o "el 24 de diciembre de 2026"
        if (!dateFound) {
            Matcher monthMatcher = Pattern.compile(
                    "\\b(?:el\\s+)?(\\d{1,2})\\s+(?:de\\s+)?(enero|ene|febrero|feb|marzo|mar|abril|abr|mayo|may|junio|jun|julio|jul|agosto|ago|septiembre|setiembre|sept|sep|octubre|oct|noviembre|nov|diciembre|dic)(?:\\s+(?:de|del)\\s+(\\d{4}))?\\b"
            ).matcher(norm);
            if (monthMatcher.find()) {
                String dayStr = monthMatcher.group(1);
                String monthName = monthMatcher.group(2);
                String yearStr = monthMatcher.group(3);
                Integer monthIdx = monthName != null ? SPANISH_MONTHS.get(monthName) : null;
                if (dayStr != null && monthIdx != null) {
                    try {
                        int d = Integer.parseInt(dayStr);
                        int currentYear = targetCal.get(Calendar.YEAR);
                        int y = yearStr != null ? Integer.parseInt(yearStr) : currentYear;
                        if (d >= 1 && d <= 31) {
                            Calendar candidate = Calendar.getInstance();
                            candidate.set(Calendar.YEAR, y);
                            candidate.set(Calendar.MONTH, monthIdx);
                            candidate.set(Calendar.DAY_OF_MONTH, d);
                            if (yearStr == null && isBeforeStartOfToday(candidate)) {
                                candidate.add(Calendar.YEAR, 1);
                            }
                            targetCal = candidate;
                            detectedDateLabel = d + " de " + getMonthDisplayName(monthIdx);
                            dateFound = true;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        // Día de la semana (lunes..domingo)
        if (!dateFound) {
            int weekday = detectWeekday(norm);
            if (weekday != -1) {
                int currentDay = targetCal.get(Calendar.DAY_OF_WEEK);
                int diff = (weekday - currentDay + 7) % 7;
                if (diff == 0) diff = 7;
                targetCal.add(Calendar.DAY_OF_YEAR, diff);
                detectedDateLabel = getWeekdayName(weekday);
                dateFound = true;
            }
        }

        // Fecha numérica dd/MM o dd/MM/yyyy
        if (!dateFound) {
            Matcher dateMatcher = Pattern.compile("\\b(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?\\b").matcher(norm);
            if (dateMatcher.find()) {
                String g1 = dateMatcher.group(1);
                String g2 = dateMatcher.group(2);
                String g3 = dateMatcher.group(3);
                if (g1 != null && g2 != null) {
                    try {
                        int d = Integer.parseInt(g1);
                        int m = Integer.parseInt(g2) - 1;
                        int y = g3 != null ? Integer.parseInt(g3) : targetCal.get(Calendar.YEAR);
                        if (d >= 1 && d <= 31 && m >= 0 && m <= 11) {
                            targetCal.set(y, m, d);
                            detectedDateLabel = String.format(Locale.getDefault(), "%02d/%02d/%04d", d, m + 1, y);
                            dateFound = true;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        String formattedDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                .format(targetCal.getTime());

        // 2. Detectar hora
        String detectedTime = extractTime(original);

        // 3. Detectar si es una cita o evento
        boolean isAppointment = containsAny(norm, "cita", "consulta", "veterinario", "dentista",
                "medico", "doctor", "reunion", "junta", "entrevista");

        // 4. Detectar prioridad
        int priorityColor = TaskDialogHelper.COLOR_LOW;
        String priorityLabel = "Normal";
        if (containsAny(norm, "urgente", "emergencia", "importante", "prioridad alta", "prioridad 3",
                "critico", "critica", "examen", "entrega", "medico", "doctor", "pagar", "hoy mismo")) {
            priorityColor = TaskDialogHelper.COLOR_HIGH;
            priorityLabel = "Alta";
        } else if (isAppointment || containsAny(norm, "prioridad media", "prioridad 2", "pronto",
                "revisar", "estudiar", "proyecto", "llamar", "enviar", "tarea", "trabajo")) {
            priorityColor = TaskDialogHelper.COLOR_MEDIUM;
            priorityLabel = "Media";
        }

        // 5. Categoría para notas
        String category = detectCategory(norm);

        // 6. Limpiar título conservando acentos del texto original
        String cleanedTitle = cleanTaskTitle(original, isAppointment);
        if (cleanedTitle.isEmpty()) {
            cleanedTitle = capitalizeFirst(original);
        }

        // 7. Construir notas inteligentes
        List<String> noteParts = new ArrayList<>();
        if (isAppointment) {
            noteParts.add("Tipo: Cita programada");
        }
        if (category != null) {
            noteParts.add("Categoría: " + category);
        }
        String notes = String.join(" • ", noteParts);

        String summary = "Prioridad " + priorityLabel + " • "
                + (dateFound ? detectedDateLabel + " (" + formattedDate + ")" : "Hoy (" + formattedDate + ")")
                + (!detectedTime.isEmpty() ? " • " + detectedTime : "");

        return new ParsedTask(cleanedTitle, notes, priorityColor, priorityLabel,
                formattedDate, detectedTime, isAppointment, dateFound, summary);
    }

    public static String extractTime(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) return "";
        String norm = normalize(rawInput);

        if (norm.contains("mediodia")) {
            return "12:00 pm";
        }

        // Ej: "2 de la tarde", "8 de la noche", "9 de la manana"
        Matcher periodMatcher = Pattern.compile(
                "\\b(?:a las\\s+)?(\\d{1,2})(?::(\\d{2}))?\\s+de la\\s+(manana|tarde|noche)\\b"
        ).matcher(norm);
        if (periodMatcher.find()) {
            String hStr = periodMatcher.group(1);
            String mStr = periodMatcher.group(2);
            String period = periodMatcher.group(3);
            if (hStr != null && period != null) {
                int min = mStr != null ? Integer.parseInt(mStr) : 0;
                String amPm = period.equals("manana") ? "am" : "pm";
                return String.format(Locale.getDefault(), "%s:%02d %s", hStr, min, amPm);
            }
        }

        // Ej: "a las 2 pm", "2:30 pm", "2 p.m."
        Matcher amPmMatcher = Pattern.compile(
                "\\b(?:a las\\s+)?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|a\\.m\\.|p\\.m\\.)\\b"
        ).matcher(norm);
        if (amPmMatcher.find()) {
            String hStr = amPmMatcher.group(1);
            String mStr = amPmMatcher.group(2);
            String suffix = amPmMatcher.group(3);
            if (hStr != null && suffix != null) {
                int min = mStr != null ? Integer.parseInt(mStr) : 0;
                String cleanSuffix = suffix.replace(".", "").toLowerCase(Locale.ROOT);
                return String.format(Locale.getDefault(), "%s:%02d %s", hStr, min, cleanSuffix);
            }
        }

        // Ej: "a las 14:30" o "14:30" o "a las 2"
        Matcher twentyFourMatcher = Pattern.compile("\\b(?:a las\\s+)?(\\d{1,2}):(\\d{2})\\b").matcher(norm);
        if (twentyFourMatcher.find()) {
            String hStr = twentyFourMatcher.group(1);
            String mStr = twentyFourMatcher.group(2);
            if (hStr != null && mStr != null) {
                int h = Integer.parseInt(hStr);
                int m = Integer.parseInt(mStr);
                if (h >= 0 && h <= 23 && m >= 0 && m <= 59) {
                    return formatHour24ToDisplay(h, m);
                }
            }
        }

        Matcher bareHourMatcher = Pattern.compile("\\ba las\\s+(\\d{1,2})\\b").matcher(norm);
        if (bareHourMatcher.find()) {
            String hStr = bareHourMatcher.group(1);
            if (hStr != null) {
                int h = Integer.parseInt(hStr);
                if (h >= 0 && h <= 23) {
                    return formatHour24ToDisplay(h, 0);
                }
            }
        }

        return "";
    }

    public static String formatHour24ToDisplay(int hour24, int minute) {
        if (hour24 >= 13 && hour24 <= 23) {
            return String.format(Locale.getDefault(), "%d:%02d pm", hour24 - 12, minute);
        } else if (hour24 == 12) {
            return String.format(Locale.getDefault(), "12:%02d pm", minute);
        } else if (hour24 == 0) {
            return String.format(Locale.getDefault(), "12:%02d am", minute);
        }
        return String.format(Locale.getDefault(), "%d:%02d", hour24, minute);
    }

    public static List<Suggestion> generateSuggestions(Context context) {
        List<Suggestion> suggestions = new ArrayList<>();
        List<Task> allTasks = TaskStorage.loadTasks(context);
        String today = TaskStorage.getTodayFormatted();
        List<Task> todayTasks = TaskStorage.getTasksByDate(context, today);

        int overdueCount = 0;
        Task topHighPriorityToday = null;
        int completedToday = 0;

        for (Task t : allTasks) {
            if (!t.isCompleted() && isDateBeforeToday(t.getDate())) {
                overdueCount++;
            }
        }

        for (Task t : todayTasks) {
            if (t.isCompleted()) {
                completedToday++;
            } else if (t.getPriorityColor() == TaskDialogHelper.COLOR_HIGH && topHighPriorityToday == null) {
                topHighPriorityToday = t;
            }
        }

        if (overdueCount > 0) {
            suggestions.add(new Suggestion(
                    "Reagendar " + overdueCount + (overdueCount == 1 ? " tarea atrasada" : " tareas atrasadas") + " para hoy",
                    "Detecté pendientes de días anteriores. Moverlos a hoy te ayuda a retomar el control.",
                    TaskDialogHelper.COLOR_HIGH,
                    "Reorganizar",
                    today,
                    true
            ));
        }

        if (topHighPriorityToday != null) {
            suggestions.add(new Suggestion(
                    "Bloque de enfoque (25 min): " + topHighPriorityToday.getTitle(),
                    "Sesión Pomodoro sugerida por IA para avanzar en tu tarea más urgente de hoy.",
                    TaskDialogHelper.COLOR_HIGH,
                    "25 min",
                    today,
                    false
            ));
        }

        int dailyGoal = TaskStorage.getDailyGoal(context);
        int remainingForGoal = dailyGoal - completedToday;
        if (!todayTasks.isEmpty() && remainingForGoal > 0 && remainingForGoal <= 2) {
            suggestions.add(new Suggestion(
                    "Cierre de meta diaria (faltan " + remainingForGoal + ")",
                    "Estás muy cerca de cumplir tu meta de " + dailyGoal + " tareas hoy.",
                    TaskDialogHelper.COLOR_MEDIUM,
                    "Meta diaria",
                    today,
                    false
            ));
        }

        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (todayTasks.isEmpty()) {
            if (hour < 12) {
                suggestions.add(new Suggestion(
                        "Definir las 3 prioridades clave de hoy",
                        "Sugerido por IA según tu objetivo: " + TaskStorage.getUserRole(context),
                        TaskDialogHelper.COLOR_MEDIUM,
                        "Mañana",
                        today,
                        false
                ));
            } else if (hour < 19) {
                suggestions.add(new Suggestion(
                        "Sesión de Concentración Profunda (45 min)",
                        "Bloque sin distracciones para avanzar en tus pendientes de la tarde.",
                        TaskDialogHelper.COLOR_LOW,
                        "Enfoque",
                        today,
                        false
                ));
            } else {
                suggestions.add(new Suggestion(
                        "Planificar objetivos de mañana",
                        "Deja listas 2 o 3 tareas clave para empezar mañana con claridad.",
                        TaskDialogHelper.COLOR_LOW,
                        "Cierre del día",
                        getTomorrowFormatted(),
                        false
                ));
            }
        }

        suggestions.add(new Suggestion(
                "Revisión rápida de pendientes y notas (10 min)",
                "Sugerencia de IA para mantener tu lista limpia y priorizada.",
                TaskDialogHelper.COLOR_LOW,
                "10 min",
                today,
                false
        ));

        return suggestions;
    }

    public static int rescheduleOverdueTasksToToday(Context context) {
        List<Task> allTasks = TaskStorage.loadTasks(context);
        String today = TaskStorage.getTodayFormatted();
        int moved = 0;
        for (Task t : allTasks) {
            if (!t.isCompleted() && isDateBeforeToday(t.getDate())) {
                t.setDate(today);
                moved++;
            }
        }
        if (moved > 0) {
            TaskStorage.saveTasks(context, allTasks);
        }
        return moved;
    }

    public static String generateProductivityInsight(Context context) {
        List<Task> all = TaskStorage.loadTasks(context);
        if (all.isEmpty()) {
            return "Aún no tengo suficientes datos para analizar tu ritmo. Crea tu primera tarea o cita (ej. «Cita para el 24 de diciembre llevar a mi gato al veterinario a las 2 pm») y la organizaré por ti.";
        }

        String today = TaskStorage.getTodayFormatted();
        List<Task> todayTasks = TaskStorage.getTasksByDate(context, today);

        int totalPending = 0;
        int highPending = 0;
        int overdue = 0;
        int completedToday = 0;

        for (Task t : all) {
            if (!t.isCompleted()) {
                totalPending++;
                if (t.getPriorityColor() == TaskDialogHelper.COLOR_HIGH) highPending++;
                if (isDateBeforeToday(t.getDate())) overdue++;
            }
        }
        for (Task t : todayTasks) {
            if (t.isCompleted()) completedToday++;
        }

        int goal = TaskStorage.getDailyGoal(context);
        int streak = TaskStorage.calculateStreakDays(context);
        String userName = TaskStorage.getUserName(context);

        StringBuilder sb = new StringBuilder();
        sb.append("Hola ").append(userName).append(", ");

        if (overdue > 0) {
            sb.append("tienes ").append(overdue)
                    .append(overdue == 1 ? " tarea atrasada" : " tareas atrasadas")
                    .append(" de fechas anteriores. Te recomiendo reagendarla(s) para hoy o dividirla(s) en pasos pequeños.\n\n");
        } else if (highPending > 0) {
            sb.append("tienes ").append(highPending)
                    .append(highPending == 1 ? " tarea de prioridad alta" : " tareas de prioridad alta")
                    .append(" pendiente(s). Atacar primero lo rojo liberará más carga mental.\n\n");
        } else if (totalPending == 0) {
            sb.append("¡llevas el 100% de tus tareas al día! Es un gran momento para planear los objetivos de mañana.\n\n");
        } else {
            sb.append("tu lista está bien equilibrada con ").append(totalPending)
                    .append(" pendiente(s) de prioridad media/normal.\n\n");
        }

        if (completedToday >= goal) {
            sb.append("Meta diaria superada: completaste ").append(completedToday).append(" de ").append(goal).append(" tareas hoy.");
        } else {
            sb.append("Avance de hoy: ").append(completedToday).append("/").append(goal)
                    .append(" tareas hacia tu meta diaria");
            if (streak > 0) {
                sb.append(" (racha actual: ").append(streak).append(streak == 1 ? " día)." : " días).");
            } else {
                sb.append(".");
            }
        }

        return sb.toString();
    }

    private static String cleanTaskTitle(String original, boolean isAppointment) {
        String cleaned = original;
        // Quitar frases introductorias comunes
        cleaned = cleaned.replaceAll("(?i)^\\s*(recu[eé]rdame|anota|agrega|agregar|crea|crear|agenda|agendar|programa|programar|tengo que|necesito|debo|por favor)\\s+", "");
        // Quitar fechas con mes en español ("para el 24 de diciembre", "el 24 de diciembre de 2026")
        cleaned = cleaned.replaceAll("(?i)\\b(?:para\\s+el\\s+|para\\s+|el\\s+|del\\s+)?\\d{1,2}\\s+(?:de\\s+)?(?:enero|ene|febrero|feb|marzo|mar|abril|abr|mayo|may|junio|jun|julio|jul|agosto|ago|septiembre|setiembre|sept|sep|octubre|oct|noviembre|nov|diciembre|dic)(?:\\s+(?:de|del)\\s+\\d{4})?\\b", " ");
        // Quitar fechas relativas y numéricas
        cleaned = cleaned.replaceAll("(?i)\\b(pasado ma[nñ]ana|ma[nñ]ana|hoy mismo|hoy|urgente|muy importante|importante|prioridad alta|prioridad media|prioridad baja|prioridad [123]|cuando pueda|despu[eé]s|opcional)\\b", " ");
        cleaned = cleaned.replaceAll("(?i)\\b(?:para\\s+el\\s+|para\\s+|el\\s+)?(lunes|martes|mi[eé]rcoles|jueves|viernes|s[aá]bado|domingo)\\b", " ");
        cleaned = cleaned.replaceAll("(?i)\\b(?:para\\s+|el\\s+)?\\d{1,2}/\\d{1,2}(?:/\\d{4})?\\b", " ");
        // Quitar expresiones de hora
        cleaned = cleaned.replaceAll("(?i)\\b(?:a\\s+las\\s+)?\\d{1,2}(?::\\d{2})?\\s+de\\s+la\\s+(?:ma[nñ]ana|tarde|noche)\\b", " ");
        cleaned = cleaned.replaceAll("(?i)\\b(?:a\\s+las\\s+)?\\d{1,2}(?::\\d{2})?\\s*(?:am|pm|a\\.m\\.|p\\.m\\.)\\b", " ");
        cleaned = cleaned.replaceAll("(?i)\\ba\\s+las\\s+\\d{1,2}(?::\\d{2})?\\b", " ");
        cleaned = cleaned.replaceAll("(?i)\\ba?\\s*mediod[ií]a\\b", " ");

        cleaned = cleaned.replaceAll("\\s{2,}", " ").replaceAll("^[,.:\\-\\s]+|[,.:\\-\\s]+$", "").trim();

        // Formatear citas de manera natural: "cita llevar a mi gato..." -> "Cita: Llevar a mi gato..."
        if (isAppointment && cleaned.toLowerCase(Locale.ROOT).startsWith("cita")) {
            String rest = cleaned.substring(4).replaceAll("^[:\\s,\\-]+", "").trim();
            if (!rest.isEmpty() && !rest.toLowerCase(Locale.ROOT).startsWith("con ")
                    && !rest.toLowerCase(Locale.ROOT).startsWith("de ")
                    && !rest.toLowerCase(Locale.ROOT).startsWith("médica")
                    && !rest.toLowerCase(Locale.ROOT).startsWith("medica")) {
                return "Cita: " + capitalizeFirst(rest);
            }
        }
        return capitalizeFirst(cleaned);
    }

    private static String detectCategory(String norm) {
        if (containsAny(norm, "veterinario", "mascota", "perro", "gato", "medico", "doctor", "dentista",
                "consulta", "cita", "ejercicio", "correr", "gym", "salud")) {
            return containsAny(norm, "veterinario", "mascota", "perro", "gato") ? "Mascota / Salud" : "Salud";
        }
        if (containsAny(norm, "estudiar", "examen", "clase", "universidad", "escuela", "leer", "libro", "tarea")) {
            return "Estudio";
        }
        if (containsAny(norm, "reunion", "proyecto", "cliente", "correo", "enviar", "informe", "trabajo", "junta")) {
            return "Trabajo";
        }
        if (containsAny(norm, "comprar", "super", "mercado", "pagar", "banco", "factura")) {
            return "Personal / Finanzas";
        }
        return null;
    }

    private static int detectWeekday(String norm) {
        if (norm.contains("lunes")) return Calendar.MONDAY;
        if (norm.contains("martes")) return Calendar.TUESDAY;
        if (norm.contains("miercoles")) return Calendar.WEDNESDAY;
        if (norm.contains("jueves")) return Calendar.THURSDAY;
        if (norm.contains("viernes")) return Calendar.FRIDAY;
        if (norm.contains("sabado")) return Calendar.SATURDAY;
        if (norm.contains("domingo")) return Calendar.SUNDAY;
        return -1;
    }

    private static String getWeekdayName(int dayOfWeek) {
        switch (dayOfWeek) {
            case Calendar.MONDAY: return "Lunes";
            case Calendar.TUESDAY: return "Martes";
            case Calendar.WEDNESDAY: return "Miércoles";
            case Calendar.THURSDAY: return "Jueves";
            case Calendar.FRIDAY: return "Viernes";
            case Calendar.SATURDAY: return "Sábado";
            case Calendar.SUNDAY: return "Domingo";
            default: return "";
        }
    }

    private static String getMonthDisplayName(int month) {
        String[] months = {"enero", "febrero", "marzo", "abril", "mayo", "junio",
                "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"};
        if (month >= 0 && month < months.length) return months[month];
        return "";
    }

    private static boolean isBeforeStartOfToday(Calendar cal) {
        Calendar todayStart = Calendar.getInstance();
        todayStart.set(Calendar.HOUR_OF_DAY, 0);
        todayStart.set(Calendar.MINUTE, 0);
        todayStart.set(Calendar.SECOND, 0);
        todayStart.set(Calendar.MILLISECOND, 0);

        Calendar check = (Calendar) cal.clone();
        check.set(Calendar.HOUR_OF_DAY, 0);
        check.set(Calendar.MINUTE, 0);
        check.set(Calendar.SECOND, 0);
        check.set(Calendar.MILLISECOND, 0);

        return check.before(todayStart);
    }

    private static boolean isDateBeforeToday(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return false;
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        sdf.setLenient(false);
        try {
            Date d = sdf.parse(dateStr);
            Date today = sdf.parse(TaskStorage.getTodayFormatted());
            return d != null && today != null && d.before(today);
        } catch (ParseException e) {
            return false;
        }
    }

    private static String getTomorrowFormatted() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 1);
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(cal.getTime());
    }

    private static boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private static String normalize(String input) {
        String nfd = Normalizer.normalize(input, Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").toLowerCase(Locale.ROOT);
    }

    private static String capitalizeFirst(String text) {
        if (text == null || text.isEmpty()) return "";
        return text.substring(0, 1).toUpperCase(Locale.getDefault()) + text.substring(1);
    }
}
