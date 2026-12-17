package sky.mobile;

import static sky.mobile.UI.*;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;

public class Home extends Activity {

  TextView status, start, langBtn;

  int d(int n) {
    return dp(this, n);
  }

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().setStatusBarColor(0xff020304);
    getWindow().setNavigationBarColor(0xff030407);
    getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    FrameLayout root = new FrameLayout(this);
    root.setBackground(
        new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
            new int[] {0xff060910, 0xff102943, 0xff050910}));
    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    root.addView(scroll);
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(1);
    col.setGravity(17);
    col.setPadding(d(18), d(42), d(18), d(44));
    scroll.addView(col);
    LinearLayout top = new LinearLayout(this);
    top.setGravity(17);
    langBtn = button(this, lang(this) + "  ⌄", v -> choose());
    langBtn.setBackground(bg(0x22ffffff));
    top.addView(langBtn);
    top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
    TextView help =
        button(
            this,
            "?",
            v ->
                new AlertDialog.Builder(this)
                    .setTitle("Using Sky")
                    .setMessage(
                        "Start Sky listens immediately. Speak one command at a time. Wait for"
                            + " Listening before the next one. Say Stop listening or tap the cloud"
                            + " to end. During read-aloud, tap to stop.\n\n"
                            + "Turn it down then open YouTube\n"
                            + "Search the same on Chrome\n"
                            + "With a key, say Ask Sky followed by your request. Review actions and"
                            + " say Run plan.\n\n"
                            + "Say an app name or List my apps\n"
                            + "Open Chrome and search for trains\n"
                            + "Search Maps for cafés\n"
                            + "Set an alarm for 7 AM\n"
                            + "Set volume to 40 percent\n"
                            + "Battery level / Lock my phone\n"
                            + "Come back to the home screen\n"
                            + "Show buttons / Option two / Confirm tap\n"
                            + "Send it / Confirm send\n"
                            + "Open notifications / Volume up\n"
                            + "Call Amma / Confirm call\n"
                            + "WhatsApp Ravi saying Hello\n"
                            + "Text Priya saying I am here\n"
                            + "Tap Search / Confirm tap\n"
                            + "Type good morning\n\n"
                            + "Make an ad for Sunrise Coffee\n"
                            + "Change scene two to Fresh every morning\n"
                            + "Make it blue / Remove music\n"
                            + "Export video / Cancel export\n\n"
                            + "Open Camera\n"
                            + "Search YouTube for jazz\n"
                            + "Pause music / Next track\n"
                            + "Directions to Gudur\n"
                            + "Set a timer for 5 minutes\n"
                            + "Draft See you soon\n\n"
                            + "Over another app\n"
                            + "Find Settings\n"
                            + "Read screen\n"
                            + "Scroll down\n"
                            + "Go back / Go home\n"
                            + "Stop\n\n"
                            + "Your system voice provider may process speech online. Use English"
                            + " for the most commands.")
                    .setPositiveButton("Done", null)
                    .show());
    help.setBackground(bg(0x22ffffff));
    help.setContentDescription("Command guide");
    top.addView(help, d(48), d(48));
    col.addView(top, -1, -2);
    col.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1.1f));
    ImageView cloud = new ImageView(this);
    cloud.setImageResource(getResources().getIdentifier("icon", "drawable", getPackageName()));
    cloud.setContentDescription("Start Sky");
    cloud.setOnClickListener(v -> begin());
    col.addView(cloud, d(166), d(166));
    TextView title = label(this, "Sky", 38, -1);
    title.setLetterSpacing(-.04f);
    col.addView(title);
    status = label(this, "Voice control for your phone", 16, 0xffffffff);
    status.setPadding(0, d(6), 0, d(24));
    col.addView(status);
    col.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, .6f));
    start = button(this, "Start session", v -> begin());
    start.setBackground(bg(0xfff6f7fb));
    start.setTextColor(0xff121318);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, d(52));
    lp.topMargin = d(14);
    col.addView(start, lp);
    TextView permissions = button(this, "Contacts & calls", v -> access());
    permissions.setBackground(bg(0x16ffffff));
    col.addView(permissions, -1, -2);
    TextView ai =
        button(
            this,
            Brain.enabled(this) ? "AI  ·  Key saved" : "AI  ·  Optional",
            v -> aiSettings((TextView) v));
    ai.setBackground(bg(0x16ffffff));
    col.addView(ai, -1, -2);
    setContentView(root);
  }

  void aiSettings(TextView button) {
    if (Session.live != null) Session.live.finish();
    EditText field = new EditText(this);
    field.setHint("Gemini API key");
    field.setInputType(
        android.text.InputType.TYPE_CLASS_TEXT
            | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
    field.setSingleLine();
    field.setSaveEnabled(false);
    field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
    AlertDialog dialog =
        new AlertDialog.Builder(this)
            .setTitle("Ask Sky")
            .setMessage(
                "Saying Ask Sky (or its Telugu, Tamil or Hindi equivalent) sends the spoken request"
                    + " as text to Google Gemini. They can include names or message content you"
                    + " speak. No contacts list or screen is attached. Your key is encrypted on"
                    + " this device. Provider fees and limits may apply. Opening these settings"
                    + " ends your voice session.")
            .setView(field)
            .setNegativeButton("Close", null)
            .setNeutralButton(
                "Remove key",
                (d, i) -> {
                  Brain.prefs(this).edit().clear().apply();
                  button.setText("AI  ·  Optional");
                  status.setText("Key removed");
                })
            .setPositiveButton(
                "Save key",
                (d, i) -> {
                  String token = field.getText().toString().trim();
                  field.setText("");
                  if (!token.matches("[A-Za-z0-9_.-]{20,256}")) {
                    status.setText("Check the API key format");
                    return;
                  }
                  try {
                    Brain.save(this, token);
                    button.setText("AI  ·  Key saved");
                    status.setText("Try Ask Sky when you start");
                  } catch (Exception e) {
                    status.setText("Could not protect this key");
                  }
                })
            .create();
    dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    dialog.show();
  }

  void access() {
    new AlertDialog.Builder(this)
        .setTitle("Optional phone controls")
        .setMessage(
            "Contacts matches spoken names to numbers on this phone. Calls lets Sky place a phone"
                + " call after you say Confirm call. Without it, Sky opens the dialer. WhatsApp and"
                + " SMS open drafts for you to review. Android Settings lets you revoke access.")
        .setPositiveButton(
            "Contacts",
            (x, i) -> requestPermissions(new String[] {"android.permission.READ_CONTACTS"}, 7))
        .setNeutralButton(
            "Calls",
            (x, i) -> requestPermissions(new String[] {"android.permission.CALL_PHONE"}, 8))
        .setNegativeButton("Close", null)
        .show();
  }

  void choose() {
    String[] a = {"en-IN", "te-IN", "ta-IN", "hi-IN", "kn-IN", "ml-IN", "mr-IN", "bn-IN"};
    new AlertDialog.Builder(this)
        .setTitle("Speech language")
        .setItems(
            new String[] {
              "English", "తెలుగు", "தமிழ்", "हिन्दी", "ಕನ್ನಡ", "മലയാളം", "मराठी", "বাংলা"
            },
            (x, i) -> {
              getSharedPreferences("sky", 0).edit().putString("voice", a[i]).apply();
              langBtn.setText(a[i] + "  ⌄");
            })
        .show();
  }

  public void onRequestPermissionsResult(int r, String[] p, int[] g) {
    super.onRequestPermissionsResult(r, p, g);
    if (r == 7 || r == 8) {
      status.setText(
          (r == 7 ? "Contacts" : "Calls")
              + (g.length > 0 && g[0] == 0 ? " enabled" : " permission off"));
      return;
    }
    if (r == 5 && g.length > 0 && g[0] == 0) begin();
    else status.setText("Microphone permission required");
  }

  protected void onResume() {
    super.onResume();
    start.setText(Panel.live == null ? "Set up Sky" : "Start Sky");
  }

  void begin() {
    if (Panel.live != null) {
      if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
        requestPermissions(new String[] {"android.permission.RECORD_AUDIO"}, 5);
        return;
      }
      try {
        startForegroundService(new Intent(this, Session.class));
        start.postDelayed(
            () -> {
              if (Session.live != null && !isFinishing()) moveTaskToBack(true);
            },
            450);
      } catch (RuntimeException e) {
        status.setText("Could not start microphone");
      }
      return;
    }
    new AlertDialog.Builder(this)
        .setTitle("Allow screen controls?")
        .setMessage(
            "Accessibility gives Sky broad access to screen content and navigation. Sky reads"
                + " visible labels on request to find, speak or scroll content. It can append text"
                + " to a focused field and select a visible label after confirmation. It does not"
                + " save or upload screen text. Your speech and text-to-speech providers may"
                + " process audio or text online. Avoid sensitive screens.\n\n"
                + "Enable Sky in Accessibility, return here and start a session. Tap the cloud to"
                + " stop listening. Disable Sky in Accessibility to revoke access.")
        .setPositiveButton(
            "Open settings",
            (x, i) -> startActivity(new Intent("android.settings.ACCESSIBILITY_SETTINGS")))
        .setNegativeButton("Cancel", null)
        .show();
  }

  static String launch(Context c, Commands k) {
    String v = k.value, u = Uri.encode(v);
    Intent i = null;
    try {
      switch (k.action) {
        case "chromeApp":
          i =
              new Intent(Intent.ACTION_MAIN)
                  .addCategory(Intent.CATEGORY_LAUNCHER)
                  .setPackage("com.android.chrome");
          break;
        case "chrome":
          if (v.trim().isEmpty()) return "Try Search Chrome for weather";
          i =
              new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + u))
                  .setPackage("com.android.chrome");
          break;
        case "places":
          i = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + u));
          break;
        case "store":
          i =
              new Intent(
                      Intent.ACTION_VIEW,
                      Uri.parse("https://play.google.com/store/search?c=apps&q=" + u))
                  .setPackage("com.android.vending");
          break;
        case "battery":
          int battery =
              c.getSystemService(BatteryManager.class)
                  .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
          return battery >= 0 && battery <= 100
              ? "Battery  " + battery + "%"
              : "Battery level unavailable";
        case "date":
          return android.text.format.DateFormat.getLongDateFormat(c).format(new java.util.Date());
        case "volume":
        case "mute":
        case "unmute":
          android.media.AudioManager music = c.getSystemService(android.media.AudioManager.class);
          if (k.action.equals("volume"))
            music.setStreamVolume(
                3, Math.round(music.getStreamMaxVolume(3) * Integer.parseInt(v) / 100f), 1);
          else music.adjustStreamVolume(3, k.action.equals("mute") ? -100 : 100, 1);
          return "Media volume";
        case "alarm":
          int minutes = Integer.parseInt(v);
          i =
              new Intent(android.provider.AlarmClock.ACTION_SET_ALARM)
                  .putExtra(android.provider.AlarmClock.EXTRA_HOUR, minutes / 60)
                  .putExtra(android.provider.AlarmClock.EXTRA_MINUTES, minutes % 60)
                  .putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false);
          break;
        case "alarms":
          i = new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS);
          break;
        case "videoCamera":
          i = new Intent("android.media.action.VIDEO_CAMERA");
          break;
        case "dialer":
          i = new Intent(Intent.ACTION_DIAL);
          break;
        case "callLog":
          i = new Intent(Intent.ACTION_VIEW).setType("vnd.android.cursor.dir/calls");
          break;
        case "louder":
        case "quieter":
          c.getSystemService(android.media.AudioManager.class)
              .adjustStreamVolume(3, k.action.equals("louder") ? 1 : -1, 1);
          return "Media volume";
        case "timer":
          int seconds = Integer.parseInt(k.value);
          i =
              new Intent(android.provider.AlarmClock.ACTION_SET_TIMER)
                  .putExtra(android.provider.AlarmClock.EXTRA_LENGTH, seconds);
          break;
        case "pause":
        case "resume":
        case "next":
        case "previous":
          int key =
              k.action.equals("pause")
                  ? 127
                  : k.action.equals("resume") ? 126 : k.action.equals("next") ? 87 : 88;
          android.media.AudioManager audio = c.getSystemService(android.media.AudioManager.class);
          audio.dispatchMediaKeyEvent(new KeyEvent(0, key));
          audio.dispatchMediaKeyEvent(new KeyEvent(1, key));
          return "Media request sent";
        case "time":
          return android.text.format.DateFormat.getTimeFormat(c).format(new java.util.Date());
        case "open":
          if (v.matches("యూట్యూబ్|யூடியூப்|यूट्यूब|యూ ట్యూబ్|You Tube")) v = "YouTube";
          if (v.matches("వాట్సాప్|வாட்ஸ்அப்|व्हाट्सएप")) v = "WhatsApp";
          if (v.matches("కెమెరా|కెమేరా|கேமரா|कैमरा")) v = "Camera";
          if (v.matches("సెట్టింగ్స్|அமைப்புகள்|सेटिंग्स")) v = "Settings";
          if (c instanceof Panel && ((Panel) c).phone.openApp(v, false))
            return ((Panel) c).status.getText().toString();
          if (!v.equalsIgnoreCase("Whats App") && !v.equalsIgnoreCase("app settings"))
            v = v.replaceFirst("(?i) (?:app|application)$", "");
          if (!v.equals(k.value) && c instanceof Panel && ((Panel) c).phone.openApp(v, false))
            return ((Panel) c).status.getText().toString();
          if (v.equalsIgnoreCase("battery settings"))
            i = new Intent("android.settings.BATTERY_SAVER_SETTINGS");
          if (v.equalsIgnoreCase("location settings"))
            i = new Intent("android.settings.LOCATION_SOURCE_SETTINGS");
          if (v.equalsIgnoreCase("mobile data settings"))
            i = new Intent("android.settings.DATA_ROAMING_SETTINGS");
          if (v.equalsIgnoreCase("accessibility settings"))
            i = new Intent("android.settings.ACCESSIBILITY_SETTINGS");
          if (v.equalsIgnoreCase("app settings"))
            i = new Intent("android.settings.MANAGE_APPLICATIONS_SETTINGS");
          if (v.equalsIgnoreCase("storage settings"))
            i = new Intent("android.settings.INTERNAL_STORAGE_SETTINGS");
          if (v.equalsIgnoreCase("hotspot settings"))
            i = new Intent("android.settings.WIRELESS_SETTINGS");
          if (v.equalsIgnoreCase("settings")) i = new Intent("android.settings.SETTINGS");
          if (v.equalsIgnoreCase("camera"))
            i = new Intent("android.media.action.STILL_IMAGE_CAMERA");
          if (v.matches("(?i)wi-? ?fi(?: settings)?"))
            i = new Intent("android.settings.WIFI_SETTINGS");
          if (v.matches("(?i)bluetooth(?: settings)?"))
            i = new Intent("android.settings.BLUETOOTH_SETTINGS");
          if (v.matches("(?i)display settings"))
            i = new Intent("android.settings.DISPLAY_SETTINGS");
          if (v.matches("(?i)sound settings")) i = new Intent("android.settings.SOUND_SETTINGS");
          if (i == null) return "App not found • Use its exact name";
          break;
        case "youtube":
          i =
              new Intent(
                  Intent.ACTION_VIEW,
                  Uri.parse("https://www.youtube.com/results?search_query=" + u));
          break;
        case "web":
          i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + u));
          break;
        case "map":
          i =
              new Intent(
                  Intent.ACTION_VIEW,
                  Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + u));
          break;
        case "draft":
          i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).putExtra("sms_body", v);
          break;
        case "dial":
          if (!v.matches("[+0-9 ()-]+")) return "Say dial followed by a number";
          i = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + u));
          break;
        case "help":
          return "Try “Show buttons” or “Ask Sky”";
        default:
          return "Use this in the floating bar";
      }
      c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
      return "Opened • " + k.action;
    } catch (Exception e) {
      return k.action.startsWith("chrome")
          ? "Chrome unavailable. Try Search for instead"
          : "No available app for this command";
    }
  }
}
