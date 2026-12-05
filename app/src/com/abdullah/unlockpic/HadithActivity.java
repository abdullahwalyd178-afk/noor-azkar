package com.abdullah.unlockpic;

import android.app.Activity;

import android.content.*;

import android.os.Bundle;

/**
 * Compatibility entry point for the old Nawawi / Qudsi screen.
 *
 * <p>The two collections now live in the unified {@link HadithLibraryActivity};
 * this class only forwards the old {@code "m"} extra (0 = Nawawi, 1 = Qudsi)
 * to the library's {@code "collection"} extra and finishes, so any existing
 * intent, shortcut or deep link that targeted this screen still lands in the
 * right collection. The manifest entry is kept for the same reason.</p>
 */
public class HadithActivity extends Activity {

  protected void onCreate(Bundle b) {
    super.onCreate(b);

    boolean qudsi = getIntent().getIntExtra("m", 0) == 1;

    Intent i = new Intent(this, HadithLibraryActivity.class);
    i.putExtra("collection", qudsi ? "qudsi" : "nawawi");
    startActivity(i);
    finish();
  }
}
