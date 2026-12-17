package sky.mobile;

import java.util.*;
import java.util.regex.*;

final class Plan {
  static final String SIMPLE =
      "home|back|recent|up|down|notifications|quick|pause|resume|next|previous|mute|unmute|louder|quieter|time|date|battery|alarms|dialer";
  static final String ARG =
      "open|chrome|web|youtube|places|map|store|find|volume|timer|alarm|call|wa|sms";

  static final class Step {
    final String action, value, body;

    Step(String a, String v, String b) {
      action = a;
      value = v.trim();
      body = b.trim();
      if (!a.matches(SIMPLE + "|" + ARG)
          || value.length() > 180
          || body.length() > 300
          || value.matches("(?s).*[\\p{Cc}\\p{Cf}].*")
          || body.matches("(?s).*[\\p{Cc}\\p{Cf}].*")
          || (a.matches(SIMPLE) != value.isEmpty())
          || (!a.matches("wa|sms") && !body.isEmpty())) throw new IllegalArgumentException();
      if (a.matches("timer|alarm|volume")) {
        if (!value.matches("[0-9]{1,5}")) throw new IllegalArgumentException();
        int n = Integer.parseInt(value);
        if (a.equals("volume") ? n > 100 : a.equals("timer") ? n < 1 || n > 86400 : n >= 1440)
          throw new IllegalArgumentException();
      }
    }

    String describe() {
      if (action.equals("alarm"))
        return String.format(
            Locale.ROOT,
            "Alarm %02d:%02d",
            Integer.parseInt(value) / 60,
            Integer.parseInt(value) % 60);
      if (action.equals("timer")) return "Timer " + value + " seconds";
      if (action.equals("volume")) return "Volume " + value + "%";
      String what =
          action.equals("wa")
              ? "WhatsApp draft for"
              : action.equals("sms")
                  ? "SMS draft for"
                  : action.equals("map")
                      ? "Directions to"
                      : action.equals("youtube") ? "YouTube search" : action;
      return what + (value.isEmpty() ? "" : " · " + value);
    }
  }

  final List<Step> steps = new ArrayList<>();

  void add(Step step) {
    if (steps.size() >= 4
        || !steps.isEmpty()
            && steps
                .get(steps.size() - 1)
                .action
                .matches("call|wa|sms|alarm|timer|find|time|date|battery"))
      throw new IllegalArgumentException();
    steps.add(step);
  }

