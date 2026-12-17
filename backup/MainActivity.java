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
    static final int PICK_FOLDER = 102;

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
                        chooseFolder();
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

    void chooseFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        startActivityForResult(intent, PICK_FOLDER);
    }

    void scanFolder(Uri uri) {
        status.setText("جاري فحص المجلد...");
        results.removeAllViews();
        addText("بدء فحص المجلد والمجلدات الفرعية...");

        int[] counts = new int[]{0, 0};

        try {
            scanFolderRecursive(uri, counts);
            status.setText("اكتمل الفحص");
            addText("إجمالي الملفات: " + counts[0]);
            addText("قواعد البيانات المكتشفة: " + counts[1]);
        } catch (Exception e) {
            status.setText("تعذر إكمال الفحص");
            addText("الخطأ: " + e.getMessage());
        }
    }

    void scanFolderRecursive(Uri treeUri, int[] counts) {
        String documentId = android.provider.DocumentsContract
            .getTreeDocumentId(treeUri);
        Uri root = android.provider.DocumentsContract
            .buildDocumentUriUsingTree(treeUri, documentId);
        scanDocument(root, treeUri, counts);
    }

    void scanDocument(Uri documentUri, Uri treeUri, int[] counts) {
        android.database.Cursor c = getContentResolver().query(
            android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri,
                android.provider.DocumentsContract.getDocumentId(documentUri)
            ),
            new String[]{
                android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE
            }, null, null, null);

        if (c == null) return;

        try {
            while (c.moveToNext()) {
                String id = c.getString(0);
                String name = c.getString(1);
                String mime = c.getString(2);
                Uri child = android.provider.DocumentsContract
                    .buildDocumentUriUsingTree(treeUri, id);

                if (android.provider.DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    scanDocument(child, treeUri, counts);
                } else {
                    counts[0]++;
                    if (name != null && (
                        name.toLowerCase().endsWith(".db") ||
                        name.toLowerCase().endsWith(".sqlite") ||
                        name.toLowerCase().endsWith(".sqlite3"))) {
                        counts[1]++;
                        addText("قاعدة بيانات: " + name);
                    } else if (mime != null && mime.startsWith("image/")) {
                        addText("صورة: " + name);
                    }
                }
            }
        } finally {
            c.close();
        }
    }

    void chooseDatabase(int requestCode) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, requestCode);
    }

    @Override
protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);

    if (resultCode != RESULT_OK || data == null) return;

    Uri uri = data.getData();
    if (uri == null) return;

    try {
        if (requestCode == PICK_FOLDER) {
            int flags = data.getFlags() &
                (Intent.FLAG_GRANT_READ_URI_PERMISSION |
                 Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

            getContentResolver().takePersistableUriPermission(uri, flags);

            scanFolder(uri);
            return;
        }

        if (requestCode != PICK_DATABASE &&
            requestCode != PICK_THUMBNAILS) return;

        status.setText("جاري تجهيز قاعدة البيانات...");
        results.removeAllViews();

        File file = new File(getCacheDir(), "btor_scan.db");

        try (InputStream input = getContentResolver().openInputStream(uri);
             FileOutputStream output = new FileOutputStream(file)) {

            if (input == null) throw new Exception("تعذر قراءة الملف");

            byte[] buffer = new byte[8192];
            int count;

            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
        }

        SQLiteDatabase db = SQLiteDatabase.openDatabase(
            file.getAbsolutePath(), null,
            SQLiteDatabase.OPEN_READONLY
        );

        try {
            if (requestCode == PICK_DATABASE) {
                scanTables(db);
            } else {
                scanImages(db);
            }
        } finally {
            db.close();
        }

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
