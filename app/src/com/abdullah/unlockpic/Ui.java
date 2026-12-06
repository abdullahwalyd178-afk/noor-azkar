package com.abdullah.unlockpic;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
public class Ui {
  /** Selectable interface designs: 0 = الحالي, 1 = design v1, 2 = design v2. */
  static int design(Context c) { return Store.p(c).getInt("design", 0); }
  static boolean calm(Context c) { return design(c) == 1; }
  static TextView tv(Context c, String s, int sp, int color, boolean bold) {
    TextView t = new TextView(c); t.setText(Num.latin(s)); t.setTextSize(sp >= 40 ? sp : sp * Store.fs(c));
    if (calm(c)) { t.setIncludeFontPadding(true); t.setLineSpacing(Store.dp(c, 2), 1.08f); }
    else { t.setIncludeFontPadding(false); t.setFontFeatureSettings("kern"); t.setLetterSpacing(0f); }
    t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
    if (Store.dark(c) && (color == Color.DKGRAY || color == 0xFF222222 || color == 0xFF2B2B2B)) color = Store.tx(c);
    if (color == Color.GRAY) color = Store.tx2(c);
    t.setTextColor(color);
    if (bold) t.setTypeface(calm(c) ? Typeface.create("sans-serif-medium", Typeface.BOLD) : Typeface.DEFAULT_BOLD);
    return t;
  }
  static Button btn(Context c, String s, int bg, int fg) {
    Button x = new Button(c); x.setText(Num.latin(s)); x.setTextColor(ColorContrast.ensureContrast(fg, bg, bg)); x.setAllCaps(false);
    x.setTextSize((calm(c) ? 15 : 14) * Store.fs(c));
    x.setTypeface(Typeface.create("sans-serif-medium", calm(c) ? Typeface.BOLD : Typeface.NORMAL));
    x.setBackground(calm(c) ? Store.box(bg, 16, c, 0, 0) : Store.box(bg, 15, c, Store.dark(c) ? 0xFF4A5364 : 0xFFE4E8DF, 1));
    x.setMinHeight(Store.dp(c, 48));
    x.setPadding(Store.dp(c, 16), Store.dp(c, 4), Store.dp(c, 16), Store.dp(c, 4));
    x.setElevation(Store.dp(c, 1));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Store.dp(c, 50));
    lp.topMargin = Store.dp(c, 8); x.setLayoutParams(lp);
    return x;
  }
  static LinearLayout card(Context c, LinearLayout parent, String title) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setBackground(Store.box(Store.cardBg(c), calm(c) ? 22 : 20, c,
        Store.dark(c) ? (calm(c) ? 0xFF343D4A : 0xFF394354) : (calm(c) ? 0xFFE8E2D5 : 0xFFE8E5DC), 1));
    l.setElevation(Store.dp(c, calm(c) ? 0 : 2));
    int p = Store.dp(c, 18);
    l.setPadding(p, p, p, p);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(Store.dp(c, 16), Store.dp(c, 9), Store.dp(c, 16), 0);
    l.setLayoutParams(lp);
    if (title != null) {
      TextView heading = tv(c, title, 17, Store.dark(c) ? Store.theme(c)[2] : Store.theme(c)[0], true);
      heading.setPadding(0, 0, 0, Store.dp(c, 9));
      l.addView(heading);
    }
    parent.addView(l);
    return l;
  }
  /** builds page: optional header title, scrollable content, bottom bar when tab>=0. returns content column. */
  static LinearLayout page(final Activity a, String title, int tab) {
    int[] T = Store.theme(a);
    LinearLayout all = new LinearLayout(a);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    all.setBackgroundColor(Store.bg(a));
    if (title != null) {
      TextView h = tv(a, title, 24, T[2], true);
      if (design(a) != 0) h.setBackground(Store.grad(T[0], T[1], 0, a, 0, 0)); else h.setBackgroundColor(T[0]);
      h.setPadding(Store.dp(a, 20), Store.dp(a, 24), Store.dp(a, 20), Store.dp(a, 20));
      h.setMinHeight(Store.dp(a, 76));
      h.setGravity(Gravity.CENTER_VERTICAL);
      all.addView(h);
    }
    final int keepY = savedScroll(a);
    final ScrollView sv = new ScrollView(a);
    sv.setClipToPadding(false);
    sv.setFillViewport(true);
    LinearLayout content = new LinearLayout(a);
    content.setOrientation(LinearLayout.VERTICAL);
    content.setPadding(0, Store.dp(a, 4), 0, Store.dp(a, 18));
    sv.addView(content);
    all.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
    if (tab >= 0) {
      LinearLayout bar = new LinearLayout(a);
      bar.setGravity(Gravity.CENTER);
      bar.setPadding(Store.dp(a, 8), Store.dp(a, 7), Store.dp(a, 8), Store.dp(a, 7));
      bar.setBackgroundColor(Store.cardBg(a));
      // Agreed bottom nav: الرئيسية / المصحف / الأذكار / المواقيت / المزيد.
      String[] ic = design(a) != 0 ? new String[]{"⌂", "📖", "📿", "🕌", "⚙"} : new String[]{"⌂", "◉", "☾", "🕌", "•••"};
      String[] nm = {"الرئيسية", "المصحف", "الأذكار", "المواقيت", "المزيد"};
      for (int i = 0; i < ic.length; i++) {
        final int k = i;
        LinearLayout item = new LinearLayout(a);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        if (i == tab) item.setBackground(Store.box(Store.dark(a) ? 0xFF34483F : 0xFFEAF0E8, 16, a, Store.dark(a) ? 0xFF526C5C : 0xFFD5E2D4, 1));
        TextView symbol = tv(a, ic[i], 19, i == tab ? (Store.dark(a) ? 0xFFE5D49C : T[0]) : Store.tx2(a), true);
        symbol.setGravity(Gravity.CENTER);
        TextView label = tv(a, nm[i], 10, i == tab ? (Store.dark(a) ? 0xFFE5D49C : T[0]) : Store.tx2(a), i == tab);
        label.setGravity(Gravity.CENTER);
        item.addView(symbol);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(-1, -2);
        labelLp.topMargin = Store.dp(a, 2);
        item.addView(label, labelLp);
        item.setPadding(Store.dp(a, 3), Store.dp(a, 6), Store.dp(a, 3), Store.dp(a, 6));
        item.setOnClickListener(v -> { if (k != tab) go(a, k); });
        LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(0, -2, 1f);
        itemLp.setMargins(Store.dp(a, 2), 0, Store.dp(a, 2), 0);
        bar.addView(item, itemLp);
      }
      View divider = new View(a);
      divider.setBackgroundColor(Store.dark(a) ? 0xFF343B4D : 0xFFE9E2D4);
      all.addView(divider, new LinearLayout.LayoutParams(-1, Store.dp(a, 1)));
      all.addView(bar);
    }
    a.setContentView(all);
    if (keepY > 0) sv.post(new Runnable() { public void run() { sv.scrollTo(0, keepY); } });
    autoTint(all, a);
    return content;
  }
  private static int savedScroll(Activity a) {
    try { View c = a.findViewById(android.R.id.content); return c == null ? 0 : findScroll(c); } catch (Throwable t) { return 0; }
  }
  private static int findScroll(View v) {
    if (v instanceof ScrollView) return v.getScrollY();
    if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) { int y = findScroll(g.getChildAt(i)); if (y > 0) return y; } }
    return 0;
  }
  /** Bottom-nav destinations, same order as the labels in page(): الرئيسية / المصحف / الأذكار / المواقيت / المزيد. */
  static void go(Activity a, int tab) {
    Class<?>[] cl = {MainActivity.class, QuranReaderActivity.class, AzkarActivity.class, PrayerActivity.class, SettingsActivity.class};
    Intent i = new Intent(a, cl[tab]);
    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NO_ANIMATION | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    a.startActivity(i);
    if (!(a instanceof MainActivity)) a.finish();
  }
  static void open(Activity a, Class<?> k, int extra) {
    Intent i = new Intent(a, k); i.putExtra("m", extra); a.startActivity(i);
  }
  /** Labelled slider that stores an int preference immediately; returns nothing, parent gets the row. */
  static void seek(final Context c, LinearLayout parent, final String label, final String unit, final String key, final int min, final int max, int def) {
    final int cur = Math.max(min, Math.min(max, Store.p(c).getInt(key, def)));
    final TextView t = tv(c, label + ": " + cur + unit, 15, Color.DKGRAY, true);
    parent.addView(t);
    SeekBar sb = new SeekBar(c); sb.setMax(max - min); sb.setProgress(cur - min);
    sb.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar s, int p, boolean user) { t.setText(label + ": " + (p + min) + unit); if (user) Store.p(c).edit().putInt(key, p + min).apply(); }
      public void onStartTrackingTouch(SeekBar s) {}
      public void onStopTrackingTouch(SeekBar s) { Store.p(c).edit().putInt(key, s.getProgress() + min).apply(); }
    });
    parent.addView(sb);
  }
  /** Neutral feature tile shared by category and shortcut screens. */
  static LinearLayout tile(Context c, String icon, String label, int c1, int c2, int textColor) {
    LinearLayout t = new LinearLayout(c);
    t.setOrientation(LinearLayout.VERTICAL);
    t.setGravity(Gravity.CENTER);
    t.setBackground(Store.box(Store.cardBg(c), 18, c, Store.dark(c) ? 0xFF394354 : 0xFFE8E5DC, 1));
    t.setElevation(Store.dp(c, 1));
    t.setPadding(Store.dp(c, 10), Store.dp(c, 16), Store.dp(c, 10), Store.dp(c, 16));
    TextView glyph = tv(c, icon, 28, Store.theme(c)[1], true);
    glyph.setGravity(Gravity.CENTER);
    glyph.setBackground(Store.box(Store.dark(c) ? 0xFF34483F : 0xFFEAF0E8, 16, c, 0, 0));
    LinearLayout.LayoutParams glyphLp = new LinearLayout.LayoutParams(Store.dp(c, 52), Store.dp(c, 48));
    glyphLp.gravity = Gravity.CENTER_HORIZONTAL;
    t.addView(glyph, glyphLp);
    TextView l = tv(c, label, 15, Store.tx(c), true);
    l.setGravity(Gravity.CENTER);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = Store.dp(c, 7);
    t.addView(l, lp);
    return t;
  }
  static void openCat(Activity a, String cat, boolean ev) {
    Intent i = new Intent(a, ZekrActivity.class); i.putExtra("cat", cat); i.putExtra("ev", ev); a.startActivity(i);
  }
  static boolean dim(int col) { return (0.299 * Color.red(col) + 0.587 * Color.green(col) + 0.114 * Color.blue(col)) < 90 && Color.alpha(col) > 0; }
  static void tint(View v, Context c) {
    boolean dk = Store.dark(c);
    if (v instanceof EditText) {
      EditText e = (EditText) v; e.setTextColor(Store.tx(c)); e.setHintTextColor(Store.tx2(c));
      e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Store.tx2(c)));
    } else if (v instanceof CompoundButton) {
      CompoundButton b = (CompoundButton) v; b.setTextColor(Store.tx(c));
      if (!(b instanceof Switch)) b.setButtonTintList(android.content.res.ColorStateList.valueOf(dk ? 0xFFE0C068 : Store.theme(c)[0]));
    } else if (v instanceof TextView && !(v instanceof Button) && dk) {
      TextView t = (TextView) v; if (t.getBackground() == null && dim(t.getCurrentTextColor())) t.setTextColor(Store.tx(c));
    }
    if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) tint(g.getChildAt(i), c); }
  }
  // Tints the tree once, then again only when a view is added/removed anywhere under root (debounced).
  static void autoTint(final View root, final Context c) {
    final Runnable run = new Runnable() { public void run() { tint(root, c); hook(root, root, c, this); } };
    run.run();
  }
  private static void hook(final View root, View v, final Context c, final Runnable run) {
    if (!(v instanceof ViewGroup)) return;
    ViewGroup g = (ViewGroup) v;
    g.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
      public void onChildViewAdded(View p, View ch) { root.removeCallbacks(run); root.postDelayed(run, 60); }
      public void onChildViewRemoved(View p, View ch) {}
    });
    for (int i = 0; i < g.getChildCount(); i++) hook(root, g.getChildAt(i), c, run);
  }
  static void shareImage(Activity a, String text, String foot) {
    try {
      int W = 1080, pad = 70;
      int[] T = Store.theme(a);
      int readable = ColorContrast.readableForeground(T[0], T[1]);
      android.text.TextPaint tp = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG); tp.setColor(readable); tp.setTextSize(46);
      String t = text.length() > 900 ? text.substring(0, 900) + " ..." : text;
      android.text.StaticLayout sl = android.text.StaticLayout.Builder.obtain(t, 0, t.length(), tp, W - 2 * pad)
          .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER).setLineSpacing(0, 1.4f).build();
      int H = sl.getHeight() + 2 * pad + 190;
      Bitmap bm = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); Canvas cv = new Canvas(bm);
      Paint bg = new Paint(); bg.setShader(new LinearGradient(0, 0, W, H, T[0], T[1], Shader.TileMode.CLAMP)); cv.drawRect(0, 0, W, H, bg);
      Paint st = new Paint(Paint.ANTI_ALIAS_FLAG); st.setStyle(Paint.Style.STROKE); st.setStrokeWidth(6); st.setColor(T[2]); cv.drawRect(24, 24, W - 24, H - 24, st);
      android.text.TextPaint hp = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG); hp.setColor(readable); hp.setTextSize(38); hp.setTextAlign(Paint.Align.CENTER); hp.setFakeBoldText(true);
      cv.drawText("نور الأذكار", W / 2f, 90, hp);
      cv.save(); cv.translate(pad, 140); sl.draw(cv); cv.restore();
      hp.setTextSize(32); hp.setFakeBoldText(false); cv.drawText(foot, W / 2f, H - 60, hp);
      android.net.Uri uri = null; java.io.OutputStream os = null; boolean ok = false;
      try {
        android.content.ContentValues cvs = new android.content.ContentValues();
        cvs.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "noor_" + System.currentTimeMillis() + ".png");
        cvs.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png");
        if (android.os.Build.VERSION.SDK_INT >= 29) cvs.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NoorAzkar");
        uri = a.getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cvs);
        if (uri != null) os = a.getContentResolver().openOutputStream(uri);
        if (os != null) ok = bm.compress(Bitmap.CompressFormat.PNG, 100, os);
      } catch (Exception e) { ok = false; }
      finally { try { if (os != null) os.close(); } catch (Exception e) {} }
      if (!ok) {
        if (uri != null) { try { a.getContentResolver().delete(uri, null, null); } catch (Exception e) {} }
        // fallback (e.g. Android 8/9 without storage permission): share the text instead of an image
        Intent ti = new Intent(Intent.ACTION_SEND); ti.setType("text/plain"); ti.putExtra(Intent.EXTRA_TEXT, text + "\n\n" + foot);
        a.startActivity(Intent.createChooser(ti, "مشاركة"));
        Toast.makeText(a, "تعذر حفظ الصورة، تمت المشاركة كنص", Toast.LENGTH_LONG).show();
        return;
      }
      Intent i = new Intent(Intent.ACTION_SEND); i.setType("image/png"); i.putExtra(Intent.EXTRA_STREAM, uri); i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      a.startActivity(Intent.createChooser(i, "مشاركة كصورة"));
    } catch (Exception e) { Toast.makeText(a, "تعذر إنشاء الصورة: " + e, Toast.LENGTH_LONG).show(); }
  }
}
