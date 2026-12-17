package sky.mobile;

public class Test {
  public static void main(String[] args) {
    String[][] phoneCases = {
      {"Would you call to Amma please", "call", "Amma", ""},
      {"Send an SMS to Priya saying Good morning", "sms", "Priya", "Good morning"},
      {"Send a text hello to Ram", "sms", "Ram", "hello"},
      {"Place a call to Priya", "call", "Priya", ""},
      {"Call up Ravi", "call", "Ravi", ""},
      {"Give a call to Amma", "call", "Amma", ""},
      {"Open WhatsApp and send hi to Ravi", "wa", "Ravi", "hi"},
      {"Send good morning to Amma on WhatsApp", "wa", "Amma", "good morning"},
      {
        "Open WhatsApp and type a message to Ravi saying I'm on my way",
        "wa",
        "Ravi",
        "I'm on my way"
      },
      {"Open WhatsApp and type message to someone", "wa", "someone", ""},
      {"WhatsApp Amma hi there", "wa", "Amma", "hi there"},
      {"WhatsApp Ravi saying Hello, are you there?", "wa", "Ravi", "Hello, are you there?"},
      {"Send a WhatsApp message to Priya saying Meet me at 5", "wa", "Priya", "Meet me at 5"},
      {"Send a message to Ram on WhatsApp saying Good evening", "wa", "Ram", "Good evening"},
      {"Text Ravi Kumar saying hello", "sms", "Ravi Kumar", "hello"},
      {"Call Amma", "call", "Amma", ""},
      {"Amma ki call chey", "call", "Amma", ""},
      {"అమ్మకి కాల్ చేయి", "call", "అమ్మ", ""},
      {"அம்மா கால் பண்ணு", "call", "அம்மா", ""},
      {"माँ को कॉल करो", "call", "माँ", ""},
      {"Type I am here!", "type", "", "I am here!"},
      {"tap Search", "tap", "Search", ""},
      {"WhatsApp +91 98765 43210 saying Coffee & tea?", "wa", "+91 98765 43210", "Coffee & tea?"}
    };
    for (String[] c : phoneCases) {
      Request r = Request.parse(c[0]);
      if (r == null || !c[1].equals(r.kind) || !c[2].equals(r.name) || !c[3].equals(r.body))
        throw new AssertionError(
            c[0] + " => " + (r == null ? "null" : r.kind + " | " + r.name + " | " + r.body));
    }
    for (String s :
        new String[] {
          "Open WhatsApp",
          "Open WhatsApp please",
          "WhatsApp please",
          "Stop listening",
          "confirm call",
          "cancel",
          "read screen",
          "open camera",
          "go home",
          "draft hello"
        }) if (Request.parse(s) != null) throw new AssertionError(s);
    if (!Request.digits("*123#").isEmpty()
        || !Request.digits("12345,123").isEmpty()
        || !Request.international("9876543210", true).equals("919876543210")
        || !Request.international("9876543210", false).isEmpty()
        || Request.choice("option two") != 1
        || Request.choice("zero") != -1) throw new AssertionError();
    System.out.println("Phone checks passed");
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
    for (String[] pair :
        new String[][] {
          {"Whats App", "WhatsApp"},
          {"You Tube", "YouTube"},
          {"Google Maps", "Maps"},
          {"Insta", "Instagram"},
          {"G Mail", "Gmail"},
          {"Jio Saavn", "JioSaavn"},
          {"క్రోమ్", "Chrome"}
        })
      if (!Everyday.appKey(pair[0]).equals(Everyday.appKey(pair[1])))
        throw new AssertionError(pair[0]);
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
      {"Stop music", "pause", ""},
      {"Stop the music", "pause", ""},
      {"Stop video", "pause", ""},
      {"Play classical music on YouTube", "youtube", "classical music"},
      {"Open You Tube and then play jazz", "youtube", "jazz"},
      {"Open WhatsApp please", "open", "WhatsApp"},
      {"Open Chrome and search for train tickets to Chennai", "chrome", "train tickets to Chennai"},
      {"Open Google Chrome and search weather in Gudur", "chrome", "weather in Gudur"},
      {"Please open Chrome and then look up C++ basics", "chrome", "C++ basics"},
      {"Search in chrome for CSE jobs", "chrome", "CSE jobs"},
      {"Search for railway tickets on Chrome", "chrome", "railway tickets"},
      {"Open Chrome and search", "askChrome", ""},
      {"Search Chrome", "askChrome", ""},
      {"Chrome", "chromeApp", ""},
      {"Open Chrome", "chromeApp", ""},
      {"Search maps for ice cream", "places", "ice cream"},
      {"Open Play Store and search for Spotify", "store", "Spotify"},
      {"Open YouTube and search Python", "youtube", "Python"},
      {"Open Google Maps and search for cafes", "places", "cafes"},
      {"List my apps", "listApps", ""},
      {"Show installed apps", "listApps", ""},
      {"Google Chrome", "chromeApp", ""},
      {"Call", "callWho", ""},
      {"Open dial pad", "dialer", ""},
      {"Show my recent calls", "callLog", ""},
      {"Set an alarm for 6:30 am", "alarm", "390"},
      {"Set alarm for 12 AM", "alarm", "0"},
      {"Set alarm at 12 pm", "alarm", "720"},
      {"Set an alarm for 9 p.m.", "alarm", "1260"},
      {"Set alarm for 24:99", "help", ""},
      {"Open alarms", "alarms", ""},
      {"What's my battery level", "battery", ""},
      {"What is the date today", "date", ""},
      {"Set volume to 40 percent", "volume", "40"},
      {"Set the media volume to 65%", "volume", "65"},
      {"Volume 101%", "help", ""},
      {"Mute music", "mute", ""},
      {"Unmute media", "unmute", ""},
      {"Lock my phone", "lock", ""},
      {"Open video camera", "videoCamera", ""},
      {"Open location settings", "open", "location settings"},
      {"Draft lock my phone", "draft", "lock my phone"},
      {"Type open Chrome and search for milk", "help", ""},
      {"comeback to home screen", "home", ""},
      {"Hey come back to the home screen", "home", ""},
      {"Go back to my home screen", "home", ""},
      {"Take me back to the home screen please", "home", ""},
      {"Can you bring me back home?", "home", ""},
      {"Return to the main screen", "home", ""},
      {"Go back home", "home", ""},
      {"Hey Sky, open the home screen", "home", ""},
      {"Come back", "back", ""},
      {"Home screen ki vellu", "home", ""},
      {"హోమ్ స్క్రీన్ కి వెళ్ళు", "home", ""},
      {"होम स्क्रीन पर जाओ", "home", ""},
      {"Open notifications", "notifications", ""},
      {"Show quick settings", "quick", ""},
      {"Take a screenshot", "shot", ""},
      {"Volume up", "louder", ""},
      {"Turn the volume down", "quieter", ""},
      {"Swipe up", "down", ""},
      {"Show recent apps", "recent", ""},
      {"Can you open Instagram", "open", "Instagram"},
      {"Hey Sky please launch WhatsApp", "open", "WhatsApp"},
      {"Please switch to YouTube", "open", "YouTube"},
      {"Search YouTube for come back home", "youtube", "come back home"},
      {"Draft come back home", "draft", "come back home"},
      {"Type go home", "help", ""},
      {"Don't go home", "help", ""},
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
    if (new Commands("stop").endsSession(false, "stop")
        || !new Commands("stop").endsSession(true, "stop")
        || !new Commands("stop listening").endsSession(false, "stop listening"))
      throw new AssertionError("partial stop");
    System.out.println(cases.length + " command tests passed");
  }
}
