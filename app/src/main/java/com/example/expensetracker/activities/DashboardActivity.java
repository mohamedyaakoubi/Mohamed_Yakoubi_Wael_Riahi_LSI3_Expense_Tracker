package com.example.expensetracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.R;
import com.example.expensetracker.utils.InsetsHelper;
import com.example.expensetracker.adapters.TransactionAdapter;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Transaction;
import com.example.expensetracker.utils.Formatter;

import java.util.Calendar;
import java.util.List;

/** Écran d'accueil : solde, totaux, résumé du mois et dernières transactions. */
public class DashboardActivity extends BaseNavActivity {

    private static final int RECENT_COUNT = 5;

    private DatabaseHelper db;
    private TransactionAdapter adapter;
    private TextView textBalance, textTotalIncome, textTotalExpense;
    private TextView textMonthTitle, textMonthIncome, textMonthExpense, textMonthSavings;
    private TextView textEmpty;

    @Override
    protected int getNavItemId() {
        return R.id.nav_home;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        InsetsHelper.apply(findViewById(R.id.root), false);
        db = DatabaseHelper.getInstance(this);

        textBalance = findViewById(R.id.text_balance);
        textTotalIncome = findViewById(R.id.text_total_income);
        textTotalExpense = findViewById(R.id.text_total_expense);
        textMonthTitle = findViewById(R.id.text_month_title);
        textMonthIncome = findViewById(R.id.text_month_income);
        textMonthExpense = findViewById(R.id.text_month_expense);
        textMonthSavings = findViewById(R.id.text_month_savings);
        textEmpty = findViewById(R.id.text_empty);

        RecyclerView recycler = findViewById(R.id.recycler_recent);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setNestedScrollingEnabled(false);
        adapter = new TransactionAdapter(new TransactionAdapter.Listener() {
            @Override
            public void onClick(Transaction transaction) {
                AddEditTransactionActivity.openEdit(DashboardActivity.this, transaction.getId());
            }

            @Override
            public void onLongClick(Transaction transaction) {
                AddEditTransactionActivity.openEdit(DashboardActivity.this, transaction.getId());
            }
        });
        recycler.setAdapter(adapter);

        findViewById(R.id.button_add_income).setOnClickListener(v ->
                AddEditTransactionActivity.openNew(this, Transaction.TYPE_INCOME));
        findViewById(R.id.button_add_expense).setOnClickListener(v ->
                AddEditTransactionActivity.openNew(this, Transaction.TYPE_EXPENSE));
        findViewById(R.id.text_see_all).setOnClickListener(v -> {
            startActivity(new Intent(this, TransactionActivity.class));
            overridePendingTransition(0, 0);
        });

        setupBottomNav();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recharge à chaque retour sur l'écran : les chiffres suivent toujours la base.
        refresh();
    }

    private void refresh() {
        double income = db.getTotal(Transaction.TYPE_INCOME, null);
        double expense = db.getTotal(Transaction.TYPE_EXPENSE, null);
        double balance = income - expense;
        textBalance.setText(Formatter.money(this, balance));
        textBalance.setTextColor(ContextCompat.getColor(this,
                balance < 0 ? R.color.expense : R.color.text_primary));
        textTotalIncome.setText(Formatter.money(this, income));
        textTotalExpense.setText(Formatter.money(this, expense));

        Calendar now = Calendar.getInstance();
        int month = now.get(Calendar.MONTH) + 1;
        int year = now.get(Calendar.YEAR);
        String key = DatabaseHelper.monthKey(year, month);
        double monthIncome = db.getTotal(Transaction.TYPE_INCOME, key);
        double monthExpense = db.getTotal(Transaction.TYPE_EXPENSE, key);
        double savings = monthIncome - monthExpense;
        textMonthTitle.setText(getString(R.string.month_summary, Formatter.monthLabel(month, year)));
        textMonthIncome.setText(Formatter.money(this, monthIncome));
        textMonthExpense.setText(Formatter.money(this, monthExpense));
        textMonthSavings.setText(Formatter.money(this, savings));
        textMonthSavings.setTextColor(ContextCompat.getColor(this,
                savings < 0 ? R.color.expense : R.color.income));

        List<Transaction> recent = db.getTransactions(null, null, -1, RECENT_COUNT);
        adapter.setItems(recent);
        textEmpty.setVisibility(recent.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
