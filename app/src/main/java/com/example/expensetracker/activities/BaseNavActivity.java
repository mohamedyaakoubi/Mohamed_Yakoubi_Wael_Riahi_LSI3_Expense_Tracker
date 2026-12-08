package com.example.expensetracker.activities;

import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.example.expensetracker.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Base commune des 5 écrans principaux : elle gère la barre de navigation du bas.
 * La pile reste courte : l'accueil reste toujours en dessous, et un onglet
 * remplace l'onglet précédent. Le bouton retour ramène donc à l'accueil.
 */
public abstract class BaseNavActivity extends AppCompatActivity {

    /** L'id du menu de l'onglet de cet écran (exemple : R.id.nav_home). */
    protected abstract int getNavItemId();

    protected void setupBottomNav() {
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setSelectedItemId(getNavItemId());
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == getNavItemId()) return true;
            openTab(id);
            return true;
        });
    }

    private void openTab(int id) {
        Class<?> target;
        if (id == R.id.nav_home) {
            target = DashboardActivity.class;
        } else if (id == R.id.nav_transactions) {
            target = TransactionActivity.class;
        } else if (id == R.id.nav_statistics) {
            target = StatisticsActivity.class;
        } else if (id == R.id.nav_budgets) {
            target = BudgetActivity.class;
        } else {
            target = SettingsActivity.class;
        }
        Intent intent = new Intent(this, target);
        if (target == DashboardActivity.class) {
            // Revient à l'accueil existant et ferme les écrans au-dessus.
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        startActivity(intent);
        overridePendingTransition(0, 0);
        if (!(this instanceof DashboardActivity)) {
            finish();
            overridePendingTransition(0, 0);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Remet l'onglet en surbrillance si l'utilisateur revient avec le bouton retour.
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        if (nav != null && nav.getSelectedItemId() != getNavItemId()) {
            nav.setSelectedItemId(getNavItemId());
        }
    }
}
