package sky.mobile;

import java.util.Locale;
import java.util.regex.Matcher;

final class Everyday {
  static final String CHROME = "(?:google )?chrome(?: browser)?";
  static final String OPEN = "(?:(?:open|launch|start|go to) (?:the )?)?";

  static boolean parse(Commands k, String s) {
    String lo = s.toLowerCase(Locale.ROOT);
    String[][] engines = {
      {"chrome", CHROME},
      {"places", "(?:google )?maps"},
      {"store", "(?:google )?play store"},
      {"youtube", "you ?tube"}
    };
    for (String[] engine : engines) {
      String prefix =
          OPEN + engine[1] + " (?:and (?:then )?)?(?:search(?: for)?|look up|find|google)";
      Matcher m = Request.match(prefix + " (.+)", s);
      if (!m.matches())
        m =
            Request.match(
                "(?:search(?: for)?|look up|find) (.+?) (?:on|in|using|with) " + engine[1], s);
      if (!m.matches())
        m = Request.match("search (?:in |on |using )?" + engine[1] + " (?:for )?(.+)", s);
      if (m.matches()) {
        k.action = engine[0];
        k.value = m.group(1);
        return true;
      }
      if (engine[0].equals("chrome") && lo.matches(prefix + "|search (?:on |in )?" + CHROME)) {
        k.action = "askChrome";
        return true;
      }
    }
    Matcher m =
        Request.match(
            "(?:set |create )?(?:an? )?alarm (?:for |at )?([0-9]{1,2})(?:[: ]([0-9]{2}))?"
                + " *(a\\.?m|p\\.?m)?",
            s);
    if (m.matches()) {
      int h = Integer.parseInt(m.group(1)),
          mins = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
      String period = m.group(3);
      if (mins > 59 || h > 23 || period != null && (h < 1 || h > 12)) return true;
      if (period != null) h = h % 12 + (period.toLowerCase(Locale.ROOT).startsWith("p") ? 12 : 0);
      k.action = "alarm";
      k.value = "" + (h * 60 + mins);
      return true;
    }
    m =
        Request.match(
            "(?:set |change )?(?:the )?(?:media |music )?volume (?:to |at )?([0-9]{1,3})"
                + " *(?:%|percent)?",
            s);
    if (m.matches()) {
      int pct = Integer.parseInt(m.group(1));
      if (pct <= 100) {
        k.action = "volume";
        k.value = "" + pct;
      }
      return true;
    }
    String[][] simple = {
      {
        "battery",
        "(?:what(?:'s| is) (?:my |the )?|check (?:my )?|show )?battery(?: level| percentage|"
            + " status)?|how much battery (?:is )?left"
      },
      {"date", "what(?:'s| is) (?:the )?date(?: today)?|today's date|what day is it|date today"},
      {"alarms", "(?:show|open) (?:my )?alarms"},
      {"mute", "mute (?:media|music|video)"},
      {"unmute", "unmute (?:media|music|video)"},
      {"videoCamera", "(?:open|start) (?:the )?video camera|record (?:a )?video"},
      {"dialer", "open (?:the )?(?:dialer|dial pad|keypad)|dialer"},
      {"lock", "lock (?:my |the )?(?:phone|screen|device)|turn off (?:the )?screen"},
      {"listApps", "(?:show|list) (?:all )?(?:my |installed )?apps|what apps can i open"},
      {"callWho", "call|make a call|place a call|call someone"},
      {"callLog", "(?:show |open )?(?:my )?(?:call history|recent calls|call log)"},
      {"chromeApp", OPEN + CHROME},
      {
        "open",
        "wi-? ?fi settings|bluetooth settings|battery settings|location settings|accessibility"
            + " settings|mobile data settings|app settings|hotspot settings|display settings|sound"
            + " settings|storage settings"
      }
    };
    for (String[] row : simple)
      if (lo.matches(row[1])) {
        k.action = row[0];
        if (k.action.equals("open")) k.value = s;
        return true;
      }
    return false;
  }

  static String appKey(String label) {
    String key = Request.key(label).replace("’", "").replace("'", "");
    switch (key) {
      case "yt":
      case "యూట్యూబ్":
      case "யூடியூப்":
      case "यूट्यूब":
        return "youtube";
      case "వాట్సాప్":
      case "வாட்ஸ்அப்":
      case "व्हाट्सएप":
        return "whatsapp";
      case "insta":
        return "instagram";
      case "googlechrome":
      case "క్రోమ్":
      case "क्रोम":
      case "குரோம்":
        return "chrome";
      case "googlemaps":
        return "maps";
      case "googleplaystore":
        return "playstore";
      default:
        return key;
    }
  }
}
