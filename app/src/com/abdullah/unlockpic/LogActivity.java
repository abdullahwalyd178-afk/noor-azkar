package com.abdullah.unlockpic;
import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.widget.*;
import java.util.*;
public class LogActivity extends Activity {
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout root = Ui.page(this, "🏆 سجل الإنجاز", -1);
    LinearLayout daily = Ui.card(this, root, "آخر 7 أيام");
    Calendar cal = Calendar.getInstance();
    int azkar = 0, tasbeeh = 0, readParts = 0, readAyat = 0;
    Set<Integer> readPages = new HashSet<Integer>();
    QuranIndex q = null;
    try { q = Wird.q(this); if (q.count != QuranIndex.AYAHS) q = null; } catch (Exception ignored) { }
    for (int i = 0; i < 7; i++) {
      String date = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
      int z = Store.p(this).getInt("zd|" + date, 0);
      int t = Store.p(this).getInt("td|" + date, 0);
      azkar += z;
      tasbeeh += t;
      int dayAyat = 0, dayParts = 0;
      if (q != null) {
        try {
          WirdPlan.Day day = Wird.dayFor(this, date);
          if (day != null) {
            int[] states = Wird.statuses(this, date, day.partCount());
            for (int part = 0; part < day.partCount(); part++) {
              if (states[part] != WirdProgress.READ) continue;
              int[] range = day.part(part);
              if (range[0] < 0 || range[1] >= q.count || range[1] < range[0]) continue;
              dayParts++;
              dayAyat += range[1] - range[0] + 1;
              for (int index = range[0]; index <= range[1]; index++) readPages.add(q.page[index]);
            }
          }
        } catch (Exception ignored) {
          // A corrupt historical day must not crash the progress screen.
        }
      }
      readParts += dayParts;
      readAyat += dayAyat;
      daily.addView(Ui.tv(this, date + "   أذكار مكتملة: " + z + "   تسبيح: " + t
          + "   أجزاء ورد مقروءة: " + dayParts + "   آيات: " + dayAyat, 14, Store.tx(this), false));
      cal.add(Calendar.DAY_OF_YEAR, -1);
    }
    daily.addView(Ui.tv(this, "المجموع الأسبوعي: أذكار " + azkar + " | تسبيح " + tasbeeh
        + " | أجزاء ورد " + readParts + " | آيات " + readAyat + " | صفحات فريدة " + readPages.size(),
        15, Store.dark(this) ? Store.theme(this)[2] : Store.theme(this)[1], true));
    daily.addView(Ui.tv(this, "يُحسب من البيانات المحلية المتاحة في هذا الجهاز فقط.", 12, Color.GRAY, false));

    int memorized = 0, inProgress = 0, review = 0;
    int tajweedReviewed = 0;
    for (Map.Entry<String, ?> entry : Store.p(this).getAll().entrySet()) {
      String key = entry.getKey();
      Object value = entry.getValue();
      if (key.startsWith("hifz|") && value instanceof Integer) {
        int state = (Integer) value;
        if (state == 2) memorized++;
        else if (state == 1) inProgress++;
        else if (state == 3) review++;
      } else if (key.startsWith("tajweed_done_") && Boolean.TRUE.equals(value)) {
        tajweedReviewed++;
      }
    }

    LinearLayout quran = Ui.card(this, root, "الحفظ والمراجعة");
    quran.addView(Ui.tv(this, "آيات معلّمة كمحفوظة: " + memorized + " | قيد الحفظ: " + inProgress
        + " | تحتاج مراجعة: " + review, 15, Store.tx(this), true));
    quran.addView(Ui.tv(this, "هذه الحالات تسجيل ذاتي وليست اختبارًا آليًا للحفظ أو التلاوة.", 12, Color.GRAY, false));

    LinearLayout tajweed = Ui.card(this, root, "تعلم التجويد");
    tajweed.addView(Ui.tv(this, "دروس تمت مراجعتها: " + tajweedReviewed, 15, Store.tx(this), true));
    tajweed.addView(Ui.tv(this, "علامة المراجعة لا تعني إتقان الحكم أو صحة التطبيق الصوتي.", 12, Color.GRAY, false));
    Ui.tint(root, this);
  }
}

