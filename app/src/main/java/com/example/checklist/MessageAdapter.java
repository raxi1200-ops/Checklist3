package com.example.checklist;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MessageViewHolder> {

    private final List<ChatMessage> messages;

    public MessageAdapter(List<ChatMessage> messages) {
        this.messages = messages;
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        ChatMessage msg = messages.get(position);
        holder.tvMessageText.setText(msg.getText());

        GradientDrawable bubble = new GradientDrawable();
        bubble.setShape(GradientDrawable.RECTANGLE);
        bubble.setCornerRadius(dpToPx(holder.itemView.getContext(), 16));

        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) holder.bubbleContainer.getLayoutParams();

        if (msg.isUser()) {
            bubble.setColor(Color.parseColor("#4F46E5")); // Color indigo para usuario
            holder.tvMessageText.setTextColor(Color.WHITE);
            params.gravity = Gravity.END;
            holder.btnAudioBubble.setVisibility(View.GONE);
        } else {
            bubble.setColor(Color.parseColor("#FFFFFF")); // Blanco para IA
            holder.tvMessageText.setTextColor(Color.parseColor("#0F172A"));
            params.gravity = Gravity.START;
            holder.btnAudioBubble.setVisibility(View.VISIBLE);

            // Borde sutil para mensajes de IA
            bubble.setStroke(1, Color.parseColor("#E2E8F0"));

            // Doble tap para detener audio (un solo tap para reproducir)
            holder.btnAudioBubble.setOnClickListener(new View.OnClickListener() {
                private long lastClickTime = 0;

                @Override
                public void onClick(View v) {
                    long clickTime = System.currentTimeMillis();
                    if (clickTime - lastClickTime < 400) {
                        TextToSpeechHelper.stop();
                        Toast.makeText(v.getContext(), "Audio detenido", Toast.LENGTH_SHORT).show();
                    } else {
                        TextToSpeechHelper.speak(v.getContext(), msg.getText());
                    }
                    lastClickTime = clickTime;
                }
            });
        }
        holder.bubbleContainer.setLayoutParams(params);
        holder.bubbleContainer.setBackground(bubble);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    private int dpToPx(android.content.Context context, int dp) {
        return (int) (dp * context.getResources().getDisplayMetrics().density);
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        LinearLayout bubbleContainer;
        TextView tvMessageText;
        ImageButton btnAudioBubble;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            bubbleContainer = itemView.findViewById(R.id.bubbleContainer);
            tvMessageText = itemView.findViewById(R.id.tvMessageText);
            btnAudioBubble = itemView.findViewById(R.id.btnAudioBubble);
        }
    }
}
