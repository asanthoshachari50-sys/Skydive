package sky.mobile;

import android.app.KeyguardManager;
import android.os.*;
import android.view.View;
import java.util.*;
import java.util.regex.Matcher;

final class Agent {
  final Panel p;
  final Handler h = new Handler(Looper.getMainLooper());
  int epoch;
  Brain pending;
  Plan offer;
  boolean displaying, running;
  String lastQuery = "";
  long lastAt;

  Agent(Panel panel) {
    p = panel;
  }

  boolean valid(int id) {
    return id == epoch
        && Session.live != null
        && p.box != null
        && !p.getSystemService(KeyguardManager.class).isKeyguardLocked();
  }

  void cancel() {
    epoch++;
    h.removeCallbacksAndMessages(null);
    if (pending != null) pending.cancel();
    pending = null;
    offer = null;
    running = false;
    if (displaying && p.board != null) p.board.setVisibility(View.GONE);
    displaying = false;
  }

  void interruptSequence() {
    if (running) cancel();
  }

  void close() {
    cancel();
    lastQuery = "";
    lastAt = 0;
  }

  void remember(String action, String value) {
    if (action.matches("chrome|youtube|web|store|places|map") && !value.isEmpty()) {
      lastQuery = value;
      lastAt = SystemClock.elapsedRealtime();
    }
  }

  void show(String title, String text) {
    displaying = true;
    p.reveal();
    p.board.setText(text);
    p.board.setVisibility(View.VISIBLE);
    p.status.setText(title);
  }

  void notice(String message) {
    cancel();
    p.status.setText(message);
    p.result();
  }

  void ask(String question) {
    if (!Brain.enabled(p)) {
      notice("Add your Gemini key under AI in Sky");
      return;
    }
    if (question.length() > 900) {
      notice("Try a shorter question");
      return;
    }
    int id = epoch;
    Brain job = new Brain();
    pending = job;
    show("Say Cancel to stop", "Thinking…");
    h.postDelayed(
        () -> {
          if (valid(id) && pending == job) notice("AI timed out. Try again.");
        },
        25000);
    new Thread(
            () -> {
              try {
                Brain.Response response = job.ask(p, question);
                h.post(
                    () -> {
                      if (!valid(id) || pending != job) return;
                      pending = null;
                      try {
                        if (!response.answer.isEmpty()) {
                          show("Sky", response.answer);
                          if (p.ready
                              && p.voice != null
                              && p.voice.setLanguage(Locale.forLanguageTag(UI.lang(p))) >= 0) {
                            Session.live.retry(800);
                            p.voice.speak(response.answer, 0, null, "skyAnswer");
                          }
                          h.postDelayed(
                              () -> {
                                if (valid(id)) cancel();
                              },
                              20000);
                        } else {
                          offer = response.plan;
                          show("Review actions", "Say Run plan or Cancel\n" + offer.preview());
                          h.postDelayed(
                              () -> {
                                if (valid(id) && offer != null) notice("Plan expired");
                              },
                              30000);
                        }
                      } catch (RuntimeException e) {
                        notice("Unable to present the AI reply");
                      }
                    });
              } catch (Exception e) {
                h.post(
                    () -> {
                      if (valid(id) && pending == job) notice(job.error);
                    });
              }
            },
            "SkyPlanner")
        .start();
  }

  boolean handle(String raw) {
    String s = Commands.clean(raw), lo = s.toLowerCase(Locale.ROOT);
    boolean active = pending != null || offer != null || running || displaying;
    Plan chosen = offer;
    cancel();
    if (active && lo.matches("cancel|cancel plan|never mind|no|forget it")) {
      notice("Cancelled");
      return true;
    }
    if (chosen != null && lo.matches("run plan|run the plan|run it|confirm plan")) {
      execute(chosen, 0, epoch);
      return true;
    }
    if (!p.phone.stage.isEmpty() || p.studio.job != null) return false;
    Matcher explicit = Request.match("(?:ask sky|స్కైని అడుగు|स्काई से पूछो|ஸ்கை கேள்) +(.+)", s);
    if (explicit.matches()) {
      ask(explicit.group(1));
      return true;
    }
    Matcher again =
        Request.match(
            "(?:search |find |show )?(?:the )?(?:same|same thing|that|it)(?: again)?"
                + " (?:in|on|using) (youtube|chrome|maps|play store)",
            s);
    if (again.matches()) {
      if (lastQuery.isEmpty() || SystemClock.elapsedRealtime() - lastAt > 120000) {
        notice("Say a search first");
        return true;
      }
      Commands k = new Commands("search " + again.group(1) + " for example");
      k.value = lastQuery;
      p.dispatch(k);
      return true;
    }
    Plan chain = Plan.chain(raw);
    if (chain == null) return false;
    if (chain.steps.isEmpty()) {
      notice("Try shorter steps or say Ask Sky");
      return true;
    }
    execute(chain, 0, epoch);
    return true;
  }

  void execute(Plan plan, int n, int id) {
    if (!valid(id)) return;
    running = true;
    Plan.Step step = plan.steps.get(n);
    try {
      if (step.action.matches("call|sms|wa")) {
        running = false;
        p.phone.perform(new Request(step.action, step.value, step.body));
        return;
      }
      Commands k = new Commands("");
      k.action = step.action;
      k.value = step.value;
      p.dispatch(k);
      String result = p.status.getText().toString();
      if (n + 1 == plan.steps.size() || !p.phone.stage.isEmpty()) {
        running = false;
        p.result();
        return;
      }
      if (!result.matches(
          "Done|App opened|Opened .*|Home requested|Media volume|Media request sent|Scrolled .*")) {
        running = false;
        p.result();
        return;
      }
      p.status.setText("Step " + (n + 1) + " of " + plan.steps.size());
      h.postDelayed(() -> execute(plan, n + 1, id), 900);
    } catch (RuntimeException e) {
      notice("Step " + (n + 1) + " unavailable");
    }
  }
}
