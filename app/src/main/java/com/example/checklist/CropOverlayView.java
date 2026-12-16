package com.example.checklist;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * Vista sobrepuesta que permite al usuario arrastrar con el dedo para dibujar un recuadro
 * de selección sobre una imagen para escanear y traducir únicamente esa región específica.
 */
public class CropOverlayView extends View {

    private Paint borderPaint;
    private Paint fillPaint;
    private RectF selectionRect;

    private float startX, startY;
    private boolean isSelecting = false;

    public CropOverlayView(Context context) {
        super(context);
        init();
    }

    public CropOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        borderPaint = new Paint();
        borderPaint.setColor(Color.parseColor("#4F46E5")); // Color índigo
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(6f);

        fillPaint = new Paint();
        fillPaint.setColor(Color.parseColor("#334F46E5")); // Semi-transparente
        fillPaint.setStyle(Paint.Style.FILL);

        selectionRect = new RectF();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (selectionRect.width() > 10 && selectionRect.height() > 10) {
            canvas.drawRect(selectionRect, fillPaint);
            canvas.drawRect(selectionRect, borderPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                startX = x;
                startY = y;
                selectionRect.set(x, y, x, y);
                isSelecting = true;
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (isSelecting) {
                    selectionRect.set(
                            Math.min(startX, x),
                            Math.min(startY, y),
                            Math.max(startX, x),
                            Math.max(startY, y)
                    );
                    invalidate();
                }
                return true;

            case MotionEvent.ACTION_UP:
                isSelecting = false;
                invalidate();
                return true;
        }
        return super.onTouchEvent(event);
    }

    public RectF getSelectionRect() {
        return selectionRect;
    }

    public void resetSelection() {
        selectionRect.setEmpty();
        invalidate();
    }
}
