package com.abdullah.unlockpic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import java.io.File;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Reads one PDF that the owner picks from his own storage with the system file picker.
 *
 * The file is never copied into the app, never bundled and never uploaded: the app keeps only the
 * content:// URI (with a persisted read grant) and draws the pages with the platform PdfRenderer.
 * Nothing in this screen needs the network.
 */
public class PdfActivity extends Activity {
  private static final int PICK_PDF = 4711;
  private static final String P_URI = "pdf_uri";
  private static final String P_NAME = "pdf_name";
  private static final String P_PAGE = "pdf_page|";

  // Every PdfRenderer call (open, render a page, close) runs on this one thread. PdfRenderer is not
  // thread safe, and copying the 12 MB book out of the APK plus parsing its 619 pages on the UI
  // thread froze the screen for seconds on the way into the reader.
  private final java.util.concurrent.ExecutorService work =
      java.util.concurrent.Executors.newSingleThreadExecutor();

  private volatile Uri uri;
  private volatile ParcelFileDescriptor fd;
  private volatile PdfRenderer renderer;
  private volatile int pageCount;
  private volatile boolean ready;
  private int page;
  private float zoom = 1f;
  private int renderGen;

  private FrameLayout stage;
  private PdfView view;
  private TextView info;
  private TextView nameView;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    buildUi();
    String bundled = getIntent() == null ? null : getIntent().getStringExtra("asset");
    if (bundled != null && bundled.length() > 0) {
      openBundled(bundled);
      return;
    }
    String saved = Store.p(this).getString(P_URI, "");
    if (saved.length() > 0) openPdf(Uri.parse(saved), false);
    else showEmpty("مفيش ملف مختار. اضغط \"اختار ملف PDF\" واختار الملف من تليفونك. الملف بيفضل مكانه، والتطبيق مش بينسخه ولا بيرفعه.");
  }

  @Override
  protected void onDestroy() {
    closePdf();
    work.shutdown();
    super.onDestroy();
  }

  /** Queues work on the renderer thread; false once the activity is gone. */
  private boolean post(Runnable r) {
    try {
      work.execute(r);
      return true;
    } catch (java.util.concurrent.RejectedExecutionException gone) {
      return false;
    }
  }

  private void buildUi() {
    int[] T = Store.theme(this);
    LinearLayout all = new LinearLayout(this);
    all.setOrientation(LinearLayout.VERTICAL);
    all.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    all.setBackgroundColor(Store.bg(this));

    TextView head = Ui.tv(this, "قارئ PDF", 22, T[2], true);
    head.setBackground(Store.grad(T[0], T[1], 0, this, 0, 0));
    head.setPadding(Store.dp(this, 18), Store.dp(this, 18), Store.dp(this, 18), Store.dp(this, 14));
    all.addView(head);

    nameView = Ui.tv(this, "", 11, Store.tx2(this), false);
    nameView.setPadding(Store.dp(this, 18), Store.dp(this, 8), Store.dp(this, 18), Store.dp(this, 4));
    all.addView(nameView);

    stage = new FrameLayout(this);
    all.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1f));

    info = Ui.tv(this, "", 12, Store.tx2(this), false);
    info.setGravity(Gravity.CENTER);
    info.setPadding(0, Store.dp(this, 4), 0, Store.dp(this, 4));
    all.addView(info);

    LinearLayout row1 = new LinearLayout(this);
    row1.setGravity(Gravity.CENTER);
    row1.setPadding(Store.dp(this, 6), Store.dp(this, 4), Store.dp(this, 6), Store.dp(this, 2));
    row1.addView(smallBtn("السابق", () -> go(-1)));
    row1.addView(smallBtn("التالي", () -> go(1)));
    row1.addView(smallBtn("انتقل لصفحة", () -> askPage()));
    all.addView(row1);

    LinearLayout row2 = new LinearLayout(this);
    row2.setGravity(Gravity.CENTER);
    row2.setPadding(Store.dp(this, 6), Store.dp(this, 2), Store.dp(this, 6), Store.dp(this, 10));
    row2.addView(smallBtn("تكبير +", () -> setZoom(PdfPaging.zoomStep(zoom, 1))));
    row2.addView(smallBtn("تصغير −", () -> setZoom(PdfPaging.zoomStep(zoom, -1))));
    row2.addView(smallBtn("اختار ملف تاني", () -> pickPdf()));
    all.addView(row2);

    setContentView(all);
  }

  private Button smallBtn(String label, Runnable run) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    b.setTextSize(13 * Store.fs(this));
    b.setTextColor(Store.tx(this));
    b.setBackground(Store.box(Store.cardBg(this), 14, this, Store.dark(this) ? 0xFF394354 : 0xFFE8E5DC, 1));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Store.dp(this, 44));
    lp.setMargins(Store.dp(this, 4), 0, Store.dp(this, 4), 0);
    b.setLayoutParams(lp);
    b.setOnClickListener(v -> run.run());
    return b;
  }

  private void pickPdf() {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType("application/pdf");
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
    try {
      startActivityForResult(i, PICK_PDF);
    } catch (Exception e) {
      toast("مفيش تطبيق على الجهاز بيفتح الملفات");
    }
  }

  @Override
  protected void onActivityResult(int req, int res, Intent data) {
    super.onActivityResult(req, res, data);
    if (req != PICK_PDF || res != RESULT_OK || data == null || data.getData() == null) return;
    Uri picked = data.getData();
    try {
      getContentResolver().takePersistableUriPermission(picked, Intent.FLAG_GRANT_READ_URI_PERMISSION);
    } catch (Exception ignored) {
      // Some providers refuse a persisted grant; the file still opens until the app restarts.
    }
    openPdf(picked, true);
  }

  private void openPdf(final Uri u, final boolean remember) {
    closePdf();
    info.setText("بفتح الملف…");
    post(() -> {
      try {
        ParcelFileDescriptor p = getContentResolver().openFileDescriptor(u, "r");
        if (p == null) throw new java.io.IOException("no descriptor");
        PdfRenderer r = new PdfRenderer(p);
        int count = r.getPageCount();
        if (count <= 0) {
          r.close();
          p.close();
          throw new java.io.IOException("no pages");
        }
        String label = displayName(u);
        runOnUiThread(() -> adoptPdf(u, p, r, count, label, remember));
      } catch (Exception e) {
        runOnUiThread(() -> showEmpty("مش قادر أفتح الملف ده. لو محمي بكلمة سر أو مش PDF صالح، اختار ملف تاني."));
      }
    });
  }

  /** Takes a PDF that was opened on the renderer thread and shows it. Runs on the UI thread. */
  private void adoptPdf(Uri u, ParcelFileDescriptor p, PdfRenderer r, int count, String label,
                        boolean remember) {
    renderer = r;
    fd = p;
    pageCount = count;
    ready = true;
    uri = u;
    page = PdfPaging.clampPage(Store.p(this).getInt(P_PAGE + u.toString(), 0), pageCount);
    if (remember) {
      Store.p(this).edit().putString(P_URI, u.toString()).putString(P_NAME, label).apply();
    }
    nameView.setText(label + " · " + pageCount + " صفحة · الملف من مكانه على تليفونك، مش متنسخ ولا مرفوع.");
    showReader();
    stage.post(this::render);
  }

  /** Opens a PDF that ships inside the app (a file under assets/) without any picker. */
  private void openBundled(final String name) {
    closePdf();
    info.setText("بجهّز المصحف…");
    post(() -> {
      try {
        File out = new File(getCacheDir(), "bundled_" + name.replace('/', '_'));
        java.io.InputStream in = getAssets().open(name);
        java.io.FileOutputStream os = new java.io.FileOutputStream(out);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
        os.close();
        in.close();
        ParcelFileDescriptor p = ParcelFileDescriptor.open(out, ParcelFileDescriptor.MODE_READ_ONLY);
        PdfRenderer r = new PdfRenderer(p);
        int count = r.getPageCount();
        if (count <= 0) {
          r.close();
          p.close();
          throw new java.io.IOException("no pages");
        }
        runOnUiThread(() -> adoptBundled(name, p, r, count));
      } catch (java.io.FileNotFoundException missing) {
        runOnUiThread(() -> showEmpty("الملف ده مش مضمّن في النسخة اللي عندك من التطبيق."));
      } catch (Exception e) {
        runOnUiThread(() -> showEmpty("مش قادر أفتح الملف المرفق. جرّب تفتحه تاني."));
      }
    });
  }

  /** Takes the book that was copied and opened on the renderer thread and shows it. UI thread. */
  private void adoptBundled(String name, ParcelFileDescriptor p, PdfRenderer r, int count) {
    renderer = r;
    fd = p;
    pageCount = count;
    ready = true;
    uri = Uri.parse("asset://" + name);
    page = PdfPaging.clampPage(Store.p(this).getInt(P_PAGE + uri.toString(), 0), pageCount);
    nameView.setText("المصحف الملوّن · " + pageCount + " صفحة · جوّه التطبيق، مفيش إنترنت.");
    showReader();
    stage.post(this::render);
  }

  private String displayName(Uri u) {
    Cursor c = null;
    try {
      c = getContentResolver().query(u, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null);
      if (c != null && c.moveToFirst()) {
        String n = c.getString(0);
        if (n != null && n.length() > 0) return n;
      }
    } catch (Exception ignored) {
      // fall through to the stored name
    } finally {
      if (c != null) c.close();
    }
    String saved = Store.p(this).getString(P_NAME, "");
    return saved.length() > 0 ? saved : "ملف PDF";
  }

  private void showReader() {
    stage.removeAllViews();
    view = new PdfView(this);
    view.setListener(z -> {
      zoom = z;
      stage.post(() -> render());
    });
    stage.addView(view, new FrameLayout.LayoutParams(-1, -1));
    updateInfo();
  }

  private void showEmpty(String msg) {
    stage.removeAllViews();
    view = null;
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setGravity(Gravity.CENTER);
    box.setPadding(Store.dp(this, 24), Store.dp(this, 24), Store.dp(this, 24), Store.dp(this, 24));
    box.addView(Ui.tv(this, "📄", 40, Store.tx2(this), false));
    TextView t = Ui.tv(this, msg, 15, Store.tx2(this), false);
    t.setGravity(Gravity.CENTER);
    t.setLineSpacing(0, 1.4f);
    box.addView(t);
    Button pick = Ui.btn(this, "اختار ملف PDF", Store.theme(this)[1], Color.WHITE);
    pick.setOnClickListener(v -> pickPdf());
    box.addView(pick);
    stage.addView(box, new FrameLayout.LayoutParams(-1, -1));
    updateInfo();
  }

  private void render() {
    if (!ready || view == null) return;
    int w = view.getWidth();
    if (w <= 0) w = stage.getWidth();
    if (w <= 0) w = getResources().getDisplayMetrics().widthPixels;
    final int width = w;
    final int gen = ++renderGen;
    final int wanted = page;
    final float z = zoom;
    post(() -> {
      Bitmap bm = null;
      String problem = null;
      try {
        PdfRenderer r = renderer;
        if (r == null) return;
        PdfRenderer.Page p = r.openPage(wanted);
        try {
          float scale = PdfPaging.renderScale(width, p.getWidth(), z);
          int bw = Math.max(1, Math.round(p.getWidth() * scale));
          int bh = Math.max(1, Math.round(p.getHeight() * scale));
          bm = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
          bm.eraseColor(Color.WHITE);
          p.render(bm, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        } finally {
          p.close();
        }
      } catch (OutOfMemoryError e) {
        problem = "الصفحة كبيرة على الذاكرة. صغّر التكبير وجرّب تاني.";
      } catch (Exception e) {
        problem = "تعذّر عرض الصفحة";
      }
      final Bitmap done = bm;
      final String msg = problem;
      runOnUiThread(() -> {
        if (gen != renderGen || view == null) {
          if (done != null) done.recycle();
          return;
        }
        if (done != null) {
          view.setPage(done, z);
          if (uri != null) Store.p(this).edit().putInt(P_PAGE + uri.toString(), wanted).apply();
        }
        if (msg != null) toast(msg);
        updateInfo();
      });
    });
  }

  private void go(int dir) {
    if (!ready) return;
    int np = dir > 0 ? PdfPaging.nextPage(page, pageCount) : PdfPaging.prevPage(page, pageCount);
    if (np == page) {
      toast(dir > 0 ? "دي آخر صفحة" : "دي أول صفحة");
      return;
    }
    page = np;
    render();
  }

  private void setZoom(float z) {
    if (!ready) return;
    zoom = PdfPaging.clampZoom(z);
    if (view != null) view.setZoom(zoom);
    render();
  }

  private void askPage() {
    if (!ready) return;
    final EditText e = new EditText(this);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setHint("رقم الصفحة (1 - " + pageCount + ")");
    new AlertDialog.Builder(this)
        .setTitle("انتقل لصفحة")
        .setView(e)
        .setPositiveButton("روح", (d, w) -> {
          int p = PdfPaging.parsePage(e.getText().toString(), pageCount);
          if (p < 0) {
            toast("رقم مش موجود في الملف");
            return;
          }
          page = p;
          render();
        })
        .setNegativeButton("إلغاء", null)
        .show();
  }

  private void updateInfo() {
    if (!ready) {
      info.setText("مفيش ملف مفتوح");
      return;
    }
    info.setText("صفحة " + PdfPaging.progressLabel(page, pageCount) + " · تكبير " + Math.round(zoom * 100) + "%");
  }

  private void closePdf() {
    ready = false;
    final PdfRenderer r = renderer;
    final ParcelFileDescriptor p = fd;
    renderer = null;
    fd = null;
    if (r == null && p == null) return;
    Runnable shut = () -> {
      if (r != null) {
        try {
          r.close();
        } catch (Exception ignored) {
          // already closed
        }
      }
      if (p != null) {
        try {
          p.close();
        } catch (Exception ignored) {
          // already closed
        }
      }
    };
    if (!post(shut)) shut.run();
  }

  private void toast(String m) {
    android.widget.Toast.makeText(this, m, android.widget.Toast.LENGTH_SHORT).show();
  }

  /** Draws one rendered page, with drag to scroll and pinch to zoom. */
  static class PdfView extends View implements ScaleGestureDetector.OnScaleGestureListener {
    interface ZoomListener {
      void onZoom(float zoom);
    }

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final ScaleGestureDetector sgd;
    private Bitmap bmp;
    private float zoom = 1f;
    private float pinch = 1f;
    private int scroll;
    private float lastY;
    private boolean dragging;
    private ZoomListener listener;

    PdfView(Context c) {
      super(c);
      sgd = new ScaleGestureDetector(c, this);
    }

    void setListener(ZoomListener l) {
      listener = l;
    }

    void setPage(Bitmap b, float z) {
      if (bmp != null && bmp != b) bmp.recycle();
      bmp = b;
      zoom = PdfPaging.clampZoom(z);
      pinch = 1f;
      scroll = 0;
      invalidate();
    }

    void setZoom(float z) {
      zoom = PdfPaging.clampZoom(z);
      pinch = 1f;
      invalidate();
    }

    private int contentHeight() {
      if (bmp == null) return 0;
      int w = getWidth();
      if (w <= 0) w = 1;
      float dw = w * zoom * pinch;
      return Math.round(dw * bmp.getHeight() / (float) bmp.getWidth());
    }

    @Override
    protected void onDraw(Canvas cv) {
      if (bmp == null) return;
      int w = getWidth();
      float dw = w * zoom * pinch;
      float dh = dw * bmp.getHeight() / (float) bmp.getWidth();
      cv.drawBitmap(bmp, null, new RectF(0, -scroll, dw, dh - scroll), paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
      sgd.onTouchEvent(e);
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          lastY = e.getY();
          dragging = true;
          break;
        case MotionEvent.ACTION_MOVE:
          if (dragging && !sgd.isInProgress()) {
            int max = PdfPaging.maxScroll(contentHeight(), getHeight());
            scroll = PdfPaging.scrollTo(scroll, lastY - e.getY(), max);
            lastY = e.getY();
            invalidate();
          }
          break;
        case MotionEvent.ACTION_UP:
        case MotionEvent.ACTION_CANCEL:
          dragging = false;
          if (pinch != 1f) {
            float z = PdfPaging.clampZoom(zoom * pinch);
            pinch = 1f;
            zoom = z;
            if (listener != null) listener.onZoom(z);
          }
          break;
        default:
          break;
      }
      return true;
    }

    private static float clampPinch(float f) {
      if (f < 0.25f) return 0.25f;
      if (f > 4f) return 4f;
      return f;
    }

    @Override
    public boolean onScale(ScaleGestureDetector d) {
      pinch = clampPinch(pinch * d.getScaleFactor());
      invalidate();
      return true;
    }

    @Override
    public boolean onScaleBegin(ScaleGestureDetector d) {
      return true;
    }

    @Override
    public void onScaleEnd(ScaleGestureDetector d) {
      // the new zoom is committed on ACTION_UP so one render happens per gesture
    }
  }
}

