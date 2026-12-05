package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/** Versioned, local-only backup for app preferences and user-created content. */
public class BackupRestoreActivity extends Activity {

  private static final int REQUEST_EXPORT = 301;

  private static final int REQUEST_IMPORT = 302;

  private static final int MAX_BACKUP_BYTES = 5 * 1024 * 1024;

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    LinearLayout root = Ui.page(this, "النسخ الاحتياطي والاستعادة", -1);
    LinearLayout card = Ui.card(this, root, "نسخة محلية من بياناتك");
    card.addView(Ui.tv(this,
        "يشمل النسخ الإعدادات، الأذكار المخصصة، المفضلة، مواقيت الصلاة، التذكيرات، وسجل التقدم المحفوظ في بيانات التطبيق.\n\n"
        + "النسخة ملف JSON يمكنك حفظه في الهاتف أو نقله يدويًا. لا تُرسل بياناتك إلى أي خادم.\n\n"
        + "ملاحظة: صورة الخلفية الشخصية وملفات النظام الخارجية غير مضمنة.",
        14, Store.tx(this), false));
    Button export = Ui.btn(this, "إنشاء نسخة احتياطية", Store.theme(this)[1], 0xFFFFFFFF);
    card.addView(export);
    export.setOnClickListener(v -> {
      Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
      i.addCategory(Intent.CATEGORY_OPENABLE);
      i.setType("application/json");
      i.putExtra(Intent.EXTRA_TITLE, "noor-azkar-backup.json");
      startActivityForResult(i, REQUEST_EXPORT);
    });
    Button restore = Ui.btn(this, "استعادة من ملف", Store.theme(this)[2], Store.theme(this)[0]);
    card.addView(restore);
    restore.setOnClickListener(v -> {
      Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
      i.addCategory(Intent.CATEGORY_OPENABLE);
      i.setType("application/json");
      startActivityForResult(i, REQUEST_IMPORT);
    });
    LinearLayout warning = Ui.card(this, root, "قبل الاستعادة");
    warning.addView(Ui.tv(this,
        "الاستعادة تستبدل بيانات التطبيق الحالية بالبيانات الموجودة في الملف. أنشئ نسخة حديثة أولًا إذا أردت الاحتفاظ بالحالة الحالية.",
        13, 0xFFC07820, true));
    Ui.tint(root, this);
  }

  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (result != RESULT_OK || data == null || data.getData() == null) return;
    Uri uri = data.getData();
    if (request == REQUEST_EXPORT) exportTo(uri);
    else if (request == REQUEST_IMPORT) {
      new AlertDialog.Builder(this).setTitle("تأكيد الاستعادة")
          .setMessage("سيتم استبدال بيانات التطبيق الحالية بالنسخة المختارة. هل تريد المتابعة؟")
          .setNegativeButton("إلغاء", null)
          .setPositiveButton("استعادة", (dialog, which) -> importFrom(uri)).show();
    }
  }

  private JSONObject makeBackup() throws Exception {
    JSONObject encoded = new JSONObject();
    Map<String, ?> all = Store.p(this).getAll();
    for (Map.Entry<String, ?> entry : all.entrySet()) {
      Object value = entry.getValue();
      JSONObject item = new JSONObject();
      if (value instanceof String) item.put("type", "string").put("value", value);
      else if (value instanceof Boolean) item.put("type", "boolean").put("value", value);
      else if (value instanceof Integer) item.put("type", "int").put("value", value);
      else if (value instanceof Long) item.put("type", "long").put("value", value);
      else if (value instanceof Float) item.put("type", "float").put("value", value);
      else if (value instanceof Set) {
        JSONArray values = new JSONArray();
        for (Object member : (Set<?>) value) {
          if (!(member instanceof String)) throw new IllegalArgumentException("Unsupported set value");
          values.put(member);
        }
        item.put("type", "string_set").put("value", values);
      } else {
        throw new IllegalArgumentException("Unsupported preference type for key: " + entry.getKey());
      }
      encoded.put(entry.getKey(), item);
    }
    return new JSONObject().put("schema", 1).put("app", getPackageName())
        .put("created_at", System.currentTimeMillis()).put("preferences", encoded);
  }

  private void exportTo(Uri uri) {
    try (OutputStream out = getContentResolver().openOutputStream(uri, "w")) {
      if (out == null) throw new IllegalStateException("تعذر فتح ملف الحفظ");
      byte[] bytes = makeBackup().toString(2).getBytes(StandardCharsets.UTF_8);
      if (bytes.length > MAX_BACKUP_BYTES) throw new IllegalStateException("حجم النسخة أكبر من الحد المسموح");
      out.write(bytes);
      out.flush();
      Toast.makeText(this, "تم إنشاء النسخة الاحتياطية", Toast.LENGTH_LONG).show();
    } catch (Exception e) {
      Toast.makeText(this, "فشل إنشاء النسخة: " + safeMessage(e), Toast.LENGTH_LONG).show();
    }
  }

  private void importFrom(Uri uri) {
    try {
      byte[] bytes;
      try (InputStream in = getContentResolver().openInputStream(uri);
           ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        if (in == null) throw new IllegalStateException("تعذر فتح الملف");
        byte[] buffer = new byte[8192];
        int count;
        while ((count = in.read(buffer)) != -1) {
          if (out.size() + count > MAX_BACKUP_BYTES) throw new IllegalArgumentException("ملف النسخة أكبر من الحد المسموح");
          out.write(buffer, 0, count);
        }
        bytes = out.toByteArray();
      }
      JSONObject backup = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
      if (backup.optInt("schema", -1) != 1 || !getPackageName().equals(backup.optString("app"))) {
        throw new IllegalArgumentException("الملف ليس نسخة احتياطية صالحة من نور الأذكار");
      }
      JSONObject values = backup.getJSONObject("preferences");
      SharedPreferences.Editor editor = Store.p(this).edit().clear();
      Iterator<String> keys = values.keys();
      while (keys.hasNext()) {
        String key = keys.next();
        JSONObject item = values.getJSONObject(key);
        String type = item.getString("type");
        switch (type) {
          case "string": editor.putString(key, item.getString("value")); break;
          case "boolean": editor.putBoolean(key, item.getBoolean("value")); break;
          case "int": {
            int v = item.getInt("value");
            // A restored "city" index outside 0..CITY.length-1 would crash the prayer
            // screen (ArrayIndexOutOfBounds in PrayerActivity); clamp it to a valid city.
            if ("city".equals(key)) v = Math.max(0, Math.min(PrayerTimes.CITY.length - 1, v));
            editor.putInt(key, v);
            break;
          }
          case "long": editor.putLong(key, item.getLong("value")); break;
          case "float": editor.putFloat(key, (float) item.getDouble("value")); break;
          case "string_set":
            JSONArray array = item.getJSONArray("value");
            Set<String> set = new HashSet<String>();
            for (int i = 0; i < array.length(); i++) set.add(array.getString(i));
            editor.putStringSet(key, set);
            break;
          default: throw new IllegalArgumentException("نوع بيانات غير مدعوم: " + type);
        }
      }
      if (!editor.commit()) throw new IllegalStateException("تعذر حفظ البيانات المستعادة");
      ZekrWidget.refresh(this);
      Remind.schedule(this);
      Alarms.scheduleAll(this);
      // WP4 activate-all: a backup that never stored "on" restores with the service ON (was: OFF).
      boolean enabled = Store.p(this).getBoolean("on", true);
      if (enabled && android.provider.Settings.canDrawOverlays(this)) {
        startForegroundService(new Intent(this, WatchService.class));
      } else {
        stopService(new Intent(this, WatchService.class));
        if (enabled) Store.p(this).edit().putBoolean("on", false).apply();
      }
      WatchService.refresh();
      Toast.makeText(this, "تمت الاستعادة وإعادة جدولة التذكيرات. أعد فتح التطبيق لمراجعة الإعدادات.", Toast.LENGTH_LONG).show();
    } catch (Exception e) {
      Toast.makeText(this, "لم تتم الاستعادة: " + safeMessage(e), Toast.LENGTH_LONG).show();
    }
  }

  private String safeMessage(Exception e) {
    String message = e.getMessage();
    return message == null || message.trim().isEmpty() ? "خطأ غير معروف" : message;
  }

}
