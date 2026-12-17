package sky.mobile;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.ContactsContract.CommonDataKinds;
import android.view.accessibility.*;
import java.util.*;
import java.util.concurrent.*;

final class Phone {
  final Panel p;
  final Handler ui = new Handler(Looper.getMainLooper());
  final ExecutorService worker = Executors.newSingleThreadExecutor();
  int token;
  String stage = "", number = "";
  Request request;
  List<String> options;
  AccessibilityNodeInfo target;
  long deadline;
  String preview;
  List<AccessibilityNodeInfo> buttons;
  int page;
  AppList apps;
  List<Integer> picks;
  long chromeUntil;

  void endSession() {
    reset();
    apps = null;
    chromeUntil = 0;
  }

  void preload() {
    final Object session = p.box;
    worker.execute(
        () -> {
          try {
            AppList loaded = new AppList(p);
            ui.post(
                () -> {
                  if (p.box == session && apps == null) apps = loaded;
                });
          } catch (RuntimeException ignored) {
          }
        });
  }

  AppList apps() {
    if (apps == null) apps = new AppList(p);
    return apps;
  }

  void showApps() {
    StringBuilder rows = new StringBuilder("Say Option one  ·  Next page");
    for (int i = 0; i < 5 && page * 5 + i < picks.size(); i++) {
      int id = picks.get(page * 5 + i);
      rows.append("\n").append(i + 1).append("   ").append(apps.labels.get(id));
      if (apps.matches(apps.labels.get(id)).size() > 1)
        rows.append("  ").append(apps.ids.get(id).getPackageName());
    }
    ask("apps", rows.toString());
  }

  boolean openApp(String name, boolean list) {
    AppList index = apps();
    List<Integer> found = index.matches(name);
    if (list) {
      found.clear();
      for (int n = 0; n < index.labels.size(); n++) found.add(n);
    }
    if (found.isEmpty()) return false;
    reset();
    if (found.size() == 1) done(index.launch(p, found.get(0)));
    else {
      picks = found;
      showApps();
    }
    return true;
  }

  Phone(Panel panel) {
    p = panel;
  }

  void reset() {
    token++;
    ui.removeCallbacksAndMessages(null);
    stage = "";
    number = "";
    request = null;
    picks = null;
    options = null;
    buttons = null;
    preview = null;
    page = 0;
    target = null;
    if (p.board != null) p.board.setVisibility(8);
  }

  void done(String message) {
    reset();
    p.status.setText(message);
    p.result();
  }

  void ask(String step, String message) {
    p.reveal();
    stage = step;
    p.board.setText(message);
    p.board.setVisibility(0);
    p.status.setText("Say Cancel to dismiss");
    int t = ++token;
    deadline = SystemClock.elapsedRealtime() + 30000;
    ui.postDelayed(
        () -> {
          if (token == t) done("Request expired");
        },
        30000);
  }

