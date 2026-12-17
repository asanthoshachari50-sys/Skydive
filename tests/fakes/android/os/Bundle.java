package android.os;

public class Bundle {
  public String value;

  public void putCharSequence(String key, CharSequence s) {
    value = s.toString();
  }
}
