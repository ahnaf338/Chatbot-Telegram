package uas_chatbot_pbo;
import java.sql.*;

public class Koneksi {
    private static Connection koneksi;
    public static Connection getKoneksi() {
        if (koneksi == null) {
            try {
                String url = "jdbc:mysql://localhost:3306/db_chatbot";
                String user = "root";
                String password = "";
                koneksi = DriverManager.getConnection(url, user, password);
            } catch (Exception e) {
                System.out.println("Koneksi Error: " + e.getMessage());
            }
        }
        return koneksi;
    }
}