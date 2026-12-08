package com.example.expensetracker.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.expensetracker.models.Budget;
import com.example.expensetracker.models.Category;
import com.example.expensetracker.models.CategoryTotal;
import com.example.expensetracker.models.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Gère la base SQLite de l'application : création des tables, catégories de départ
 * et toutes les requêtes (INSERT, SELECT, UPDATE, DELETE).
 * Les écrans appellent ces méthodes et n'écrivent jamais de SQL eux-mêmes.
 * Toutes les valeurs passent par des paramètres "?" : aucune concaténation de texte saisi.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "expense_tracker.db";
    // Changer ce numéro déclenche onUpgrade() sur les téléphones qui ont déjà la base.
    private static final int DATABASE_VERSION = 1;

    // Table categories
    public static final String TABLE_CATEGORIES = "categories";
    public static final String COL_CAT_ID = "id";
    public static final String COL_CAT_NAME = "name";
    public static final String COL_CAT_TYPE = "type";

    // Table transactions
    public static final String TABLE_TRANSACTIONS = "transactions";
    public static final String COL_TR_ID = "id";
    public static final String COL_TR_AMOUNT = "amount";
    public static final String COL_TR_TYPE = "type";
    public static final String COL_TR_CATEGORY_ID = "category_id";
    public static final String COL_TR_DATE = "date";
    public static final String COL_TR_DESCRIPTION = "description";

    // Table budgets
    public static final String TABLE_BUDGETS = "budgets";
    public static final String COL_BU_ID = "id";
    public static final String COL_BU_CATEGORY_ID = "category_id";
    public static final String COL_BU_AMOUNT = "amount";
    public static final String COL_BU_MONTH = "month";
    public static final String COL_BU_YEAR = "year";

    private static final String[] EXPENSE_CATEGORIES = {
            "Alimentation", "Transport", "Shopping", "Loisirs",
            "Santé", "Éducation", "Factures", "Autre"
    };
    private static final String[] INCOME_CATEGORIES = {
            "Salaire", "Freelance", "Bourse", "Cadeaux", "Autre"
    };

    private static DatabaseHelper instance;

    /** Une seule instance pour toute l'application (patron singleton). */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // SQLite ne vérifie les clés étrangères que si on l'active.
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_CATEGORIES + " ("
                + COL_CAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_CAT_NAME + " TEXT NOT NULL, "
                + COL_CAT_TYPE + " TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_TRANSACTIONS + " ("
                + COL_TR_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TR_AMOUNT + " REAL NOT NULL CHECK (" + COL_TR_AMOUNT + " > 0), "
                + COL_TR_TYPE + " TEXT NOT NULL, "
                + COL_TR_CATEGORY_ID + " INTEGER NOT NULL REFERENCES "
                + TABLE_CATEGORIES + "(" + COL_CAT_ID + "), "
                + COL_TR_DATE + " TEXT NOT NULL, "
                + COL_TR_DESCRIPTION + " TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_BUDGETS + " ("
                + COL_BU_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_BU_CATEGORY_ID + " INTEGER REFERENCES "
                + TABLE_CATEGORIES + "(" + COL_CAT_ID + "), "
                + COL_BU_AMOUNT + " REAL NOT NULL CHECK (" + COL_BU_AMOUNT + " > 0), "
                + COL_BU_MONTH + " INTEGER NOT NULL, "
                + COL_BU_YEAR + " INTEGER NOT NULL)");

        // Index pour accélérer les recherches par date (statistiques, budgets).
        db.execSQL("CREATE INDEX idx_transactions_date ON " + TABLE_TRANSACTIONS
                + "(" + COL_TR_DATE + ")");

        seedCategories(db);
    }

    /** Ajoute les catégories prédéfinies à la création de la base. */
    private void seedCategories(SQLiteDatabase db) {
        for (String name : EXPENSE_CATEGORIES) {
            insertCategory(db, name, Transaction.TYPE_EXPENSE);
        }
        for (String name : INCOME_CATEGORIES) {
            insertCategory(db, name, Transaction.TYPE_INCOME);
        }
    }

    private void insertCategory(SQLiteDatabase db, String name, String type) {
        ContentValues values = new ContentValues();
        values.put(COL_CAT_NAME, name);
        values.put(COL_CAT_TYPE, type);
        db.insert(TABLE_CATEGORIES, null, values);
    }

    /**
     * Stratégie de version : chaque nouvelle version ajoute un "case" qui modifie
     * les tables sans effacer les données. Exemple pour une future version 2 :
     *   case 1: db.execSQL("ALTER TABLE transactions ADD COLUMN note TEXT");
     * Pas de "break" : un téléphone en version 1 applique toutes les étapes dans l'ordre.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        switch (oldVersion) {
            case 1:
                // Version actuelle : rien à migrer pour l'instant.
            default:
                break;
        }
    }

    // ---------------------------------------------------------------------
    // Catégories
    // ---------------------------------------------------------------------

    /** Renvoie les catégories d'un type, ou toutes si type vaut null. */
    public List<Category> getCategories(String type) {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String selection = null;
        String[] args = null;
        if (type != null) {
            selection = COL_CAT_TYPE + " = ?";
            args = new String[]{type};
        }
        try (Cursor c = db.query(TABLE_CATEGORIES, null, selection, args, null, null,
                COL_CAT_TYPE + " DESC, " + COL_CAT_ID + " ASC")) {
            while (c.moveToNext()) {
                list.add(new Category(
                        c.getLong(c.getColumnIndexOrThrow(COL_CAT_ID)),
                        c.getString(c.getColumnIndexOrThrow(COL_CAT_NAME)),
                        c.getString(c.getColumnIndexOrThrow(COL_CAT_TYPE))));
            }
        }
        return list;
    }

    // ---------------------------------------------------------------------
    // Transactions
    // ---------------------------------------------------------------------

    private ContentValues toValues(Transaction t) {
        ContentValues values = new ContentValues();
        values.put(COL_TR_AMOUNT, t.getAmount());
        values.put(COL_TR_TYPE, t.getType());
        values.put(COL_TR_CATEGORY_ID, t.getCategoryId());
        values.put(COL_TR_DATE, t.getDate());
        values.put(COL_TR_DESCRIPTION, t.getDescription());
        return values;
    }

    /** INSERT : renvoie l'id créé, ou -1 en cas d'échec. */
    public long insertTransaction(Transaction t) {
        return getWritableDatabase().insert(TABLE_TRANSACTIONS, null, toValues(t));
    }

    /** UPDATE : renvoie true si une ligne a changé. */
    public boolean updateTransaction(Transaction t) {
        int rows = getWritableDatabase().update(TABLE_TRANSACTIONS, toValues(t),
                COL_TR_ID + " = ?", new String[]{String.valueOf(t.getId())});
        return rows > 0;
    }

    /** DELETE : supprime définitivement la transaction. */
    public boolean deleteTransaction(long id) {
        int rows = getWritableDatabase().delete(TABLE_TRANSACTIONS,
                COL_TR_ID + " = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    private static final String SELECT_TRANSACTIONS =
            "SELECT t." + COL_TR_ID + ", t." + COL_TR_AMOUNT + ", t." + COL_TR_TYPE + ", t."
                    + COL_TR_CATEGORY_ID + ", c." + COL_CAT_NAME + ", t." + COL_TR_DATE + ", t."
                    + COL_TR_DESCRIPTION
                    + " FROM " + TABLE_TRANSACTIONS + " t"
                    + " LEFT JOIN " + TABLE_CATEGORIES + " c ON c." + COL_CAT_ID
                    + " = t." + COL_TR_CATEGORY_ID;

    private Transaction readTransaction(Cursor c) {
        return new Transaction(c.getLong(0), c.getDouble(1), c.getString(2), c.getLong(3),
                c.getString(4), c.getString(5), c.getString(6));
    }

    /** SELECT d'une seule transaction, ou null si elle n'existe plus. */
    public Transaction getTransaction(long id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(SELECT_TRANSACTIONS + " WHERE t." + COL_TR_ID + " = ?",
                new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? readTransaction(c) : null;
        }
    }

    /**
     * SELECT avec filtres. Chaque filtre est ignoré s'il est vide.
     *
     * @param search     texte cherché dans la description (null ou vide = pas de filtre)
     * @param type       TYPE_INCOME, TYPE_EXPENSE ou null pour les deux
     * @param categoryId id de catégorie, ou -1 pour toutes
     * @param limit      nombre maximum de lignes, ou 0 pour tout
     */
    public List<Transaction> getTransactions(String search, String type, long categoryId, int limit) {
        StringBuilder sql = new StringBuilder(SELECT_TRANSACTIONS).append(" WHERE 1 = 1");
        List<String> args = new ArrayList<>();
        if (search != null && !search.trim().isEmpty()) {
            sql.append(" AND t.").append(COL_TR_DESCRIPTION).append(" LIKE ?");
            args.add("%" + search.trim() + "%");
        }
        if (type != null) {
            sql.append(" AND t.").append(COL_TR_TYPE).append(" = ?");
            args.add(type);
        }
        if (categoryId >= 0) {
            sql.append(" AND t.").append(COL_TR_CATEGORY_ID).append(" = ?");
            args.add(String.valueOf(categoryId));
        }
        sql.append(" ORDER BY t.").append(COL_TR_DATE).append(" DESC, t.").append(COL_TR_ID).append(" DESC");
        if (limit > 0) {
            sql.append(" LIMIT ").append(limit); // entier, pas un texte saisi
        }

        List<Transaction> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                list.add(readTransaction(c));
            }
        }
        return list;
    }

    /** Nombre total de transactions enregistrées. */
    public int countTransactions() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_TRANSACTIONS, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    /**
     * Somme des montants d'un type.
     *
     * @param monthKey "yyyy-MM" pour un mois précis, ou null pour toutes les dates
     */
    public double getTotal(String type, String monthKey) {
        String sql = "SELECT COALESCE(SUM(" + COL_TR_AMOUNT + "), 0) FROM " + TABLE_TRANSACTIONS
                + " WHERE " + COL_TR_TYPE + " = ?";
        String[] args;
        if (monthKey != null) {
            sql += " AND substr(" + COL_TR_DATE + ", 1, 7) = ?";
            args = new String[]{type, monthKey};
        } else {
            args = new String[]{type};
        }
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args)) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    /** Dépenses d'un mois groupées par catégorie, de la plus grande à la plus petite. */
    public List<CategoryTotal> getExpensesByCategory(String monthKey) {
        String sql = "SELECT c." + COL_CAT_NAME + ", SUM(t." + COL_TR_AMOUNT + ") AS total"
                + " FROM " + TABLE_TRANSACTIONS + " t"
                + " JOIN " + TABLE_CATEGORIES + " c ON c." + COL_CAT_ID + " = t." + COL_TR_CATEGORY_ID
                + " WHERE t." + COL_TR_TYPE + " = ? AND substr(t." + COL_TR_DATE + ", 1, 7) = ?"
                + " GROUP BY c." + COL_CAT_ID
                + " ORDER BY total DESC";
        List<CategoryTotal> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, new String[]{Transaction.TYPE_EXPENSE, monthKey})) {
            while (c.moveToNext()) {
                list.add(new CategoryTotal(c.getString(0), c.getDouble(1)));
            }
        }
        return list;
    }

    // ---------------------------------------------------------------------
    // Budgets
    // ---------------------------------------------------------------------

    public static String monthKey(int year, int month) {
        return String.format(Locale.US, "%04d-%02d", year, month);
    }

    /** Dépenses réelles d'un mois, pour une catégorie ou pour tout (categoryId null). */
    public double getSpent(Long categoryId, int month, int year) {
        String sql = "SELECT COALESCE(SUM(" + COL_TR_AMOUNT + "), 0) FROM " + TABLE_TRANSACTIONS
                + " WHERE " + COL_TR_TYPE + " = ? AND substr(" + COL_TR_DATE + ", 1, 7) = ?";
        List<String> args = new ArrayList<>();
        args.add(Transaction.TYPE_EXPENSE);
        args.add(monthKey(year, month));
        if (categoryId != null) {
            sql += " AND " + COL_TR_CATEGORY_ID + " = ?";
            args.add(String.valueOf(categoryId));
        }
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args.toArray(new String[0]))) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    /** Budgets d'un mois, budget général en premier, avec le montant déjà dépensé. */
    public List<Budget> getBudgets(int month, int year) {
        String sql = "SELECT b." + COL_BU_ID + ", b." + COL_BU_CATEGORY_ID + ", c." + COL_CAT_NAME
                + ", b." + COL_BU_AMOUNT + ", b." + COL_BU_MONTH + ", b." + COL_BU_YEAR
                + " FROM " + TABLE_BUDGETS + " b"
                + " LEFT JOIN " + TABLE_CATEGORIES + " c ON c." + COL_CAT_ID + " = b." + COL_BU_CATEGORY_ID
                + " WHERE b." + COL_BU_MONTH + " = ? AND b." + COL_BU_YEAR + " = ?"
                + " ORDER BY (b." + COL_BU_CATEGORY_ID + " IS NOT NULL), c." + COL_CAT_NAME;
        List<Budget> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(month), String.valueOf(year)})) {
            while (c.moveToNext()) {
                Long categoryId = c.isNull(1) ? null : c.getLong(1);
                list.add(new Budget(c.getLong(0), categoryId, c.getString(2),
                        c.getDouble(3), c.getInt(4), c.getInt(5)));
            }
        }
        for (Budget b : list) {
            b.setSpent(getSpent(b.getCategoryId(), b.getMonth(), b.getYear()));
        }
        return list;
    }

    /** Vrai si un budget existe déjà pour cette catégorie (ou le général) et ce mois. */
    public boolean budgetExists(Long categoryId, int month, int year) {
        String sql = "SELECT COUNT(*) FROM " + TABLE_BUDGETS
                + " WHERE " + COL_BU_MONTH + " = ? AND " + COL_BU_YEAR + " = ? AND ";
        String[] args;
        if (categoryId == null) {
            sql += COL_BU_CATEGORY_ID + " IS NULL";
            args = new String[]{String.valueOf(month), String.valueOf(year)};
        } else {
            sql += COL_BU_CATEGORY_ID + " = ?";
            args = new String[]{String.valueOf(month), String.valueOf(year), String.valueOf(categoryId)};
        }
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args)) {
            return c.moveToFirst() && c.getInt(0) > 0;
        }
    }

    public long insertBudget(Budget b) {
        ContentValues values = new ContentValues();
        if (b.getCategoryId() == null) {
            values.putNull(COL_BU_CATEGORY_ID);
        } else {
            values.put(COL_BU_CATEGORY_ID, b.getCategoryId());
        }
        values.put(COL_BU_AMOUNT, b.getAmount());
        values.put(COL_BU_MONTH, b.getMonth());
        values.put(COL_BU_YEAR, b.getYear());
        return getWritableDatabase().insert(TABLE_BUDGETS, null, values);
    }

    /** UPDATE du montant d'un budget. */
    public boolean updateBudgetAmount(long id, double amount) {
        ContentValues values = new ContentValues();
        values.put(COL_BU_AMOUNT, amount);
        int rows = getWritableDatabase().update(TABLE_BUDGETS, values,
                COL_BU_ID + " = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public boolean deleteBudget(long id) {
        int rows = getWritableDatabase().delete(TABLE_BUDGETS,
                COL_BU_ID + " = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    // ---------------------------------------------------------------------
    // Réglages
    // ---------------------------------------------------------------------

    /** Efface les transactions et les budgets. Les catégories prédéfinies restent. */
    public void clearAllData() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_TRANSACTIONS, null, null);
            db.delete(TABLE_BUDGETS, null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
