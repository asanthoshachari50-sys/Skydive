package sky.mobile;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.speech.*;
import android.view.*;
import android.widget.*;
import java.util.*;

class UI {
  static int dp(Context c, int n) {
    return Math.round(n * c.getResources().getDisplayMetrics().density);
  }

  static GradientDrawable bg(int color) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(1000);
    return d;
  }

  static TextView label(Context c, String s, int size, int color) {
    TextView t = new TextView(c);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setGravity(17);
    return t;
  }

  static TextView button(Context c, String s, View.OnClickListener l) {
    TextView t = label(c, s, 15, Color.WHITE);
    t.setBackground(bg(0xff191b23));
    t.setPadding(dp(c, 16), 0, dp(c, 16), 0);
    t.setMinHeight(dp(c, 48));
    t.setOnClickListener(l);
    return t;
  }

  static String lang(Context c) {
    return c.getSharedPreferences("sky", 0).getString("voice", "en-IN");
  }
}
