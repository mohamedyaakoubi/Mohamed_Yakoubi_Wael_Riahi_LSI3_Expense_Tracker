package com.example.expensetracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensetracker.activities.AddEditTransactionActivity;
import com.example.expensetracker.activities.BudgetActivity;
import com.example.expensetracker.activities.DashboardActivity;
import com.example.expensetracker.activities.SettingsActivity;
import com.example.expensetracker.activities.StatisticsActivity;
import com.example.expensetracker.activities.TransactionActivity;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Budget;
import com.example.expensetracker.models.Category;
import com.example.expensetracker.models.Transaction;
import com.example.expensetracker.utils.Formatter;
import com.google.android.material.textfield.TextInputLayout;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowLooper;

import java.util.Calendar;

/**
 * Simule l'utilisation de l'application sans émulateur : Robolectric crée les écrans
 * en mémoire, le test remplit les champs, touche les boutons et lit le résultat.
 */
@RunWith(AndroidJUnit4.class)
public class AppFlowTest {

    private Context context;
    private DatabaseHelper db;

    @Before
    public void setUp() throws Exception {
        TestDb.reset();
        context = ApplicationProvider.getApplicationContext();
        db = DatabaseHelper.getInstance(context);
    }

    @After
    public void tearDown() throws Exception {
        TestDb.reset();
    }

    private Intent newTransactionIntent(String type) {
        Intent intent = new Intent(context, AddEditTransactionActivity.class);
        intent.putExtra("transaction_type", type);
        return intent;
    }

    private String thisMonthDate() {
        Calendar now = Calendar.getInstance();
        return Formatter.toDbDate(now.get(Calendar.YEAR), now.get(Calendar.MONTH), 1);
    }

    @Test
    public void allScreensOpenOnAnEmptyDatabase() {
        assertNotNull(Robolectric.buildActivity(DashboardActivity.class).setup().get());
        assertNotNull(Robolectric.buildActivity(TransactionActivity.class).setup().get());
        assertNotNull(Robolectric.buildActivity(StatisticsActivity.class).setup().get());
        assertNotNull(Robolectric.buildActivity(BudgetActivity.class).setup().get());
        assertNotNull(Robolectric.buildActivity(SettingsActivity.class).setup().get());
        assertNotNull(Robolectric.buildActivity(AddEditTransactionActivity.class,
                newTransactionIntent(Transaction.TYPE_EXPENSE)).setup().get());
    }

    @Test
    public void addingAnIncomeSavesItAndUpdatesTheDashboard() {
        ActivityController<DashboardActivity> dashboard =
                Robolectric.buildActivity(DashboardActivity.class).setup();
        TextView balance = dashboard.get().findViewById(R.id.text_balance);
        assertEquals(Formatter.money(context, 0), balance.getText().toString());

        AddEditTransactionActivity form = Robolectric.buildActivity(AddEditTransactionActivity.class,
                newTransactionIntent(Transaction.TYPE_INCOME)).setup().get();
        ((EditText) form.findViewById(R.id.edit_amount)).setText("1500");
        ((EditText) form.findViewById(R.id.edit_description)).setText("Salaire");
        form.findViewById(R.id.button_save).performClick();

        assertTrue("l'écran se ferme après l'enregistrement", form.isFinishing());
        assertEquals(1, db.countTransactions());
        Transaction saved = db.getTransactions(null, null, -1, 0).get(0);
        assertEquals(Transaction.TYPE_INCOME, saved.getType());
        assertEquals(1500, saved.getAmount(), 0.001);

        // Retour sur l'accueil : onResume recharge les chiffres depuis SQLite.
        dashboard.pause().resume();
        assertEquals(Formatter.money(context, 1500), balance.getText().toString());
        RecyclerView recent = dashboard.get().findViewById(R.id.recycler_recent);
        assertEquals(1, recent.getAdapter().getItemCount());
    }

    @Test
    public void invalidInputIsRefused() {
        AddEditTransactionActivity form = Robolectric.buildActivity(AddEditTransactionActivity.class,
                newTransactionIntent(Transaction.TYPE_EXPENSE)).setup().get();

        // Champs vides
        form.findViewById(R.id.button_save).performClick();
        TextInputLayout amountLayout = form.findViewById(R.id.layout_amount);
        TextInputLayout descriptionLayout = form.findViewById(R.id.layout_description);
        assertNotNull(amountLayout.getError());
        assertNotNull(descriptionLayout.getError());

        // Montant nul
        ((EditText) form.findViewById(R.id.edit_amount)).setText("0");
        ((EditText) form.findViewById(R.id.edit_description)).setText("Test");
        form.findViewById(R.id.button_save).performClick();
        assertEquals(context.getString(R.string.error_amount_positive), amountLayout.getError().toString());

        assertEquals(0, db.countTransactions());
        assertTrue(!form.isFinishing());
    }

