package in.mace.epass;

import android.app.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import java.io.*;
import java.net.*;
import java.util.*;
import java.text.SimpleDateFormat;
import org.json.*;

public class MainActivity extends Activity {
  static final String URL_ = "https://khgrjyhxmnvbsndpilzw.supabase.co";
  static final String KEY = "sb_publishable_H4JXke0zggQeQoHFNjN7CQ_k8GasrXg";
  static final int NAVY = Color.rgb(11,27,51), GOLD = Color.rgb(212,160,23);
  String token, uid;
  LinearLayout box;

  interface Done { void ok(String s) throws Exception; }

  @Override public void onCreate(Bundle b) { super.onCreate(b); loginScreen(); }

  void screen(String title) {
    ScrollView s = new ScrollView(this);
    s.setFitsSystemWindows(true);
    box = new LinearLayout(this);
    box.setOrientation(1);
    box.setPadding(48,48,48,48);
    s.addView(box);
    setContentView(s);
    text("MACE · E-Pass", 26, NAVY);
    text(title, 18, GOLD);
  }
  TextView text(String t, int size, int color) {
    TextView v = new TextView(this);
    v.setText(t); v.setTextSize(size); v.setTextColor(color); v.setPadding(0,12,0,12);
    box.addView(v); return v;
  }
  EditText field(String hint, int type) {
    EditText e = new EditText(this);
    e.setHint(hint); e.setInputType(type); box.addView(e); return e;
  }
  EditText field(String hint) { return field(hint, 1); }
  Button button(String t, Runnable r) {
    Button v = new Button(this);
    v.setText(t); v.setAllCaps(false); v.setTextColor(Color.WHITE);
    GradientDrawable g = new GradientDrawable(); g.setColor(NAVY); g.setCornerRadius(24);
    v.setBackground(g);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.topMargin = 24;
    box.addView(v,p); v.setOnClickListener(x -> r.run()); return v;
  }
  static String val(EditText e) { return e.getText().toString().trim(); }
  void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
  static JSONObject json(String... kv) {
    JSONObject o = new JSONObject();
    try { for (int i=0;i<kv.length;i+=2) o.put(kv[i],kv[i+1]); } catch (JSONException e) {}
    return o;
  }

  void call(String method, String path, JSONObject body, Done done) {
    new Thread(() -> {
      try {
        HttpURLConnection c = (HttpURLConnection) new URL(URL_+path).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(15000); c.setReadTimeout(15000);
        c.setRequestProperty("apikey", KEY);
        if (token != null) c.setRequestProperty("Authorization","Bearer "+token);
        if (body != null) {
          c.setDoOutput(true);
          c.setRequestProperty("Content-Type","application/json");
          c.getOutputStream().write(body.toString().getBytes("UTF-8"));
        }
        int code = c.getResponseCode();
        InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (in != null) { byte[] buf = new byte[4096]; int n; while ((n=in.read(buf))>0) out.write(buf,0,n); }
        String res = out.toString("UTF-8");
        runOnUiThread(() -> {
          try {
            if (code < 400) done.ok(res);
            else {
              JSONObject e = new JSONObject(res);
              toast(e.optString("msg", e.optString("message", e.optString("error_description","Error "+code))));
            }
          } catch (Exception x) { toast("Error: "+x.getMessage()); }
        });
      } catch (Exception x) { runOnUiThread(() -> toast("Network error")); }
    }).start();
  }

  void loginScreen() {
    token = null; screen("Sign In");
    EditText em = field("Email",33), pw = field("Password",129);
    button("Sign In", () -> call("POST","/auth/v1/token?grant_type=password", json("email",val(em),"password",val(pw)), s -> {
      JSONObject o = new JSONObject(s);
      token = o.getString("access_token"); uid = o.getJSONObject("user").getString("id");
      home();
    }));
    button("Create student account", this::signupScreen);
    button("Forgot password", () -> call("POST","/auth/v1/recover", json("email",val(em)), s -> toast("Check your email")));
  }

  void signupScreen() {
    screen("Student Sign Up");
    EditText name = field("Full name"), reg = field("Register number"), dept = field("Department (e.g. CSE)"),
      cls = field("Class (e.g. S6A)"), ph = field("Phone",3), em = field("Email",33), pw = field("Password (6+ characters)",129);
    button("Sign Up", () -> {
      JSONObject body = json("email",val(em),"password",val(pw));
      try { body.put("data", json("full_name",val(name),"reg_no",val(reg),"dept",val(dept).toUpperCase(),"class_name",val(cls).toUpperCase(),"phone",val(ph))); } catch (JSONException e) {}
      call("POST","/auth/v1/signup", body, s -> { toast("Account created. Confirm your email, then sign in."); loginScreen(); });
    });
    button("Back", this::loginScreen);
  }

