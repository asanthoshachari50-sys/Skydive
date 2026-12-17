package android.content;

import android.net.Uri;

public class Intent {
  public static final String ACTION_CALL = "call",
      ACTION_DIAL = "dial",
      ACTION_VIEW = "view",
      ACTION_SENDTO = "sms";
  public static final int FLAG_ACTIVITY_NEW_TASK = 1;
  public String action, body, pkg;
  public Uri uri;

  public Intent(String a, Uri u) {
    action = a;
    uri = u;
  }

  public Intent setPackage(String p) {
    pkg = p;
    return this;
  }

  public Intent putExtra(String key, String text) {
    body = text;
    return this;
  }

  public Intent addFlags(int flags) {
    return this;
  }
}
