package sky.mobile;

import android.os.SystemClock;

public class AgentTest {
  static int checks;

  static void check(boolean b, String label) {
    if (!b) throw new AssertionError(label);
    checks++;
  }

  static void reject(String action, String value, String body) {
    try {
      new Plan.Step(action, value, body);
      throw new AssertionError(action);
    } catch (IllegalArgumentException expected) {
      checks++;
    }
  }

  public static void main(String[] args) {
    Panel p = new Panel();
    p.phone = new Phone(p);
    Session.live = new Session();
    Agent a = new Agent(p);
    try {
      String[][] examples = {
        {"Turn it down", "quieter", ""},
        {"Turn the volume down", "quieter", ""},
        {"Could you pull up Instagram", "open", "Instagram"},
        {"Set a five minute timer", "timer", "300"},
        {"Wake me up at seven thirty AM", "alarm", "450"},
        {"Set volume to forty five percent", "volume", "45"},
        {"Help me navigate to Chennai", "map", "Chennai"},
        {"How much charge do I have", "battery", ""},
        {"Look up data science jobs", "web", "data science jobs"},
        {"Connect me to Amma", "call", "Amma"},
        {"Home ki po", "home", ""}
      };
      for (String[] row : examples) {
        Plan.Step step = Plan.parse(row[0]);
        check(step.action.equals(row[1]) && step.value.equals(row[2]), row[0]);
      }
      check(Plan.chain("WhatsApp Ravi saying wait then call me") == null, "message boundary");
      check(Plan.chain("Hey Sky search for now and then") == null, "query boundary");
      check(Plan.chain("open youtube and then play jazz") == null, "existing request");
      check(
          Plan.chain("open chrome then search for trains").steps.get(0).action.equals("chrome"),
          "browser");
      check(
          Plan.chain("Open YouTube, then search for Telugu songs")
              .steps
              .get(0)
              .action
              .equals("youtube"),
          "YouTube routing");
      check(
          Plan.chain("turn it down then open Google Maps then search for parks")
              .steps
              .get(1)
              .action
              .equals("places"),
          "map routing");
      check(Plan.chain("go home then send money").steps.isEmpty(), "partial plan");
      check(
          Plan.chain("go home then back then home then back then home").steps.isEmpty(),
          "too long");
      check(
          Plan.chain("turn it down then call Ravi").steps.get(1).action.equals("call"),
          "call last");
      check(Plan.chain("pause then open camera then go home").steps.size() == 3, "three actions");
      reject("confirm call", "", "");
      reject("send", "", "");
      reject("tap", "Send", "");
      reject("open", "abc\nfake", "");
      reject("volume", "105", "");
      reject("timer", "0", "");
      reject("alarm", "1440", "");
      reject("home", "somewhere", "");
      reject("open", "Chrome", "message");
      check(
          a.handle("Turn it down then open Instagram") && p.action.equals("quieter"), "first step");
      a.h.next.run();
      check(p.value.equals("Instagram"), "second step");
      a.handle("go home then open YouTube");
      Runnable stale = a.h.next;
      a.interruptSequence();
      stale.run();
      check(p.action.equals("home"), "interrupted sequence");
      a.handle("go back then open YouTube");
      stale = a.h.next;
      a.close();
      stale.run();
      check(p.action.equals("back"), "closed sequence");
      a.remember("chrome", "Bird songs");
      a.handle("Search the same on YouTube");
      check(p.action.equals("youtube") && p.value.equals("Bird songs"), "follow up");
      SystemClock.now += 121000;
      a.handle("same on Maps");
      check(p.status.text.contains("first"), "expired context");
      check(a.handle("Ask Sky explain gravity") && p.status.text.contains("key"), "no key");
      a.offer = Plan.chain("go home then open Camera");
      a.handle("cancel");
      check(!a.handle("run plan"), "cancel offer");
      a.offer = Plan.chain("go home then open Camera");
      a.handle("run plan");
      check(p.action.equals("home"), "approved plan");
      a.h.next.run();
      check(p.value.equals("Camera"), "approved next");
      check(!a.handle("run plan"), "no replay");
      p.phone.stage = "body";
      check(!a.handle("ask sky something"), "private dictation");
      System.out.println(checks + " planning checks passed");
    } finally {
      p.phone.worker.shutdownNow();
    }
  }
}