  boolean handle(String raw) {
    String s = Commands.clean(raw).toLowerCase(Locale.ROOT);
    if (!stage.isEmpty() && SystemClock.elapsedRealtime() >= deadline) {
      done("Request expired. Please repeat your command.");
      return true;
    }
    if (!stage.isEmpty()
        && s.matches("cancel|never mind|no|forget it|cancel call|cancel message")) {
      done("Cancelled");
      return true;
    }
    if (p.getSystemService(KeyguardManager.class).isKeyguardLocked()) {
      reset();
      return true;
    }
    Commands cmd = new Commands(raw);
    boolean inChrome = SystemClock.elapsedRealtime() < chromeUntil;
    chromeUntil = 0;
    if (stage.equals("apps")) {
      if (s.matches("next|more|next page|previous page")) {
        page =
            Math.max(
                0, Math.min((picks.size() - 1) / 5, page + (s.startsWith("previous") ? -1 : 1)));
        showApps();
        return true;
      }
      int j = Request.choice(s);
      if (j >= 0) {
        if (page * 5 + j < picks.size()) done(apps.launch(p, picks.get(page * 5 + j)));
        else showApps();
        return true;
      }
    }
    // A requested reply is data. Do not execute commands embedded in it.
    if (stage.equals("body") || stage.equals("query")) {
      if (cmd.action.equals("exit")) {
        reset();
        return false;
      }
      if (stage.equals("body")) {
        String body = raw.trim().replaceFirst("(?i)^(?:type|dictate) +", "");
        draft(body);
      } else {
        String q = raw.trim().replaceFirst("(?i)^search (?:for )?", "");
        reset();
        cmd.action = "chrome";
        cmd.value = q;
        done(Home.launch(p, cmd));
      }
      return true;
    }
    if (stage.equals("who") && cmd.action.equals("help") && Request.parse(raw) == null) {
      reset();
      return handle("call " + raw);
    }
    if (cmd.action.equals("callWho")) {
      reset();
      ask("who", "Who should I call?");
      return true;
    }
    if (cmd.action.equals("askChrome")) {
      reset();
      ask("query", "What should I search for?");
      return true;
    }
    if (cmd.action.equals("chromeApp")) {
      reset();
      String result = Home.launch(p, cmd);
      if (result.startsWith("Opened")) chromeUntil = SystemClock.elapsedRealtime() + 30000;
      done(result);
      return true;
    }
    if (inChrome && cmd.action.equals("web")) cmd.action = "chrome";
    if (cmd.action.matches("chrome|store|places|callLog|dialer")) {
      reset();
      done(Home.launch(p, cmd));
      return true;
    }
    if (cmd.action.equals("listApps")) {
      if (!openApp("", true)) done("No launcher apps available");
      return true;
    }
    if (s.matches("show buttons|list buttons|show controls|what can i tap|show numbers")) {
      reset();
      listButtons();
      return true;
    }
    if (stage.equals("buttons")) {
      if (s.matches("next|next page|more|previous page")) {
        page =
            Math.max(
                0, Math.min((options.size() - 1) / 5, page + (s.startsWith("previous") ? -1 : 1)));
        showPage();
        return true;
      }
      int j = Request.choice(s.replaceFirst("^(?:tap|select|press) ", ""));
      if (j >= 0) {
        int index = page * 5 + j;
        if (index >= options.size()) {
          showPage();
          return true;
        }
        String label = options.get(index);
        AccessibilityNodeInfo node = find(label);
        if (node == null || !buttons.get(index).equals(node)) {
          done("Screen changed or label repeated");
          return true;
        }
        askTap(label, node);
        return true;
      }
    }
    if (s.matches("send it|send message|send the message|send this message|send now")) {
      reset();
      for (String label :
          new String[] {"Send", "Send message", "Send SMS", "పంపు", "भेजें", "அனுப்பு"}) {
        AccessibilityNodeInfo node = find(label);
        if (node != null) {
          askTap(label, node);
          return true;
        }
      }
      done("No unique Send button visible");
      return true;
    }
    if (stage.equals("send") && s.equals("confirm send")) {
      AccessibilityNodeInfo old = target, now = find(request.name);
      boolean same = now != null && old.equals(now) && preview.equals(messageText(now));
      reset();
      done(
          same && now.performAction(AccessibilityNodeInfo.ACTION_CLICK)
              ? "Send requested"
              : "Draft or screen changed");
      return true;
    }
    if (stage.equals("choose")) {
      int i = Request.choice(s);
      if (i >= 0 && i < options.size()) {
        selected(options.get(i));
        return true;
      }
    }
    if (stage.equals("call")
        && s.matches(
            "confirm call|yes call|కన్ఫర్మ్ కాల్|கன்ஃபார்ம் கால்|कन्फर्म कॉल|కాల్ నిర్ధారించు|कॉल"
                + " की पुष्टि करें")) {
      String n = number;
      reset();
      boolean direct = p.checkSelfPermission("android.permission.CALL_PHONE") == 0;
      launch(
          new Intent(
              direct ? Intent.ACTION_CALL : Intent.ACTION_DIAL, Uri.fromParts("tel", n, null)),
          direct ? "Calling" : "Tap Call in the dialer");
      if (direct && Session.live != null) Session.live.finish();
      return true;
    }
    if (stage.equals("tap") && s.equals("confirm tap")) {
      AccessibilityNodeInfo old = target, now = find(request.name);
      reset();
      done(
          now != null && old.equals(now) && now.performAction(AccessibilityNodeInfo.ACTION_CLICK)
              ? "Tap requested"
              : "Screen changed or button unavailable");
      return true;
    }
    if (cmd.action.matches("help|youtube|web") && openApp(Commands.clean(raw), false)) return true;
    Request next = Request.parse(raw);
    if (next == null) {
      if (!stage.isEmpty()) reset();
      return false;
    }
    return perform(next);
  }

