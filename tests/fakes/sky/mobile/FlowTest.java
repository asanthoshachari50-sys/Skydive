package sky.mobile;

import android.app.KeyguardManager;
import android.content.*;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.*;

// Run production Phone.handle with controlled Android services and no real side effects.
class Panel extends Context {
  Phone phone;
  boolean ready = false;
  android.speech.tts.TextToSpeech voice;
  Studio studio = new Studio();

  void dispatch(Commands c) {
    action = c.action;
    value = c.value;
    status.setText("Done");
  }

  static class Label {
    String text = "";

    String getText() {
      return text;
    }

    void setVisibility(int v) {}

    void setText(CharSequence t) {
      text = t.toString();
    }
  }

  Label status = new Label(), board = new Label();
  boolean granted = false;
  Intent sent;
  String action = "", value = "";
  Object box = new Object();

  void reveal() {}

  void result() {}

  void startActivity(Intent i) {
    sent = i;
  }

  int checkSelfPermission(String s) {
    return granted ? 0 : -1;
  }

  AccessibilityWindowInfo window = new AccessibilityWindowInfo();

  List<AccessibilityWindowInfo> getWindows() {
    return Collections.singletonList(window);
  }

  <T> T getSystemService(Class<T> c) {
    return c == KeyguardManager.class ? c.cast(new KeyguardManager()) : null;
  }

  ContentResolver getContentResolver() {
    throw new AssertionError("Unexpected contact query");
  }
}

class Home {
  static String launch(Panel p, Commands c) {
    p.action = c.action;
    p.value = c.value;
    return "Opened";
  }
}

class Studio {
  Object job;
}

class UI {
  static String lang(Panel p) {
    return "en-IN";
  }
}

class Brain {
  static boolean enabled(Panel p) {
    return false;
  }

  static class Response {
    Plan plan;
    String answer;
  }

  String error;

  Response ask(Panel p, String q) {
    throw new AssertionError("Network disabled in tests");
  }

  void cancel() {}
}

class Session {
  void retry(int delay) {}

  static Session live;

  void finish() {}
}

class AppList {
  List<String> labels =
      Arrays.asList("Instagram", "YouTube Music", "Notes", "Messages", "Chrome", "Camera");
  List<ComponentName> ids = Collections.emptyList();

  AppList(Panel p) {}

  List<Integer> matches(String name) {
    List<Integer> result = new ArrayList<>();
    for (int i = 0; i < labels.size(); i++)
      if (Everyday.appKey(name).equals(Everyday.appKey(labels.get(i)))) result.add(i);
    return result;
  }

  String launch(Panel p, int i) {
    p.action = "app";
    p.value = labels.get(i);
    return "App opened";
  }
}

public class FlowTest {
  static Panel p = new Panel();
  static Phone phone = new Phone(p);
  static int count;

  static void check(boolean ok, String label) {
    count++;
    if (!ok) throw new AssertionError(label + " stage=" + phone.stage);
  }

  static void say(String s) {
    p.sent = null;
    p.action = p.value = "";
    phone.handle(s);
  }

