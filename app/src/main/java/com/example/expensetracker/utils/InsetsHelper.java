package com.example.expensetracker.utils;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Depuis Android 15, l'application dessine sous la barre d'état et la barre de navigation.
 * Cette classe ajoute la marge nécessaire pour que le contenu reste visible.
 */
public final class InsetsHelper {

    private InsetsHelper() {
    }

    /**
     * @param root          la vue racine de l'écran
     * @param includeBottom false si une BottomNavigationView gère déjà le bas de l'écran
     */
    public static void apply(View root, boolean includeBottom) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottom = includeBottom ? Math.max(bars.bottom, ime.bottom) : 0;
            v.setPadding(bars.left, bars.top, bars.right, bottom);
            return windowInsets;
        });
    }
}
