package org.darussunne.kulliyat;
import android.app.Activity;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    private SQLiteDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dbAc();
        WebView wv = new WebView(this);
        WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        wv.addJavascriptInterface(new KulliyatBridge(), "AndroidDB");
        setContentView(wv);
        wv.loadUrl("file:///android_asset/index.html");
    }

    private void dbAc() {
        try {
            File f = new File(getFilesDir(), "kulliyat.db");
            if (!f.exists()) {
                InputStream is = getAssets().open("kulliyat.db");
                FileOutputStream fos = new FileOutputStream(f);
                byte[] buf = new byte[8192];
                int len;
                while ((len = is.read(buf)) > 0) fos.write(buf, 0, len);
                fos.close(); is.close();
            }
            db = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public class KulliyatBridge {
        @JavascriptInterface
        public String kitaplariGetir(String kategori) {
            JSONArray arr = new JSONArray();
            try {
                String sql = kategori.isEmpty()
                    ? "SELECT id, baslik, yazar FROM kitaplar ORDER BY id"
                    : "SELECT k.id, k.baslik, k.yazar FROM kitaplar k LEFT JOIN kategoriler c ON k.kategori_id=c.id WHERE c.ad LIKE ? OR k.baslik LIKE ? ORDER BY k.id";
                Cursor c = kategori.isEmpty() ? db.rawQuery(sql, null) : db.rawQuery(sql, new String[]{"%"+kategori+"%", "%"+kategori+"%"});
                while (c.moveToNext()) {
                    JSONObject o = new JSONObject();
                    o.put("id", c.getInt(0)); o.put("baslik", c.getString(1)); o.put("yazar", c.getString(2));
                    arr.put(o);
                }
                c.close();
            } catch (Exception e) {}
            return arr.toString();
        }

        @JavascriptInterface
        public String sayfaGetir(int kid, int sno) {
            JSONObject o = new JSONObject();
            try {
                Cursor c1 = db.rawQuery("SELECT COUNT(*) FROM sayfalar WHERE kitap_id=?", new String[]{String.valueOf(kid)});
                if (c1.moveToFirst()) o.put("toplam", c1.getInt(0));
                c1.close();
                Cursor c = db.rawQuery("SELECT icerik, dipnot FROM sayfalar WHERE kitap_id=? AND sayfa_no=?", new String[]{String.valueOf(kid), String.valueOf(sno)});
                if (c.moveToFirst()) {
                    o.put("icerik", c.getString(0));
                    o.put("dipnot", c.getString(1));
                }
                c.close();
            } catch (Exception e) {}
            return o.toString();
        }

        @JavascriptInterface
        public String ara(String q) {
            JSONArray arr = new JSONArray();
            try {
                Cursor c = db.rawQuery("SELECT s.kitap_id, k.baslik, s.sayfa_no, substr(s.icerik,1,160) FROM sayfalar s JOIN kitaplar k ON s.kitap_id=k.id WHERE s.icerik LIKE ? LIMIT 50", new String[]{"%"+q+"%"});
                while (c.moveToNext()) {
                    JSONObject o = new JSONObject();
                    o.put("kid", c.getInt(0)); o.put("baslik", c.getString(1)); o.put("sno", c.getInt(2)); o.put("ozet", c.getString(3));
                    arr.put(o);
                }
                c.close();
            } catch (Exception e) {}
            return arr.toString();
        }
    }
}