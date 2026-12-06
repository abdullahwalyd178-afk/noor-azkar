package com.abdullah.unlockpic;

import android.app.Application;

/** Installs the crash reporter before any screen opens. */
public class App extends Application {
  public void onCreate() {
    super.onCreate();
    CrashLog.install(this);
    CrashLog.nav("بدء التطبيق");
    warmUp();
    registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
      public void onActivityCreated(android.app.Activity a, android.os.Bundle b) { CrashLog.nav("create " + a.getClass().getSimpleName()); }
      public void onActivityStarted(android.app.Activity a) { CrashLog.nav("start " + a.getClass().getSimpleName()); }
      public void onActivityResumed(android.app.Activity a) { CrashLog.nav("resume " + a.getClass().getSimpleName()); }
      public void onActivityPaused(android.app.Activity a) { }
      public void onActivityStopped(android.app.Activity a) { }
      public void onActivitySaveInstanceState(android.app.Activity a, android.os.Bundle b) { }
      public void onActivityDestroyed(android.app.Activity a) { }
    });
  }

  /**
   * Prepares the two things the mushaf needs on first open (the glyph database copy and the parsed
   * text) on a background thread, so opening the mushaf does not pay for them on the UI thread.
   */
  private void warmUp() {
    final android.content.Context app = getApplicationContext();
    Thread t = new Thread(new Runnable() {
      public void run() {
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
        try { WahyGlyphs.ensureReady(app); } catch (Throwable error) { CrashLog.handled(app, error); }
        try { QuranWordInfo.quranIndex(app); } catch (Throwable error) { CrashLog.handled(app, error); }
      }
    }, "noor-warmup");
    t.setDaemon(true);
    t.start();
  }
}
