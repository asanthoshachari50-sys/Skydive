package android.net;

public class Uri {
  public String number, text;

  public static Uri fromParts(String scheme, String value, String fragment) {
    Uri u = new Uri();
    u.number = value;
    return u;
  }

  public static class Builder {
    Uri uri = new Uri();

    public Builder scheme(String s) {
      return this;
    }

    public Builder authority(String s) {
      return this;
    }

    public Builder appendQueryParameter(String key, String value) {
      if (key.equals("phone")) uri.number = value;
      else uri.text = value;
      return this;
    }

    public Uri build() {
      return uri;
    }
  }
}
