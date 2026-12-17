package sky.mobile;

import org.json.*;

public class BrainTest {
  static int checks;

  static void check(boolean b) {
    if (!b) throw new AssertionError();
    checks++;
  }

  static JSONObject step(String a, String v, String b) throws Exception {
    return new JSONObject().put("action", a).put("value", v).put("body", b);
  }

  static Brain.Response response(String answer, JSONObject... steps) throws Exception {
    JSONArray list = new JSONArray();
    for (JSONObject s : steps) list.put(s);
    return new Brain.Response(new JSONObject().put("answer", answer).put("steps", list));
  }

  static void reject(String a, JSONObject... list) {
    try {
      response(a, list);
      throw new AssertionError("Accepted invalid response");
    } catch (Exception ok) {
      checks++;
    }
  }

  public static void main(String[] args) throws Exception {
    String q = "పాటలు play chey \"jazz\"";
    JSONObject data = Brain.payload(q);
    check(
        data.getJSONArray("contents")
            .getJSONObject(0)
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
            .equals(q));
    check(!data.toString().contains("x-goog-api-key"));
    check(
        data.getJSONObject("generationConfig")
                .getJSONObject("responseSchema")
                .getJSONObject("properties")
                .getJSONObject("steps")
                .getInt("maxItems")
            == 4);
    JSONObject home = step("home", "", ""), draft = step("wa", "Amma", "I will arrive soon");
    check(response("", home, draft).plan.steps.size() == 2);
    check(response("Hello").plan.steps.isEmpty());
    reject("");
    reject("Already done", home);
    reject("", draft, home);
    reject("", step("confirm send", "", ""));
    reject("", step("tap", "Send", ""));
    reject("", home, home, home, home, home);
    reject("", step("volume", "-1", ""));
    reject("", new JSONObject().put("action", "home"));
    System.out.println(checks + " AI payload and response checks passed");
  }
}
