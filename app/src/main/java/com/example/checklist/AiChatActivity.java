package com.example.checklist;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AiChatActivity extends AppCompatActivity {

    private RecyclerView rvChat;
    private EditText etMessage;

    private List<ChatMessage> messageList;
    private MessageAdapter messageAdapter;

    private ActivityResultLauncher<String> requestAudioPermissionLauncher;
    private ActivityResultLauncher<Intent> speechRecognizerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_chat);

        rvChat = findViewById(R.id.rvChat);
        etMessage = findViewById(R.id.etMessage);
        ImageButton btnSendMessage = findViewById(R.id.btnSendMessage);
        ImageButton btnMic = findViewById(R.id.btnMic);
        ImageButton btnBack = findViewById(R.id.btnBack);

        messageList = new ArrayList<>();
        messageAdapter = new MessageAdapter(messageList);

        rvChat.setLayoutManager(new LinearLayoutManager(this));
        rvChat.setAdapter(messageAdapter);

        configurarReconocimientoDeVoz();

        btnBack.setOnClickListener(v -> finish());
        btnMic.setOnClickListener(v -> verificarPermisoYDictar());

        // Mensaje de bienvenida inicial de la IA
        String welcomeText = "¡Hola! Soy tu asistente de IA conversacional. Puedes hablarme por voz usando el micrófono o escribir tus consultas. " +
                "Por ejemplo, dímelo o escríbelo: «Dime las notas urgentes del 24 de diciembre» o «¿Qué tengo pendiente hoy?» y te responderé en texto y en voz alta.";
        addAiMessage(welcomeText);

        btnSendMessage.setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(this, "Escribe o dicta un mensaje", Toast.LENGTH_SHORT).show();
                return;
            }

            addUserMessage(text);
            etMessage.setText("");
            processAiResponse(text);
        });
    }

    private void configurarReconocimientoDeVoz() {
        requestAudioPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        iniciarReconocimientoVoz();
                    } else {
                        Toast.makeText(this, "Permiso de micrófono necesario para hablar con la IA", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        speechRecognizerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        ArrayList<String> matches = result.getData()
                                .getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                        if (matches != null && !matches.isEmpty()) {
                            String spokenText = matches.get(0);
                            addUserMessage(spokenText);
                            processAiResponse(spokenText);
                        }
                    }
                }
        );
    }

    private void verificarPermisoYDictar() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            iniciarReconocimientoVoz();
        } else {
            requestAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void iniciarReconocimientoVoz() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla con la IA (ej. Dime las notas urgentes del 24 de diciembre)...");

        try {
            speechRecognizerLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Tu dispositivo no tiene reconocimiento de voz disponible", Toast.LENGTH_LONG).show();
        }
    }

    private void addUserMessage(String text) {
        messageList.add(new ChatMessage(text, true));
        messageAdapter.notifyItemInserted(messageList.size() - 1);
        rvChat.scrollToPosition(messageList.size() - 1);
    }

    private void addAiMessage(String text) {
        messageList.add(new ChatMessage(text, false));
        messageAdapter.notifyItemInserted(messageList.size() - 1);
        rvChat.scrollToPosition(messageList.size() - 1);

        TextToSpeechHelper.speak(this, text);
    }

    private void processAiResponse(String userPrompt) {
        String lower = userPrompt.toLowerCase(Locale.ROOT);

        if (lower.startsWith("crea ") || lower.startsWith("agrega ") || lower.startsWith("agenda ")) {
            AiAssistant.ParsedTask parsed = AiAssistant.parseNaturalTask(userPrompt);
            Task newTask = new Task(parsed.title, parsed.notes, parsed.priorityColor, parsed.date, parsed.time);
            TaskStorage.addTask(this, newTask);

            String response = "¡Listo! He creado y agendado la tarea: " + parsed.title + " para el " + parsed.date +
                    (parsed.time.isEmpty() ? "" : " a las " + parsed.time) + " con prioridad " + parsed.priorityLabel + ".";
            addAiMessage(response);
            return;
        }

        AiQueryEngine.QueryResult result = AiQueryEngine.queryTasks(this, userPrompt);
        addAiMessage(result.answerText);
    }

    @Override
    protected void onResume() {
        super.onResume();
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            BackgroundHelper.applyBackground(this, mainView);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        TextToSpeechHelper.shutdown();
    }
}
