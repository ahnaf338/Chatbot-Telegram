package uas_chatbot_pbo;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.DriverManager;
import java.sql.*;
import java.sql.ResultSet;
import org.json.JSONArray;
import org.json.JSONObject;

public class ChatbotTelegram {

  private static final String TOKEN = System.getenv("TELEGRAM_BOT_TOKEN") != null
      ? System.getenv("TELEGRAM_BOT_TOKEN")
      : "YOUR_TELEGRAM_BOT_TOKEN"; // Set environment variable TELEGRAM_BOT_TOKEN
  
    private static final String BASE_URL = "https://api.telegram.org/bot" + TOKEN + "/";

    public static void main(String[] args) {
        System.out.println("Bot Telegram Berhasil Dijalankan...");
        int lastUpdateId = 0;

        // Loop terus-menerus untuk ngecek chat masuk (Long Polling)
        while (true) {
            try {
                String urlString = BASE_URL + "getUpdates?offset=" + (lastUpdateId + 1) + "&timeout=30";
                URL url = new URL(urlString);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) {
                    response.append(line);
                }
                in.close();

                // Parsing JSON Response manual bawaan JDK
                JSONObject jsonResponse = new JSONObject(response.toString());
                JSONArray result = jsonResponse.getJSONArray("result");

                for (int i = 0; i < result.length(); i++) {
                    JSONObject update = result.getJSONObject(i);
                    lastUpdateId = update.getInt("update_id");

                    if (update.has("message")) {
                        JSONObject message = update.getJSONObject("message");
                        long chatId = message.getJSONObject("chat").getLong("id");
                        String firstName = message.getJSONObject("chat").optString("first_name", "User");
                        String textInput = message.optString("text", "").toLowerCase().trim();

                        prosesPesan(chatId, firstName, textInput);
                    }
                }
                Thread.sleep(1000); // Istirahat 1 detik tiap looping
            } catch (Exception e) {
                System.out.println("Koneksi Bot Error: " + e.getMessage());
            }
        }
    }

   private static void prosesPesan(long chatId, String nama, String pesan) {
    try {
        Connection conn = Koneksi.getKoneksi();
        
        // 1. Cek member (Logika verifikasi)
        String queryMember = "SELECT status_verifikasi FROM tb_member WHERE telegram_id = ?";
        PreparedStatement psMember = conn.prepareStatement(queryMember);
        psMember.setString(1, String.valueOf(chatId));
        ResultSet rsMember = psMember.executeQuery();

        if (!rsMember.next()) {
            // ... (kode insert member) ...
            kirimPesan(chatId, "Akun telah didaftarkan.");
            return; // Selesai jika user baru
        }
        
        // 2. Jika sudah terverifikasi, cari jawaban
        String queryBot = "SELECT jawaban FROM tb_knowledge WHERE pertanyaan = ?";
        PreparedStatement psBot = conn.prepareStatement(queryBot);
        psBot.setString(1, pesan);
        ResultSet rsBot = psBot.executeQuery();

        String jawabanBot = "";
        if (rsBot.next()) {
            jawabanBot = rsBot.getString("jawaban");
        } else {
            jawabanBot = "Maaf, keyword '" + pesan + "' tidak ditemukan.";
        }

        // 3. KIRIM DAN SIMPAN (Pastikan ini ada di luar if/else jawaban)
        kirimPesan(chatId, jawabanBot);
        
        // PEMANGGILAN FUNGSI SIMPAN
       simpanKeHistory(String.valueOf(chatId), pesan, jawabanBot);

    } catch (Exception e) {
        System.out.println("Gagal proses data: " + e.getMessage());
    }
}

    private static void kirimPesan(long chatId, String teks) {
        try {
            String urlString = BASE_URL + "sendMessage?chat_id=" + chatId + "&text=" + URLEncoder.encode(teks, "UTF-8");
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.getInputStream().read(); // Eksekusi kirim
        } catch (Exception e) {
            System.out.println("Gagal kirim pesan: " + e.getMessage());
        }
        
    }
    
    
public static void simpanKeHistory(String idUser, String pesanMasuk, String jawabanBot) {
    try {
        java.sql.Connection conn = Koneksi.getKoneksi();
        String sql = "INSERT INTO tb_history (telegram_id, pesan_masuk, pesan_keluar, waktu) VALUES (?, ?, ?, NOW())";
        java.sql.PreparedStatement pst = conn.prepareStatement(sql);
        pst.setString(1, idUser);
        pst.setString(2, pesanMasuk);
        pst.setString(3, jawabanBot);
        pst.executeUpdate();
    } catch (Exception e) {
        System.err.println("Gagal simpan ke DB: " + e.getMessage());
    }
}
public static void kirimBroadcast(String pesan) {
        try {
            Connection conn = Koneksi.getKoneksi();
            ResultSet rs = conn.createStatement().executeQuery("SELECT telegram_id FROM tb_member");
            while (rs.next()) {
                kirimPesan(rs.getLong("telegram_id"), pesan);
            }
        } catch (Exception e) { System.out.println("Gagal Broadcast: " + e.getMessage()); }
    }
}
    