  boolean perform(Request next) {
    reset();
    request = next;
    if (next.kind.equals("type")) {
      type(next.body);
      return true;
    }
    if (next.kind.equals("tap")) {
      target = find(next.name);
      if (target == null) done("Need one visible button with that exact name");
      else askTap(next.name, target);
      return true;
    }
    String n = Request.digits(next.name);
    if (!n.isEmpty()) {
      selected(n);
      return true;
    }
    if (p.checkSelfPermission("android.permission.READ_CONTACTS") != 0) {
      done("Enable Contacts in Sky or use a phone number");
      return true;
    }
    ask("lookup", "Checking contacts…");
    int ticket = token;
    worker.execute(
        () -> {
          List<String> result;
          try {
            result = lookup(next.name, next.kind.equals("wa"));
          } catch (Exception e) {
            result = null;
          }
          final List<String> found = result;
          ui.post(
              () -> {
                if (ticket != token || p.box == null) return;
                try {
                  if (found == null) {
                    done("Cannot access contacts");
                    return;
                  }
                  if (found.isEmpty() || found.size() > 5) {
                    done("Use the exact saved name or phone number");
                    return;
                  }
                  if (found.size() == 1) {
                    selected(found.get(0));
                    return;
                  }
                  options = found;
                  StringBuilder b = new StringBuilder("Which " + next.name + "? Say a number");
                  for (int i = 0; i < found.size(); i++)
                    b.append("\n").append(i + 1).append("    ").append(found.get(i));
                  ask("choose", b.toString());
                } catch (RuntimeException e) {
                  done("Contact action unavailable");
                }
              });
        });
    return true;
  }

  boolean india() {
    android.telephony.TelephonyManager tm =
        p.getSystemService(android.telephony.TelephonyManager.class);
    String region = tm == null ? "" : tm.getSimCountryIso();
    return "IN"
        .equalsIgnoreCase(
            region == null || region.isEmpty() ? Locale.getDefault().getCountry() : region);
  }

  List<String> lookup(String name, boolean wa) {
    LinkedHashSet<String> matches = new LinkedHashSet<>();
    boolean local = india();
    try (Cursor c =
        p.getContentResolver()
            .query(
                CommonDataKinds.Phone.CONTENT_URI,
                new String[] {"display_name", "data1", "data4"},
                null,
                null,
                null)) {
      if (c == null) return null;
      while (c.moveToNext()) {
        String label = c.getString(0), raw = c.getString(1);
        if (label == null || raw == null || !Request.key(label).equals(Request.key(name))) continue;
        String n = Request.digits(raw);
        if (n.isEmpty()) continue;
        String norm = c.getString(2);
        if (wa && norm != null && Request.digits(norm).startsWith("+")) n = Request.digits(norm);
        else if (local && n.matches("0?[6-9][0-9]{9}")) n = "+" + Request.international(n, true);
        matches.add(n);
        if (matches.size() > 5) break;
      }
    }
    return new ArrayList<>(matches);
  }

  void selected(String n) {
    number = n;
    if (request.kind.equals("call")) {
      ask("call", "Call " + request.name + "?\n" + n + "\nSay Confirm call");
      return;
    }
    if (request.body.isEmpty()) {
      ask("body", "Message for " + request.name + "\nDictate your message or say Cancel");
      return;
    }
    draft(request.body);
  }