  void home() {
    call("GET","/rest/v1/profiles?select=*&id=eq."+uid, null, s -> {
      JSONObject p = new JSONArray(s).getJSONObject(0);
      if (!p.getBoolean("active")) { toast("Account disabled"); loginScreen(); return; }
      String role = p.getString("role");
      screen(p.getString("full_name")+" · "+role.toUpperCase());
      button("Refresh", this::home);
      button("Logout", this::loginScreen);
      if (role.equals("student")) student(p);
      else if (role.equals("advisor") || role.equals("hod")) staff(role);
      else if (role.equals("security")) security();
      else text("Admin screen is not built yet",16,NAVY);
      notices();
    });
  }

  void student(JSONObject p) {
    text(p.optString("reg_no")+" | "+p.optString("dept")+" | "+p.optString("class_name"),16,NAVY);
    EditText why = field("Reason for the pass");
    button("Request new pass (leaving now)", () -> {
      SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US);
      call("POST","/rest/v1/rpc/request_pass", json("p_reason",val(why),"p_leave",f.format(new Date())), s -> home());
    });
    text("Pass history",20,NAVY);
    LinearLayout list = box;
    call("GET","/rest/v1/gate_passes?select=*&student_id=eq."+uid+"&order=created_at.desc", null, s -> {
      JSONArray a = new JSONArray(s);
      for (int i=0;i<a.length();i++) {
        JSONObject g = a.getJSONObject(i);
        TextView v = new TextView(this);
        v.setText(g.getString("code")+"  "+g.getString("status")+"\n"+g.getString("reason")+(g.isNull("reject_reason")?"":"\nRejected: "+g.getString("reject_reason")));
        v.setTextSize(16); v.setPadding(0,20,0,20); v.setTextIsSelectable(true);
        list.addView(v);
      }
    });
  }

  void staff(String role) {
    text("Pending requests",20,NAVY);
    String st = role.equals("hod") ? "pending_hod" : "pending_advisor";
    call("GET","/rest/v1/gate_passes?select=*,student:profiles!gate_passes_student_id_fkey(full_name,reg_no)&status=eq."+st, null, s -> {
      JSONArray a = new JSONArray(s);
      if (a.length()==0) text("No pending requests",16,NAVY);
      for (int i=0;i<a.length();i++) {
        JSONObject g = a.getJSONObject(i), u = g.getJSONObject("student");
        text(u.getString("full_name")+" ("+u.optString("reg_no")+")\n"+g.getString("reason"),16,NAVY);
        EditText note = field("Note (required to reject)");
        String id = g.getString("id");
        button("Accept", () -> decide(id,true,note));
        button("Reject", () -> decide(id,false,note));
      }
    });
  }
  void decide(String id, boolean yes, EditText note) {
    JSONObject b = json("p_id",id,"p_note",val(note));
    try { b.put("p_accept",yes); } catch (JSONException e) {}
    call("POST","/rest/v1/rpc/decide_pass", b, s -> home());
  }

  void security() {
    EditText code = field("Request ID (GP-XXXXXXXX)");
    button("Verify", () -> call("POST","/rest/v1/rpc/verify_pass", json("p_code",val(code)), s -> {
      JSONArray a = new JSONArray(s);
      String msg = "Not approved or not found";
      if (a.length()>0) { JSONObject g = a.getJSONObject(0); msg = "APPROVED\n"+g.getString("code")+"\n"+g.getString("full_name")+"\n"+g.optString("reg_no")+" "+g.optString("dept")+"\n"+g.getString("reason"); }
      new AlertDialog.Builder(this).setMessage(msg).setPositiveButton("OK",null).show();
    }));
  }

  void notices() {
    LinearLayout list = box;
    call("GET","/rest/v1/notifications?select=message&order=id.desc&limit=10", null, s -> {
      JSONArray a = new JSONArray(s);
      TextView v = new TextView(this);
      StringBuilder t = new StringBuilder("\nNotifications\n");
      for (int i=0;i<a.length();i++) t.append("• ").append(a.getJSONObject(i).getString("message")).append('\n');
      v.setText(t); list.addView(v);
    });
  }
}
