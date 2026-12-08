package com.example.expensetracker.activities;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.R;
import com.example.expensetracker.utils.InsetsHelper;
import com.example.expensetracker.adapters.TransactionAdapter;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Category;
import com.example.expensetracker.models.Transaction;
import com.example.expensetracker.utils.Prefs;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

/** Historique des transactions avec recherche et filtres. */
public class TransactionActivity extends BaseNavActivity {

    private DatabaseHelper db;
    private TransactionAdapter adapter;
    private EditText editSearch;
    private ChipGroup chipGroupType;
    private Spinner spinnerCategory;
    private TextView textEmpty, textCount;

    // Première entrée du Spinner = "Toutes les catégories" (id -1).
    private final List<Category> spinnerCategories = new ArrayList<>();
    private ArrayAdapter<Category> categoryAdapter;

    @Override
    protected int getNavItemId() {
        return R.id.nav_transactions;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transactions);
        InsetsHelper.apply(findViewById(R.id.root), false);
        db = DatabaseHelper.getInstance(this);

        editSearch = findViewById(R.id.edit_search);
        chipGroupType = findViewById(R.id.chip_group_type);
        spinnerCategory = findViewById(R.id.spinner_category_filter);
        textEmpty = findViewById(R.id.text_empty);
        textCount = findViewById(R.id.text_count);

        RecyclerView recycler = findViewById(R.id.recycler_transactions);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(new TransactionAdapter.Listener() {
            @Override
            public void onClick(Transaction transaction) {
                AddEditTransactionActivity.openEdit(TransactionActivity.this, transaction.getId());
            }

            @Override
            public void onLongClick(Transaction transaction) {
                askDelete(transaction);
            }
        });
        recycler.setAdapter(adapter);

        categoryAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, spinnerCategories);
        categoryAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);
        loadCategories();

        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refresh();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        chipGroupType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            // Le type change : la liste des catégories proposées change aussi.
            loadCategories();
            refresh();
        });

        spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                refresh();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v -> AddEditTransactionActivity.openNew(this, Transaction.TYPE_EXPENSE));

        setupBottomNav();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    /** Type choisi par les puces, ou null pour "Tous". */
    private String selectedType() {
        int checked = chipGroupType.getCheckedChipId();
        if (checked == R.id.chip_income) return Transaction.TYPE_INCOME;
        if (checked == R.id.chip_expense) return Transaction.TYPE_EXPENSE;
        return null;
    }

    private void loadCategories() {
        spinnerCategories.clear();
        spinnerCategories.add(new Category(-1, getString(R.string.all_categories), null));
        String type = selectedType();
        for (Category c : db.getCategories(type)) {
            // Sans filtre de type, on précise le type pour distinguer les deux "Autre".
            String label = type == null
                    ? c.getName() + (Transaction.TYPE_INCOME.equals(c.getType())
                    ? getString(R.string.suffix_income) : getString(R.string.suffix_expense))
                    : c.getName();
            spinnerCategories.add(new Category(c.getId(), label, c.getType()));
        }
        categoryAdapter.notifyDataSetChanged();
        spinnerCategory.setSelection(0);
    }

    private void refresh() {
        if (adapter == null) return;
        Category selected = (Category) spinnerCategory.getSelectedItem();
        long categoryId = selected == null ? -1 : selected.getId();
        List<Transaction> list = db.getTransactions(editSearch.getText().toString(),
                selectedType(), categoryId, 0);
        adapter.setItems(list);
        textEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        textCount.setText(getResources().getQuantityString(R.plurals.transaction_count,
                list.size(), list.size()));
    }

    private void askDelete(Transaction t) {
        if (!Prefs.isConfirmDelete(this)) {
            delete(t);
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_transaction_title)
                .setMessage(getString(R.string.delete_transaction_message, t.getDescription()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> delete(t))
                .show();
    }

    private void delete(Transaction t) {
        if (db.deleteTransaction(t.getId())) {
            Toast.makeText(this, R.string.transaction_deleted, Toast.LENGTH_SHORT).show();
        }
        refresh();
    }
}
