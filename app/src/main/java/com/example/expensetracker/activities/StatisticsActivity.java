package com.example.expensetracker.activities;

import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.expensetracker.R;
import com.example.expensetracker.utils.InsetsHelper;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.CategoryTotal;
import com.example.expensetracker.models.Transaction;
import com.example.expensetracker.utils.Formatter;
import com.example.expensetracker.utils.MonthSelector;
import com.example.expensetracker.views.BarChartView;
import com.example.expensetracker.views.PieChartView;

import java.util.List;
import java.util.Locale;

/** Statistiques d'un mois choisi, calculées depuis la table transactions. */
public class StatisticsActivity extends BaseNavActivity {

    private static final int MONTHS_IN_BAR_CHART = 6;

    private DatabaseHelper db;
    private MonthSelector monthSelector;
    private TextView textIncome, textExpense, textSavings, textSavingsRate;
    private PieChartView pieChart;
    private BarChartView barChart;
    private LinearLayout legend;
    private int[] chartColors;

    @Override
    protected int getNavItemId() {
        return R.id.nav_statistics;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);
        InsetsHelper.apply(findViewById(R.id.root), false);
        db = DatabaseHelper.getInstance(this);

        textIncome = findViewById(R.id.text_stat_income);
        textExpense = findViewById(R.id.text_stat_expense);
        textSavings = findViewById(R.id.text_stat_savings);
        textSavingsRate = findViewById(R.id.text_stat_savings_rate);
        pieChart = findViewById(R.id.pie_chart);
        barChart = findViewById(R.id.bar_chart);
        legend = findViewById(R.id.layout_legend);
        chartColors = loadChartColors();

        monthSelector = new MonthSelector(findViewById(android.R.id.content),
                R.id.button_prev_month, R.id.text_month, R.id.button_next_month,
                (month, year) -> refresh());

        setupBottomNav();
    }

    /** Lit les couleurs du graphique définies dans res/values/arrays.xml. */
    private int[] loadChartColors() {
        TypedArray array = getResources().obtainTypedArray(R.array.chart_colors);
        int[] colors = new int[array.length()];
        for (int i = 0; i < colors.length; i++) {
            colors[i] = array.getColor(i, 0);
        }
        array.recycle();
        return colors;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        int month = monthSelector.getMonth();
        int year = monthSelector.getYear();
        String key = DatabaseHelper.monthKey(year, month);

        double income = db.getTotal(Transaction.TYPE_INCOME, key);
        double expense = db.getTotal(Transaction.TYPE_EXPENSE, key);
        double savings = income - expense;
        textIncome.setText(Formatter.money(this, income));
        textExpense.setText(Formatter.money(this, expense));
        textSavings.setText(Formatter.money(this, savings));
        textSavings.setTextColor(ContextCompat.getColor(this,
                savings < 0 ? R.color.expense : R.color.income));
        if (income > 0) {
            textSavingsRate.setText(getString(R.string.savings_rate,
                    (int) Math.round(savings * 100.0 / income)));
        } else {
            textSavingsRate.setText(R.string.savings_rate_none);
        }

        refreshPie(key, expense);
        refreshBars(month, year);
    }

    /** Graphique circulaire et légende : part de chaque catégorie dans les dépenses. */
    private void refreshPie(String key, double totalExpense) {
        List<CategoryTotal> totals = db.getExpensesByCategory(key);
        float[] values = new float[totals.size()];
        for (int i = 0; i < totals.size(); i++) {
            values[i] = (float) totals.get(i).getTotal();
        }
        pieChart.setData(values, chartColors, Formatter.money(this, totalExpense));

        legend.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < totals.size(); i++) {
            CategoryTotal ct = totals.get(i);
            View row = inflater.inflate(R.layout.item_legend, legend, false);
            View dot = row.findViewById(R.id.view_dot);
            dot.setBackgroundTintList(ColorStateList.valueOf(chartColors[i % chartColors.length]));
            ((TextView) row.findViewById(R.id.text_legend_name)).setText(ct.getCategoryName());
            int percent = totalExpense > 0 ? (int) Math.round(ct.getTotal() * 100 / totalExpense) : 0;
            ((TextView) row.findViewById(R.id.text_legend_value)).setText(String.format(Locale.FRANCE,
                    "%s  ·  %d %%", Formatter.money(this, ct.getTotal()), percent));
            legend.addView(row);
        }
    }

    /** Barres revenus/dépenses des 6 mois qui finissent au mois choisi. */
    private void refreshBars(int month, int year) {
        String[] labels = new String[MONTHS_IN_BAR_CHART];
        float[] incomes = new float[MONTHS_IN_BAR_CHART];
        float[] expenses = new float[MONTHS_IN_BAR_CHART];
        int m = month;
        int y = year;
        for (int i = MONTHS_IN_BAR_CHART - 1; i >= 0; i--) {
            String key = DatabaseHelper.monthKey(y, m);
            labels[i] = Formatter.shortMonth(m, y);
            incomes[i] = (float) db.getTotal(Transaction.TYPE_INCOME, key);
            expenses[i] = (float) db.getTotal(Transaction.TYPE_EXPENSE, key);
            m--;
            if (m < 1) {
                m = 12;
                y--;
            }
        }
        barChart.setData(labels, incomes, expenses);
    }
}
