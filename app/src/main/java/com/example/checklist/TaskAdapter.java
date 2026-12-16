package com.example.checklist;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    public interface OnTaskActionListener {
        void onTaskToggleCompleted(Task task, boolean isCompleted);
        void onTaskEdit(Task task);
        void onTaskDelete(Task task);
    }

    private final List<Task> tasks;
    private final OnTaskActionListener listener;

    public TaskAdapter(List<Task> tasks, OnTaskActionListener listener) {
        this.tasks = tasks;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.itemunderscoretask, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task currentTask = tasks.get(position);
        holder.tvTaskTitle.setText(currentTask.getTitle());

        String desc = currentTask.getDescription();
        if (desc == null || desc.trim().isEmpty()) {
            holder.tvTaskDescription.setVisibility(View.GONE);
        } else {
            holder.tvTaskDescription.setVisibility(View.VISIBLE);
            holder.tvTaskDescription.setText(desc);
        }

        String dateTimeText = "📅 " + currentTask.getDate();
        if (currentTask.getTime() != null && !currentTask.getTime().trim().isEmpty()) {
            dateTimeText += "  •  🕒 " + currentTask.getTime().trim();
        }
        holder.tvTaskDate.setText(dateTimeText);

        // Mostrar miniatura de foto si existe
        String photoUri = currentTask.getPhotoUri();
        if (photoUri == null || photoUri.trim().isEmpty()) {
            holder.ivTaskPhoto.setVisibility(View.GONE);
        } else {
            holder.ivTaskPhoto.setVisibility(View.VISIBLE);
            try {
                holder.ivTaskPhoto.setImageURI(Uri.parse(photoUri));
            } catch (Exception e) {
                holder.ivTaskPhoto.setVisibility(View.GONE);
            }
        }

        holder.ivTaskPhoto.setOnClickListener(v -> {
            if (photoUri != null && !photoUri.isEmpty()) {
                Dialog dialog = new Dialog(v.getContext());
                dialog.setContentView(R.layout.dialog_fullscreen_image);
                ImageView ivFull = dialog.findViewById(R.id.ivFullScreen);
                try {
                    ivFull.setImageURI(Uri.parse(photoUri));
                } catch (Exception ignored) {}
                dialog.show();
            }
        });

        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(currentTask.getPriorityColor());
        holder.viewPriorityIndicator.setBackground(circle);

        // Estilo visual cuando la tarea está completada
        holder.cbTaskCompleted.setOnCheckedChangeListener(null);
        holder.cbTaskCompleted.setChecked(currentTask.isCompleted());

        if (currentTask.isCompleted()) {
            holder.tvTaskTitle.setPaintFlags(holder.tvTaskTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvTaskTitle.setTextColor(Color.parseColor("#94A3B8"));
            holder.itemView.setAlpha(0.72f);
        } else {
            holder.tvTaskTitle.setPaintFlags(holder.tvTaskTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.tvTaskTitle.setTextColor(Color.parseColor("#0F172A"));
            holder.itemView.setAlpha(1.0f);
        }

        holder.cbTaskCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (listener != null) {
                listener.onTaskToggleCompleted(currentTask, isChecked);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTaskEdit(currentTask);
            }
        });

        // Doble tap para detener audio (un solo tap para reproducir)
        holder.btnPlayAudio.setOnClickListener(new View.OnClickListener() {
            private long lastClickTime = 0;

            @Override
            public void onClick(View v) {
                long clickTime = System.currentTimeMillis();
                if (clickTime - lastClickTime < 400) {
                    TextToSpeechHelper.stop();
                    Toast.makeText(v.getContext(), "Audio detenido", Toast.LENGTH_SHORT).show();
                } else {
                    StringBuilder speech = new StringBuilder();
                    speech.append("Nota: ").append(currentTask.getTitle());
                    String taskDesc = currentTask.getDescription();
                    if (taskDesc != null && !taskDesc.trim().isEmpty()) {
                        speech.append(". Descripción: ").append(taskDesc);
                    }
                    if (currentTask.getDate() != null && !currentTask.getDate().trim().isEmpty()) {
                        speech.append(". Fecha: ").append(currentTask.getDate());
                    }
                    if (currentTask.getTime() != null && !currentTask.getTime().trim().isEmpty()) {
                        speech.append(". Hora: ").append(currentTask.getTime());
                    }
                    TextToSpeechHelper.speak(v.getContext(), speech.toString());
                }
                lastClickTime = clickTime;
            }
        });

        holder.btnDeleteTask.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTaskDelete(currentTask);
            }
        });
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        View viewPriorityIndicator;
        TextView tvTaskTitle;
        TextView tvTaskDescription;
        TextView tvTaskDate;
        ImageView ivTaskPhoto;
        CheckBox cbTaskCompleted;
        ImageButton btnPlayAudio;
        ImageButton btnDeleteTask;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            viewPriorityIndicator = itemView.findViewById(R.id.viewPriorityIndicator);
            tvTaskTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvTaskDescription = itemView.findViewById(R.id.tvTaskDescription);
            tvTaskDate = itemView.findViewById(R.id.tvTaskDate);
            ivTaskPhoto = itemView.findViewById(R.id.ivTaskPhoto);
            cbTaskCompleted = itemView.findViewById(R.id.cbTaskCompleted);
            btnPlayAudio = itemView.findViewById(R.id.btnPlayAudio);
            btnDeleteTask = itemView.findViewById(R.id.btnDeleteTask);
        }
    }
}
