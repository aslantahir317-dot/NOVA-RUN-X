package com.kodturbo.minecraftanalyzer;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.widget.LinearLayout;
import android.widget.Button;
import android.widget.TextView;
import android.graphics.Color;
import java.io.File;

public class HtmlGameActivity extends Activity {
    private WebView web;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setBackgroundColor(Color.BLACK);
        Button back=new Button(this); back.setText("← Analizöre dön"); back.setOnClickListener(v->finish()); root.addView(back);
        TextView info=new TextView(this); info.setText("HTML oyun çalıştırılıyor. İnternet isteyen oyunlar çevrimdışı çalışmayabilir."); info.setTextColor(Color.WHITE); root.addView(info);
        web=new WebView(this);
        WebSettings settings=web.getSettings(); settings.setJavaScriptEnabled(true); settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true); settings.setAllowContentAccess(false);
        String dir=getIntent().getStringExtra("game_dir"); File index=new File(dir==null?"":dir,"index.html");
        if(index.isFile()) web.loadUrl("file://"+index.getAbsolutePath()); else info.setText("index.html bulunamadı.");
        root.addView(web,new LinearLayout.LayoutParams(-1,0,1)); setContentView(root);
    }
    @Override protected void onDestroy(){if(web!=null)web.destroy();super.onDestroy();}
}
