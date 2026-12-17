package android.view.accessibility;

import java.util.*;

public class AccessibilityNodeInfo {
  public static final int ACTION_CLICK = 16, FOCUS_INPUT = 1, ACTION_SET_TEXT = 2097152;
  public static final String ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE = "value";
  public List<AccessibilityNodeInfo> children = new ArrayList<>();
  public String text;
  public boolean password, editable, button;
  public int clicks;

  public AccessibilityNodeInfo(String t, boolean b) {
    text = t;
    button = b;
  }

  public int getChildCount() {
    return children.size();
  }

  public AccessibilityNodeInfo getChild(int i) {
    return children.get(i);
  }

  public AccessibilityNodeInfo getParent() {
    return null;
  }

  public String getText() {
    return text;
  }

  public String getContentDescription() {
    return null;
  }

  public String getPackageName() {
    return "com.whatsapp";
  }

  public int getWindowId() {
    return 1;
  }

  public boolean isEditable() {
    return editable;
  }

  public boolean isPassword() {
    return password;
  }

  public boolean isClickable() {
    return button;
  }

  public boolean isVisibleToUser() {
    return true;
  }

  public boolean isEnabled() {
    return true;
  }

  public boolean isShowingHintText() {
    return false;
  }

  public boolean performAction(int action) {
    if (action != ACTION_CLICK) return false;
    clicks++;
    return true;
  }

  public AccessibilityNodeInfo findFocus(int kind) {
    for (AccessibilityNodeInfo n : children) if (n.editable) return n;
    return null;
  }

  public boolean performAction(int action, android.os.Bundle b) {
    if (action != ACTION_SET_TEXT) return false;
    text = b.value;
    return true;
  }
}
