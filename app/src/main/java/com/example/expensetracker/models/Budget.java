package com.example.expensetracker.models;

/**
 * Un budget mensuel.
 * categoryId vaut null pour le budget général (toutes les dépenses du mois).
 * spent contient le total des dépenses du mois, calculé depuis la table transactions.
 */
public class Budget {

    private long id;
    private Long categoryId;
    private String categoryName;
    private double amount;
    private int month; // 1 à 12
    private int year;
    private double spent;

    public Budget() {
    }

    public Budget(long id, Long categoryId, String categoryName, double amount, int month, int year) {
        this.id = id;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.amount = amount;
        this.month = month;
        this.year = year;
    }

    public boolean isGeneral() {
        return categoryId == null;
    }

    /** Part du budget déjà dépensée, en pourcentage (peut dépasser 100). */
    public int getPercentUsed() {
        if (amount <= 0) return 0;
        return (int) Math.round(spent * 100.0 / amount);
    }

    public double getRemaining() {
        return amount - spent;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public double getSpent() { return spent; }
    public void setSpent(double spent) { this.spent = spent; }
}
