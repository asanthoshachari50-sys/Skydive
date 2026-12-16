package sky.mobile;

public class Test {
  public static void main(String[] args) {
    Story a = new Story();
    if (a.update("export video") != null
        || !"draft".equals(a.update("Hey Sky, make an ad for Sunrise Coffee"))
        || !a.lines[0].equals("Sunrise Coffee")) throw new AssertionError();
    a.update("change scene two to Fresh every morning");
    a.update("make it blue");
    a.update("remove music");
    a.update("remove voice over");
    if (!a.lines[1].equals("Fresh every morning")
        || a.theme != 1
        || a.music
        || a.narrate
        || !"export".equals(a.update("export video"))
        || !"cancel".equals(a.update("cancel export"))
        || a.update("stop listening") != null) throw new AssertionError();
    a.update("discard draft");
    if (a.lines != null) throw new AssertionError();
    System.out.println("Storyboard checks passed");
    Gate gate = new Gate();
    gate.start();
    int old = gate.next();
    int pending = gate.next();
    if (gate.valid(old) || !gate.valid(pending)) throw new AssertionError("stale result");
    gate.stop();
    if (gate.valid(pending)) throw new AssertionError("restart after stop");
    gate.start();
    if (gate.valid(pending)) throw new AssertionError("previous session");
    System.out.println("3 session checks passed");
    String[][] cases = {
      {"Stop listening", "exit", ""},
      {"stop listen okay", "exit", ""},
      {"Hey Sky, please stop listening now!", "exit", ""},
      {"Stop listening to me", "exit", ""},
      {"stop listen", "exit", ""},
      {"వినడం ఆపు", "exit", ""},
      {"கேட்பதை நிறுத்து", "exit", ""},
      {"सुनना बंद करो", "exit", ""},
      {"ನಿಲ್ಲಿಸು", "exit", ""},
      {"നിർത്തൂ", "exit", ""},
      {"थांब", "exit", ""},
      {"থামো", "exit", ""},
      {"search for stop listening", "web", "stop listening"},
      {"draft stop listening", "draft", "stop listening"},
      {"YouTube open chey", "open", "YouTube"},
      {"Camera खोलो", "open", "Camera"},
      {"Settings திற", "open", "Settings"},
      {"WhatsApp ఓపెన్ చేయి", "open", "WhatsApp"},
      {"scroll down please", "down", ""},
      {"స్టాప్", "exit", ""},
      {"Next track", "next", ""},
      {"pause music", "pause", ""},
      {"resume video", "resume", ""},
      {"previous song", "previous", ""},
      {"what time is it?", "time", ""},
      {"Set a timer for 5 minutes", "timer", "300"},
      {"timer for 1 second", "timer", "1"},
      {"timer 0 seconds", "help", ""},
      {"timer 1500 minutes", "help", ""},
      {"where is Settings", "find", "Settings"},
      {"read this aloud", "read", ""},
      {"open youtube and play rain", "youtube", "rain"},
      {"Hey Sky open YouTube and search for Python", "youtube", "Python"},
      {"Please open Camera.", "open", "Camera"},
      {"OPEN WhatsApp", "open", "WhatsApp"},
      {"search for Chennai weather", "web", "Chennai weather"},
      {"draft Hello there", "draft", "Hello there"},
      {"dial 12345", "dial", "12345"},
      {"directions to Gudur", "map", "Gudur"},
      {"go back", "back", ""},
      {"scroll down", "down", ""},
      {"scroll up", "up", ""},
      {"read screen", "read", ""},
      {"find Settings", "find", "Settings"},
      {"పైన", "help", ""},
      {"వెనక్కి", "back", ""},
      {"நிறுத்து", "exit", ""},
      {"नीचे", "down", ""},
      {"go home", "home", ""},
      {"recent apps", "recent", ""},
      {"stop", "exit", ""},
      {"", "help", ""},
      {"send money", "help", ""},
      {"delete everything", "help", ""},
      {"  OPEN   Settings ", "open", "Settings"}
    };
    for (String[] c : cases) {
      Commands k = new Commands(c[0]);
      if (!k.action.equals(c[1]) || !k.value.equals(c[2])) throw new AssertionError(c[0]);
    }
    System.out.println(cases.length + " command tests passed");
  }
}
