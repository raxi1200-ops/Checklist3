package com.example.checklist;

import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.RectF;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.io.InputStream;
import java.util.Calendar;
import java.util.Locale;

public class TaskDialogHelper {

    public static final int COLOR_HIGH = Color.parseColor("#EF4444");   // Rojo
    public static final int COLOR_MEDIUM = Color.parseColor("#F59E0B"); // Naranja
    public static final int COLOR_LOW = Color.parseColor("#10B981");    // Verde

    public interface OnCropTextResultListener {
        void onTextCropped(String croppedText);
    }

    public static void showCreateTaskFlow(Context context, String initialTitle, String defaultDate, Runnable onSaved) {
        // Si proviene de dictado por voz, usamos directamente el analizador inteligente de IA
        if (initialTitle != null && !initialTitle.trim().isEmpty()) {
            AiAssistant.ParsedTask parsed = AiAssistant.parseNaturalTask(initialTitle);
            showSmartConfirmDialog(context, parsed, onSaved);
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Nueva Actividad");

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(50, 30, 50, 10);

        final EditText input = new EditText(context);
        input.setHint("Ej: Estudiar mañana urgente 4 pm...");

        TextView tvHintAi = new TextView(context);
        tvHintAi.setText("Tip IA: puedes incluir fecha (hoy, mañana, lunes), hora o 'urgente' y usar Auto-completar IA.");
        tvHintAi.setTextColor(Color.parseColor("#64748B"));
        tvHintAi.setTextSize(12f);
        tvHintAi.setPadding(8, 12, 8, 4);

        container.addView(input);
        container.addView(tvHintAi);
        builder.setView(container);

        builder.setPositiveButton("Siguiente", (dialog, which) -> {
            String taskTitle = input.getText().toString().trim();
            if (!taskTitle.isEmpty()) {
                String targetDate = (defaultDate == null || defaultDate.isEmpty())
                        ? TaskStorage.getTodayFormatted()
                        : defaultDate;
                mostrarDialogoSeleccionPrioridad(context, taskTitle, targetDate, onSaved);
            } else {
                Toast.makeText(context, "La tarea no puede estar vacía", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNeutralButton("✨ Auto IA", (dialog, which) -> {
            String rawText = input.getText().toString().trim();
            if (rawText.isEmpty()) {
                Toast.makeText(context, "Escribe una frase para analizarla con IA", Toast.LENGTH_SHORT).show();
            } else {
                AiAssistant.ParsedTask parsed = AiAssistant.parseNaturalTask(rawText);
                showSmartConfirmDialog(context, parsed, onSaved);
            }
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    public static void showAiAssistantDialog(Context context, Runnable onTasksUpdated) {
        String insight = AiAssistant.generateProductivityInsight(context);

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("✨ Asistente Inteligente");

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 24, 50, 20);

        TextView tvInsight = new TextView(context);
        tvInsight.setText(insight);
        tvInsight.setTextColor(Color.parseColor("#1E293B"));
        tvInsight.setTextSize(14f);
        tvInsight.setPadding(0, 0, 0, 20);

        final EditText etQuickAi = new EditText(context);
        etQuickAi.setHint("Dile a la IA qué agendar (ej. Pagar luz viernes urgente)");

        layout.addView(tvInsight);
        layout.addView(etQuickAi);
        builder.setView(layout);

        builder.setPositiveButton("Agendar con IA", (dialog, which) -> {
            String raw = etQuickAi.getText().toString().trim();
            if (raw.isEmpty()) {
                Toast.makeText(context, "Escribe una actividad para crearla con IA", Toast.LENGTH_SHORT).show();
            } else {
                AiAssistant.ParsedTask parsed = AiAssistant.parseNaturalTask(raw);
                showSmartConfirmDialog(context, parsed, onTasksUpdated);
            }
        });

        builder.setNeutralButton("Reagendar atrasadas", (dialog, which) -> {
            int moved = AiAssistant.rescheduleOverdueTasksToToday(context);
            if (moved > 0) {
                Toast.makeText(context, moved + " tarea(s) movida(s) a hoy", Toast.LENGTH_SHORT).show();
                if (onTasksUpdated != null) onTasksUpdated.run();
            } else {
                Toast.makeText(context, "No tienes tareas atrasadas", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cerrar", null);
        builder.show();
    }

    public static void showPhotoTaskDetailsDialog(Context context, String photoUri, Runnable onSaved) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("📸 Detalle de Nota con Foto");

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 30, 50, 20);

        final ImageView ivPreview = new ImageView(context);
        ivPreview.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 380));
        ivPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        try {
            ivPreview.setImageURI(Uri.parse(photoUri));
        } catch (Exception ignored) {}

        TextView tvStatus = new TextView(context);
        tvStatus.setText("📸 Foto cargada. Presiona un botón para escanear todo o seleccionar un recuadro.");
        tvStatus.setTextColor(Color.parseColor("#4F46E5"));
        tvStatus.setTextSize(13f);
        tvStatus.setPadding(0, 10, 0, 10);

        // Botón para escanear todo el texto de la imagen
        final Button btnScanFull = new Button(context);
        btnScanFull.setText("🔍 Escanear Todo el Texto (OCR)");
        btnScanFull.setAllCaps(false);
        btnScanFull.setBackgroundColor(Color.parseColor("#4F46E5"));
        btnScanFull.setTextColor(Color.WHITE);

        // Botón para seleccionar recuadro a gusto
        final Button btnCropOcr = new Button(context);
        btnCropOcr.setText("📐 Seleccionar Recuadro a Gusto");
        btnCropOcr.setAllCaps(false);
        btnCropOcr.setBackgroundColor(Color.parseColor("#0D9488"));
        btnCropOcr.setTextColor(Color.WHITE);

        // Los campos inician vacíos como solicitó el usuario
        final EditText etTitle = new EditText(context);
        etTitle.setHint("Título del apunte o foto");

        final EditText etNotes = new EditText(context);
        etNotes.setHint("Notas o transcripción...");
        etNotes.setMinLines(3);
        etNotes.setMaxLines(8);

        final String[] selectedDate = { TaskStorage.getTodayFormatted() };
        final Button btnDate = new Button(context);
        btnDate.setText("📅 Fecha: " + selectedDate[0]);
        btnDate.setAllCaps(false);
        btnDate.setOnClickListener(v -> openDatePicker(context, selectedDate[0], pickedDate -> {
            selectedDate[0] = pickedDate;
            btnDate.setText("📅 Fecha: " + pickedDate);
        }));

        final Spinner spPriority = new Spinner(context);
        String[] prioridades = {
                "Prioridad Alta (Rojo)",
                "Prioridad Media (Naranja)",
                "Prioridad Normal (Verde)"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, prioridades);
        spPriority.setAdapter(adapter);

        // Acción al presionar "Escanear Todo el Texto"
        btnScanFull.setOnClickListener(v -> {
            tvStatus.setText("📖 Escaneando texto de la imagen...");
            tvStatus.setTextColor(Color.parseColor("#4F46E5"));

            OcrHelper.processImageUri(context, Uri.parse(photoUri), new OcrHelper.OcrCallback() {
                @Override
                public void onSuccess(String recognizedText) {
                    if (recognizedText.isEmpty()) {
                        tvStatus.setText("ℹ️ No se detectó texto claro en la imagen.");
                        tvStatus.setTextColor(Color.parseColor("#64748B"));
                        return;
                    }

                    etNotes.setText(recognizedText);

                    AiAssistant.ParsedTask parsed = AiAssistant.parseNaturalTask(recognizedText);
                    if (parsed.title != null && !parsed.title.trim().isEmpty()) {
                        etTitle.setText(parsed.title);
                    } else {
                        String firstLine = recognizedText.split("\n")[0].trim();
                        if (firstLine.length() > 30) firstLine = firstLine.substring(0, 30) + "...";
                        etTitle.setText(firstLine);
                    }

                    if (parsed.hasExplicitDate) {
                        selectedDate[0] = parsed.date;
                        btnDate.setText("📅 Fecha: " + parsed.date);
                    }

                    if (parsed.priorityColor == COLOR_HIGH) spPriority.setSelection(0);
                    else if (parsed.priorityColor == COLOR_MEDIUM) spPriority.setSelection(1);

                    tvStatus.setText("✨ ¡Texto escaneado y transcrito con éxito!");
                    tvStatus.setTextColor(Color.parseColor("#10B981"));
                }

                @Override
                public void onError(Exception e) {
                    tvStatus.setText("⚠️ Error al escanear la imagen.");
                    tvStatus.setTextColor(Color.parseColor("#EF4444"));
                }
            });
        });

        // Acción al presionar "Seleccionar Recuadro a Gusto"
        btnCropOcr.setOnClickListener(v -> showCropOcrDialog(context, photoUri, croppedText -> {
            String current = etNotes.getText().toString().trim();
            if (current.isEmpty()) {
                etNotes.setText(croppedText);
            } else {
                etNotes.setText(current + "\n\n" + croppedText);
            }
            if (etTitle.getText().toString().trim().isEmpty()) {
                String firstLine = croppedText.split("\n")[0].trim();
                if (firstLine.length() > 30) firstLine = firstLine.substring(0, 30) + "...";
                etTitle.setText(firstLine);
            }
            tvStatus.setText("✨ Recuadro transcrito en la descripción.");
            tvStatus.setTextColor(Color.parseColor("#10B981"));
        }));

        layout.addView(ivPreview);
        layout.addView(tvStatus);
        layout.addView(btnScanFull);
        layout.addView(btnCropOcr);
        layout.addView(etTitle);
        layout.addView(etNotes);
        layout.addView(btnDate);
        layout.addView(spPriority);
        builder.setView(layout);

        builder.setPositiveButton("Guardar Nota", (dialog, which) -> {
            String taskTitle = etTitle.getText().toString().trim();
            if (taskTitle.isEmpty()) {
                taskTitle = "Nota con foto";
            }
            int color = COLOR_LOW;
            int pos = spPriority.getSelectedItemPosition();
            if (pos == 0) color = COLOR_HIGH;
            else if (pos == 1) color = COLOR_MEDIUM;

            String notes = etNotes.getText().toString().trim();
            if (notes.isEmpty()) notes = "Foto de apunte sin transcripción";

            Task task = new Task(taskTitle, notes, color, selectedDate[0], "", photoUri);
            TaskStorage.addTask(context, task);
            Toast.makeText(context, "Nota guardada con éxito", Toast.LENGTH_SHORT).show();
            if (onSaved != null) onSaved.run();
        });

        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    public static void showCropOcrDialog(Context context, String photoUri, OnCropTextResultListener listener) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("📐 Escanear Recuadro Específico");

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_crop_ocr, null);
        ImageView ivCropImage = view.findViewById(R.id.ivCropImage);
        CropOverlayView cropOverlay = view.findViewById(R.id.cropOverlay);
        TextView tvCroppedResult = view.findViewById(R.id.tvCroppedResult);

        final Bitmap[] fullBitmap = new Bitmap[1];
        try {
            InputStream is = context.getContentResolver().openInputStream(Uri.parse(photoUri));
            fullBitmap[0] = BitmapFactory.decodeStream(is);
            if (is != null) is.close();
            if (fullBitmap[0] != null) {
                ivCropImage.setImageBitmap(fullBitmap[0]);
            }
        } catch (Exception e) {
            Toast.makeText(context, "No se pudo cargar la imagen para seleccionar recuadro", Toast.LENGTH_SHORT).show();
            return;
        }

        builder.setView(view);

        final String[] croppedResultText = { "" };

        builder.setPositiveButton("✂️ Escanear Recuadro", null);
        builder.setNeutralButton("✅ Guardar en Transcripción", (dialog, which) -> {
            if (!croppedResultText[0].isEmpty() && listener != null) {
                listener.onTextCropped(croppedResultText[0]);
                Toast.makeText(context, "Texto del recuadro añadido a la descripción", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancelar", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        Button btnScan = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        btnScan.setOnClickListener(v -> {
            if (fullBitmap[0] == null) return;

            RectF selection = cropOverlay.getSelectionRect();
            if (selection.width() < 10 || selection.height() < 10) {
                Toast.makeText(context, "Arrastra con el dedo en la imagen para dibujar el recuadro", Toast.LENGTH_SHORT).show();
                return;
            }

            int viewWidth = cropOverlay.getWidth();
            int viewHeight = cropOverlay.getHeight();
            int bmpWidth = fullBitmap[0].getWidth();
            int bmpHeight = fullBitmap[0].getHeight();

            if (viewWidth <= 0 || viewHeight <= 0) return;

            float scaleX = (float) bmpWidth / viewWidth;
            float scaleY = (float) bmpHeight / viewHeight;

            int x = Math.max(0, (int) (selection.left * scaleX));
            int y = Math.max(0, (int) (selection.top * scaleY));
            int w = Math.min(bmpWidth - x, (int) (selection.width() * scaleX));
            int h = Math.min(bmpHeight - y, (int) (selection.height() * scaleY));

            if (w <= 0 || h <= 0) return;

            Bitmap croppedBmp = Bitmap.createBitmap(fullBitmap[0], x, y, w, h);
            tvCroppedResult.setText("Escaneando recuadro...");

            OcrHelper.processBitmap(croppedBmp, new OcrHelper.OcrCallback() {
                @Override
                public void onSuccess(String recognizedText) {
                    if (recognizedText.isEmpty()) {
                        tvCroppedResult.setText("ℹ️ No se detectó texto en el recuadro seleccionado.");
                    } else {
                        croppedResultText[0] = recognizedText;
                        tvCroppedResult.setText("✨ Texto detectado:\n" + recognizedText);
                    }
                }

                @Override
                public void onError(Exception e) {
                    tvCroppedResult.setText("⚠️ Error al escanear el recuadro.");
                }
            });
        });
    }

    public static void showSmartConfirmDialog(Context context, AiAssistant.ParsedTask parsed, Runnable onSaved) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("✨ Tarea analizada por IA");

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 24, 50, 20);

        TextView tvDetected = new TextView(context);
        tvDetected.setText("Detectado: " + parsed.detectedSummary);
        tvDetected.setTextColor(Color.parseColor("#4F46E5"));
        tvDetected.setTextSize(13f);
        tvDetected.setPadding(0, 0, 0, 16);

        final EditText etTitle = new EditText(context);
        etTitle.setHint("Título de la tarea");
        etTitle.setText(parsed.title);

        final EditText etNotes = new EditText(context);
        etNotes.setHint("Notas o descripción");
        etNotes.setText(parsed.notes);

        final Spinner spPriority = new Spinner(context);
        String[] prioridades = {
                "Prioridad Alta (Rojo)",
                "Prioridad Media (Naranja)",
                "Prioridad Normal (Verde)"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, prioridades);
        spPriority.setAdapter(adapter);

        if (parsed.priorityColor == COLOR_HIGH) {
            spPriority.setSelection(0);
        } else if (parsed.priorityColor == COLOR_MEDIUM) {
            spPriority.setSelection(1);
        } else {
            spPriority.setSelection(2);
        }

        final String[] selectedDate = { parsed.date };
        final Button btnDate = new Button(context);
        btnDate.setText("📅 Fecha: " + selectedDate[0]);
        btnDate.setAllCaps(false);
        btnDate.setOnClickListener(v -> openDatePicker(context, selectedDate[0], pickedDate -> {
            selectedDate[0] = pickedDate;
            btnDate.setText("📅 Fecha: " + pickedDate);
        }));

        layout.addView(tvDetected);
        layout.addView(etTitle);
        layout.addView(etNotes);
        layout.addView(spPriority);
        layout.addView(btnDate);
        builder.setView(layout);

        builder.setPositiveButton("Guardar tarea", (dialog, which) -> {
            String title = etTitle.getText().toString().trim();
            if (title.isEmpty()) {
                Toast.makeText(context, "El título no puede estar vacío", Toast.LENGTH_SHORT).show();
                return;
            }
            int color;
            int pos = spPriority.getSelectedItemPosition();
            if (pos == 0) color = COLOR_HIGH;
            else if (pos == 1) color = COLOR_MEDIUM;
            else color = COLOR_LOW;

            Task newTask = new Task(title, etNotes.getText().toString().trim(), color, selectedDate[0]);
            TaskStorage.addTask(context, newTask);
            Toast.makeText(context, "Tarea creada con IA", Toast.LENGTH_SHORT).show();
            if (onSaved != null) onSaved.run();
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    public static void showAiQueryDialog(Context context, Runnable onTasksUpdated) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("🗣️ Consultar notas con IA");

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 30, 50, 20);

        TextView tvHint = new TextView(context);
        tvHint.setText("Pregúntale a la IA sobre tus notas en lenguaje natural (ej. «Dime las notas urgentes del 24 de diciembre» o «¿Qué tengo hoy?»).");
        tvHint.setTextColor(Color.parseColor("#64748B"));
        tvHint.setTextSize(13f);
        tvHint.setPadding(0, 0, 0, 16);

        final EditText etQuery = new EditText(context);
        etQuery.setHint("Escribe tu pregunta aquí...");
        etQuery.setSingleLine(false);
        etQuery.setMaxLines(3);

        layout.addView(tvHint);
        layout.addView(etQuery);
        builder.setView(layout);

        builder.setPositiveButton("Preguntar y Escuchar", (dialog, which) -> {
            String query = etQuery.getText().toString().trim();
            if (query.isEmpty()) {
                Toast.makeText(context, "Escribe una pregunta para la IA", Toast.LENGTH_SHORT).show();
                return;
            }

            AiQueryEngine.QueryResult result = AiQueryEngine.queryTasks(context, query);

            AlertDialog.Builder resultBuilder = new AlertDialog.Builder(context);
            resultBuilder.setTitle("✨ Respuesta de la IA");
            resultBuilder.setMessage(result.answerText);

            // Reproducir audio automáticamente al mostrar la respuesta
            TextToSpeechHelper.speak(context, result.answerText);

            resultBuilder.setPositiveButton("Aceptar", null);
            resultBuilder.setNeutralButton("Escuchar de nuevo", (d, w) -> {
                TextToSpeechHelper.speak(context, result.answerText);
            });
            resultBuilder.show();
        });

        builder.setNegativeButton("Cerrar", null);
        builder.show();
    }

    private static void mostrarDialogoSeleccionPrioridad(
            Context context, String taskTitle, String targetDate, Runnable onSaved) {
        String[] prioridades = {
                "Nivel 3 (Máxima - Rojo)",
                "Nivel 2 (Intermedia - Naranja)",
                "Nivel 1 (En cola / Pendiente - Verde)"
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Selecciona la prioridad");

        builder.setItems(prioridades, (dialog, index) -> {
            int colorSeleccionado;
            switch (index) {
                case 0:
                    colorSeleccionado = COLOR_HIGH;
                    break;
                case 1:
                    colorSeleccionado = COLOR_MEDIUM;
                    break;
                case 2:
                default:
                    colorSeleccionado = COLOR_LOW;
                    break;
            }
            mostrarDialogoFechaYNotas(context, taskTitle, colorSeleccionado, targetDate, onSaved);
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private static void mostrarDialogoFechaYNotas(
            Context context, String taskTitle, int colorPrioridad, String initialDate, Runnable onSaved) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Fecha y detalles");

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 30, 50, 20);

        final String[] selectedDate = { initialDate };
        final Button btnDate = new Button(context);
        btnDate.setText("📅 Fecha: " + selectedDate[0]);
        btnDate.setAllCaps(false);
        btnDate.setOnClickListener(v -> openDatePicker(context, selectedDate[0], pickedDate -> {
            selectedDate[0] = pickedDate;
            btnDate.setText("📅 Fecha: " + pickedDate);
        }));

        final EditText etDesc = new EditText(context);
        etDesc.setHint("Notas o descripción (opcional)");

        layout.addView(btnDate);
        layout.addView(etDesc);
        builder.setView(layout);

        builder.setPositiveButton("Guardar", (dialog, which) -> {
            String desc = etDesc.getText().toString().trim();
            Task newTask = new Task(taskTitle, desc, colorPrioridad, selectedDate[0]);
            TaskStorage.addTask(context, newTask);
            Toast.makeText(context, "Actividad creada", Toast.LENGTH_SHORT).show();
            if (onSaved != null) onSaved.run();
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private static void openDatePicker(Context context, String currentDateStr, OnDatePickedListener listener) {
        Calendar cal = Calendar.getInstance();
        try {
            String[] parts = currentDateStr.split("/");
            if (parts.length == 3) {
                int d = Integer.parseInt(parts[0]);
                int m = Integer.parseInt(parts[1]) - 1;
                int y = Integer.parseInt(parts[2]);
                cal.set(y, m, d);
            }
        } catch (Exception ignored) {}

        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH);
        int day = cal.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                context,
                (view, y, m, d) -> {
                    String formatted = String.format(Locale.getDefault(), "%02d/%02d/%04d", d, m + 1, y);
                    listener.onDatePicked(formatted);
                },
                year, month, day
        );
        datePickerDialog.show();
    }

    public static void showEditTaskDialog(Context context, Task task, Runnable onChanged) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Editar Actividad");

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 30, 50, 20);

        final EditText etTitle = new EditText(context);
        etTitle.setHint("Título de la tarea");
        etTitle.setText(task.getTitle());

        final EditText etDesc = new EditText(context);
        etDesc.setHint("Notas o descripción");
        etDesc.setText(task.getDescription());

        final Spinner spPriority = new Spinner(context);
        String[] prioridades = {
                "Prioridad Alta (Rojo)",
                "Prioridad Media (Naranja)",
                "Prioridad Normal (Verde)"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, prioridades);
        spPriority.setAdapter(adapter);

        if (task.getPriorityColor() == COLOR_HIGH) {
            spPriority.setSelection(0);
        } else if (task.getPriorityColor() == COLOR_MEDIUM) {
            spPriority.setSelection(1);
        } else {
            spPriority.setSelection(2);
        }

        final String[] selectedDate = { task.getDate() };
        final Button btnDate = new Button(context);
        btnDate.setText("📅 Fecha: " + selectedDate[0]);
        btnDate.setAllCaps(false);
        btnDate.setOnClickListener(v -> openDatePicker(context, selectedDate[0], pickedDate -> {
            selectedDate[0] = pickedDate;
            btnDate.setText("📅 Fecha: " + pickedDate);
        }));

        layout.addView(etTitle);
        layout.addView(etDesc);
        layout.addView(spPriority);
        layout.addView(btnDate);
        builder.setView(layout);

        builder.setPositiveButton("Guardar", (dialog, which) -> {
            String newTitle = etTitle.getText().toString().trim();
            if (newTitle.isEmpty()) {
                Toast.makeText(context, "El título no puede estar vacío", Toast.LENGTH_SHORT).show();
                return;
            }
            task.setTitle(newTitle);
            task.setDescription(etDesc.getText().toString().trim());
            task.setDate(selectedDate[0]);

            int pos = spPriority.getSelectedItemPosition();
            if (pos == 0) task.setPriorityColor(COLOR_HIGH);
            else if (pos == 1) task.setPriorityColor(COLOR_MEDIUM);
            else task.setPriorityColor(COLOR_LOW);

            TaskStorage.updateTask(context, task);
            Toast.makeText(context, "Tarea actualizada", Toast.LENGTH_SHORT).show();
            if (onChanged != null) onChanged.run();
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.cancel());
        builder.setNeutralButton("Eliminar", (dialog, which) ->
                showDeleteConfirmation(context, task, onChanged));
        builder.show();
    }

    public static void showDeleteConfirmation(Context context, Task task, Runnable onDelete) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Eliminar Actividad");
        builder.setMessage("¿Deseas eliminar \"" + task.getTitle() + "\"?");
        builder.setPositiveButton("Eliminar", (dialog, which) -> {
            TaskStorage.deleteTask(context, task.getId());
            Toast.makeText(context, "Eliminado", Toast.LENGTH_SHORT).show();
            if (onDelete != null) onDelete.run();
        });
        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    public interface OnDatePickedListener {
        void onDatePicked(String date);
    }
}
