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
        .replaceFirst(
            "(?i)^(?:(?:hey sky|hey|sky|please|okay sky|ok sky|can you|could you|would you|i want"
                + " you to|will you) )+",
            "")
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

  boolean endsSession(boolean finalResult, String raw) {
    return action.equals("exit") && (finalResult || explicitStop(raw));
  }

  Commands(String raw) {
    String s = clean(raw);
    String lo = s.toLowerCase(Locale.ROOT);
    if (explicitStop(raw)) {
      action = "exit";
      return;
    }
    if (Everyday.parse(this, s)) return;
    String nav =
        lo.replaceFirst(" (?:now|again|for me|please|okay)$", "")
            .replace("comeback", "come back")
            .replace("homescreen", "home screen");
    if (nav.matches(
        "(?:(?:go|come|take|bring|return|switch|head|move|navigate|get|back|open|show|display|reach|jump)(?:"
            + " me)?(?: back)?(?: me)?(?: to| into)? )?(?:(?:the|my|phone|my phone|mobile|your)"
            + " )?(?:home(?: page| screen| menu)?|main screen|launcher|desktop|start"
            + " screen)|home(?: screen)? (?:ki|ku|pe|par) (?:vellu|vellu"
            + " ra|po|jao|chalo|vellandi)|హోమ్(?: స్క్రీన్)? ?(?:కి|కు) (?:వెళ్ళు|వెళ్లు|పో)|హోమ్"
            + " స్క్రీన్|హోం స్క్రీన్|होम स्क्रीन पर जाओ|ஹோம் ஸ்கிரீன்|முகப்பு திரை")) {
      action = "home";
      return;
    }
    if (nav.matches(
        "come back|go backwards|take me back|previous screen|go back one screen|go back to (?:the"
            + " )?previous (?:page|screen)|back (?:po|vellu|jao)|close (?:this |the |current"
            + " )?app")) {
      action = "back";
      return;
    }
    if (nav.matches(
        "show (?:the )?recent apps|open recent apps|switch apps|show open apps|app switcher")) {
      action = "recent";
      return;
    }
    if (nav.matches(
        "show notifications|open notifications|pull down notifications|notification shade")) {
      action = "notifications";
      return;
    }
    if (nav.matches("quick settings|open quick settings|show quick settings|open control center")) {
      action = "quick";
      return;
    }
    if (nav.matches("take (?:a )?screen ?shot|screen ?shot")) {
      action = "shot";
      return;
    }
    if (nav.matches("volume up|increase (?:the )?volume|turn (?:the )?volume up|louder")) {
      action = "louder";
      return;
    }
    if (nav.matches(
        "volume down|decrease (?:the )?volume|reduce (?:the )?volume|turn (?:the )?volume"
            + " down|quieter")) {
      action = "quieter";
      return;
    }
    if (nav.matches("swipe up|move down|scroll (?:the )?(?:page|screen) down")) {
      action = "down";
      return;
    }
    if (nav.matches("swipe down|move up|scroll (?:the )?(?:page|screen) up")) {
      action = "up";
      return;
    }
    if (nav.matches(
        "stop the session|stop listening to me now|shut down sky|stop sky listening|quit sky")) {
      action = "exit";
      return;
    }
    java.util.regex.Matcher video =
        Request.match("(?:open you ?tube and (?:then )?play (.+)|play (.+) on you ?tube)", s);
    if (video.matches()) {
      action = "youtube";
      value = video.group(1) != null ? video.group(1) : video.group(2);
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
      {
        "pause",
        "stop music",
        "stop playback",
        "stop the music",
        "stop video",
        "pause the video",
        "pause",
        "pause music",
        "pause video",
        "pause playback"
      },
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
        "open youtube and play ",
        "play on you tube ",
        "open youtube and search for ",
        "search youtube for ",
        "youtube search ",
        "play on youtube ",
        "youtube "
      },
      {"map", "directions to ", "map "},
      {"find", "where is ", "show me ", "highlight ", "find "},
      {"web", "వెతుకు ", "தேடு ", "खोजो ", "search for ", "search ", "google "},
      {"draft", "draft ", "message "},
      {"dial", "call ", "dial "},
      {
        "open",
        "open the ",
        "start the ",
        "start ",
        "switch to ",
        "go to ",
        "bring up ",
        "ఓపెన్ చెయ్ ",
        "తెరువు ",
        "open ",
        "launch ",
        "ఓపెన్ ",
        "खोलो ",
        "திற "
      }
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
