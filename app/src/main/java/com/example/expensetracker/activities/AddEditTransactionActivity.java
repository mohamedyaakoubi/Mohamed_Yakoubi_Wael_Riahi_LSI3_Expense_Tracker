package com.example.expensetracker.activities;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.expensetracker.R;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Category;
import com.example.expensetracker.models.Transaction;
import com.example.expensetracker.utils.Formatter;
import com.example.expensetracker.utils.InsetsHelper;
import com.example.expensetracker.utils.Prefs;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Écran pour ajouter une transaction ou modifier une transaction existante. */
public class AddEditTransactionActivity extends AppCompatActivity {

    private static final String EXTRA_ID = "transaction_id";
    private static final String EXTRA_TYPE = "transaction_type";
    private static final String STATE_DATE = "state_date";
    private static final double MAX_AMOUNT = 1_000_000_000;
    private static final int MAX_DESCRIPTION = 100;

    private DatabaseHelper db;
    private long transactionId = -1; // -1 = nouvelle transaction
    private String currentType = Transaction.TYPE_EXPENSE;
    private String selectedDate;

    private MaterialButtonToggleGroup toggleType;
    private TextInputLayout layoutAmount, layoutDescription, layoutDate;
    private TextInputEditText editAmount, editDescription, editDate;
    private Spinner spinnerCategory;
    private TextView textCategoryError;
    private final List<Category> categories = new ArrayList<>();
    private ArrayAdapter<Category> categoryAdapter;

    /** Ouvre l'écran pour une nouvelle transaction du type donné. */
    public static void openNew(Context context, String type) {
        Intent intent = new Intent(context, AddEditTransactionActivity.class);
        intent.putExtra(EXTRA_TYPE, type);
        context.startActivity(intent);
    }

    /** Ouvre l'écran pour modifier la transaction d'id donné. */
    public static void openEdit(Context context, long id) {
        Intent intent = new Intent(context, AddEditTransactionActivity.class);
        intent.putExtra(EXTRA_ID, id);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_transaction);
        InsetsHelper.apply(findViewById(R.id.root), true);
        db = DatabaseHelper.getInstance(this);

        toggleType = findViewById(R.id.toggle_type);
        layoutAmount = findViewById(R.id.layout_amount);
        layoutDescription = findViewById(R.id.layout_description);
        layoutDate = findViewById(R.id.layout_date);
        editAmount = findViewById(R.id.edit_amount);
        editDescription = findViewById(R.id.edit_description);
        editDate = findViewById(R.id.edit_date);
        spinnerCategory = findViewById(R.id.spinner_category);
        textCategoryError = findViewById(R.id.text_category_error);
        TextView title = findViewById(R.id.text_title);
        MaterialButton buttonDelete = findViewById(R.id.button_delete);

        categoryAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, categories);
        categoryAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        Transaction existing = null;
        transactionId = getIntent().getLongExtra(EXTRA_ID, -1);
        if (transactionId != -1) {
            existing = db.getTransaction(transactionId);
            if (existing == null) {
                // La transaction a été supprimée entre-temps : on ferme proprement.
                Toast.makeText(this, R.string.transaction_not_found, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            currentType = existing.getType();
        } else {
            String type = getIntent().getStringExtra(EXTRA_TYPE);
            if (Transaction.TYPE_INCOME.equals(type)) currentType = Transaction.TYPE_INCOME;
        }

        title.setText(existing == null ? R.string.new_transaction : R.string.edit_transaction);
        buttonDelete.setVisibility(existing == null ? View.GONE : View.VISIBLE);

        toggleType.check(Transaction.TYPE_INCOME.equals(currentType)
                ? R.id.button_type_income : R.id.button_type_expense);
        loadCategories(existing == null ? -1 : existing.getCategoryId());

        if (savedInstanceState != null && savedInstanceState.getString(STATE_DATE) != null) {
            selectedDate = savedInstanceState.getString(STATE_DATE);
        } else if (existing != null) {
            selectedDate = existing.getDate();
            editAmount.setText(formatAmountForInput(existing.getAmount()));
            editDescription.setText(existing.getDescription());
        } else {
            selectedDate = Formatter.today();
        }
        editDate.setText(Formatter.displayDate(selectedDate));

        toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            currentType = checkedId == R.id.button_type_income
                    ? Transaction.TYPE_INCOME : Transaction.TYPE_EXPENSE;
            loadCategories(-1);
        });

        editDate.setOnClickListener(v -> showDatePicker());
        findViewById(R.id.button_back).setOnClickListener(v -> finish());
        findViewById(R.id.button_save).setOnClickListener(v -> save());
        buttonDelete.setOnClickListener(v -> askDelete());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_DATE, selectedDate);
    }

    private String formatAmountForInput(double amount) {
        if (amount == Math.rint(amount)) return String.valueOf((long) amount);
        return String.valueOf(amount);
    }

    /** Charge les catégories du type choisi et sélectionne celle donnée si possible. */
    private void loadCategories(long selectId) {
        categories.clear();
        categories.addAll(db.getCategories(currentType));
        categoryAdapter.notifyDataSetChanged();
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).getId() == selectId) {
                spinnerCategory.setSelection(i);
                return;
            }
        }
        if (!categories.isEmpty()) spinnerCategory.setSelection(0);
    }

    private void showDatePicker() {
        Calendar cal = Formatter.parseDbDate(selectedDate);
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> {
            selectedDate = Formatter.toDbDate(year, month, day);
            editDate.setText(Formatter.displayDate(selectedDate));
            layoutDate.setError(null);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    /** Vérifie les champs puis enregistre dans SQLite (INSERT ou UPDATE). */
    private void save() {
        boolean valid = true;

        String amountText = editAmount.getText() == null ? "" : editAmount.getText().toString();
        double amount = Formatter.parseAmount(amountText);
        if (amountText.trim().isEmpty()) {
            layoutAmount.setError(getString(R.string.error_amount_required));
            valid = false;
        } else if (amount <= 0) {
            layoutAmount.setError(getString(R.string.error_amount_positive));
            valid = false;
        } else if (amount > MAX_AMOUNT) {
            layoutAmount.setError(getString(R.string.error_amount_too_big));
            valid = false;
        } else {
            layoutAmount.setError(null);
        }

        String description = editDescription.getText() == null
                ? "" : editDescription.getText().toString().trim();
        if (description.isEmpty()) {
            layoutDescription.setError(getString(R.string.error_description_required));
            valid = false;
        } else if (description.length() > MAX_DESCRIPTION) {
            layoutDescription.setError(getString(R.string.error_description_long, MAX_DESCRIPTION));
            valid = false;
        } else {
            layoutDescription.setError(null);
        }

        Category category = (Category) spinnerCategory.getSelectedItem();
        if (category == null) {
            textCategoryError.setVisibility(View.VISIBLE);
            valid = false;
        } else {
            textCategoryError.setVisibility(View.GONE);
        }

        if (selectedDate == null || selectedDate.isEmpty()) {
            layoutDate.setError(getString(R.string.error_date_required));
            valid = false;
        }

        if (!valid) return;

        // Arrondi au centime pour éviter des montants comme 10.0000001.
        amount = Math.round(amount * 100.0) / 100.0;
        if (amount <= 0) {
            layoutAmount.setError(getString(R.string.error_amount_positive));
            return;
        }

        Transaction t = new Transaction(transactionId, amount, currentType, category.getId(),
                category.getName(), selectedDate, description);
        boolean ok;
        if (transactionId == -1) {
            ok = db.insertTransaction(t) != -1;
        } else {
            ok = db.updateTransaction(t);
        }

        if (ok) {
            Toast.makeText(this, transactionId == -1
                    ? R.string.transaction_added : R.string.transaction_updated, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, R.string.error_save, Toast.LENGTH_LONG).show();
        }
    }

    private void askDelete() {
        if (!Prefs.isConfirmDelete(this)) {
            delete();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_transaction_title)
                .setMessage(R.string.delete_transaction_simple)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> delete())
                .show();
    }

    private void delete() {
        if (db.deleteTransaction(transactionId)) {
            Toast.makeText(this, R.string.transaction_deleted, Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
