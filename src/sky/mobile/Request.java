package sky.mobile;

import java.util.*;
import java.util.regex.*;

final class Request {
  final String kind, name, body;

  Request(String k, String n, String b) {
    kind = k;
    name = n.trim();
    body = b.trim();
  }

  static Matcher match(String pattern, String s) {
    return Pattern.compile("(?i)" + pattern).matcher(s);
  }

  static Request parse(String raw) {
    String s =
        raw.trim()
            .replaceFirst(
                "(?i)^(?:(?:hey sky|hey|sky|please|can you|could you|would you|will you|i want you"
                    + " to|ok sky|okay sky)[, ]+)+",
                "");
    if (Commands.clean(raw)
        .matches("(?i)(?:open |launch |start )?(?:the )?whats? ?app(?: app| messenger| business)?"))
      return null;
    if (s.matches(
        "(?i)(?:open |launch )?(?:the )?whats? ?app (?:app|application|messenger|business)"))
      return null;
    Matcher m = match("(type|dictate|append|write) (.+)", s);
    if (m.matches()) return new Request("type", "", m.group(2));
    m = match("(?:tap|click|press) (.+)", s);
    if (m.matches()) return new Request("tap", Commands.clean(m.group(1)), "");
    m =
        match(
            "(?:call up|call|dial|phone|ring|give me a call to|make a call to|place a call to|give"
                + " a call to|make a phone call to|కాల్ చేయి|கால் பண்ணு|कॉल करो) (.+)",
            s);
    if (m.matches())
      return new Request("call", Commands.clean(m.group(1)).replaceFirst("(?i)^to +", ""), "");
    m =
        match(
            "(.+?) (?:ki |ku |ko |కి |కు |को )?(?:call chey(?:yi)?|call karo|call pannu|కాల్"
                + " చెయ్|కాల్ చేయి|கால் பண்ணு|कॉल करो)[.?!]?",
            s);
    if (m.matches()) return new Request("call", m.group(1).replaceFirst("(కి|కు)$", ""), "");
    m =
        match(
            "(.+?) (?:ki |ku |కి |కు |को )?(?:whats? ?app|వాట్సాప్|व्हाट्सएप)"
                + " (?:chey|cheyyi|చేయి|చెయ్|karo|करो)(?: (.+))?",
            s);
    if (m.matches())
      return new Request(
          "wa", m.group(1).replaceFirst("(కి|కు)$", ""), m.group(2) == null ? "" : m.group(2));
    String wa = "(?:whats? ?app|వాట్సాప్|வாட்ஸ்அப்|व्हाट्सएप)";
    m =
        match(
            "(?:open )?"
                + wa
                + " (?:and )?(?:send|write|type) (?!a message |message |a text |text )(.+?) to"
                + " (.+)",
            s);
    if (m.matches()) return new Request("wa", Commands.clean(m.group(2)), m.group(1));
    m = match("send (?!a message |message |a text |text )(.+?) to (.+?) (?:on|via) " + wa, s);
    if (m.matches()) return new Request("wa", Commands.clean(m.group(2)), m.group(1));
    m =
        match(
            "(?:open |launch )?"
                + wa
                + "(?:[, ]+(?:and (?:then )?)?(?:send |type |write |draft )?(?:a"
                + " )?(?:message|text|msg|chat)?(?: to| with| for)? +| +)(.+)",
            s);
    if (m.matches()) return split("wa", m.group(1));
    m =
        match(
            "(?:(?:send|type|write|draft) (?:a )?)?"
                + wa
                + " (?:message|text|msg)(?: to| for)? (.+)",
            s);
    if (m.matches()) return split("wa", m.group(1));
    m =
        match(
            "(?:(?:send|type|write|draft) (?:a )?)?(?:text|message|sms)(?: to)? (.+?)"
                + " (?:on|using|via) "
                + wa
                + "(?: (.+))?",
            s);
    if (m.matches()) return split("wa", m.group(1) + (m.group(2) == null ? "" : " " + m.group(2)));
    m = match("send (?:an? )?(?:sms|text|message) (?!to )(.+?) to (.+)", s);
    if (m.matches() && !m.group(1).toLowerCase(Locale.ROOT).contains(" saying "))
      return new Request("sms", Commands.clean(m.group(2)), m.group(1));
    m = match("(?:(?:send|type|write|draft) (?:an? )?)?(?:text|message|sms)(?: to)? (.+)", s);
    if (m.matches()) return split("sms", m.group(1));
    return null;
  }

  static Request split(String kind, String text) {
    Matcher m =
        match(
            "(.+?)(?:[,：:] *| +(?:saying|that says|and (?:say|type|write)|with (?:the"
                + " )?message|అని|என்று) +| +(?=(?:hi|hello|hey|good morning|good night)\\b))(.+)",
            text);
    return m.matches()
        ? new Request(kind, m.group(1), m.group(2))
        : new Request(kind, Commands.clean(text), "");
  }

  static String digits(String s) {
    String n = s.replaceAll("[ ()-]", "");
    return n.matches("\\+?[0-9]{5,15}") ? n : "";
  }

  static String international(String number, boolean india) {
    if (number.startsWith("+")) return number.substring(1);
    if (number.startsWith("00")) return number.substring(2);
    if (india && number.matches("0?[6-9][0-9]{9}"))
      return "91" + number.substring(number.length() - 10);
    if (india && number.matches("91[6-9][0-9]{9}")) return number;
    return "";
  }

  static String key(String s) {
    return s.toLowerCase(Locale.ROOT).replaceAll("[\\s.\\-]+", "");
  }

  static int choice(String s) {
    String[] nums = {"one", "two", "three", "four", "five"};
    s = Commands.clean(s).toLowerCase(Locale.ROOT).replaceFirst("^(?:option|number|choose) ", "");
    for (int i = 0; i < nums.length; i++) if (s.equals(nums[i]) || s.equals("" + (i + 1))) return i;
    return -1;
  }
}
