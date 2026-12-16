package sky.mobile;

import android.content.*;
import android.content.pm.*;
import java.util.*;

final class AppList {
  final List<String> labels = new ArrayList<>();
  final List<ComponentName> ids = new ArrayList<>();
  final List<String> keys = new ArrayList<>(), aliases = new ArrayList<>();

  AppList(Context ctx) {
    PackageManager pm = ctx.getPackageManager();
    Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
    List<ResolveInfo> apps = new ArrayList<>(pm.queryIntentActivities(intent, 0));
    Map<ComponentName, String> names = new LinkedHashMap<>();
    for (ResolveInfo ri : apps) {
      ActivityInfo a = ri.activityInfo;
      if (!a.exported || !a.enabled || ctx.getPackageName().equals(a.packageName)) continue;
      ComponentName id = new ComponentName(a.packageName, a.name);
      names.put(id, ri.loadLabel(pm).toString().trim());
    }
    ids.addAll(names.keySet());
    ids.sort((a, b) -> names.get(a).compareToIgnoreCase(names.get(b)));
    for (ComponentName id : ids) {
      String label = names.get(id);
      labels.add(label);
      keys.add(Request.key(label));
      aliases.add(Everyday.appKey(label));
    }
  }

  List<Integer> matches(String name) {
    List<Integer> exact = new ArrayList<>(), alias = new ArrayList<>();
    String key = Request.key(name), alt = Everyday.appKey(name);
    for (int i = 0; i < labels.size(); i++) {
      if (keys.get(i).equals(key)) exact.add(i);
      else if (aliases.get(i).equals(alt)) alias.add(i);
    }
    return exact.isEmpty() ? alias : exact;
  }

  String launch(Context c, int n) {
    try {
      c.startActivity(
          Intent.makeMainActivity(ids.get(n))
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
      return "App opened";
    } catch (RuntimeException e) {
      return "App unavailable";
    }
  }
}
