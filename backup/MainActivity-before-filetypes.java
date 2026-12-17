package com.btor.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Environment;
import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.View;
import android.widget.*;
import android.content.ContentResolver;
import android.provider.OpenableColumns;
import android.util.Base64;

import java.io.*;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    static final int PICK_FOLDER = 101;
    static final int PICK_FILE = 102;

    LinearLayout root, results, previews;
    TextView status;
    ExecutorService executor = Executors.newSingleThreadExecutor();

    File outputDir;
    int filesScanned = 0;
    int imagesFound = 0;
    int databasesFound = 0;
    int errors = 0;

    Set<String> visited = new HashSet<>();

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        outputDir = new File(getFilesDir(), "BTOR_Extracted");
        if (!outputDir.exists()) outputDir.mkdirs();

        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 20, 20, 20);
        scroll.addView(root);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("BTOR - محرك الفحص الشامل");
        title.setTextSize(23);
        root.addView(title);

        status = new TextView(this);
        status.setText("جاهز للفحص");
        status.setTextSize(16);
        root.addView(status);

        addButton("الفحص الشامل - اختيار مجلد", v -> chooseFolder());
        addButton("فحص ملف أو قاعدة بيانات", v -> chooseFile());
        addButton("عرض الصور المستخرجة", v -> showSavedImages());

        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        root.addView(results);

        previews = new LinearLayout(this);
        previews.setOrientation(LinearLayout.VERTICAL);
        root.addView(previews);

        addText("مجلد حفظ الصور: BTOR_Extracted داخل مساحة التطبيق.");
    }

    void addButton(String text, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(click);
        root.addView(b);
    }

    void addText(String text) {
        runOnUiThread(() -> {
            TextView t = new TextView(this);
            t.setText(text);
            t.setTextSize(14);
            t.setPadding(0, 6, 0, 6);
            results.addView(t);
        });
    }

    void setStatus(String text) {
        runOnUiThread(() -> status.setText(text));
    }

    void resetScan() {
        filesScanned = 0;
        imagesFound = 0;
        databasesFound = 0;
        errors = 0;
        visited.clear();
        results.removeAllViews();
        previews.removeAllViews();
    }

    void chooseFolder() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, PICK_FOLDER);
    }

    void chooseFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("*/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivityForResult(i, PICK_FILE);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);

        if (result != RESULT_OK || data == null || data.getData() == null)
            return;

        Uri uri = data.getData();

        try {
            getContentResolver().takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        } catch (Exception ignored) {}

        resetScan();

        if (request == PICK_FOLDER) {
            setStatus("بدأ الفحص الشامل...");
            executor.execute(() -> {
                scanFolder(uri);
                finishReport();
            });
        } else if (request == PICK_FILE) {
            setStatus("جاري فحص الملف...");
            executor.execute(() -> {
                scanSingleFile(uri);
                finishReport();
            });
        }
    }

    void scanFolder(Uri tree) {
        String rootId;
        try {
            rootId = DocumentsContract.getTreeDocumentId(tree);
            scanDirectory(tree, rootId);
        } catch (Exception e) {
            errors++;
            addText("تعذر فتح المجلد: " + e.getMessage());
        }
    }

    void scanDirectory(Uri tree, String parentId) {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(
            tree, parentId
        );

        String[] projection = {
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        };

        try (Cursor c = getContentResolver().query(
            children, projection, null, null, null
        )) {
            if (c == null) return;

            while (c.moveToNext()) {
                String id = c.getString(0);
                String name = c.getString(1);
                String mime = c.getString(2);

                if (id == null || visited.contains(id)) continue;
                visited.add(id);

                Uri document = DocumentsContract.buildDocumentUriUsingTree(
                    tree, id
                );

                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    scanDirectory(tree, id);
                } else {
                    filesScanned++;
                    setStatus("تم فحص " + filesScanned + " ملف");
                    inspectDocument(document, name);
                }
            }
        } catch (Exception e) {
            errors++;
            addText("تعذر قراءة مجلد: " + e.getMessage());
        }
    }

    void scanSingleFile(Uri uri) {
        inspectDocument(uri, getName(uri));
    }

    String getName(Uri uri) {
        try (Cursor c = getContentResolver().query(
            uri, new String[]{OpenableColumns.DISPLAY_NAME},
            null, null, null
        )) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {}
        return "unknown_file";
    }

    void inspectDocument(Uri uri, String name) {
        try {
            byte[] header = readHeader(uri);
            String type = detectType(header);

            addText("الملف: " + name + " | النوع المكتشف: " + type);

            if (isImage(type)) {
                saveImageStream(uri, name);
            } else if ("SQLite".equals(type)) {
                databasesFound++;
                scanDatabaseUri(uri, name);
            } else if ("ZIP".equals(type)) {
                addText("تم التعرف على ملف ZIP؛ يحتاج فحص محتوياته بمحلل الأرشيف.");
            } else {
                addText("لم يتم التعرف على محتوى قابل للاستخراج حاليًا.");
            }
        } catch (Exception e) {
            errors++;
            addText("خطأ في الملف: " + name + " - " + e.getMessage());
        }
    }

    byte[] readHeader(Uri uri) throws Exception {
        byte[] b = new byte[32];
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return new byte[0];
            int n = in.read(b);
            return n <= 0 ? new byte[0] : Arrays.copyOf(b, n);
        }
    }

    String detectType(byte[] b) {
        if (b.length >= 8 &&
            b[0] == (byte)0x89 && b[1] == 0x50 &&
            b[2] == 0x4E && b[3] == 0x47) return "PNG";

        if (b.length >= 3 &&
            b[0] == (byte)0xFF && b[1] == (byte)0xD8 &&
            b[2] == (byte)0xFF) return "JPEG";

        if (b.length >= 6) {
            String s = new String(b, 0, 6);
            if (s.startsWith("GIF8")) return "GIF";
        }

        if (b.length >= 12 &&
            new String(b, 0, 4).equals("RIFF") &&
            new String(b, 8, 4).equals("WEBP")) return "WEBP";

        if (b.length >= 2 && b[0] == 'B' && b[1] == 'M')
            return "BMP";

        if (b.length >= 4 &&
            b[0] == 0x49 && b[1] == 0x49 &&
            b[2] == 0x2A && b[3] == 0) return "TIFF";

        if (b.length >= 4 &&
            b[0] == 0x4D && b[1] == 0x4D &&
            b[2] == 0 && b[3] == 0x2A) return "TIFF";

        if (b.length >= 16 &&
            new String(b, 0, 15).equals("SQLite format 3"))
            return "SQLite";

        if (b.length >= 4 && b[0] == 'P' && b[1] == 'K')
            return "ZIP";

        if (b.length >= 4 && b[0] == '%' && b[1] == 'P' &&
            b[2] == 'D' && b[3] == 'F') return "PDF";

        if (b.length >= 12 &&
            new String(b, 4, 4).equals("ftyp")) return "ISO-BMFF";

        return "غير معروف";
    }

    boolean isImage(String type) {
        return type.equals("PNG") || type.equals("JPEG") ||
            type.equals("GIF") || type.equals("WEBP") ||
            type.equals("BMP") || type.equals("TIFF");
    }

    void saveImageStream(Uri uri, String name) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return;
            File out = new File(outputDir, safeName(name));
            copy(in, out);
            showImage(out);
        } catch (Exception e) {
            errors++;
            addText("تعذر حفظ الصورة: " + e.getMessage());
        }
    }

    void scanDatabaseUri(Uri uri, String name) {
        File temp = new File(getCacheDir(), "btor_scan_" +
            System.currentTimeMillis() + ".db");

        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(temp)) {
            if (in == null) return;
            copy(in, out);
        } catch (Exception e) {
            errors++;
            addText("تعذر نسخ قاعدة البيانات: " + e.getMessage());
            return;
        }

        scanDatabaseFile(temp);

        temp.delete();
    }

    void scanDatabaseFile(File file) {
        SQLiteDatabase db = null;
        try {
            db = SQLiteDatabase.openDatabase(
                file.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY
            );

            Cursor tables = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table'", null
            );

            while (tables.moveToNext()) {
                String table = tables.getString(0);
                scanTable(db, table);
            }
            tables.close();

        } catch (Exception e) {
            errors++;
            addText("تعذر فتح قاعدة SQLite: " + e.getMessage());
        } finally {
            if (db != null && db.isOpen()) db.close();
        }
    }

    void scanTable(SQLiteDatabase db, String table) {
        Cursor c = null;
        try {
            String quoted = "\"" + table.replace("\"", "\"\"") + "\"";
            c = db.rawQuery("SELECT * FROM " + quoted, null);

            addText("فحص الجدول: " + table);

            while (c.moveToNext()) {
                for (int col = 0; col < c.getColumnCount(); col++) {
                    try {
                        if (c.isNull(col)) continue;

                        if (c.getType(col) == Cursor.FIELD_TYPE_BLOB) {
                            byte[] data = c.getBlob(col);
                            if (data != null) saveImageBytes(data, table);
                        } else if (c.getType(col) == Cursor.FIELD_TYPE_STRING) {
                            String value = c.getString(col);
                            inspectTextImage(value, table);
                        }
                    } catch (Exception ignored) {}
                }
            }
        } catch (Exception e) {
            errors++;
            addText("تعذر فحص الجدول " + table + ": " + e.getMessage());
        } finally {
            if (c != null) c.close();
        }
    }

    void inspectTextImage(String value, String table) {
        if (value == null) return;

        try {
            String v = value.trim();

            if (v.startsWith("data:image/") && v.contains(",")) {
                v = v.substring(v.indexOf(',') + 1);
            }

            if (v.length() < 100 || v.length() > 10000000) return;

            byte[] decoded = Base64.decode(v, Base64.DEFAULT);
            saveImageBytes(decoded, table);
        } catch (Exception ignored) {}
    }

    void saveImageBytes(byte[] data, String source) {
        if (data == null || data.length < 8) return;

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, bounds);

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return;

        String ext = extension(detectType(data));
        File out = new File(outputDir,
            "BTOR_" + System.currentTimeMillis() + "_" +
            imagesFound + ext);

        try (FileOutputStream stream = new FileOutputStream(out)) {
            stream.write(data);
            stream.flush();
            showImage(out);
        } catch (Exception e) {
            errors++;
        }
    }

    String extension(String type) {
        if ("PNG".equals(type)) return ".png";
        if ("JPEG".equals(type)) return ".jpg";
        if ("GIF".equals(type)) return ".gif";
        if ("WEBP".equals(type)) return ".webp";
        if ("BMP".equals(type)) return ".bmp";
        if ("TIFF".equals(type)) return ".tiff";
        return ".img";
    }

    String safeName(String name) {
        if (name == null) name = "image";
        name = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        return System.currentTimeMillis() + "_" + name;
    }

    void copy(InputStream in, File out) throws Exception {
        try (FileOutputStream os = new FileOutputStream(out)) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) {
                os.write(buffer, 0, n);
            }
        }
    }

    void copy(InputStream in, FileOutputStream out) throws Exception {
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) != -1) {
            out.write(buffer, 0, n);
        }
    }

    void showImage(File file) {
        imagesFound++;
        addText("تم استخراج صورة رقم: " + imagesFound);

        runOnUiThread(() -> {
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(file.getAbsolutePath(), options);

                options.inSampleSize = 1;
                int largest = Math.max(options.outWidth, options.outHeight);
                while (largest / options.inSampleSize > 600) {
                    options.inSampleSize *= 2;
                }
                options.inJustDecodeBounds = false;

                Bitmap bitmap = BitmapFactory.decodeFile(
                    file.getAbsolutePath(), options
                );

                if (bitmap != null) {
                    ImageView image = new ImageView(this);
                    image.setImageBitmap(bitmap);
                    image.setAdjustViewBounds(true);
                    image.setMaxHeight(400);
                    previews.addView(image);
                }
            } catch (Exception ignored) {}
        });
    }

    void showSavedImages() {
        results.removeAllViews();
        previews.removeAllViews();

        File[] files = outputDir.listFiles();
        if (files == null || files.length == 0) {
            addText("لا توجد صور مستخرجة حتى الآن.");
            return;
        }

        for (File file : files) {
            if (file.isFile()) showImage(file);
        }

        addText("عدد الصور المحفوظة: " + files.length);
    }

    void finishReport() {
        setStatus("انتهى الفحص");
        addText("----------------------");
        addText("ملخص الفحص:");
        addText("الملفات التي تم فحصها: " + filesScanned);
        addText("قواعد SQLite المكتشفة: " + databasesFound);
        addText("الصور المستخرجة: " + imagesFound);
        addText("الأخطاء: " + errors);
        addText("مكان الحفظ: " + outputDir.getAbsolutePath());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
