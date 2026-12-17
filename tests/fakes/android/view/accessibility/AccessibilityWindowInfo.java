package android.view.accessibility;

public class AccessibilityWindowInfo {
  public static final int TYPE_APPLICATION = 1;
  public AccessibilityNodeInfo root;

  public int getType() {
    return TYPE_APPLICATION;
  }

  public boolean isActive() {
    return true;
  }

  public AccessibilityNodeInfo getRoot() {
    return root;
  }
}
