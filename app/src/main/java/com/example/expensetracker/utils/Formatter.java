package com.example.expensetracker.utils;

import android.content.Context;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Met en forme les montants, les dates et les mois en français. */
public final class Formatter {

    public static final String DB_DATE_PATTERN = "yyyy-MM-dd";

    private Formatter() {
    }

    /** Exemple : 1 250,50 TND */
    public static String money(Context context, double amount) {
        return String.format(Locale.FRANCE, "%,.2f %s", amount, Prefs.getCurrency(context));
    }

    /** Montant signé : +120,00 TND pour un revenu, -45,00 TND pour une dépense. */
    public static String signedMoney(Context context, double amount, boolean income) {
        return (income ? "+" : "-") + money(context, amount);
    }

    /** Date du jour au format de la base : 2026-12-08. */
    public static String today() {
        return new SimpleDateFormat(DB_DATE_PATTERN, Locale.US).format(new Date());
    }

    public static String toDbDate(int year, int month0, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month0 + 1, day);
    }

    /** Convertit 2026-12-08 en 08 déc. 2026. Renvoie le texte brut s'il est mal formé. */
    public static String displayDate(String dbDate) {
        try {
            Date d = new SimpleDateFormat(DB_DATE_PATTERN, Locale.US).parse(dbDate);
            return new SimpleDateFormat("dd MMM yyyy", Locale.FRENCH).format(d);
        } catch (ParseException | NullPointerException e) {
            return dbDate == null ? "" : dbDate;
        }
    }

    /** Lit une date de la base dans un Calendar (aujourd'hui si la date est invalide). */
    public static Calendar parseDbDate(String dbDate) {
        Calendar cal = Calendar.getInstance();
        try {
            Date d = new SimpleDateFormat(DB_DATE_PATTERN, Locale.US).parse(dbDate);
            if (d != null) cal.setTime(d);
        } catch (ParseException | NullPointerException ignored) {
            // On garde la date du jour.
        }
        return cal;
    }

    /** Exemple : Décembre 2026 (month de 1 à 12). */
    public static String monthLabel(int month, int year) {
        Calendar cal = Calendar.getInstance();
        cal.set(year, month - 1, 1);
        String text = new SimpleDateFormat("MMMM yyyy", Locale.FRENCH).format(cal.getTime());
        return text.substring(0, 1).toUpperCase(Locale.FRENCH) + text.substring(1);
    }

    /** Exemple : déc. (abréviation courte pour l'axe du graphique). */
    public static String shortMonth(int month, int year) {
        Calendar cal = Calendar.getInstance();
        cal.set(year, month - 1, 1);
        return new SimpleDateFormat("MMM", Locale.FRENCH).format(cal.getTime());
    }

    /**
     * Lit un montant saisi. Accepte la virgule ou le point.
     * Renvoie -1 si le texte n'est pas un nombre.
     */
    public static double parseAmount(String text) {
        if (text == null) return -1;
        String clean = text.trim().replace(',', '.').replace(" ", "");
        if (clean.isEmpty()) return -1;
        try {
            double value = Double.parseDouble(clean);
            if (Double.isNaN(value) || Double.isInfinite(value)) return -1;
            return value;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