    @Test
    public void editingUpdatesTheSameRecordAndDeleteRemovesIt() {
        long cat = db.getCategories(Transaction.TYPE_EXPENSE).get(0).getId();
        long id = db.insertTransaction(new Transaction(0, 20, Transaction.TYPE_EXPENSE, cat, null,
                thisMonthDate(), "Déjeuner"));

        Intent edit = new Intent(context, AddEditTransactionActivity.class);
        edit.putExtra("transaction_id", id);
        AddEditTransactionActivity form = Robolectric.buildActivity(AddEditTransactionActivity.class, edit)
                .setup().get();
        assertEquals("Déjeuner", ((EditText) form.findViewById(R.id.edit_description)).getText().toString());
        assertEquals(View.VISIBLE, form.findViewById(R.id.button_delete).getVisibility());

        ((EditText) form.findViewById(R.id.edit_amount)).setText("22,5");
        form.findViewById(R.id.button_save).performClick();
        assertEquals(1, db.countTransactions());
        assertEquals(22.5, db.getTransaction(id).getAmount(), 0.001);

        // Suppression sans confirmation (réglage désactivé) pour rester simple dans le test.
        com.example.expensetracker.utils.Prefs.setConfirmDelete(context, false);
        AddEditTransactionActivity form2 = Robolectric.buildActivity(AddEditTransactionActivity.class, edit)
                .setup().get();
        form2.findViewById(R.id.button_delete).performClick();
        assertEquals(0, db.countTransactions());
    }

    @Test
    public void transactionListSearchAndTypeFilter() {
        long food = db.getCategories(Transaction.TYPE_EXPENSE).get(0).getId();
        long salary = db.getCategories(Transaction.TYPE_INCOME).get(0).getId();
        db.insertTransaction(new Transaction(0, 10, Transaction.TYPE_EXPENSE, food, null, thisMonthDate(), "Pizza"));
        db.insertTransaction(new Transaction(0, 900, Transaction.TYPE_INCOME, salary, null, thisMonthDate(), "Salaire"));

        TransactionActivity screen = Robolectric.buildActivity(TransactionActivity.class).setup().get();
        RecyclerView list = screen.findViewById(R.id.recycler_transactions);
        assertEquals(2, list.getAdapter().getItemCount());

        ((EditText) screen.findViewById(R.id.edit_search)).setText("piz");
        assertEquals(1, list.getAdapter().getItemCount());

        ((EditText) screen.findViewById(R.id.edit_search)).setText("");
        screen.findViewById(R.id.chip_income).performClick();
        ShadowLooper.idleMainLooper();
        assertEquals(1, list.getAdapter().getItemCount());
    }

    @Test
    public void statisticsAndBudgetsShowRealData() {
        long food = -1;
        for (Category c : db.getCategories(Transaction.TYPE_EXPENSE)) {
            if (c.getName().equals("Alimentation")) food = c.getId();
        }
        long salary = db.getCategories(Transaction.TYPE_INCOME).get(0).getId();
        db.insertTransaction(new Transaction(0, 1000, Transaction.TYPE_INCOME, salary, null, thisMonthDate(), "Salaire"));
        db.insertTransaction(new Transaction(0, 85, Transaction.TYPE_EXPENSE, food, null, thisMonthDate(), "Courses"));
        Calendar now = Calendar.getInstance();
        db.insertBudget(new Budget(0, food, null, 100, now.get(Calendar.MONTH) + 1, now.get(Calendar.YEAR)));

        StatisticsActivity stats = Robolectric.buildActivity(StatisticsActivity.class).setup().get();
        assertEquals(Formatter.money(context, 1000),
                ((TextView) stats.findViewById(R.id.text_stat_income)).getText().toString());
        assertEquals(Formatter.money(context, 915),
                ((TextView) stats.findViewById(R.id.text_stat_savings)).getText().toString());

        BudgetActivity budgets = Robolectric.buildActivity(BudgetActivity.class).setup().get();
        RecyclerView list = budgets.findViewById(R.id.recycler_budgets);
        assertEquals(1, list.getAdapter().getItemCount());
        // 85 sur 100 = 85 %, au-dessus du seuil d'alerte par défaut (80 %).
        list.measure(0, 0);
        list.layout(0, 0, 1080, 1920);
        View row = list.getChildAt(0);
        assertNotNull(row);
        TextView warning = row.findViewById(R.id.text_budget_warning);
        assertEquals(View.VISIBLE, warning.getVisibility());
    }

    @Test
    public void bottomNavigationOpensTheBudgetScreen() {
        DashboardActivity dashboard = Robolectric.buildActivity(DashboardActivity.class).setup().get();
        com.google.android.material.bottomnavigation.BottomNavigationView nav =
                dashboard.findViewById(R.id.bottom_nav);
        nav.setSelectedItemId(R.id.nav_budgets);
        Intent next = Shadows.shadowOf(dashboard).getNextStartedActivity();
        assertEquals(BudgetActivity.class.getName(), next.getComponent().getClassName());
    }
}
