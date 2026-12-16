package sky.mobile;

import java.util.Locale;

class Commands {
  String action = "help", value = "";

  static String clean(String text) {
    return text.trim()
        .replaceAll("[.?!।,，]+$", "")
        .replaceAll("[,，]+", " ")
        .replaceAll("\\s+", " ")
        .trim()
        .replaceFirst("(?i)^(?:(?:hey sky|sky|please|okay sky|ok sky) )+", "")
        .replaceFirst("(?i) please$", "");
  }

  static boolean explicitStop(String raw) {
    String s = clean(raw).toLowerCase(Locale.ROOT);
    return s.matches(
        "stopp?(?: (?:listen|listening|hearing|the microphone|the mic|the session|sky|listening to"
            + " me))(?: now| okay| ok)?|end session|turn off sky|stop now|don't listen|stop"
            + " listening sky|stop listing|stop lesson|stop listening okay|స్టాప్ లిజనింగ్|స్టాప్"
            + " లిసన్|ஸ்டாப் லிசனிங்|स्टॉप लिसनिंग|స్టాప్ లిసనింగ్|వినడం ఆపు|వినటం ఆపు|ఆపేయ్|వినడం"
            + " ఆపేయ్|స్టాప్|aapu|aapey|vinadam aapu|கேட்பதை"
            + " நிறுத்து|நிறுத்துங்கள்|ஸ்டாப்|niruthu|सुनना बंद करो|बंद करो|स्टॉप|sunna band"
            + " karo|बस करो|നിർത്തൂ|നിർത്തുക|ನಿಲ್ಲಿಸು|ಆಲಿಸುವುದನ್ನು ನಿಲ್ಲಿಸು|थांब|শোনা বন্ধ"
            + " করো|থামো");
  }

  Commands(String raw) {
    String s = clean(raw);
    String lo = s.toLowerCase(Locale.ROOT);
    if (explicitStop(raw)) {
      action = "exit";
      return;
    }
    String[] endings = {
      " open chey",
      " open cheyyi",
      " open karo",
      " open pannu",
      " ఓపెన్ చెయ్",
      " ఓపెన్ చేయి",
      " ఓపెన్ చేయండి",
      " తెరువు",
      " திற",
      " ஓபன் பண்ணு",
      " खोलो",
      " खोलें",
      " खोल",
      " തുറക്കൂ",
      " ತೆರೆಯಿರಿ",
      " খোলো"
    };
    for (String suffix : endings)
      if (lo.endsWith(suffix) && !lo.startsWith("search ") && !lo.startsWith("draft ")) {
        action = "open";
        value = s.substring(0, s.length() - suffix.length()).trim();
        return;
      }
    java.util.regex.Matcher timer =
        java.util.regex.Pattern.compile(
                "(?:set (?:a )?)?timer (?:for )?([0-9]{1,4}) (minutes?|seconds?)")
            .matcher(lo);
    if (timer.matches()) {
      int secs = Integer.parseInt(timer.group(1)) * (timer.group(2).startsWith("m") ? 60 : 1);
      if (secs > 0 && secs <= 86400) {
        action = "timer";
        value = "" + secs;
      }
      return;
    }
    String[][] keys = {
      {"pause", "pause", "pause music", "pause video", "pause playback"},
      {"resume", "resume", "resume music", "play music", "resume video"},
      {"next", "next song", "next track", "skip song"},
      {"previous", "previous song", "previous track"},
      {
        "time",
        "సమయం ఎంత",
        "நேரம் என்ன",
        "समय क्या है",
        "time",
        "what time is it",
        "what's the time"
      },
      {"exit", "stop", "exit", "stop sky", "ఆపు", "நிறுத்து", "रुको"},
      {
        "back",
        "go to previous screen",
        "వెనక్కి వెళ్ళు",
        "पीछे जाओ",
        "பின்னே",
        "ಹಿಂದೆ",
        "പിന്നോട്ട്",
        "मागे",
        "পিছনে",
        "back",
        "go back",
        "వెనక్కి",
        "பின்னால்",
        "वापस"
      },
      {
        "home",
        "go to home",
        "go to home screen",
        "హోమ్ కి వెళ్ళు",
        "होम स्क्रीन",
        "வீட்டிற்கு செல்",
        "ಹೋಮ್",
        "ഹോം",
        "হোম",
        "home",
        "go home",
        "హోమ్",
        "முகப்பு",
        "होम"
      },
      {
        "down",
        "కిందికి",
        "క్రిందికి",
        "கீழே போ",
        "नीचे जाओ",
        "ಕೆಳಗೆ",
        "താഴെ",
        "खाली",
        "নিচে",
        "scroll down",
        "down",
        "కిందకి",
        "கீழே",
        "नीचे"
      },
      {
        "up",
        "scroll up please",
        "పైకి వెళ్ళు",
        "மேலே போ",
        "ऊपर जाओ",
        "ಮೇಲೆ",
        "മുകളിൽ",
        "वर",
        "উপরে",
        "scroll up",
        "up",
        "పైకి",
        "மேலே",
        "ऊपर"
      },
      {
        "read",
        "read",
        "read screen",
        "read this",
        "read the screen",
        "read this screen",
        "read this aloud",
        "చదువు",
        "படி",
        "पढ़ो"
      },
      {"recent", "recent apps", "recents"}
    };
    for (String[] row : keys)
      for (int i = 1; i < row.length; i++)
        if (lo.equals(row[i])) {
          action = row[0];
          return;
        }
    String[][] verbs = {
      {
        "youtube",
        "open youtube and search for ",
        "search youtube for ",
        "youtube search ",
        "play on youtube ",
        "open youtube and play ",
        "youtube "
      },
      {"map", "directions to ", "map "},
      {"find", "where is ", "show me ", "highlight ", "find "},
      {"web", "వెతుకు ", "தேடு ", "खोजो ", "search for ", "search ", "google "},
      {"draft", "draft ", "message "},
      {"dial", "call ", "dial "},
      {"open", "open the ", "ఓపెన్ చెయ్ ", "తెరువు ", "open ", "launch ", "ఓపెన్ ", "खोलो ", "திற "}
    };
    for (String[] row : verbs)
      for (int i = 1; i < row.length; i++)
        if (lo.startsWith(row[i])) {
          action = row[0];
          value = s.substring(row[i].length()).trim();
          if (value.isEmpty()) action = "help";
          return;
        }
  }
}
