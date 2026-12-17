package com.btor.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ScrollView;
import android.widget.ImageView;
import android.content.Intent;
import android.net.Uri;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.InputStream;
import java.io.File;
import java.io.FileOutputStream;

public class MainActivity extends Activity {

    TextView status;
    LinearLayout results;
    static final int PICK_DATABASE = 100;
    static final int PICK_THUMBNAILS = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setPadding(20, 20, 20, 20);
        layout.setBackgroundColor(Color.rgb(15, 23, 42));

        TextView title = new TextView(this);
        title.setText("BTOR");
        title.setTextSize(38);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        TextView info = new TextView(this);
        info.setText("نظام فحص وتحليل بيانات الهاتف");
        info.setTextSize(18);
        info.setTextColor(Color.LTGRAY);
        info.setGravity(Gravity.CENTER);
        layout.addView(info);

        status = new TextView(this);
        status.setText("جاهز للفحص");
        status.setTextSize(17);
        status.setTextColor(Color.GREEN);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 20, 0, 20);
        layout.addView(status);

        addButton(layout, "بدء فحص قواعد البيانات", v ->
            chooseDatabase(PICK_DATABASE));

        addButton(layout, "فحص الصور المصغرة", v -> {
            new android.app.AlertDialog.Builder(this)
                .setTitle("اختر نوع الفحص")
                .setItems(new String[]{
                    "الفحص الشامل",
                    "الفحص اليدوي - اختيار مجلد"
                }, (dialog, which) -> {
                    if (which == 0) {
                        chooseDatabase(PICK_THUMBNAILS);
                    } else {
                        showMessage("سيتم إعداد اختيار المجلد");
                    }
                })
                .show();
        });

        addButton(layout, "تحليل الرسائل", v ->
            showMessage("محرك تحليل الرسائل قيد التطوير"));

        addButton(layout, "ربط الصور بالمحادثات", v ->
            showMessage("محرك ربط الصور بالمحادثات قيد التطوير"));

        addButton(layout, "فحص الملفات", v ->
            showMessage("محرك فحص الملفات قيد التطوير"));

        ScrollView scroll = new ScrollView(this);
        results = new LinearLayout(this);
        results.setOrientation(1);
        results.setPadding(5, 15, 5, 15);
        scroll.addView(results);

        layout.addView(scroll, new LinearLayout.LayoutParams(
            -1, 0, 1));

        setContentView(layout);
    }

    void addButton(LinearLayout layout, String text,
                   View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(17);
        button.setOnClickListener(listener);

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, 65);
        p.setMargins(0, 3, 0, 3);
        layout.addView(button, p);
    }

    void showMessage(String message) {
        status.setText(message);
        results.removeAllViews();
        addText(message);
    }

    void addText(String message) {
        TextView t = new TextView(this);
        t.setText(message);
        t.setTextColor(Color.WHITE);
        t.setTextSize(16);
        t.setPadding(8, 8, 8, 8);
        results.addView(t);
    }

    void chooseDatabase(int requestCode) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, requestCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        Uri uri = data.getData();

        try {
            status.setText("جاري تجهيز قاعدة البيانات...");
            results.removeAllViews();

            File file = new File(getCacheDir(), "btor_scan.db");

            InputStream input =
                getContentResolver().openInputStream(uri);
            FileOutputStream output = new FileOutputStream(file);

            byte[] buffer = new byte[8192];
            int count;

            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }

            input.close();
            output.close();

            SQLiteDatabase db = SQLiteDatabase.openDatabase(
                file.getAbsolutePath(), null,
                SQLiteDatabase.OPEN_READONLY);

            if (requestCode == PICK_DATABASE) {
                scanTables(db);
            } else if (requestCode == PICK_THUMBNAILS) {
                scanImages(db);
            }

            db.close();

        } catch (Exception e) {
            status.setText("تعذر إكمال الفحص");
            addText("الخطأ: " + e.getMessage());
        }
    }

    void scanTables(SQLiteDatabase db) {
        Cursor c = db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' ORDER BY name",
            null);

        int total = 0;
        addText("نتائج فحص قاعدة البيانات:\n");

        while (c.moveToNext()) {
            total++;
            addText(total + " - " + c.getString(0));
        }

        c.close();
        status.setText("اكتمل الفحص: " + total + " جدول");
    }

    String quote(String name) {
        return "\"" + name.replace("\"", "\"\"") + "\"";
    }

    void scanImages(SQLiteDatabase db) {
        status.setText("جاري البحث عن الصور...");
        addText("بدء البحث داخل حقول قواعد البيانات...\n");

        Cursor tables = db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table'",
            null);

        int found = 0;
        int checked = 0;
        

        try {
            while (tables.moveToNext()) {

                String table = tables.getString(0);
                Cursor columns = db.rawQuery(
                    "PRAGMA table_info(" + quote(table) + ")", null);

                while (columns.moveToNext()) {

                    String column = columns.getString(1);

                    String sql = "SELECT " + quote(column) +
                        " FROM " + quote(table);

                    Cursor rows = null;

                    try {
                        rows = db.rawQuery(sql, null);

                        while (rows.moveToNext()) {
                            checked++;

                            if (rows.isNull(0)) continue;

                            if (rows.getType(0) !=
                                Cursor.FIELD_TYPE_BLOB) continue;

                            byte[] bytes = rows.getBlob(0);

                            if (bytes == null || bytes.length == 0)
                                continue;

                            Bitmap bitmap =
                                BitmapFactory.decodeByteArray(
                                    bytes, 0, bytes.length);

                            if (bitmap != null) {
                                found++;

                                TextView label = new TextView(this);
                                label.setText("الصورة رقم " + found +
                                    "\nالجدول: " + table +
                                    "\nالحقل: " + column);
                                label.setTextColor(Color.GREEN);
                                label.setTextSize(15);
                                results.addView(label);

                                ImageView image = new ImageView(this);
                                image.setImageBitmap(bitmap);
                                image.setAdjustViewBounds(true);
                                image.setScaleType(
                                    ImageView.ScaleType.FIT_CENTER);

                                LinearLayout.LayoutParams p =
                                    new LinearLayout.LayoutParams(
                                        -1, 260);
                                p.setMargins(0, 8, 0, 18);
                                results.addView(image, p);
                            }
                        }

                    } catch (Exception ignored) {
                    } finally {
                        if (rows != null) rows.close();
                    }
                }

                columns.close();
            }
        } finally {
            tables.close();
        }

        status.setText("انتهى البحث: تم العثور على " +
            found + " صورة");

        addText("\nإجمالي الصور المكتشفة: " + found);
        addText("عدد الحقول التي تم فحص صفوفها: " + checked);

        if (found == 0) {
            addText("لم يتم العثور على صور قابلة للعرض داخل حقول BLOB.");
            addText("قد تكون الصور محفوظة خارج قاعدة البيانات أو مشفرة.");
        }
    }
}
