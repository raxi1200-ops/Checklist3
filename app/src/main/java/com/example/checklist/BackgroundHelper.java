package com.example.checklist;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.view.View;

import java.io.InputStream;

/**
 * Utilidad de personalización visual para aplicar fondos de pantalla personalizados
 * (imágenes de la galería o fotos tomadas con la cámara) a las pantallas de la aplicación.
 */
public class BackgroundHelper {

    public static void applyBackground(Activity activity, View rootView) {
        if (activity == null || rootView == null) return;

        String bgUriStr = TaskStorage.getAppBackgroundUri(activity);
        if (bgUriStr.isEmpty()) {
            rootView.setBackgroundColor(Color.parseColor("#F4F6F9"));
            return;
        }

        try {
            InputStream is = activity.getContentResolver().openInputStream(Uri.parse(bgUriStr));
            Bitmap bitmap = BitmapFactory.decodeStream(is);
            if (is != null) is.close();

            if (bitmap != null) {
                BitmapDrawable drawable = new BitmapDrawable(activity.getResources(), bitmap);
                rootView.setBackground(drawable);
            } else {
                rootView.setBackgroundColor(Color.parseColor("#F4F6F9"));
            }
        } catch (Exception e) {
            rootView.setBackgroundColor(Color.parseColor("#F4F6F9"));
        }
    }
}
