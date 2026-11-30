package com.pme;

import com.pme.config.Database;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class Main {
    public static void main(String[] args) throws Exception {
        Database.migrate();

        try (Connection conn = Database.getDataSource().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT current_database(), current_user, version()")) {

            if (rs.next()) {
                System.out.println("Base connectee : " + rs.getString(1));
                System.out.println("Utilisateur    : " + rs.getString(2));
                System.out.println("Version PG     : " + rs.getString(3));
            }
        }
    }
}