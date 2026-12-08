package com.example.expensetracker.utils;

import android.content.Context;
import android.content.SharedPreferences;

/** Réglages simples de l'utilisateur, gardés dans SharedPreferences. */
public final class Prefs {

    private static final String FILE = "expense_tracker_prefs";
    private static final String KEY_CURRENCY = "currency";
    private static final String KEY_ALERT_PERCENT = "alert_percent";
    private static final String KEY_CONFIRM_DELETE = "confirm_delete";

    public static final String DEFAULT_CURRENCY = "TND";
    public static final int DEFAULT_ALERT_PERCENT = 80;

    private Prefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String getCurrency(Context context) {
        return prefs(context).getString(KEY_CURRENCY, DEFAULT_CURRENCY);
    }

    public static void setCurrency(Context context, String currency) {
        prefs(context).edit().putString(KEY_CURRENCY, currency).apply();
    }

    /** Pourcentage du budget à partir duquel l'application affiche une alerte. */
    public static int getAlertPercent(Context context) {
        return prefs(context).getInt(KEY_ALERT_PERCENT, DEFAULT_ALERT_PERCENT);
    }

    public static void setAlertPercent(Context context, int percent) {
        prefs(context).edit().putInt(KEY_ALERT_PERCENT, percent).apply();
    }

    /** Demander une confirmation avant de supprimer une transaction. */
    public static boolean isConfirmDelete(Context context) {
        return prefs(context).getBoolean(KEY_CONFIRM_DELETE, true);
    }

    public static void setConfirmDelete(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_CONFIRM_DELETE, value).apply();
    }
}
