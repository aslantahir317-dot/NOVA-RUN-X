package com.kodturbo.minecraftanalyzer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.graphics.Typeface;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.InputStream;
import java.io.File;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {
    private static final int PICK_APK=41, SAVE_REPORT=42, PICK_ZIP=43;
    private TextView report;
    private EditText gameName, referenceName;
    private CheckBox[] checks;
    private String lastReport="", selectedPackage="";
    private final String[] features={"Ana menü ve ayarlar","Hareket / kontrol sistemi","Blok kırma ve yerleştirme","Envanter ve eşya taşıma","Crafting / üretim","Birden fazla biyom","Canlılar / düşmanlar","Kaydetme ve dünyaya geri dönme"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1);
        root.setPadding(22,24,22,18); root.setBackgroundColor(0xFF101827);
        TextView title=new TextView(this); title.setText("MINECRAFT AI ANALYZER");
        title.setTextColor(0xFF70E1C1); title.setTextSize(22); title.setTypeface(null,Typeface.BOLD); root.addView(title);
        TextView sub=new TextView(this); sub.setText("Oyunun APK dosyasını incele ve test oturumu oluştur. Orijinal APK değiştirilmez.");
        sub.setTextColor(0xFFCBD5E1); sub.setPadding(0,8,0,12); root.addView(sub);

        gameName=field("Yaptığımız oyunun adı (ör. KODCRAFT)");
        referenceName=field("Benzetilecek oyun (ör. Minecraft)");
        root.addView(gameName); root.addView(referenceName);

        Button pick=new Button(this); pick.setText("APK SEÇ VE DOSYALARI ANALİZ ET");
        pick.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("application/vnd.android.package-archive"); startActivityForResult(i,PICK_APK);}); root.addView(pick);
        Button zipPick=new Button(this); zipPick.setText("ZIP SEÇ — OYUNU AÇ VEYA TÜRÜNÜ ANALİZ ET");
        zipPick.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,PICK_ZIP);}); root.addView(zipPick);

        TextView guide=new TextView(this); guide.setText("OYUN İÇİ TEST — Oyunu açıp özellikleri kendin dene, gördüklerini işaretle:");
        guide.setTextColor(0xFF70E1C1); guide.setPadding(0,14,0,4); root.addView(guide);
        checks=new CheckBox[features.length];
        for(int x=0;x<features.length;x++){ checks[x]=new CheckBox(this); checks[x].setText(features[x]); checks[x].setTextColor(0xFFE5E7EB); root.addView(checks[x]); }

        Button launch=new Button(this); launch.setText("SEÇİLEN APK'NİN KURULU OYUNUNU AÇ");
        launch.setOnClickListener(v->{
            if(selectedPackage.isEmpty()){chooseInstalledGame();return;}
            Intent go=getPackageManager().getLaunchIntentForPackage(selectedPackage);
            if(go==null){toast("Bu paket telefonda kurulu görünmüyor. Önce APK'yi Android üzerinden kur.");return;}
            try{startActivity(go);}catch(Exception e){toast("Oyun açılamadı: "+e.getMessage());}
        }); root.addView(launch);

        Button make=new Button(this); make.setText("TEST RAPORUNU OLUŞTUR");
        make.setOnClickListener(v->{lastReport=buildTestReport(); report.setText(lastReport);}); root.addView(make);
        Button save=new Button(this); save.setText("RAPORU KAYDET");
        save.setOnClickListener(v->{if(lastReport.isEmpty())lastReport=buildTestReport(); Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TITLE,"game-analysis-report.txt"); startActivityForResult(i,SAVE_REPORT);}); root.addView(save);

        ScrollView sc=new ScrollView(this); report=new TextView(this); report.setTextColor(0xFFE5E7EB); report.setTextSize(13);
        report.setText("Önce oyunun adını ve benzetilecek oyunu yaz, sonra APK seç.\n\nNot: Bu sürüm oyunu otomatik oynayamaz veya ekranını kendi başına gözlemleyemez; açmayı ve senin işaretlediğin testleri raporlamayı sağlar.");
        report.setPadding(4,14,4,18); sc.addView(report); root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
    }
    private EditText field(String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setHintTextColor(0xFF94A3B8);e.setTextColor(0xFFFFFFFF);return e;}
    private void toast(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
    private void chooseInstalledGame(){
        Intent query=new Intent(Intent.ACTION_MAIN); query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps=getPackageManager().queryIntentActivities(query,0);
        Collections.sort(apps,(a,b)->String.valueOf(a.loadLabel(getPackageManager())).compareToIgnoreCase(String.valueOf(b.loadLabel(getPackageManager()))));
        List<ResolveInfo> usable=new ArrayList<>();
        List<String> labels=new ArrayList<>();
        for(ResolveInfo r:apps){String p=r.activityInfo.packageName;if(!p.equals(getPackageName())){usable.add(r);labels.add(String.valueOf(r.loadLabel(getPackageManager())));}}
        if(usable.isEmpty()){toast("Başlatılabilir kurulu uygulama bulunamadı.");return;}
        new AlertDialog.Builder(this).setTitle("Test edilecek kurulu oyunu seç")
            .setItems(labels.toArray(new String[0]),(d,which)->{
                selectedPackage=usable.get(which).activityInfo.packageName;
                Intent go=getPackageManager().getLaunchIntentForPackage(selectedPackage);
                if(go!=null)startActivity(go);else toast("Seçilen uygulama başlatılamadı.");
            }).show();
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        try{
            if(requestCode==PICK_APK){
                lastReport=analyze(uri); report.setText(lastReport);
                toast("APK tarandı. Oyun içi test için telefonda kurulu oyunu seç.");
            } else if(requestCode==PICK_ZIP){
                ZipInfo info=inspectZip(uri);
                if(info.html){
                    File gameDir=importHtmlGame(uri);
                    Intent play=new Intent(this,HtmlGameActivity.class);
                    play.putExtra("game_dir",gameDir.getAbsolutePath()); startActivity(play);
                    toast("HTML oyun içe aktarıldı.");
                } else {
                    lastReport=info.report(gameName.getText().toString().trim(),referenceName.getText().toString().trim());
                    report.setText(lastReport);
                    toast("ZIP analiz edildi. Oynatılabilir HTML ana dosyası bulunamadı.");
                }
            } else if(requestCode==SAVE_REPORT){
                try(java.io.OutputStream out=getContentResolver().openOutputStream(uri)){if(out!=null)out.write(lastReport.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
                toast("Rapor kaydedildi.");
            }
        }catch(Exception e){report.setText("İşlem yapılamadı: "+e.getMessage());}
    }


    private static class ZipInfo {
        boolean html, apk, godot, unity, resourcePack, mcWorld;
        int files, images, scripts, audio;
        final List<String> examples=new ArrayList<>();
        String report(String project,String reference){
            String type=apk?"APK paketi":godot?"Godot projesi":unity?"Unity dosyaları":mcWorld?"Minecraft dünya paketi":resourcePack?"Minecraft kaynak paketi":"Genel ZIP arşivi";
            StringBuilder s=new StringBuilder("ZIP DOSYA ANALİZİ\\n==============================\\n");
            s.append("Proje: ").append(project).append("\\nReferans oyun: ").append(reference).append("\\n");
            s.append("Algılanan tür: ").append(type).append("\\nDosya: ").append(files).append("\\nGörsel: ").append(images).append("\\nKod betiği: ").append(scripts).append("\\nSes: ").append(audio).append("\\n");
            s.append("\\nDESTEK DURUMU\\n");
            if(apk)s.append("- ZIP içinde APK bulundu. Bu sürüm APK dosyasını otomatik kurmaz; Android'in uygulama yükleyicisiyle ayrıca açılması gerekir.\\n");
            if(godot)s.append("- Godot kaynak ZIP'i doğrudan APK'ya dönüştürülemez; Godot dışa aktarma araçları gerekir.\\n");
            if(unity)s.append("- Unity APK üretimi Unity Editor ve Android derleme araçları gerektirir.\\n");
            if(mcWorld)s.append("- Minecraft dünya paketi algılandı; bu analizör dünyayı kendi içinde çalıştırmaz.\\n");
            if(resourcePack)s.append("- Minecraft kaynak paketi algılandı; tek başına oynanabilir oyun değildir.\\n");
            if(!apk&&!godot&&!unity&&!mcWorld&&!resourcePack)s.append("- Tanınmayan ZIP türleri için genel dosya analizi yapıldı.\\n");
            s.append("\\nSINIRLAR\\nHer ZIP evrensel biçimde APK'ya dönüştürülemez. HTML oyunları bu uygulama içinde açılır; diğer türler algılanıp raporlanır.\\n");
            for(String n:examples)s.append(" • ").append(n).append("\\n");
            return s.toString();
        }
    }

    private ZipInfo inspectZip(Uri uri)throws Exception{
        ZipInfo info=new ZipInfo(); boolean hasIndex=false;
        try(InputStream raw=getContentResolver().openInputStream(uri);ZipInputStream zip=new ZipInputStream(raw)){
            if(raw==null)throw new java.io.IOException("Dosya okunamadı.");
            ZipEntry e; byte[] buf=new byte[8192];
            while((e=zip.getNextEntry())!=null){
                String n=e.getName().replace('\\\\','/').toLowerCase(Locale.ROOT);
                if(!e.isDirectory()){
                    info.files++;
                    if(n.equals("index.html")||n.endsWith("/index.html"))hasIndex=true;
                    if(n.endsWith(".apk"))info.apk=true;
                    if(n.endsWith("project.godot")||n.endsWith(".pck"))info.godot=true;
                    if(n.endsWith(".unity")||n.endsWith(".unitypackage")||n.endsWith(".asset"))info.unity=true;
                    if(n.endsWith(".mcworld"))info.mcWorld=true;
                    if(n.endsWith("pack.mcmeta")||n.contains("/assets/minecraft/"))info.resourcePack=true;
                    if(n.endsWith(".png")||n.endsWith(".jpg")||n.endsWith(".jpeg")||n.endsWith(".webp"))info.images++;
                    if(n.endsWith(".js")||n.endsWith(".mjs")||n.endsWith(".gd")||n.endsWith(".cs")||n.endsWith(".java"))info.scripts++;
                    if(n.endsWith(".ogg")||n.endsWith(".mp3")||n.endsWith(".wav"))info.audio++;
                    if(info.examples.size()<25)info.examples.add(e.getName());
                }
                while(zip.read(buf)!=-1){}
                zip.closeEntry();
            }
        }
        if(info.files==0)throw new java.io.IOException("ZIP boş veya geçerli bir ZIP değil.");
        info.html=hasIndex;
        return info;
    }

    private File importHtmlGame(Uri uri)throws Exception{
        File base=new File(getFilesDir(),"html-game-"+System.currentTimeMillis());
        if(!base.mkdirs())throw new java.io.IOException("Yeni oyun klasörü oluşturulamadı.");
        long total=0; int count=0; String index=null;
        try(InputStream raw=getContentResolver().openInputStream(uri);ZipInputStream zip=new ZipInputStream(raw)){
            ZipEntry e; byte[] buf=new byte[8192]; String root=base.getCanonicalPath()+File.separator;
            while((e=zip.getNextEntry())!=null){
                if(++count>5000)throw new java.io.IOException("ZIP içinde çok fazla dosya var.");
                String name=e.getName().replace('\\\\','/');
                if(name.startsWith("/")||name.contains("../")||name.equals(".."))throw new java.io.IOException("Güvenli olmayan ZIP yolu.");
                File out=new File(base,name);
                String canonical=out.getCanonicalPath();
                if(!canonical.startsWith(root))throw new java.io.IOException("ZIP yolu güvenli değil.");
                if(e.isDirectory()){out.mkdirs();continue;}
                File parent=out.getParentFile();if(parent!=null)parent.mkdirs();
                try(java.io.FileOutputStream fos=new java.io.FileOutputStream(out)){
                    int n;while((n=zip.read(buf))!=-1){total+=n;if(total>150L*1024*1024)throw new java.io.IOException("ZIP açılmış boyutu 150 MB sınırını aşıyor.");fos.write(buf,0,n);}
                }
                if(name.equalsIgnoreCase("index.html")||name.toLowerCase(Locale.ROOT).endsWith("/index.html")){
                    if(index==null||name.equalsIgnoreCase("index.html"))index=canonical;
                }
                zip.closeEntry();
            }
        }
        if(index==null)throw new java.io.IOException("ZIP içinde index.html bulunamadı.");
        return new File(index).getParentFile();
    }
    private String buildTestReport(){
        StringBuilder s=new StringBuilder("OYUN TEST RAPORU\n==============================\n");
        s.append("Proje: ").append(gameName.getText().toString().trim()).append("\n");
        s.append("Referans oyun: ").append(referenceName.getText().toString().trim()).append("\n\n");
        s.append("TEST DURUMU\n");
        int done=0;
        for(int i=0;i<features.length;i++){boolean ok=checks[i].isChecked();if(ok)done++;s.append(ok?"[GÖRÜLDÜ] ":"[TEST EDİLMEDİ] ").append(features[i]).append("\n");}
        s.append("\nİLK KONTROL: ").append(done).append("/").append(features.length).append(" özellik kullanıcı tarafından görüldü.\n");
        s.append("Test edilmedi işaretleri kesin eksik demek değildir; ilgili özellik henüz doğrulanmamıştır.\n");
        s.append("Bu rapor otomatik oyun oynama veya ekran görüntüsü analizi içermez.\n");
        return s.toString();
    }

    private String analyze(Uri uri)throws Exception{
        int entries=0,png=0,webp=0,jpg=0,json=0,xml=0,dex=0,audio=0,keywords=0;boolean manifest=false;
        List<String> found=new ArrayList<>();
        try(InputStream raw=getContentResolver().openInputStream(uri);ZipInputStream zip=new ZipInputStream(raw)){
            ZipEntry e;byte[] buf=new byte[8192];
            while((e=zip.getNextEntry())!=null){if(e.isDirectory())continue;entries++;String n=e.getName(),low=n.toLowerCase(Locale.ROOT);
                if(low.equals("androidmanifest.xml"))manifest=true;
                if(low.endsWith(".png"))png++;if(low.endsWith(".webp"))webp++;if(low.endsWith(".jpg")||low.endsWith(".jpeg"))jpg++;
                if(low.endsWith(".json"))json++;if(low.endsWith(".xml"))xml++;if(low.endsWith(".dex"))dex++;
                if(low.endsWith(".ogg")||low.endsWith(".mp3")||low.endsWith(".wav")||low.endsWith(".opus"))audio++;
                if(low.matches(".*(block|biome|craft|inventory|item|texture|player|world|menu).*")){keywords++;if(found.size()<40)found.add(n);}
                while(zip.read(buf)!=-1){} zip.closeEntry();
            }
        }
        Collections.sort(found);
        StringBuilder s=new StringBuilder("APK DOSYA ANALİZİ\n==============================\n");
        s.append("Proje: ").append(gameName.getText().toString().trim()).append("\nReferans oyun: ").append(referenceName.getText().toString().trim()).append("\n\n");
        s.append("Dosya sayısı: ").append(entries).append("\nManifest bulundu: ").append(manifest).append("\nDEX: ").append(dex)
         .append("\nGörseller: PNG ").append(png).append(", WebP ").append(webp).append(", JPG ").append(jpg)
         .append("\nJSON: ").append(json).append(", XML: ").append(xml).append(", ses: ").append(audio).append("\n");
        s.append("Oyunla ilişkili ad ipucu: ").append(keywords).append("\n");
        for(String n:found)s.append(" • ").append(n).append("\n");
        s.append("\nSINIRLAR\nDosya adları özelliklerin çalıştığını kanıtlamaz. Bu tarama tek başına eksik oyun özelliğini kesin belirleyemez.\n");
        s.append("APK salt okunur taranır; oyun dosyası değiştirilmez.\n");
        return s.toString();
    }
}