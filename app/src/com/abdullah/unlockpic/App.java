package com.abdullah.unlockpic;

import android.app.Application;

/** Installs the crash reporter before any screen opens. */
public class App extends Application {
  public void onCreate() {
    super.onCreate();
    CrashLog.install(this);
    CrashLog.nav("بدء التطبيق");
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
}