  public static void main(String[] args) {
    try {
      say("Instagram");
      check(p.value.equals("Instagram"), "bare app");
      say("YouTube Music");
      check(p.action.equals("app"), "app over search");
      say("list my apps");
      say("next page");
      say("option one");
      check(p.value.equals("Camera"), "paged choice");
      say("Open Chrome");
      say("Search for red trains");
      check(p.action.equals("chrome") && p.value.equals("red trains"), "Chrome follow-up");
      say("Open Chrome");
      SystemClock.now += 31000;
      check(!phone.handle("Search for red trains"), "expired Chrome context");
      say("Open Chrome and search");
      say("Gudur weather");
      check(p.value.equals("Gudur weather"), "search prompt");
      say("Call");
      say("+91 98765 43210");
      check(phone.stage.equals("call") && p.sent == null, "call prompt");
      say("cancel");
      say("confirm call");
      check(p.sent == null, "cancelled call");
      say("Call +919876543210");
      SystemClock.now += 31000;
      say("confirm call");
      check(p.sent == null, "expired call");
      say("Call +919876543210");
      say("confirm call");
      check(p.sent != null && p.sent.action.equals("dial"), "dialer fallback");
      p.granted = true;
      say("Call +919876543210");
      say("confirm call");
      check(
          p.sent != null
              && p.sent.action.equals("call")
              && p.sent.uri.number.equals("+919876543210"),
          "confirmed call");
      say("confirm call");
      check(p.sent == null, "confirmation replay");
      say("Call +919876543210");
      KeyguardManager.locked = true;
      say("confirm call");
      KeyguardManager.locked = false;
      check(p.sent == null && phone.stage.isEmpty(), "locked call");
      p.granted = false;
      say("Call Amma");
      check(p.sent == null && p.status.text.contains("Contacts"), "no contacts permission");
      say("WhatsApp +919876543210 saying Hi there");
      check(
          p.sent != null && "Hi there".equals(p.sent.uri.text) && "com.whatsapp".equals(p.sent.pkg),
          "single turn WhatsApp");
      say("Text +919876543210");
      say("cancel");
      check(p.sent == null, "cancelled SMS");
      say("WhatsApp +919876543210");
      say("Call me when you arrive");
      check(
          p.sent != null && "Call me when you arrive".equals(p.sent.uri.text),
          "dictation interpreted as call");
      say("Text +919876543210");
      say("Open the door");
      check(p.sent != null && "Open the door".equals(p.sent.body), "SMS interpreted as command");
      say("Open Chrome and search");
      say("What time is it");
      check(p.value.equals("What time is it"), "query interpreted as clock");
      say("WhatsApp +919876543210");
      say("Send it");
      check(p.sent != null && "Send it".equals(p.sent.uri.text), "dictation interpreted as send");
      say("WhatsApp +919876543210");
      phone.endSession();
      say("confirm send");
      check(p.sent == null, "session cleanup");
      AccessibilityNodeInfo root = new AccessibilityNodeInfo("", false);
      AccessibilityNodeInfo send = new AccessibilityNodeInfo("Send", true);
      AccessibilityNodeInfo search = new AccessibilityNodeInfo("Search", true);
      AccessibilityNodeInfo editor = new AccessibilityNodeInfo("hello", false);
      editor.editable = true;
      p.window.root = root;
      Collections.addAll(root.children, send, search, editor);
      say("Send it");
      check(send.clicks == 0 && phone.stage.equals("send"), "wait for send confirmation");
      editor.text = "changed";
      say("Confirm send");
      check(send.clicks == 0, "reject changed draft");
      say("Send it");
      say("Cancel");
      say("Confirm send");
      check(send.clicks == 0, "cancel send");
      say("Send it");
      say("Confirm send");
      say("Confirm send");
      check(send.clicks == 1, "send once");
      say("Tap Search");
      say("Confirm tap");
      check(search.clicks == 1, "tap");
      say("Tap Search");
      root.children.remove(search);
      say("Confirm tap");
      check(search.clicks == 1, "reject stale button");
      root.children.add(search);
      say("Show buttons");
      say("Option two");
      say("Confirm tap");
      check(search.clicks == 2, "numbered tap");
      editor.password = true;
      say("Type secret");
      check(editor.text.equals("changed"), "password skipped");
      editor.password = false;
      say("Type now");
      check(editor.text.equals("changed now"), "append text");
      root.children.add(new AccessibilityNodeInfo("Search", true));
      say("Tap Search");
      check(phone.stage.isEmpty(), "reject ambiguous label");
      say("Go home");
      check(!phone.handle("Come back to the home screen"), "pass navigation through to panel");
      System.out.println(count + " simulated phone checks passed");
    } finally {
      phone.worker.shutdownNow();
    }
  }
}
