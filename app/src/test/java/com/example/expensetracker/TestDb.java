package com.example.expensetracker;

import com.example.expensetracker.database.DatabaseHelper;

import java.lang.reflect.Field;

/** Outil de test : remet à zéro le singleton de la base entre deux tests. */
final class TestDb {

    private TestDb() {
    }

    static void reset() throws Exception {
        Field field = DatabaseHelper.class.getDeclaredField("instance");
        field.setAccessible(true);
        DatabaseHelper current = (DatabaseHelper) field.get(null);
        if (current != null) current.close();
        field.set(null, null);
    }
}