  void draft(String text) {
    if (request.kind.equals("sms")) {
      launch(
          new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null))
              .putExtra("sms_body", text),
          "Review in Messages, say Send it");
      return;
    }
    String phone = Request.international(number, india());
    if (phone.length() < 7 || phone.length() > 15) {
      done("Include the country code starting with +");
      return;
    }
    Uri uri =
        new Uri.Builder()
            .scheme("whatsapp")
            .authority("send")
            .appendQueryParameter("phone", phone)
            .appendQueryParameter("text", text)
            .build();
    Intent i = new Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp");
    try {
      p.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
      done("Review in WhatsApp, say Send it");
    } catch (ActivityNotFoundException e) {
      launch(i.setPackage("com.whatsapp.w4b"), "Review in WhatsApp Business");
    }
  }

  void launch(Intent intent, String result) {
    try {
      p.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
      done(result);
    } catch (RuntimeException e) {
      done("Unable to open the phone or messaging app");
    }
  }

  AccessibilityNodeInfo root() {
    for (AccessibilityWindowInfo w : p.getWindows())
      if (w.getType() == AccessibilityWindowInfo.TYPE_APPLICATION && w.isActive())
        return w.getRoot();
    return null;
  }

  void type(String text) {
    AccessibilityNodeInfo r = root(),
        n = r == null ? null : r.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
    if (n == null || !n.isVisibleToUser() || !n.isEditable() || n.isPassword() || !n.isEnabled()) {
      done("Focus a regular text field first");
      return;
    }
    CharSequence prior = n.isShowingHintText() ? null : n.getText();
    Bundle b = new Bundle();
    b.putCharSequence(
        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
        (prior == null || prior.length() == 0 ? "" : prior + " ") + text);
    done(
        n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b)
            ? "Text entered"
            : "Field does not support dictation");
  }

  void askTap(String label, AccessibilityNodeInfo node) {
    reset();
    target = node;
    request = new Request("tap", label, "");
    if (label.matches("(?i)send|send message|send sms|పంపు|भेजें|அனுப்பு")) {
      preview = messageText(node);
      if (preview == null) {
        done("Check the messaging app and draft");
        return;
      }
      ask("send", "Check the recipient and draft in your chat\nSay Confirm send or Cancel");
    } else ask("tap", "Select “" + label + "”?\nSay Confirm tap");
  }

  String messageText(AccessibilityNodeInfo button) {
    String pkg = String.valueOf(button.getPackageName());
    if (!pkg.equals("com.whatsapp")
        && !pkg.equals("com.whatsapp.w4b")
        && !pkg.equals(android.provider.Telephony.Sms.getDefaultSmsPackage(p))) return null;
    AccessibilityNodeInfo r = root();
    if (r == null || r.getWindowId() != button.getWindowId()) return null;
    String body = null;
    for (AccessibilityNodeInfo n : nodes(r)) {
      if (!n.isEditable()
          || !n.isVisibleToUser()
          || n.isShowingHintText()
          || n.getText() == null
          || n.getText().length() == 0) continue;
      if (body != null) return null;
      body = n.getText().toString();
    }
    return body;
  }

  List<AccessibilityNodeInfo> nodes(AccessibilityNodeInfo r) {
    List<AccessibilityNodeInfo> list = new ArrayList<>();
    ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
    q.add(r);
    while (!q.isEmpty()) {
      if (list.size() >= 600) return Collections.emptyList();
      AccessibilityNodeInfo n = q.remove();
      if (n.isPassword()) continue;
      list.add(n);
      for (int i = 0; i < n.getChildCount(); i++) {
        AccessibilityNodeInfo c = n.getChild(i);
        if (c != null) q.add(c);
      }
    }
    return list;
  }

  AccessibilityNodeInfo clickable(AccessibilityNodeInfo n) {
    for (int i = 0; i < 4 && n != null && !n.isClickable(); i++) n = n.getParent();
    return n != null && n.isClickable() && n.isEnabled() && n.isVisibleToUser() ? n : null;
  }

  void listButtons() {
    AccessibilityNodeInfo r = root();
    if (r == null) {
      done("No accessible window");
      return;
    }
    options = new ArrayList<>();
    buttons = new ArrayList<>();
    for (AccessibilityNodeInfo n : nodes(r)) {
      if (!n.isVisibleToUser() || n.isEditable() || !n.isEnabled()) continue;
      CharSequence t = n.getContentDescription();
      if (t == null || t.length() == 0) t = n.getText();
      if (t == null || t.length() == 0 || t.length() > 60) continue;
      AccessibilityNodeInfo b = clickable(n);
      if (b == null || buttons.contains(b)) continue;
      buttons.add(b);
      options.add(t.toString().trim());
    }
    if (options.isEmpty()) {
      done("No labelled buttons found");
      return;
    }
    showPage();
  }

  void showPage() {
    StringBuilder b = new StringBuilder("Say Option one");
    if (options.size() > 5) b.append("  ·  Next page");
    for (int j = 0; j < 5 && page * 5 + j < options.size(); j++)
      b.append("\n").append(j + 1).append("    ").append(options.get(page * 5 + j));
    ask("buttons", b.toString());
  }

  AccessibilityNodeInfo find(String label) {
    AccessibilityNodeInfo r = root(), match = null;
    if (r == null) return null;
    for (AccessibilityNodeInfo n : nodes(r)) {
      if (!n.isVisibleToUser() || !n.isEnabled()) continue;
      CharSequence t = n.getText(), d = n.getContentDescription();
      if (!(t != null && label.equalsIgnoreCase(t.toString().trim())
          || d != null && label.equalsIgnoreCase(d.toString().trim()))) continue;
      n = clickable(n);
      if (n == null) continue;
      if (match != null && !match.equals(n)) return null;
      match = n;
    }
    return match;
  }
}
