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

  Phone(Panel panel) {
    p = panel;
  }

  void reset() {
    token++;
    ui.removeCallbacksAndMessages(null);
    stage = "";
    number = "";
    request = null;
    options = null;
    target = null;
    if (p.board != null) p.board.setVisibility(8);
  }

  void done(String message) {
    reset();
    p.status.setText(message);
  }

  void ask(String step, String message) {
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
    if (!stage.isEmpty() && SystemClock.elapsedRealtime() > deadline) reset();
    if (!stage.isEmpty()
        && s.matches("cancel|never mind|no|forget it|cancel call|cancel message")) {
      done("Cancelled");
      return true;
    }
    if (p.getSystemService(KeyguardManager.class).isKeyguardLocked()) {
      reset();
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
    Request next = Request.parse(raw);
    if (stage.equals("body")
        && (next == null || next.kind.equals("type"))
        && new Commands(raw).action.equals("help")) {
      draft(next == null ? raw : next.body);
      return true;
    }
    if (next == null) {
      if (!stage.isEmpty()) reset();
      return false;
    }
    reset();
    request = next;
    if (next.kind.equals("type")) {
      type(next.body);
      return true;
    }
    if (next.kind.equals("tap")) {
      target = find(next.name);
      if (target == null) done("Need one visible button with that exact name");
      else ask("tap", "Select “" + next.name + "”?\nSay Confirm tap");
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
    ask("lookup", "Looking for " + next.name);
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
      ask("body", "Message for " + request.name + "\nWhat should I type?");
      return;
    }
    draft(request.body);
  }

  void draft(String text) {
    if (request.kind.equals("sms")) {
      launch(
          new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null))
              .putExtra("sms_body", text),
          "Review in Messages, then tap Send");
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
      done("Review in WhatsApp, then tap Send");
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

  AccessibilityNodeInfo find(String label) {
    AccessibilityNodeInfo r = root(), match = null;
    if (r == null) return null;
    ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
    q.add(r);
    int count = 0;
    while (!q.isEmpty()) {
      if (++count > 600) return null;
      AccessibilityNodeInfo n = q.remove();
      if (n.isPassword()) continue;
      for (int i = 0; i < n.getChildCount(); i++) {
        AccessibilityNodeInfo child = n.getChild(i);
        if (child != null) q.add(child);
      }
      if (!n.isVisibleToUser() || !n.isEnabled()) continue;
      CharSequence t = n.getText(), d = n.getContentDescription();
      if (!(t != null && label.equalsIgnoreCase(t.toString().trim())
          || d != null && label.equalsIgnoreCase(d.toString().trim()))) continue;
      for (int i = 0; i < 4 && n != null && !n.isClickable(); i++) n = n.getParent();
      if (n == null || !n.isClickable() || !n.isVisibleToUser() || !n.isEnabled()) continue;
      if (match != null && !match.equals(n)) return null;
      match = n;
    }
    return match;
  }
}
