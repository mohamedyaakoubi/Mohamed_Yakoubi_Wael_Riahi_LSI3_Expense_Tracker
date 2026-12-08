package com.example.expensetracker.models;

/**
 * Une catégorie de transaction (exemple : Alimentation, Salaire).
 * Le type vaut Transaction.TYPE_INCOME ou Transaction.TYPE_EXPENSE.
 */
public class Category {

    private long id;
    private String name;
    private String type;

    public Category(long id, String name, String type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }

    // Le Spinner affiche ce texte.
    @Override
    public String toString() {
        return name;
    }
}
