package com.example.expensetracker.activities;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.expensetracker.R;
import com.example.expensetracker.utils.InsetsHelper;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.utils.Prefs;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.Arrays;
import java.util.List;

/** Réglages : devise, seuil d'alerte, confirmation, effacement des données, à propos. */
public class SettingsActivity extends BaseNavActivity {

    private static final Integer[] ALERT_CHOICES = {50, 70, 80, 90};

    private DatabaseHelper db;
    private TextView textDataCount;

    @Override
    protected int getNavItemId() {
        return R.id.nav_settings;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        InsetsHelper.apply(findViewById(R.id.root), false);
        db = DatabaseHelper.getInstance(this);
        textDataCount = findViewById(R.id.text_data_count);

        setupCurrency();
        setupAlertPercent();

        MaterialSwitch switchConfirm = findViewById(R.id.switch_confirm_delete);
        switchConfirm.setChecked(Prefs.isConfirmDelete(this));
        switchConfirm.setOnCheckedChangeListener((b, checked) -> Prefs.setConfirmDelete(this, checked));

        findViewById(R.id.button_clear_data).setOnClickListener(v -> askClearData());

        TextView textVersion = findViewById(R.id.text_version);
        textVersion.setText(getString(R.string.version_label, getVersionName()));

        setupBottomNav();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateDataCount();
    }

    private void setupCurrency() {
        Spinner spinner = findViewById(R.id.spinner_currency);
        List<String> currencies = Arrays.asList(getResources().getStringArray(R.array.currencies));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, currencies);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinner.setAdapter(adapter);
        int index = currencies.indexOf(Prefs.getCurrency(this));
        spinner.setSelection(Math.max(index, 0));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Prefs.setCurrency(SettingsActivity.this, currencies.get(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupAlertPercent() {
        Spinner spinner = findViewById(R.id.spinner_alert);
        List<Integer> values = Arrays.asList(ALERT_CHOICES);
        String[] labels = new String[values.size()];
        for (int i = 0; i < values.size(); i++) {
            labels[i] = getString(R.string.percent_value, values.get(i));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, labels);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinner.setAdapter(adapter);
        int index = values.indexOf(Prefs.getAlertPercent(this));
        spinner.setSelection(index >= 0 ? index : values.indexOf(Prefs.DEFAULT_ALERT_PERCENT));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Prefs.setAlertPercent(SettingsActivity.this, values.get(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void updateDataCount() {
        int count = db.countTransactions();
        textDataCount.setText(getResources().getQuantityString(R.plurals.transaction_count, count, count));
    }

    private void askClearData() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.clear_data_title)
                .setMessage(R.string.clear_data_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.clear_data_confirm, (d, w) -> {
                    db.clearAllData();
                    updateDataCount();
                    Toast.makeText(this, R.string.data_cleared, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private String getVersionName() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "1.0";
        }
    }
}