  static String natural(String raw) {
    String s = Commands.clean(raw);
    String lo = s.toLowerCase(Locale.ROOT);
    if (lo.matches(
        "(?:type|write|draft|message|send|text|whats ?app|search|google|dictate|call|sms) .*"))
      return raw;
    s =
        s.replaceFirst(
            "(?i)^(?:i would like (?:you )?to|i need (?:you )?to|i want to|would you mind|let"
                + " me|help me|just|kindly) +",
            "");
    s =
        s.replaceFirst(
            "(?i)^(?:pull up|fire up|open up|take me into|bring me to|get me into|take me to the"
                + " app|run the app) +",
            "open ");
    s =
        s.replaceFirst(
            "(?i)^(?:navigate to|give me directions to|how do i get to|show me the way to) +",
            "directions to ");
    s = s.replaceFirst("(?i)^(?:look up|look for|could you find me) +", "search for ");
    s =
        s.replaceFirst(
            "(?i)^(?:put me through to|connect me to|get me on the phone with) +", "call ");
    s = s.replaceFirst("(?i)^wake me (?:up )?(?:at|by) +", "set alarm for ");
    if (!lo.matches("turn (?:the )?volume (?:up|down)"))
      s =
          s.replaceFirst(
              "(?i)^(?:put|turn|bring|drop|raise|lower|reduce|increase|make) (?:my |the )?(?:music"
                  + " |media )?volume (?:down |up )?(?:to |at )?",
              "volume ");
    if (s.matches(
        "(?i)(?:it's |it is )?(?:too loud|a bit loud|too noisy)|turn it down|lower the sound"))
      return "volume down";
    if (s.matches("(?i)(?:it's |it is )?too quiet|turn it up|i can.t hear (?:it|anything)"))
      return "volume up";
    if (s.matches(
        "(?i)take me (?:back )?to (?:the )?(?:main|home) (?:page|screen)|go to my home page|home ki"
            + " po|home ki vellipo|హోమ్ కి పో"))
      return "go home";
    if (s.matches("(?i)how much (?:charge|battery) (?:do i have|is remaining)|how.s my battery"))
      return "battery level";
    Matcher t = Request.match("(?:start |set )?(?:a )?(.+?)[ -](minute|second)s? timer", s);
    if (t.matches()) s = "timer for " + t.group(1) + " " + t.group(2) + "s";
    if (s.matches("(?i)(?:set (?:an? )?)?(?:timer|volume|alarm) .*")) {
      String[] words = {
        "zero",
        "one",
        "two",
        "three",
        "four",
        "five",
        "six",
        "seven",
        "eight",
        "nine",
        "ten",
        "eleven",
        "twelve",
        "thirteen",
        "fourteen",
        "fifteen",
        "sixteen",
        "seventeen",
        "eighteen",
        "nineteen",
        "twenty",
        "thirty",
        "forty",
        "fifty",
        "sixty",
        "seventy",
        "eighty",
        "ninety"
      };
      for (int i = 0; i < words.length; i++)
        s = s.replaceAll("(?i)\\b" + words[i] + "\\b", "" + (i < 20 ? i : (i - 18) * 10));
      s = s.replaceAll("\\b([2-9])0[ -]([1-9])\\b", "$1$2");
    }
    return s;
  }

  static Step target(Step step, Plan plan) {
    if (!step.action.equals("web") || plan.steps.isEmpty()) return step;
    Step last = plan.steps.get(plan.steps.size() - 1);
    if (!last.action.equals("open")) return step;
    String engine = Everyday.appKey(last.value);
    if (engine.equals("maps")) engine = "places";
    if (engine.equals("playstore")) engine = "store";
    if (engine.matches("chrome|youtube|places|store")) {
      plan.steps.remove(plan.steps.size() - 1);
      return new Step(engine, step.value, "");
    }
    return step;
  }

  static Plan chain(String raw) {
    if (!raw.matches("(?is).*\\bthen\\b.*")) return null;
    if (Commands.clean(raw)
        .matches(
            "(?i)^(?:open|launch) (?:you ?tube|chrome|maps|google maps|google chrome|play store)"
                + " and then (?:play|search|google|find|look up) .*"))
      return null;
    Plan plan = new Plan();
    String rest = raw.trim();
    try {
      while (true) {
        if (Request.parse(rest) != null
            || Commands.clean(rest)
                .matches(
                    "(?i)^(?:draft|search|look up|find|google|play|youtube|map|directions|open"
                        + " (?:chrome|youtube) and (?:search|play)) .*")) {
          if (plan.steps.isEmpty()) return null;
          Step last = parse(rest);
          last = target(last, plan);
          plan.add(last);
          break;
        }
        String[] split = rest.split("(?i)[, ]+(?:and )?then +", 2);
        Step next = parse(split[0]);
        next = target(next, plan);
        plan.add(next);
        if (split.length == 1) break;
        rest = split[1];
      }
    } catch (IllegalArgumentException e) {
      return new Plan();
    }
    return plan.steps.size() > 1
            || plan.steps.size() == 1
                && plan.steps.get(0).action.matches("youtube|chrome|store|places")
        ? plan
        : null;
  }

  static Step parse(String text) {
    String s = natural(text);
    Request r = Request.parse(s);
    if (r != null) return new Step(r.kind, r.name, r.body);
    Commands k = new Commands(s);
    if (k.action.equals("chromeApp")) return new Step("open", "Chrome", "");
    return new Step(k.action, k.value, "");
  }

  String preview() {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < steps.size(); i++)
      b.append(i + 1).append("  ").append(steps.get(i).describe()).append("\n");
    return b.toString();
  }
}
