package com.example.expensetracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Budget;
import com.example.expensetracker.models.Category;
import com.example.expensetracker.models.CategoryTotal;
import com.example.expensetracker.models.Transaction;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/** Vérifie la base SQLite : catégories, CRUD des transactions, totaux et budgets. */
@RunWith(AndroidJUnit4.class)
public class DatabaseHelperTest {

    private DatabaseHelper db;

    @Before
    public void setUp() throws Exception {
        TestDb.reset();
        Context context = ApplicationProvider.getApplicationContext();
        db = DatabaseHelper.getInstance(context);
    }

    @After
    public void tearDown() throws Exception {
        TestDb.reset();
    }

    private long categoryId(String name, String type) {
        for (Category c : db.getCategories(type)) {
            if (c.getName().equals(name)) return c.getId();
        }
        throw new AssertionError("catégorie absente : " + name);
    }

    private long add(double amount, String type, String category, String date, String description) {
        Transaction t = new Transaction(0, amount, type, categoryId(category, type), null, date, description);
        return db.insertTransaction(t);
    }

    @Test
    public void categoriesAreSeededAtCreation() {
        assertEquals(8, db.getCategories(Transaction.TYPE_EXPENSE).size());
        assertEquals(5, db.getCategories(Transaction.TYPE_INCOME).size());
        assertEquals(13, db.getCategories(null).size());
    }

    @Test
    public void emptyDatabaseGivesZeroAndEmptyLists() {
        assertEquals(0, db.getTotal(Transaction.TYPE_INCOME, null), 0.001);
        assertEquals(0, db.getTotal(Transaction.TYPE_EXPENSE, "2026-12"), 0.001);
        assertTrue(db.getTransactions(null, null, -1, 5).isEmpty());
        assertTrue(db.getExpensesByCategory("2026-12").isEmpty());
        assertTrue(db.getBudgets(12, 2026).isEmpty());
        assertEquals(0, db.countTransactions());
    }

    @Test
    public void insertSelectUpdateDelete() {
        long id = add(25.5, Transaction.TYPE_EXPENSE, "Alimentation", "2026-12-05", "Courses");
        assertNotEquals(-1, id);

        Transaction t = db.getTransaction(id);
        assertEquals(25.5, t.getAmount(), 0.001);
        assertEquals("Alimentation", t.getCategoryName());
        assertEquals("Courses", t.getDescription());

        t.setAmount(30);
        t.setDescription("Courses du samedi");
        assertTrue(db.updateTransaction(t));
        assertEquals(30, db.getTransaction(id).getAmount(), 0.001);
        assertEquals("Courses du samedi", db.getTransaction(id).getDescription());

        assertTrue(db.deleteTransaction(id));
        assertNull(db.getTransaction(id));
        assertEquals(0, db.countTransactions());
    }

    @Test
    public void totalsByMonthAndAllTime() {
        add(1500, Transaction.TYPE_INCOME, "Salaire", "2026-12-01", "Salaire décembre");
        add(200, Transaction.TYPE_EXPENSE, "Factures", "2026-12-03", "Électricité");
        add(50, Transaction.TYPE_EXPENSE, "Transport", "2026-11-28", "Taxi");

        assertEquals(1500, db.getTotal(Transaction.TYPE_INCOME, null), 0.001);
        assertEquals(250, db.getTotal(Transaction.TYPE_EXPENSE, null), 0.001);
        assertEquals(200, db.getTotal(Transaction.TYPE_EXPENSE, "2026-12"), 0.001);
        assertEquals(50, db.getTotal(Transaction.TYPE_EXPENSE, "2026-11"), 0.001);
    }

    @Test
    public void searchAndFilters() {
        add(1500, Transaction.TYPE_INCOME, "Salaire", "2026-12-01", "Salaire décembre");
        add(12, Transaction.TYPE_EXPENSE, "Alimentation", "2026-12-02", "Pizza");
        add(8, Transaction.TYPE_EXPENSE, "Alimentation", "2026-12-04", "Café et pizza");
        add(40, Transaction.TYPE_EXPENSE, "Loisirs", "2026-12-06", "Cinéma");

        assertEquals(2, db.getTransactions("pizza", null, -1, 0).size());
        assertEquals(1, db.getTransactions(null, Transaction.TYPE_INCOME, -1, 0).size());
        assertEquals(3, db.getTransactions(null, Transaction.TYPE_EXPENSE, -1, 0).size());
        long food = categoryId("Alimentation", Transaction.TYPE_EXPENSE);
        assertEquals(2, db.getTransactions(null, null, food, 0).size());
        assertEquals(2, db.getTransactions(null, null, -1, 2).size());

        // La plus récente arrive en premier.
        assertEquals("Cinéma", db.getTransactions(null, null, -1, 0).get(0).getDescription());

        // Un texte avec un guillemet ne casse pas la requête (paramètres "?").
        assertTrue(db.getTransactions("l'ami", null, -1, 0).isEmpty());
    }

