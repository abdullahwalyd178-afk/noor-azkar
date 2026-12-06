package com.abdullah.unlockpic;

import android.content.Context;

/**
 * Local on-device storage (SharedPreferences "s", via Store.p) for the Quran screen:
 * notes per ayah, last-read position, and the khatmah (whole-Quran reading plan).
 *
 * The Wahy database tables TB_AyahNote / TB_Khatmah / TB_Bookmark are schema references only:
 * TB_AyahNote has 0 rows and the khatmah/bookmark tables hold no usable content for import,
 * so this state lives in the app's own preferences instead of the staged Wahy DB.
 */
public final class QuranNotes {
  private QuranNotes() {}

  // ---- ملاحظة (note per ayah, keyed by global ayah index) ----

  public static String note(Context c, int sura, int ayah) {
    QuranIndex q = QuranWordInfo.quranIndex(c);
    if (q == null) return "";
    int gi = q.indexOf(sura, ayah);
    if (gi < 0) return "";
    return Store.p(c).getString("quran_note_" + gi, "");
  }

  public static void setNote(Context c, int sura, int ayah, String text) {
    QuranIndex q = QuranWordInfo.quranIndex(c);
    if (q == null) return;
    int gi = q.indexOf(sura, ayah);
    if (gi < 0) return;
    if (text == null || text.trim().length() == 0) {
      Store.p(c).edit().remove("quran_note_" + gi).apply();
    } else {
      Store.p(c).edit().putString("quran_note_" + gi, text.trim()).apply();
    }
  }

  // ---- آخر قراءة (last-read ayah) ----

  /** {surah, ayah} of the last-read position, or null when nothing was saved yet. */
  public static int[] lastRead(Context c) {
    int s = Store.p(c).getInt("quran_last_sura", 0);
    int a = Store.p(c).getInt("quran_last_ayah", 0);
    if (s < 1 || a < 1) return null;
    return new int[]{s, a};
  }

  public static void saveLastRead(Context c, int sura, int ayah) {
    Store.p(c).edit().putInt("quran_last_sura", sura).putInt("quran_last_ayah", ayah).apply();
  }

  // ---- ختمتي (khatmah: whole Quran from a start ayah; the wird is one mushaf page) ----

  public static boolean hasKhatmah(Context c) {
    return Store.p(c).getInt("quran_khatmah_from", -1) >= 0;
  }

  /** Start a khatmah of the whole Quran from the given ayah. */
  public static void createKhatmah(Context c, int sura, int ayah) {
    createKhatmah(c, sura, ayah, 114, 6);
  }

  /** Start a khatmah from the given ayah to the given last ayah (a ranged khatmah, e.g. from the wird screen). */
  public static void createKhatmah(Context c, int sura, int ayah, int toSura, int toAyah) {
    QuranIndex q = QuranWordInfo.quranIndex(c);
    if (q == null) return;
    int gi = q.indexOf(sura, ayah);
    int to = q.indexOf(toSura, toAyah);
    if (gi < 0 || to < 0 || to < gi) return;
    Store.p(c).edit()
        .putInt("quran_khatmah_from", gi)
        .putInt("quran_khatmah_to", to)
        .putInt("quran_khatmah_current", gi)
        .apply();
  }

  /** Global ayah index the current khatmah started from, or -1 when there is none. */
  public static int khatmahFromIndex(Context c) {
    return Store.p(c).getInt("quran_khatmah_from", -1);
  }

  /** Progress 0..100 of the current khatmah, or -1 when there is none. */
  public static int khatmahProgress(Context c) {
    int from = Store.p(c).getInt("quran_khatmah_from", -1);
    int to = Store.p(c).getInt("quran_khatmah_to", -1);
    int cur = Store.p(c).getInt("quran_khatmah_current", -1);
    if (from < 0 || to <= from || cur < 0) return -1;
    int done = Math.max(0, Math.min(to - from, cur - from));
    return done * 100 / (to - from);
  }

  /** Current khatmah position as {surah, ayah}, or null when there is none. */
  public static int[] khatmahCurrent(Context c) {
    QuranIndex q = QuranWordInfo.quranIndex(c);
    if (q == null) return null;
    int cur = Store.p(c).getInt("quran_khatmah_current", -1);
    if (cur < 0 || cur >= q.count) return null;
    return new int[]{q.surah[cur], q.ayah[cur]};
  }

  /** Current wird: the mushaf page the khatmah is on, as {page, firstAyahIndex, lastAyahIndex}. */
  public static int[] khatmahCurrentWird(Context c) {
    QuranIndex q = QuranWordInfo.quranIndex(c);
    if (q == null) return null;
    int cur = Store.p(c).getInt("quran_khatmah_current", -1);
    if (cur < 0 || cur >= q.count) return null;
    int page = q.page[cur];
    return new int[]{page, q.firstOnPage(page), q.lastOnPage(page)};
  }

  /**
   * Mark the current wird (one mushaf page) as done: the khatmah advances to the first ayah
   * of the next page. Returns false when there is no khatmah or it is already finished.
   */
  public static boolean completeWird(Context c) {
    QuranIndex q = QuranWordInfo.quranIndex(c);
    if (q == null) return false;
    int cur = Store.p(c).getInt("quran_khatmah_current", -1);
    int to = Store.p(c).getInt("quran_khatmah_to", -1);
    if (cur < 0 || to < 0) return false;
    int page = q.page[cur];
    int next = q.firstOnPage(page + 1);
    if (next <= cur) next = cur + 1;
    if (next > to) next = to;
    if (next == cur) return false;
    Store.p(c).edit().putInt("quran_khatmah_current", next).apply();
    return true;
  }

  /** One-line khatmah summary for the sheet, or "" when there is none. */
  public static String khatmahSummary(Context c) {
    QuranIndex q = QuranWordInfo.quranIndex(c);
    if (q == null) return "";
    int[] cur = khatmahCurrent(c);
    if (cur == null) return "";
    int prog = khatmahProgress(c);
    int[] wird = khatmahCurrentWird(c);
    StringBuilder b = new StringBuilder();
    b.append("ختمتي — وصلت لـ ").append(q.surahLabel(cur[0])).append(" ").append(cur[1]);
    if (prog >= 0) b.append(" • ").append(prog).append("٪");
    if (wird != null) b.append(" • الورد الحالي: صفحة ").append(wird[0]);
    return b.toString();
  }
}
