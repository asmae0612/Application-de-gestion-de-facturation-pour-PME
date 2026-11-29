package com.pme.orm;

import com.pme.domain.Client;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public class DemoReflexion {

    public static void main(String[] args) {
        Class<?> classe = Client.class;

        Table table = classe.getAnnotation(Table.class);
        System.out.println("Table : " + table.name());

        List<String> colonnes = new ArrayList<>();
        for (Field champ : classe.getDeclaredFields()) {
            Column col = champ.getAnnotation(Column.class);
            if (col == null) continue;

            boolean estCle = champ.isAnnotationPresent(Id.class);
            System.out.println("Champ '" + champ.getName() + "' -> colonne '" + col.name() + "'"
                    + (estCle ? "  (cle primaire)" : ""));

            if (!estCle) {
                colonnes.add(col.name());
            }
        }

        String marques = String.join(", ", colonnes.stream().map(c -> "?").toList());
        String sql = "INSERT INTO " + table.name()
                + " (" + String.join(", ", colonnes) + ") VALUES (" + marques + ")";
        System.out.println();
        System.out.println("SQL genere : " + sql);
    }
}