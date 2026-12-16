package sky.mobile;

import java.util.*;
import java.util.regex.*;

final class Story {
  String[] lines;
  boolean music = true, narrate = true;
  int theme = 0;

  String update(String input) {
    String s = Commands.clean(input), lo = s.toLowerCase(Locale.ROOT);
    Matcher make =
        Pattern.compile(
                "(?i)(?:make|create|build|design) (?:me )?(?:a |an )?(?:short |video"
                    + " )?(?:ad|add|advertisement|promo|commercial)(?: for| about)?(?: (.+))?")
            .matcher(s);
    if (make.matches()) {
      String name = make.group(1);
      if (name == null) return "Say Make an ad for, then the product name";
      if (name.length() > 60) return "Use a shorter product name";
      lines = new String[] {name, "A little more joy in every day", "Discover " + name + " today"};
      music = narrate = true;
      theme = 0;
      return "draft";
    }
    if (lines == null) return null;
    if (lo.matches("cancel (the )?(ad|project)|discard draft")) {
      lines = null;
      return "discard";
    }
    if (lo.matches("cancel (the )?export|cancel video|cancel")) return "cancel";
    if (lo.matches("(save|export|render|finish|create) (the |this |my )?(ad|video|it|reel)|export"))
      return "export";
    if (lo.matches("show (the |my )?(ad|storyboard|draft)|preview( video)?")) return "draft";
    Matcher edit =
        Pattern.compile(
                "(?i)(?:change|replace|set|rewrite) (?:the )?(?:scene|line|slide)"
                    + " (one|two|three|1|2|3|won|to|too) (?:to|with|as) (.+)")
            .matcher(s);
    if (edit.matches()) {
      String n = edit.group(1).toLowerCase(Locale.ROOT);
      if (edit.group(2).length() > 80) return "Use a shorter line";
      lines[n.matches("one|1|won") ? 0 : n.matches("three|3") ? 2 : 1] = edit.group(2);
    } else if (lo.matches("(make it|change (the )?color to|use) (blue|purple|orange|pink|green)")) {
      theme =
          lo.endsWith("blue")
              ? 1
              : lo.endsWith("purple") ? 2 : lo.endsWith("green") ? 3 : lo.endsWith("pink") ? 4 : 0;
    } else if (lo.matches(
        "(add|remove|no|mute|enable|disable) (the )?(background )?(music|voice ?over|narration)")) {
      boolean on = lo.startsWith("add") || lo.startsWith("enable");
      if (lo.endsWith("music")) music = on;
      else narrate = on;
    } else return null;
    return "draft";
  }
}
