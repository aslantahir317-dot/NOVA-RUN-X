package com.kodturbo.minecraftanalyzer;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {
    private static final int PICK_APK = 41;
    private TextView report;
    private Button exportButton;
    private String lastReport = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 28, 24, 20);
        root.setBackgroundColor(0xFF101827);

        TextView title = new TextView(this);
        title.setText("MINECRAFT AI ANALYZER");
        title.setTextColor(0xFF70E1C1);
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("APK dosyasını salt okunur şekilde incele. Oyun dosyasını değiştirmez.");
        sub.setTextColor(0xFFCBD5E1);
        sub.setTextSize(14);
        sub.setPadding(0, 10, 0, 18);
        root.addView(sub);

        Button pick = new Button(this);
        pick.setText("APK SEÇ VE ANALİZ ET");
        pick.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/vnd.android.package-archive");
            startActivityForResult(i, PICK_APK);
        });
        root.addView(pick);

        exportButton = new Button(this);
        exportButton.setText("RAPORU KAYDET");
        exportButton.setEnabled(false);
        exportButton.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TITLE, "minecraft-apk-analysis.txt");
            startActivityForResult(i, 42);
        });
        root.addView(exportButton);

        ScrollView scroll = new ScrollView(this);
        report = new TextView(this);
        report.setTextColor(0xFFE5E7EB);
        report.setTextSize(13);
        report.setText("Analiz için bir APK seç.\n\nBu sürüm dosya yapısını ve varlıkları inceler; oyunu çalıştırıp test etmez.");
        report.setPadding(4, 18, 4, 18);
        scroll.addView(report);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (requestCode == PICK_APK) {
                lastReport = analyze(uri);
                report.setText(lastReport);
                exportButton.setEnabled(true);
            } else if (requestCode == 42) {
                try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
                    if (out != null) out.write(lastReport.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
                Toast.makeText(this, "Rapor kaydedildi", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            report.setText("Analiz yapılamadı: " + e.getMessage());
        }
    }

    private String analyze(Uri uri) throws Exception {
        int entries = 0, png = 0, webp = 0, jpg = 0, json = 0, xml = 0, dex = 0, audio = 0;
        int mcWords = 0;
        boolean manifest = false;
        List<String> interesting = new ArrayList<>();
        List<String> names = new ArrayList<>();
        try (InputStream raw = getContentResolver().openInputStream(uri);
             ZipInputStream zip = new ZipInputStream(raw)) {
            ZipEntry e;
            byte[] buf = new byte[8192];
            while ((e = zip.getNextEntry()) != null) {
                if (e.isDirectory()) continue;
                entries++;
                String n = e.getName();
                String low = n.toLowerCase(Locale.ROOT);
                names.add(n);
                if (low.equals("androidmanifest.xml")) manifest = true;
                if (low.endsWith(".png")) png++;
                if (low.endsWith(".webp")) webp++;
                if (low.endsWith(".jpg") || low.endsWith(".jpeg")) jpg++;
                if (low.endsWith(".json")) json++;
                if (low.endsWith(".xml")) xml++;
                if (low.endsWith(".dex")) dex++;
                if (low.endsWith(".ogg") || low.endsWith(".mp3") || low.endsWith(".wav") || low.endsWith(".opus")) audio++;
                if (low.contains("block") || low.contains("biome") || low.contains("craft") ||
                    low.contains("inventory") || low.contains("item") || low.contains("texture")) {
                    mcWords++;
                    if (interesting.size() < 35) interesting.add(n);
                }
                while (zip.read(buf) != -1) { /* stream only; never extract or modify */ }
                zip.closeEntry();
            }
        }
        Collections.sort(interesting);
        StringBuilder s = new StringBuilder();
        s.append("MINECRAFT AI ANALYZER — RAPOR\n");
        s.append("==============================\n");
        s.append("İnceleme: APK ZIP içeriği (salt okunur)\n\n");
        s.append("DOSYA ÖZETİ\n");
        s.append("Toplam dosya: ").append(entries).append("\n");
        s.append("AndroidManifest.xml mevcut: ").append(manifest ? "Evet" : "Hayır / okunamadı").append("\n");
        s.append("DEX dosyası: ").append(dex).append("\n");
        s.append("PNG: ").append(png).append(" | WebP: ").append(webp).append(" | JPG: ").append(jpg).append("\n");
        s.append("JSON: ").append(json).append(" | XML: ").append(xml).append(" | Ses: ").append(audio).append("\n\n");
        s.append("OYUN VARLIĞI İPUÇLARI\n");
        s.append("Blok/biyom/crafting/envanter/eşya/texture adları içeren dosya: ").append(mcWords).append("\n");
        if (interesting.isEmpty()) s.append("Bu anahtar kelimelerle eşleşen dosya adı bulunamadı.\n");
        else for (String n : interesting) s.append(" • ").append(n).append("\n");
        s.append("\nÖN DEĞERLENDİRME\n");
        s.append("• Görsel dosyaları doku/arayüz varlıkları olabilir; yalnızca uzantıdan içerik doğrulanamaz.\n");
        s.append("• Blok, biyom, crafting ve envanter özelliklerinin çalıştığı bu taramayla kanıtlanamaz.\n");
        s.append("• Eksik özellik tespiti için dosya adları ve kaynak kodu daha ayrıntılı incelenmelidir.\n");
        s.append("• AndroidManifest ikili biçimde olduğundan bu sürüm manifest ayrıntılarını çözümlemez.\n");
        s.append("\nSINIRLAR\n");
        s.append("Bu rapor statik dosya taramasıdır. APK başlatılmaz, değiştirilmez veya yeniden paketlenmez.\n");
        s.append("Gerçek oyun testi (ekran, dokunma, performans) bu sürümde yapılmaz.\n");
        return s.toString();
    }
}
