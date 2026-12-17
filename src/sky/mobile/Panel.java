package sky.mobile;

import static sky.mobile.UI.*;

import android.accessibilityservice.*;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.speech.tts.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.util.*;

public class Panel extends AccessibilityService {
  static Panel live;
  WindowManager wm;
  LinearLayout box, prompt;
  final Handler display = new Handler(Looper.getMainLooper());
  final Runnable fold =
      () -> {
        if (box != null && this.board.getVisibility() != View.VISIBLE && this.studio.job == null)
          prompt.setVisibility(View.GONE);
      };

  void reveal() {
    display.removeCallbacks(fold);
    if (box != null) prompt.setVisibility(View.VISIBLE);
  }

  void compact() {
    display.removeCallbacks(fold);
    display.postDelayed(fold, 3600);
  }

  long resultUntil;

  void result() {
    resultUntil = SystemClock.elapsedRealtime() + 3000;
    if (board.getVisibility() != View.VISIBLE
        && status
            .getText()
            .toString()
            .matches(
                "App opened|Opened .*|Done|Home requested|Media volume|Media request sent|Text"
                    + " entered|Scrolled .*|Tap requested|Highlighted.*")) {
      listening();
      return;
    }
    reveal();
    compact();
  }

  TextView status, board;
  final Studio studio = new Studio(this);
  final Agent agent = new Agent(this);
  final Phone phone = new Phone(this);
  ImageView cloud;
  WindowManager.LayoutParams pos;
  TextToSpeech voice;
  boolean ready;
  View ring;

  int d(int n) {
    return dp(this, n);
  }

  protected void onServiceConnected() {
    live = this;
    wm = getSystemService(WindowManager.class);
  }

  public void onAccessibilityEvent(AccessibilityEvent event) {}

  void end() {
    if (Session.live != null) Session.live.finish();
    else hide();
  }

  public void onInterrupt() {
    end();
  }

  public void onDestroy() {
    if (live == this) {
      end();
      live = null;
    }
    phone.worker.shutdownNow();
    super.onDestroy();
  }

  void clear() {
    if (ring != null) {
      wm.removeView(ring);
      ring = null;
    }
    if (voice != null && !studio.waiting) voice.stop();
  }

  void hide() {
    display.removeCallbacks(fold);
    resultUntil = 0;
    agent.close();
    studio.close();
    phone.endSession();
    clear();
    if (box != null) {
      if (box.isAttachedToWindow() || box.getParent() != null) wm.removeView(box);
      box = null;
    }
    if (voice != null) {
      voice.shutdown();
      voice = null;
    }
    ready = false;
  }

  void pulse(boolean active, float level) {
    if (box == null) return;
    cloud.setAlpha(active ? 1f : .74f);
    float scale = active ? 1 + level * .14f : 1;
    cloud.setScaleX(scale);
    cloud.setScaleY(scale);
  }

  void show() {
    hide();
    box = new LinearLayout(this);
    box.setOrientation(1);
    box.setGravity(Gravity.CENTER_HORIZONTAL);
    LinearLayout current = box;
    voice =
        new TextToSpeech(
            this,
            r -> {
              if (box == current) ready = r == 0;
            });
    cloud = new ImageView(this);
    cloud.setImageResource(getResources().getIdentifier("icon", "drawable", getPackageName()));
    cloud.setContentDescription("Stop Sky");
    GradientDrawable glow = new GradientDrawable();
    glow.setShape(GradientDrawable.OVAL);
    glow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
    glow.setGradientRadius(d(34));
    glow.setColors(new int[] {0xff00bbff, 0x9934dfff, 0x0000bfff});
    cloud.setBackground(glow);
    cloud.setPadding(d(7), d(7), d(7), d(7));
    cloud.setOnClickListener(v -> end());
    box.addView(cloud, d(68), d(68));
    prompt = new LinearLayout(this);
    prompt.setOrientation(1);
    prompt.setGravity(17);
    GradientDrawable card = bg(0xf00d121e);
    card.setCornerRadius(d(22));
    card.setStroke(d(1), 0x404ebaff);
    prompt.setBackground(card);
    prompt.setPadding(d(15), d(8), d(15), d(9));
    status = label(this, "Starting…", 12, 0xffa1e6ff);
    status.setPadding(0, d(3), 0, 0);
    prompt.addView(status);
    board = label(this, "", 14, 0xffe6f6ff);
    board.setGravity(Gravity.START);
    board.setMaxWidth(d(260));
    board.setMaxLines(12);
    board.setPadding(0, d(14), 0, d(5));
    board.setVisibility(8);
    prompt.addView(board);
    prompt.setOnClickListener(v -> end());
    box.addView(prompt);
    prompt.setVisibility(View.GONE);
    pos =
        new WindowManager.LayoutParams(
            -2,
            -2,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT);
    pos.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
    pos.y = d(5);
    status.setMaxWidth(d(270));
    wm.addView(box, pos);
    phone.preload();
    box.setAlpha(0);
    box.animate().alpha(1).setDuration(180).start();
    compact();
  }

