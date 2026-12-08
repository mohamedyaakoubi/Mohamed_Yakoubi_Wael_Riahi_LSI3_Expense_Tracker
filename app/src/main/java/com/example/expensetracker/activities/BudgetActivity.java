package com.example.expensetracker.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.R;
import com.example.expensetracker.utils.InsetsHelper;
import com.example.expensetracker.adapters.BudgetAdapter;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Budget;
import com.example.expensetracker.models.Category;
import com.example.expensetracker.models.Transaction;
import com.example.expensetracker.utils.Formatter;
import com.example.expensetracker.utils.MonthSelector;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Budgets du mois : création, modification, suppression et suivi des dépenses. */
public class BudgetActivity extends BaseNavActivity {

    private DatabaseHelper db;
    private MonthSelector monthSelector;
    private BudgetAdapter adapter;
    private TextView textEmpty;

    @Override
    protected int getNavItemId() {
        return R.id.nav_budgets;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budgets);
        InsetsHelper.apply(findViewById(R.id.root), false);
        db = DatabaseHelper.getInstance(this);
        textEmpty = findViewById(R.id.text_empty);

        RecyclerView recycler = findViewById(R.id.recycler_budgets);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BudgetAdapter(new BudgetAdapter.Listener() {
            @Override
            public void onEdit(Budget budget) {
                showBudgetDialog(budget);
            }

            @Override
            public void onDelete(Budget budget) {
                askDelete(budget);
            }
        });
        recycler.setAdapter(adapter);

        monthSelector = new MonthSelector(findViewById(android.R.id.content),
                R.id.button_prev_month, R.id.text_month, R.id.button_next_month,
                (month, year) -> refresh());

        findViewById(R.id.fab_add_budget).setOnClickListener(v -> showBudgetDialog(null));
        setupBottomNav();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        List<Budget> budgets = db.getBudgets(monthSelector.getMonth(), monthSelector.getYear());
        adapter.setItems(budgets);
        textEmpty.setVisibility(budgets.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /**
     * Boîte de dialogue pour créer (budget == null) ou modifier un budget.
     * En modification, seule la limite change : la catégorie reste la même.
     */
    private void showBudgetDialog(Budget budget) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_budget, null);
        Spinner spinner = view.findViewById(R.id.spinner_budget_category);
        TextInputLayout layoutAmount = view.findViewById(R.id.layout_budget_amount);
        TextInputEditText editAmount = view.findViewById(R.id.edit_budget_amount);
        TextView textMonth = view.findViewById(R.id.text_budget_month);
        textMonth.setText(Formatter.monthLabel(monthSelector.getMonth(), monthSelector.getYear()));

        // Premier choix : budget général (id -1), puis les catégories de dépense.
        List<Category> choices = new ArrayList<>();
        if (budget == null) {
            choices.add(new Category(-1, getString(R.string.budget_general), Transaction.TYPE_EXPENSE));
            choices.addAll(db.getCategories(Transaction.TYPE_EXPENSE));
        } else {
            String name = budget.isGeneral() ? getString(R.string.budget_general) : budget.getCategoryName();
            choices.add(new Category(budget.isGeneral() ? -1 : budget.getCategoryId(), name,
                    Transaction.TYPE_EXPENSE));
            spinner.setEnabled(false);
            editAmount.setText(String.valueOf(budget.getAmount()));
        }
        ArrayAdapter<Category> spinnerAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, choices);
        spinnerAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinner.setAdapter(spinnerAdapter);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(budget == null ? R.string.new_budget : R.string.edit_budget)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null) // remplacé plus bas pour valider avant de fermer
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = editAmount.getText() == null ? "" : editAmount.getText().toString();
            double amount = Formatter.parseAmount(text);
            if (text.trim().isEmpty()) {
                layoutAmount.setError(getString(R.string.error_amount_required));
                return;
            }
            if (amount <= 0) {
                layoutAmount.setError(getString(R.string.error_amount_positive));
                return;
            }
            amount = Math.round(amount * 100.0) / 100.0;
            if (amount <= 0) {
                layoutAmount.setError(getString(R.string.error_amount_positive));
                return;
            }

            if (budget == null) {
                Category chosen = (Category) spinner.getSelectedItem();
                Long categoryId = chosen.getId() == -1 ? null : chosen.getId();
                int month = monthSelector.getMonth();
                int year = monthSelector.getYear();
                if (db.budgetExists(categoryId, month, year)) {
                    layoutAmount.setError(getString(R.string.error_budget_exists));
                    return;
                }
                Budget b = new Budget(0, categoryId, chosen.getName(), amount, month, year);
                if (db.insertBudget(b) == -1) {
                    Toast.makeText(this, R.string.error_save, Toast.LENGTH_LONG).show();
                    return;
                }
                Toast.makeText(this, R.string.budget_added, Toast.LENGTH_SHORT).show();
            } else {
                db.updateBudgetAmount(budget.getId(), amount);
                Toast.makeText(this, R.string.budget_updated, Toast.LENGTH_SHORT).show();
            }
            dialog.dismiss();
            refresh();
        }));
        dialog.show();
    }

    private void askDelete(Budget budget) {
        String name = budget.isGeneral() ? getString(R.string.budget_general) : budget.getCategoryName();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_budget_title)
                .setMessage(getString(R.string.delete_budget_message, name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    db.deleteBudget(budget.getId());
                    Toast.makeText(this, R.string.budget_deleted, Toast.LENGTH_SHORT).show();
                    refresh();
                })
                .show();
    }
}
