package com.abdullah.unlockpic;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/** Surat al-Kahf, split into readable chunks, with a saved resume point and the Friday reminder state. */
public class KahfActivity extends Activity {
  private static final int SURAH = 18;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
  }

  protected void onResume() {
    super.onResume();
    build();
  }

  protected void onPause() {
    QuranAudio.stop();
    super.onPause();
  }

  private void build() {
    final int[] T = Store.theme(this);
    LinearLayout root = Ui.page(this, "سورة الكهف", -1);
    QuranIndex q = Wird.q(this);
    int first = q.firstOfSurah(SURAH);
    int total = 0;
    for (int i = first; i < q.count && q.surah[i] == SURAH; i++) total++;
    int chunks = (total + Alarms.KAHF_CHUNK_AYAT - 1) / Alarms.KAHF_CHUNK_AYAT;
    int chunk = Math.max(0, Math.min(chunks - 1, Store.p(this).getInt("kahf_i", 0)));
    int fromAyah = chunk * Alarms.KAHF_CHUNK_AYAT + 1;
    int toAyah = Math.min(total, fromAyah + Alarms.KAHF_CHUNK_AYAT - 1);
    int fromIdx = q.indexOf(SURAH, fromAyah);
    int toIdx = q.indexOf(SURAH, toAyah);
    if (fromIdx < 0 || toIdx < 0) { root.addView(Ui.tv(this, "تعذّر تحميل نص السورة.", 15, 0xFFC0392B, true)); return; }

    LinearLayout head = Ui.card(this, root, "الجزء " + (chunk + 1) + " من " + chunks + "  •  آية " + fromAyah + "–" + toAyah);
    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    pb.setMax(chunks); pb.setProgress(chunk);
    pb.getProgressDrawable().setColorFilter(T[2], android.graphics.PorterDuff.Mode.SRC_IN);
    head.addView(pb);
    boolean done = Alarms.kahfDone(this);
    head.addView(Ui.tv(this, done ? "✓ خلصت سورة الكهف النهاردة. تقبّل الله." : "لسه مخلصتهاش النهاردة. التذكير شغال لحد ما تخلص.",
        14, done ? 0xFF2E9E5B : Color.GRAY, false));

    LinearLayout card = Ui.card(this, root, null);
    TextView body = Ui.tv(this, q.render(fromIdx, toIdx), Wird.textSize(this), Store.tx(this), false);
    body.setTextSize(Wird.textSize(this));
    body.setLineSpacing(0, 1.7f);
    body.setPadding(Store.dp(this, 14), Store.dp(this, 14), Store.dp(this, 14), Store.dp(this, 14));
    body.setBackground(Store.box(Store.dark(this) ? 0xFF1B2028 : 0xFFFDF8EC, 16, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    card.addView(body);
    card.addView(Ui.tv(this, "النص من نفس مصدر التطبيق (Tanzil Uthmani v1.1، رخصة CC BY 3.0) وبدون أي تعديل.", 11, Color.GRAY, false));

    Button play = Ui.btn(this, "▶ تلاوة الجزء", 0xFF3E8E5A, Color.WHITE);
    play.setOnClickListener(v -> {
      final int[] cur = {fromIdx};
      QuranAudio.play(this, cur[0], new Runnable() {
        public void run() {
          cur[0]++;
          if (cur[0] <= toIdx) QuranAudio.play(KahfActivity.this, cur[0], this);
        }
      });
    });
    root.addView(play);
    Button stopA = Ui.btn(this, "■ إيقاف التلاوة", 0xFFE6DCC3, T[0]);
    stopA.setOnClickListener(v -> QuranAudio.stop());
    root.addView(stopA);
    Button next = Ui.btn(this, "تم، اللي بعده", T[1], Color.WHITE);
    next.setOnClickListener(v -> {
      int n = Math.min(chunks - 1, chunk + 1);
      Store.p(this).edit().putInt("kahf_i", n).apply();
      build();
    });
    root.addView(next);
    Button here = Ui.btn(this, "وقفت هنا (احفظ مكاني)", 0xFFE6DCC3, T[0]);
    here.setOnClickListener(v -> {
      Store.p(this).edit().putInt("kahf_i", chunk).apply();
      Toast.makeText(this, "محفوظ: هترجع للجزء " + (chunk + 1) + " في المرة الجاية", Toast.LENGTH_SHORT).show();
    });
    root.addView(here);
    Button fin = Ui.btn(this, "خلصت السورة", 0xFF2E9E5B, Color.WHITE);
    fin.setOnClickListener(v -> {
      Alarms.markKahfDone(this);
      Toast.makeText(this, "تقبّل الله. التذكير الجاي الجمعة اللي جاية.", Toast.LENGTH_LONG).show();
      build();
    });
    root.addView(fin);
    root.addView(Ui.tv(this, "التذكير بيشتغل يوم الجمعة كمنبّه حقيقي (بيصوّت حتى لو صوت الإشعارات مقفول)، ويفضل يرنّ كل 3 ساعات لحد ما تخلّصها، وآخر تنبيه قبل 9 مساءً.", 12, Color.GRAY, false));
    Ui.tint(root, this);
  }
}