  void goHome() {
    boolean ok = false;
    try {
      ok = performGlobalAction(GLOBAL_ACTION_HOME);
    } catch (RuntimeException ignored) {
    }
    if (!ok) {
      try {
        startActivity(
            new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        ok = true;
      } catch (RuntimeException ignored) {
      }
    }
    status.setText(ok ? "Home requested" : "Check Sky in Accessibility");
  }

  void listening() {
    if (box != null && board.getVisibility() != View.VISIBLE && studio.job == null) {
      display.removeCallbacks(fold);
      prompt.setVisibility(View.GONE);
    }
  }

  void run(String s) {
    clear();
    if (agent.handle(s)) return;
    if (phone.stage.isEmpty() && Request.parse(s) == null) s = Plan.natural(s);
    Commands k = new Commands(s);
    if (phone.handle(s)) {
      if (phone.stage.isEmpty() && status.getText().toString().startsWith("Opened"))
        agent.remember(k.action, k.value);
      return;
    }
    if (studio.handle(s)) return;
    dispatch(k);
  }

  void dispatch(Commands k) {
    agent.remember(k.action, k.value);
    boolean ok;
    switch (k.action) {
      case "exit":
        end();
        return;
      case "lock":
        ok = Build.VERSION.SDK_INT >= 28 && performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
        break;
      case "home":
        goHome();
        return;
      case "notifications":
        ok = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
        break;
      case "quick":
        ok = performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS);
        break;
      case "shot":
        ok = Build.VERSION.SDK_INT >= 28 && performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT);
        break;
      case "back":
        ok = performGlobalAction(GLOBAL_ACTION_BACK);
        break;
      case "recent":
        ok = performGlobalAction(GLOBAL_ACTION_RECENTS);
        break;
      case "find":
      case "read":
      case "down":
      case "up":
        status.setText(screen(k));
        return;
      default:
        status.setText(Home.launch(this, k));
        return;
    }
    status.setText(ok ? "Done" : "Action unavailable");
  }

  String screen(Commands k) {
    AccessibilityNodeInfo n = null;
    for (AccessibilityWindowInfo w : getWindows())
      if (w.getType() == AccessibilityWindowInfo.TYPE_APPLICATION
          && (w.isActive() || w.isFocused())) {
        n = w.getRoot();
        if (n != null) break;
      }
    if (n == null) return "No accessible app window";
    ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
    q.add(n);
    StringBuilder lines = new StringBuilder();
    int count = 0;
    while (!q.isEmpty() && count++ < 450) {
      n = q.remove();
      if (n.isPassword()) continue;
      for (int i = 0; i < n.getChildCount() && q.size() < 450; i++) {
        AccessibilityNodeInfo child = n.getChild(i);
        if (child != null) q.add(child);
      }
      if (!n.isVisibleToUser()) continue;
      if (k.action.equals("down") || k.action.equals("up")) {
        if (n.isScrollable()
            && n.performAction(
                k.action.equals("down")
                    ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                    : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) return "Scrolled " + k.action;
        continue;
      }
      if (n.isEditable()) continue;
      CharSequence t = n.getText();
      if (t == null) t = n.getContentDescription();
      if (t == null || t.length() == 0) continue;
      if (k.action.equals("find")
          && t.toString().toLowerCase(Locale.ROOT).contains(k.value.toLowerCase(Locale.ROOT))) {
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        if (r.isEmpty()) continue;
        ring = new View(this);
        GradientDrawable g = bg(0x22499bff);
        g.setCornerRadius(d(10));
        g.setStroke(d(3), 0xff008aff);
        ring.setBackground(g);
        WindowManager.LayoutParams p =
            new WindowManager.LayoutParams(
                r.width() + d(8),
                r.height() + d(8),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.LEFT;
        p.x = r.left - d(4);
        p.y = r.top - d(4);
        wm.addView(ring, p);
        ring.setScaleX(1.15f);
        ring.setScaleY(1.15f);
        ring.animate().scaleX(1).scaleY(1).setDuration(220).start();
        View current = ring;
        ring.postDelayed(
            () -> {
              if (current == ring) clear();
            },
            3000);
        return "Highlighted";
      }
      if (k.action.equals("read")) {
        lines.append(t).append(". ");
        if (lines.length() > 1800) break;
      }
    }
    if (k.action.equals("read") && lines.length() > 0) {
      if (!ready || voice.setLanguage(Locale.forLanguageTag(lang(this))) < 0)
        return "Speech language unavailable";
      return voice.speak(lines.substring(0, Math.min(1900, lines.length())), 0, null, "screen") == 0
          ? "Reading • Stop to end"
          : "Unable to speak";
    }
    return "No matching accessible content";
  }
}