    @Test
    public void expensesGroupedByCategory() {
        add(100, Transaction.TYPE_EXPENSE, "Shopping", "2026-12-02", "Veste");
        add(30, Transaction.TYPE_EXPENSE, "Alimentation", "2026-12-03", "Marché");
        add(20, Transaction.TYPE_EXPENSE, "Alimentation", "2026-12-04", "Boulangerie");
        add(999, Transaction.TYPE_EXPENSE, "Shopping", "2026-11-04", "Autre mois");

        List<CategoryTotal> totals = db.getExpensesByCategory("2026-12");
        assertEquals(2, totals.size());
        assertEquals("Shopping", totals.get(0).getCategoryName());
        assertEquals(100, totals.get(0).getTotal(), 0.001);
        assertEquals(50, totals.get(1).getTotal(), 0.001);
    }

    @Test
    public void budgetsFollowRealExpenses() {
        long food = categoryId("Alimentation", Transaction.TYPE_EXPENSE);
        db.insertBudget(new Budget(0, null, null, 500, 12, 2026));
        db.insertBudget(new Budget(0, food, null, 100, 12, 2026));
        add(90, Transaction.TYPE_EXPENSE, "Alimentation", "2026-12-02", "Courses");
        add(60, Transaction.TYPE_EXPENSE, "Transport", "2026-12-03", "Essence");
        add(70, Transaction.TYPE_INCOME, "Cadeaux", "2026-12-03", "Cadeau");

        List<Budget> budgets = db.getBudgets(12, 2026);
        assertEquals(2, budgets.size());
        Budget general = budgets.get(0);
        assertTrue(general.isGeneral());
        assertEquals(150, general.getSpent(), 0.001); // les revenus ne comptent pas
        assertEquals(350, general.getRemaining(), 0.001);

        Budget foodBudget = budgets.get(1);
        assertEquals(90, foodBudget.getSpent(), 0.001);
        assertEquals(90, foodBudget.getPercentUsed());

        assertTrue(db.budgetExists(null, 12, 2026));
        assertTrue(db.budgetExists(food, 12, 2026));
        assertFalse(db.budgetExists(food, 1, 2027));

        assertTrue(db.updateBudgetAmount(foodBudget.getId(), 80));
        assertEquals(113, db.getBudgets(12, 2026).get(1).getPercentUsed());

        assertTrue(db.deleteBudget(general.getId()));
        assertEquals(1, db.getBudgets(12, 2026).size());
    }

    @Test
    public void invalidAmountIsRejectedByTheDatabase() {
        long id = add(-5, Transaction.TYPE_EXPENSE, "Autre", "2026-12-01", "Négatif");
        assertEquals(-1, id);
        assertEquals(0, db.countTransactions());
    }

    @Test
    public void clearAllDataKeepsCategories() {
        add(10, Transaction.TYPE_EXPENSE, "Autre", "2026-12-01", "Test");
        db.insertBudget(new Budget(0, null, null, 100, 12, 2026));
        db.clearAllData();
        assertEquals(0, db.countTransactions());
        assertTrue(db.getBudgets(12, 2026).isEmpty());
        assertEquals(13, db.getCategories(null).size());
    }

    @Test
    public void dataSurvivesReopeningTheDatabase() throws Exception {
        add(42, Transaction.TYPE_INCOME, "Freelance", "2026-12-01", "Site web");
        TestDb.reset(); // ferme la base comme à la fermeture de l'application
        db = DatabaseHelper.getInstance(ApplicationProvider.getApplicationContext());
        assertEquals(1, db.countTransactions());
        assertEquals(13, db.getCategories(null).size()); // pas de doublons
    }
}
