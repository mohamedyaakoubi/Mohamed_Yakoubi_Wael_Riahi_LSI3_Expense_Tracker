package com.example.expensetracker.utils;

import android.view.View;
import android.widget.TextView;

import java.util.Calendar;

/**
 * Le sélecteur de mois (flèche gauche, nom du mois, flèche droite).
 * Il sert à l'écran Statistiques et à l'écran Budgets.
 */
public class MonthSelector {

    public interface Listener {
        void onMonthChanged(int month, int year);
    }

    private int month; // 1 à 12
    private int year;
    private final TextView label;
    private final Listener listener;

    public MonthSelector(View root, int prevId, int labelId, int nextId, Listener listener) {
        Calendar now = Calendar.getInstance();
        this.month = now.get(Calendar.MONTH) + 1;
        this.year = now.get(Calendar.YEAR);
        this.label = root.findViewById(labelId);
        this.listener = listener;
        root.findViewById(prevId).setOnClickListener(v -> move(-1));
        root.findViewById(nextId).setOnClickListener(v -> move(1));
        updateLabel();
    }

    private void move(int delta) {
        month += delta;
        if (month < 1) {
            month = 12;
            year--;
        } else if (month > 12) {
            month = 1;
            year++;
        }
        updateLabel();
        listener.onMonthChanged(month, year);
    }

    private void updateLabel() {
        label.setText(Formatter.monthLabel(month, year));
    }

    public int getMonth() { return month; }
    public int getYear() { return year; }
}
