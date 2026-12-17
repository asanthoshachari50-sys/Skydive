package android.os;

public class Handler {
  public Runnable next;

  public Handler(Looper loop) {}

  public boolean post(Runnable r) {
    r.run();
    return true;
  }

  public boolean postDelayed(Runnable r, long delay) {
    next = r;
    return true;
  }

  public void removeCallbacksAndMessages(Object token) {
    next = null;
  }
}
