package com.example.expensetracker.models;

/**
 * Une transaction : un revenu ou une dépense.
 * La date suit le format "yyyy-MM-dd" (exemple : 2026-12-08).
 */
public class Transaction {

    public static final String TYPE_INCOME = "INCOME";
    public static final String TYPE_EXPENSE = "EXPENSE";

    private long id;
    private double amount;
    private String type;
    private long categoryId;
    private String categoryName; // rempli par la jointure avec la table categories
    private String date;
    private String description;

    public Transaction() {
    }

    public Transaction(long id, double amount, String type, long categoryId,
                       String categoryName, String date, String description) {
        this.id = id;
        this.amount = amount;
        this.type = type;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.date = date;
        this.description = description;
    }

    public boolean isIncome() {
        return TYPE_INCOME.equals(type);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
