package in.mace.epass;

import android.app.*;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;

public class MainActivity extends Activity {
  static final String URL_ = "https://khgrjyhxmnvbsndpilzw.supabase.co";
  static final String KEY = "sb_publishable_H4JXke0zggQeQoHFNjN7CQ_k8GasrXg";
  static final int DARK = Color.rgb(0,18,38), NAVY = Color.rgb(0,31,58), GOLD = Color.rgb(255,184,0),
    BG = Color.rgb(247,248,252), LIGHT = Color.rgb(209,226,255), INK = Color.rgb(11,27,51), GRAY = Color.rgb(90,98,110);
  String token, uid, mainToken, mainUid, email = "", want = "student";
  JSONObject me = new JSONObject();
  JSONArray cache = new JSONArray();
  LinearLayout box, holder;
  long seen = -1; boolean logged = false; int filter = 0; String query = "";
  final Handler timer = new Handler();
  interface Done { void ok(String s) throws Exception; }
  interface Pick { void go(int i); }

  // ---------- helpers ----------
  int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density); }
  GradientDrawable shape(int color, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(r)); return g; }
  TextView tv(String t, int size, int color, boolean bold) {
    TextView v = new TextView(this); v.setText(t); v.setTextSize(size); v.setTextColor(color); if (bold) v.setTypeface(null,1); return v;
  }
  LinearLayout.LayoutParams lp(int w, int h, int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w,h); p.topMargin = dp(top); return p; }
  TextView chip(String t, int bg, int fg) { TextView v = tv(t,13,fg,true); v.setBackground(shape(bg,20)); v.setPadding(dp(12),dp(6),dp(12),dp(6)); return v; }
  LinearLayout card(LinearLayout p, int color) {
    LinearLayout c = new LinearLayout(this); c.setOrientation(1); c.setBackground(shape(color,22)); c.setElevation(dp(3));
    c.setPadding(dp(18),dp(16),dp(18),dp(16)); p.addView(c, lp(-1,-2,14)); c.setAlpha(0); c.animate().alpha(1).setDuration(300); return c;
  }
  LinearLayout card(int color) { return card(box, color); }
  Button btn(LinearLayout p, String t, int bg, Runnable r) {
    Button b = new Button(this); b.setText(t); b.setAllCaps(false); b.setTextColor(bg == Color.WHITE ? INK : Color.WHITE); b.setBackground(shape(bg,24));
    p.addView(b, lp(-1,-2,10)); b.setOnClickListener(x -> r.run()); return b;
  }
  Button button(String t, Runnable r) { return btn(box, t, NAVY, r); }
  TextView text(String t, int size, int color) { TextView v = tv(t,size,color,false); v.setPadding(0,dp(8),0,dp(8)); box.addView(v); return v; }
  EditText field(String hint, int type) {
    EditText e = new EditText(this); e.setHint(hint); e.setInputType(type); e.setBackground(shape(Color.WHITE,16)); e.setPadding(dp(14),dp(14),dp(14),dp(14));
    box.addView(e, lp(-1,-2,12)); return e;
  }
  EditText field(String hint) { return field(hint, 1); }
  static String val(EditText e) { return e.getText().toString().trim(); }
  static String s(JSONObject o, String k) { return o.isNull(k) ? "" : o.optString(k); }
  void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
  void alert(String title, String msg) { new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK",null).show(); }
  static JSONObject json(String... kv) {
    JSONObject o = new JSONObject();
    try { for (int i = 0; i < kv.length; i += 2) o.put(kv[i], kv[i+1]); } catch (JSONException e) {}
    return o;
  }
  String fmt(String s) {
    if (s == null || s.isEmpty()) return "-";
    try { Date d = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse(s.replaceAll("\\.\\d+",""));
      return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(d); } catch (Exception e) { return s; }
  }
  String[] stat(JSONObject g) {
    String st = s(g,"status");
    if (st.equals("approved")) {
      if (!s(g,"in_at").isEmpty()) return new String[]{"🏠 IN (Returned)","g"};
      if (!s(g,"out_at").isEmpty()) return new String[]{"🚶 OUT (Outside)","p"};
      return new String[]{"✔ Approved","g"};
    }
    if (st.equals("pending_advisor")) return new String[]{"⏳ With Advisor","a"};
    if (st.equals("pending_hod")) return new String[]{"⏳ With HOD","a"};
    if (st.equals("rejected")) return new String[]{"✖ Rejected","r"};
    return new String[]{"⊘ Cancelled","x"};
  }
  int kind(String k) {
    return k.equals("g") ? Color.rgb(214,247,222) : k.equals("p") ? Color.rgb(222,226,252) : k.equals("a") ? Color.rgb(255,240,200)
      : k.equals("r") ? Color.rgb(255,222,222) : Color.rgb(228,228,235);
  }
  ImageView qr(String t) {
    ImageView v = new ImageView(this);
    try {
      BitMatrix m = new QRCodeWriter().encode(t, BarcodeFormat.QR_CODE, 400, 400);
      Bitmap b = Bitmap.createBitmap(400,400,Bitmap.Config.RGB_565);
      for (int x = 0; x < 400; x++) for (int y = 0; y < 400; y++) b.setPixel(x,y, m.get(x,y) ? Color.BLACK : Color.WHITE);
      v.setImageBitmap(b);
    } catch (Exception e) {}
    return v;
  }
  ImageView logo(int size) {
    ImageView im = new ImageView(this);
    int id = getResources().getIdentifier("logo","drawable",getPackageName());
    if (id != 0) im.setImageResource(id);
    im.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size))); return im;
  }

  // ---------- network ----------
  void call(String method, String path, JSONObject body, Done done) {
    new Thread(() -> {
      try {
        HttpURLConnection c = (HttpURLConnection) new URL(URL_+path).openConnection();
        c.setRequestMethod(method); c.setConnectTimeout(15000); c.setReadTimeout(15000);
        c.setRequestProperty("apikey", KEY);
        if (token != null) c.setRequestProperty("Authorization","Bearer "+token);
        if (body != null) { c.setDoOutput(true); c.setRequestProperty("Content-Type","application/json"); c.getOutputStream().write(body.toString().getBytes("UTF-8")); }
        int code = c.getResponseCode();
        InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (in != null) { byte[] buf = new byte[4096]; int n; while ((n = in.read(buf)) > 0) out.write(buf,0,n); }
        String res = out.toString("UTF-8");
        runOnUiThread(() -> {
          try {
            if (code < 400) done.ok(res);
            else { JSONObject e = new JSONObject(res); toast(e.optString("msg", e.optString("message", e.optString("error_description","Error "+code)))); }
          } catch (Exception x) { toast("Error: "+x.getMessage()); }
        });
      } catch (Exception x) { runOnUiThread(() -> toast("Network error")); }
    }).start();
  }
  void rpc(String fn, JSONObject body, Done d) { call("POST","/rest/v1/rpc/"+fn, body, d); }

  // ---------- notifications ----------
  final Runnable poll = new Runnable() { public void run() {
    if (token == null) return;
    call("GET","/rest/v1/notifications?select=id,message&order=id.desc&limit=1", null, r -> {
      JSONArray a = new JSONArray(r);
      long id = a.length() > 0 ? a.getJSONObject(0).getLong("id") : 0;
      if (seen >= 0 && id > seen) push(a.getJSONObject(0).getString("message"));
      seen = id;
    });
    timer.postDelayed(this, 10000);
  }};
  void push(String m) {
    NotificationManager n = getSystemService(NotificationManager.class);
    Notification.Builder b;
    if (Build.VERSION.SDK_INT >= 26) { n.createNotificationChannel(new NotificationChannel("p","Gate pass",NotificationManager.IMPORTANCE_HIGH)); b = new Notification.Builder(this,"p"); }
    else b = new Notification.Builder(this);
    n.notify((int)seen+1, b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("E-Pass").setContentText(m).setAutoCancel(true).build());
  }
  void notices() {
    call("GET","/rest/v1/notifications?select=message,created_at&order=id.desc&limit=20", null, r -> {
      JSONArray a = new JSONArray(r); StringBuilder t = new StringBuilder();
      for (int i = 0; i < a.length(); i++) t.append("• ").append(a.getJSONObject(i).getString("message")).append("\n\n");
      alert("Notifications", a.length() == 0 ? "No notifications yet" : t.toString());
      call("PATCH","/rest/v1/notifications?is_read=eq.false", json("is_read","true").put("is_read",true), x -> {});
    });
  }

  // ---------- startup / auth ----------
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
    splash();
  }
  void splash() {
    LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setGravity(Gravity.CENTER); l.setBackgroundColor(DARK);
    l.addView(logo(170));
    String[] t = {"E-Pass","Muslim Association College of Engineering","Venjaramoodu","Gate Pass & Student Movement System"};
    for (int i = 0; i < 4; i++) {
      TextView v = tv(t[i], i==0?40:16, i==2?GOLD:Color.WHITE, i==0); v.setGravity(Gravity.CENTER); v.setPadding(dp(12),dp(10),dp(12),0); l.addView(v);
      v.setAlpha(0); v.animate().alpha(1).setStartDelay(350*i).setDuration(500);
    }
    l.addView(new ProgressBar(this));
    setContentView(l);
    timer.postDelayed(() -> {
      if (getIntent().getData() != null) { onNewIntent(getIntent()); return; }
      String rt = getPreferences(0).getString("rt",null);
      authScreen(false);
      if (rt != null) call("POST","/auth/v1/token?grant_type=refresh_token", json("refresh_token",rt), r -> signedIn(new JSONObject(r)));
    }, 2500);
  }
  void screen(String title) {
    ScrollView sv = new ScrollView(this); sv.setFitsSystemWindows(true); sv.setBackgroundColor(BG);
    box = new LinearLayout(this); box.setOrientation(1); box.setPadding(dp(16),dp(16),dp(16),dp(24)); sv.addView(box); setContentView(sv);
    LinearLayout h = new LinearLayout(this); h.setOrientation(1); h.setGravity(Gravity.CENTER); h.setPadding(dp(16),dp(28),dp(16),dp(28)); h.setBackground(shape(DARK,32));
    h.addView(logo(110));
    TextView a = tv("E-Pass",30,Color.WHITE,true), b = tv("Muslim Association College of Engineering",14,Color.WHITE,false), c = tv("Venjaramoodu",14,GOLD,false), d = tv(title,17,Color.WHITE,true);
    for (TextView v : new TextView[]{a,b,c,d}) { v.setGravity(Gravity.CENTER); v.setPadding(0,dp(4),0,0); h.addView(v); }
    box.addView(h); box.setAlpha(0); box.animate().alpha(1).setDuration(350);
  }
  void authScreen(boolean create) {
    token = null; timer.removeCallbacks(poll); screen(create ? "Register Portal Account" : "Welcome Back");
    LinearLayout tabs = new LinearLayout(this); tabs.setPadding(0,dp(14),0,0);
    for (boolean c : new boolean[]{false,true}) {
      Button b = new Button(this); b.setText(c ? "Create Account" : "Sign In"); b.setAllCaps(false);
      b.setTextColor(c==create ? Color.WHITE : INK); b.setBackground(shape(c==create ? NAVY : Color.WHITE,20));
      b.setOnClickListener(x -> authScreen(c)); tabs.addView(b, new LinearLayout.LayoutParams(0,-2,1));
    }
    box.addView(tabs);
    EditText name = create ? field("Full Name") : null, em = field("Email Address",33), pw = field("Password (6+ characters)",129);
    button(create ? "Create Account" : "Sign In with Email", () -> {
      JSONObject body = json("email",val(em),"password",val(pw));
      if (create) try { body.put("data", json("full_name",val(name))); } catch (JSONException e) {}
      call("POST", create ? "/auth/v1/signup" : "/auth/v1/token?grant_type=password", body, r -> signedIn(new JSONObject(r)));
    });
    btn(box,"Continue with Google",Color.WHITE,() -> startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(URL_+"/auth/v1/authorize?provider=google&redirect_to=epass://login"))));
    if (!create) btn(box,"Forgot password",Color.WHITE,() -> call("POST","/auth/v1/recover", json("email",val(em)), r -> toast("Check your email")));
  }
  void signedIn(JSONObject o) throws JSONException {
    token = mainToken = o.getString("access_token");
    JSONObject u = o.getJSONObject("user"); uid = mainUid = u.getString("id"); email = u.optString("email");
    getPreferences(0).edit().putString("rt", o.getString("refresh_token")).apply();
    roleScreen();
  }
  void logout() { getPreferences(0).edit().clear().apply(); mainToken = null; authScreen(false); }
  @Override protected void onNewIntent(Intent in) {
    super.onNewIntent(in);
    android.net.Uri d = in.getData();
    if (d == null || d.getFragment() == null) return;
    android.net.Uri q = android.net.Uri.parse("x://y?"+d.getEncodedFragment());
    String at = q.getQueryParameter("access_token"), rt = q.getQueryParameter("refresh_token");
    if (at == null || rt == null) return;
    token = at;
    call("GET","/auth/v1/user", null, r -> signedIn(json("access_token",at,"refresh_token",rt).put("user",new JSONObject(r))));
  }
  void profile(Done d) { call("GET","/rest/v1/profiles?select=*&id=eq."+uid, null, r -> d.ok(new JSONArray(r).getJSONObject(0).toString())); }

  // ---------- roles ----------
  void roleScreen() {
    timer.removeCallbacks(poll); token = mainToken; uid = mainUid; logged = false;
    profile(j -> {
      JSONObject p = new JSONObject(j);
      screen("Select Your Role to Continue");
      LinearLayout u = card(Color.WHITE);
      u.addView(tv(p.optString("full_name")+"   ✔ VERIFIED",18,INK,true)); u.addView(tv(email,14,GRAY,false));
      btn(u,"Logout",Color.rgb(200,60,60),this::logout);
      String[][] r = {{"student","🎓  Student","Create & track gate passes, view digital seals & QR codes"},{"advisor","📋  Staff Advisor","Review and verify department student requests"},
        {"hod","🏛  Head of Department (HOD)","Final academic sanction & digital authorization"},{"security","🛡  Security Personnel","Gate checkpoint, OUT/IN tracking & printing"},
        {"admin","🔑  Master Administrator","Privileged admin access"}};
      for (String[] x : r) {
        LinearLayout c = card(Color.WHITE); c.addView(tv(x[1],18,INK,true)); c.addView(tv(x[2],14,GRAY,false));
        c.setOnClickListener(v -> { if (x[0].equals("admin")) adminLogin(); else enter(x[0]); });
      }
    });
  }
  void enter(String key) {
    want = key;
    profile(j -> {
      JSONObject p = new JSONObject(j);
      boolean fresh = p.getString("role").equals("student") && p.isNull("reg_no") && p.isNull("requested_role");
      if (fresh) details(key);
      else if (key.equals("student")) openPortal();
      else if (p.optString("requested_role").equals(key) && p.getString("role").equals("student")) toast("Waiting for admin approval");
      else staffLogin(key);
    });
  }
  Spinner pick(String label, String[] items) {
    text(label,14,GRAY);
    Spinner sp = new Spinner(this); sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items));
    sp.setBackground(shape(Color.WHITE,16)); box.addView(sp); return sp;
  }
  void details(String key) {
    call("GET","/rest/v1/departments?select=name&order=name", null, r -> {
      JSONArray a = new JSONArray(r); String[] ds = new String[a.length()];
      for (int i = 0; i < ds.length; i++) ds[i] = a.getJSONObject(i).getString("name");
      screen(key.equals("student") ? "Student Registration (one time)" : "Staff Registration");
      EditText name = field("Full Name"), id = field(key.equals("student") ? "Register Number" : "Staff ID"), ph = field("Phone Number",3);
      name.setText(me.optString("full_name"));
      Spinner dept = pick("Department",ds), sem = pick("Semester",new String[]{"S1","S2","S3","S4","S5","S6","S7","S8"}), div = pick("Division",new String[]{"A","B","C"});
      button("Register", () -> rpc("complete_profile", json("p_role",key,"p_id",val(id),"p_name",val(name),"p_phone",val(ph),
        "p_dept",""+dept.getSelectedItem(),"p_class",""+sem.getSelectedItem()+div.getSelectedItem()), x -> { toast(key.equals("student") ? "Registered" : "Sent for admin approval"); roleScreen(); }));
      btn(box,"Back",Color.WHITE,this::roleScreen);
    });
  }
  void staffLogin(String key) {
    rpc("list_staff", json("p_role",key), r -> {
      JSONArray a = new JSONArray(r);
      screen(key.toUpperCase()+" Portal Login");
      if (a.length() == 0) text("No approved accounts yet",16,INK);
      else {
        String[] names = new String[a.length()];
        for (int i = 0; i < names.length; i++) names[i] = a.getJSONObject(i).getString("full_name")+" · "+a.getJSONObject(i).optString("dept");
        Spinner who = pick("Select Your Account Name",names);
        EditText pw = field("Individual Password",129);
        button("Sign In", () -> call("POST","/auth/v1/token?grant_type=password", json("email",a.optJSONObject(who.getSelectedItemPosition()).optString("email"),"password",val(pw)), t -> {
          JSONObject o = new JSONObject(t); token = o.getString("access_token"); uid = o.getJSONObject("user").getString("id"); openPortal();
        }));
      }
      btn(box,"Back",Color.WHITE,this::roleScreen);
    });
  }
  void adminLogin() {
    want = "admin"; screen("Privileged Access");
    EditText pw = field("Master Administrator Password",129);
    button("Authenticate Master Admin", () -> call("POST","/auth/v1/token?grant_type=password", json("email","admin@epass.mace","password",val(pw)), t -> {
      JSONObject o = new JSONObject(t); token = o.getString("access_token"); uid = o.getJSONObject("user").getString("id"); openPortal();
    }));
    btn(box,"Back",Color.WHITE,this::roleScreen);
  }
  void openPortal() {
    profile(j -> {
      me = new JSONObject(j); String r = me.getString("role");
      if (!me.getBoolean("active")) { toast("Account disabled"); logout(); return; }
      if (!r.equals(want)) { toast("This account is not registered as "+want); roleScreen(); return; }
      if (!logged) { logged = true; rpc("log_event", json("p_event","LOGIN","p_detail",r,"p_device",Build.MODEL), x -> {}); }
      seen = -1; timer.removeCallbacks(poll); poll.run(); filter = 0; query = "";
      if (r.equals("student")) studentHome(0); else if (r.equals("security")) securityHome(0); else if (r.equals("admin")) adminHome(0); else staffHome(0);
    });
  }

  // ---------- dashboard frame ----------
  void dash(String portal, String[] tabs, int sel, Pick pick) {
    LinearLayout root = new LinearLayout(this); root.setOrientation(1); root.setBackgroundColor(BG); root.setFitsSystemWindows(true);
    LinearLayout h = new LinearLayout(this); h.setOrientation(1); h.setBackground(shape(DARK,28)); h.setPadding(dp(16),dp(14),dp(16),dp(14));
    LinearLayout r1 = new LinearLayout(this); r1.setGravity(Gravity.CENTER_VERTICAL);
    r1.addView(logo(56));
    LinearLayout col = new LinearLayout(this); col.setOrientation(1); col.setPadding(dp(10),0,0,0);
    col.addView(tv("E-Pass",22,Color.WHITE,true)); col.addView(tv("Muslim Association College of Engineering",11,Color.WHITE,false)); col.addView(tv("Venjaramoodu",11,GOLD,false));
    r1.addView(col, new LinearLayout.LayoutParams(0,-2,1));
    TextView bell = tv("🔔",22,Color.WHITE,false); bell.setPadding(dp(8),0,dp(8),0); bell.setOnClickListener(x -> notices());
    TextView out = tv("⏻",22,Color.rgb(255,150,150),false); out.setOnClickListener(x -> roleScreen());
    r1.addView(bell); r1.addView(out); h.addView(r1);
    LinearLayout r2 = new LinearLayout(this); r2.setGravity(Gravity.CENTER_VERTICAL); r2.setPadding(0,dp(10),0,0);
    r2.addView(tv(portal,17,Color.WHITE,true), new LinearLayout.LayoutParams(0,-2,1));
    r2.addView(chip("👤 "+me.optString("full_name"),Color.rgb(45,60,80),Color.WHITE)); h.addView(r2);
    root.addView(h);
    ScrollView sv = new ScrollView(this); box = new LinearLayout(this); box.setOrientation(1); box.setPadding(dp(16),dp(4),dp(16),dp(16)); sv.addView(box);
    root.addView(sv, new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout nav = new LinearLayout(this); nav.setBackgroundColor(Color.WHITE); nav.setElevation(dp(8)); nav.setPadding(0,dp(6),0,dp(6));
    for (int i = 0; i < tabs.length; i++) {
      int k = i; TextView t = tv(tabs[i],12,i==sel?INK:GRAY,i==sel); t.setGravity(Gravity.CENTER); t.setPadding(dp(4),dp(10),dp(4),dp(10));
      if (i == sel) t.setBackground(shape(LIGHT,20));
      t.setOnClickListener(x -> pick.go(k)); nav.addView(t, new LinearLayout.LayoutParams(0,-2,1));
    }
    root.addView(nav); setContentView(root);
    call("GET","/rest/v1/notifications?select=id&is_read=eq.false", null, q -> { int n = new JSONArray(q).length(); if (n > 0) bell.setText("🔔 "+n); });
  }
  LinearLayout passCard(LinearLayout p, JSONObject g, boolean cancelable) {
    LinearLayout c = card(p, Color.WHITE); LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL);
    top.addView(tv(s(g,"code"),17,INK,true), new LinearLayout.LayoutParams(0,-2,1));
    String[] st = stat(g); top.addView(chip(st[0],kind(st[1]),INK)); c.addView(top);
    c.addView(tv(s(g,"reason")+" · "+fmt(s(g,"leave_at")),14,GRAY,false));
    if (!s(g,"reject_reason").isEmpty()) c.addView(tv("Advisor note: "+s(g,"reject_reason"),13,GRAY,false));
    if (cancelable && s(g,"status").startsWith("pending")) c.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage("Cancel this pass request?")
      .setPositiveButton("Cancel pass",(d,w) -> rpc("cancel_pass", json("p_id",s(g,"id")), x -> studentHome(1))).setNegativeButton("Keep",null).show());
    return c;
  }

  // ---------- student ----------
  void studentHome(int tab) {
    dash("Student Dashboard", new String[]{"🏠 Home","🎫 My Passes","➕ Request"}, tab, i -> { if (i == 2) requestDialog(); else studentHome(i); });
    final LinearLayout b = box;
    if (tab == 0) {
      LinearLayout c = card(Color.WHITE);
      LinearLayout t = new LinearLayout(this); t.setGravity(Gravity.CENTER_VERTICAL);
      t.addView(tv("STUDENT PROFILE",12,Color.rgb(0,90,200),true), new LinearLayout.LayoutParams(0,-2,1));
      t.addView(chip(me.optString("class_name"),Color.rgb(228,228,235),INK)); c.addView(t);
      c.addView(tv(me.optString("full_name"),24,INK,true)); c.addView(tv(me.optString("reg_no")+"   •   "+me.optString("dept")+" Dept",15,GRAY,false));
    }
    call("GET","/rest/v1/gate_passes?select=*&student_id=eq."+uid+"&order=created_at.desc", null, r -> {
      if (b != box) return;
      JSONArray a = new JSONArray(r);
      if (tab == 0) {
        JSONObject act = null;
        for (int i = 0; i < a.length() && act == null; i++) { JSONObject g = a.getJSONObject(i); if (s(g,"status").equals("approved") && s(g,"in_at").isEmpty()) act = g; }
        if (act != null) {
          LinearLayout c = card(NAVY); String[] st = stat(act);
          LinearLayout t = new LinearLayout(this); t.setGravity(Gravity.CENTER_VERTICAL);
          t.addView(tv("ACTIVE GATE PASS",12,GOLD,true), new LinearLayout.LayoutParams(0,-2,1)); t.addView(chip(st[0],kind(st[1]),INK)); c.addView(t);
          c.addView(tv(s(act,"code"),26,Color.WHITE,true)); c.addView(tv(s(act,"reason"),14,Color.WHITE,false));
          c.addView(tv("DEPARTURE (OUT)",11,LIGHT,false)); c.addView(tv(fmt(s(act,"leave_at")),16,Color.WHITE,true));
          c.addView(tv("EXPECTED IN",11,LIGHT,false)); c.addView(tv(fmt(s(act,"return_at")),16,Color.WHITE,true));
          LinearLayout w = card(c, Color.WHITE);
          LinearLayout seal = new LinearLayout(this); seal.setGravity(Gravity.CENTER_VERTICAL); seal.setPadding(dp(10),dp(10),dp(10),dp(10));
          GradientDrawable sd = shape(Color.rgb(255,248,214),16); sd.setStroke(dp(2),GOLD); seal.setBackground(sd);
          seal.addView(logo(64));
          LinearLayout sc = new LinearLayout(this); sc.setOrientation(1); sc.setPadding(dp(10),0,0,0);
          sc.addView(tv("✔ MACE OFFICIAL DIGITAL SEAL",13,INK,true)); sc.addView(tv("Muslim Association College of Engineering",12,INK,false));
          sc.addView(tv("Venjaramoodu, Trivandrum · Digitally Sanctioned",11,GRAY,false)); seal.addView(sc); w.addView(seal);
          ImageView q = qr(s(act,"code")); w.addView(q, lp(dp(220),dp(220),12)); q.setLayoutParams(lp(dp(220),dp(220),12));
        } else { LinearLayout c = card(Color.WHITE); c.addView(tv("No active gate pass",16,INK,true)); c.addView(tv("Tap ➕ Request to create a new pass.",14,GRAY,false)); }
        LinearLayout q2 = card(Color.WHITE); q2.addView(tv("Recent Activity",18,INK,true));
        for (int i = 0; i < Math.min(3,a.length()); i++) passCard(b, a.getJSONObject(i), true);
      } else {
        text("All Gate Passes",20,INK);
        if (a.length() == 0) text("No passes yet",14,GRAY);
        for (int i = 0; i < a.length(); i++) passCard(b, a.getJSONObject(i), true);
      }
    });
  }
  LinearLayout when(Calendar c) {
    LinearLayout r = new LinearLayout(this); Button d = new Button(this), t = new Button(this);
    SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.US), tf = new SimpleDateFormat("HH:mm", Locale.US);
    d.setText(df.format(c.getTime())); t.setText(tf.format(c.getTime()));
    d.setOnClickListener(x -> new DatePickerDialog(this,(v,y,m,dd) -> { c.set(y,m,dd); d.setText(df.format(c.getTime())); }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show());
    t.setOnClickListener(x -> new TimePickerDialog(this,(v,h,mi) -> { c.set(Calendar.HOUR_OF_DAY,h); c.set(Calendar.MINUTE,mi); t.setText(tf.format(c.getTime())); }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show());
    r.addView(d, new LinearLayout.LayoutParams(0,-2,1)); r.addView(t, new LinearLayout.LayoutParams(0,-2,1)); return r;
  }
  void requestDialog() {
    LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setPadding(dp(20),dp(16),dp(20),dp(8));
    Spinner why = new Spinner(this); why.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
      new String[]{"Medical / Doctor Appointment","Family Emergency","Home Visit","Personal Work","Academic / Official","Other"}));
    EditText rem = new EditText(this); rem.setHint("Detailed Purpose / Remarks");
    Calendar outC = Calendar.getInstance(), inC = Calendar.getInstance(); inC.add(Calendar.HOUR_OF_DAY,6);
    l.addView(tv("Request Gate Pass",20,INK,true)); l.addView(tv("Reason for Gate Pass",13,GRAY,false)); l.addView(why); l.addView(rem);
    l.addView(tv("Departure Schedule (OUT)",13,GRAY,false)); l.addView(when(outC)); l.addView(tv("Expected Return (IN)",13,GRAY,false)); l.addView(when(inC));
    Button go = new Button(this); go.setText("Submit Request"); go.setAllCaps(false); go.setTextColor(Color.WHITE); go.setBackground(shape(Color.rgb(0,86,210),24));
    l.addView(go, lp(-1,-2,14));
    AlertDialog d = new AlertDialog.Builder(this).setView(l).create(); d.show();
    go.setOnClickListener(x -> {
      SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);
      String reason = ""+why.getSelectedItem()+(val(rem).isEmpty() ? "" : " · "+val(rem));
      rpc("request_pass", json("p_reason",reason,"p_leave",f.format(outC.getTime()),"p_return",f.format(inC.getTime())), r -> { d.dismiss(); studentHome(1); });
    });
  }

  // ---------- advisor / HOD ----------
  void staffHome(int tab) {
    boolean adv = me.optString("role").equals("advisor");
    dash(adv ? "Staff Advisor Portal" : "HOD Executive Portal", adv ? new String[]{"📋 Pass Requests","👥 Dept Students"} : new String[]{"📋 Pass Requests"}, tab, i -> staffHome(i));
    final LinearLayout b = box;
    if (tab == 1) { studentsList(); return; }
    call("GET","/rest/v1/gate_passes?select=*,student:profiles!gate_passes_student_id_fkey(full_name,reg_no,dept,class_name)&order=created_at.desc", null, r -> {
      if (b != box) return;
      cache = new JSONArray(r); String ps = adv ? "pending_advisor" : "pending_hod"; int pend = 0;
      for (int i = 0; i < cache.length(); i++) if (s(cache.getJSONObject(i),"status").equals(ps)) pend++;
      LinearLayout c = card(NAVY);
      c.addView(tv(adv ? "ASSIGNED BATCH OVERVIEW" : "DEPARTMENT GATE PASS SANCTION",12,GOLD,true));
      c.addView(tv(adv ? me.optJSONArray("advisor_batches").join(", ").replace("\"","") : me.optString("dept")+" Department",20,Color.WHITE,true));
      c.addView(tv("PENDING REVIEW: "+pend+" Requests   |   TOTAL: "+cache.length()+" Passes",13,LIGHT,false));
      EditText e = new EditText(this); e.setHint("🔍 Search Requests"); e.setBackground(shape(Color.WHITE,16)); e.setPadding(dp(14),dp(12),dp(14),dp(12)); b.addView(e, lp(-1,-2,14));
      e.addTextChangedListener(new android.text.TextWatcher() {
        public void beforeTextChanged(CharSequence q, int i1, int i2, int i3) {}
        public void onTextChanged(CharSequence q, int i1, int i2, int i3) { query = q.toString().toLowerCase(); renderStaff(); }
        public void afterTextChanged(android.text.Editable q) {}
      });
      holder = new LinearLayout(this); holder.setOrientation(1); b.addView(holder); renderStaff();
    });
  }
  void renderStaff() {
    try {
      holder.removeAllViews(); boolean adv = me.optString("role").equals("advisor"); String ps = adv ? "pending_advisor" : "pending_hod";
      String[] lb = {"Pending","All","Approved","Rejected"}; LinearLayout row = new LinearLayout(this); row.setPadding(0,dp(10),0,0);
      for (int i = 0; i < 4; i++) {
        int k = i; TextView ch = chip(lb[i], filter==i ? INK : Color.WHITE, filter==i ? Color.WHITE : INK);
        ch.setOnClickListener(x -> { filter = k; renderStaff(); }); LinearLayout.LayoutParams p = lp(-2,-2,0); p.rightMargin = dp(8); row.addView(ch,p);
      }
      holder.addView(row); int shown = 0;
      for (int i = 0; i < cache.length(); i++) {
        JSONObject g = cache.getJSONObject(i), st = g.getJSONObject("student"); String sv = s(g,"status");
        boolean ok = filter==1 || (filter==0 && sv.equals(ps)) || (filter==2 && (adv ? sv.equals("pending_hod") || sv.equals("approved") : sv.equals("approved"))) || (filter==3 && sv.equals("rejected"));
        if (!ok || !(s(st,"full_name")+s(st,"reg_no")+s(g,"code")).toLowerCase().contains(query)) continue;
        shown++; LinearLayout c = card(holder, Color.WHITE);
        c.addView(tv(s(st,"full_name"),17,INK,true)); c.addView(tv(s(st,"reg_no")+" · "+s(st,"dept")+" "+s(st,"class_name"),13,GRAY,false));
        c.addView(tv(s(g,"reason")+" · "+fmt(s(g,"leave_at")),14,INK,false));
        if (sv.equals(ps)) {
          EditText note = new EditText(this); note.setHint("Note (required to reject)"); c.addView(note);
          LinearLayout br = new LinearLayout(this); String id = s(g,"id");
          Button a1 = new Button(this), a2 = new Button(this); a1.setText("Accept"); a2.setText("Reject"); a1.setAllCaps(false); a2.setAllCaps(false);
          a1.setTextColor(Color.WHITE); a2.setTextColor(Color.WHITE); a1.setBackground(shape(Color.rgb(20,130,70),20)); a2.setBackground(shape(Color.rgb(200,60,60),20));
          a1.setOnClickListener(x -> decide(id,true,note)); a2.setOnClickListener(x -> decide(id,false,note));
          br.addView(a1,new LinearLayout.LayoutParams(0,-2,1)); br.addView(a2,new LinearLayout.LayoutParams(0,-2,1)); c.addView(br);
        } else { String[] sx = stat(g); c.addView(chip(sx[0],kind(sx[1]),INK)); if (!s(g,"reject_reason").isEmpty()) c.addView(tv("Note: "+s(g,"reject_reason"),13,GRAY,false)); }
      }
      if (shown == 0) { LinearLayout c = card(holder, Color.WHITE); c.addView(tv("No Gate Pass Requests",17,INK,true)); c.addView(tv("No student requests found in this category.",14,GRAY,false)); }
    } catch (Exception e) { toast("Error: "+e.getMessage()); }
  }
  void decide(String id, boolean yes, EditText note) {
    JSONObject b = json("p_id",id,"p_note",val(note)); try { b.put("p_accept",yes); } catch (JSONException e) {}
    rpc("decide_pass", b, r -> staffHome(0));
  }
  void studentsList() {
    final LinearLayout b = box;
    LinearLayout c = card(NAVY); c.addView(tv("DEPARTMENT STUDENTS ROSTER",12,GOLD,true));
    btn(c,"+ Add another batch",LIGHT,() -> {
      EditText e = new EditText(this); e.setHint("e.g. CSE-S4-A");
      new AlertDialog.Builder(this).setTitle("Add batch").setView(e).setPositiveButton("Add",(d,w) -> rpc("add_batch", json("p_batch",val(e)),
        r -> profile(j -> { me = new JSONObject(j); staffHome(1); }))).setNegativeButton("Cancel",null).show();
    });
    call("GET","/rest/v1/profiles?select=*&role=eq.student&order=full_name", null, r -> {
      if (b != box) return;
      JSONArray a = new JSONArray(r), bt = me.optJSONArray("advisor_batches"); List<String> mine = new ArrayList<>();
      for (int i = 0; i < bt.length(); i++) mine.add(bt.getString(i));
      for (int i = 0; i < a.length(); i++) {
        JSONObject s = a.getJSONObject(i); String cn = s(s,"class_name"); if (cn.length() < 3 || s(s,"reg_no").isEmpty()) continue;
        if (!mine.contains(s(s,"dept")+"-"+cn.substring(0,2)+"-"+cn.substring(2))) continue;
        LinearLayout k = card(b, Color.WHITE); k.addView(tv(s(s,"full_name"),17,INK,true));
        k.addView(tv("ID: "+s(s,"reg_no")+" · Dept: "+s(s,"dept"),13,GRAY,false)); k.addView(tv("Semester: "+cn.substring(0,2)+" · Division: "+cn.substring(2),13,Color.rgb(0,90,200),true));
      }
    });
  }

  // ---------- security ----------
  void securityHome(int tab) {
    dash("Security Gate Checkpoint", new String[]{"📷 Scanner & Lookup","🎫 Active Passes","📒 Gate Log"}, tab, this::securityHome);
    final LinearLayout b = box;
    if (tab == 0) {
      LinearLayout c = card(Color.WHITE); c.addView(tv("Quick Verification",19,INK,true));
      c.addView(tv("Camera QR scanning comes next. For now type the pass number.",13,GRAY,false));
      EditText e = new EditText(this); e.setHint("QR Token / Pass # (GP-XXXXXXXX)"); c.addView(e);
      btn(c,"✔ Verify & Record",NAVY,() -> verify(val(e)));
    } else {
      rpc(tab == 1 ? "active_passes" : "gate_log", new JSONObject(), r -> {
        if (b != box) return;
        JSONArray a = new JSONArray(r); if (a.length() == 0) text("Nothing here yet",14,GRAY);
        for (int i = 0; i < a.length(); i++) {
          JSONObject g = a.getJSONObject(i); LinearLayout c = card(b, Color.WHITE);
          c.addView(tv(s(g,"full_name"),17,INK,true)); c.addView(tv(s(g,"reg_no")+" · "+s(g,"dept"),13,GRAY,false));
          c.addView(tv("Pass: "+s(g,"code")+(s(g,"reason").isEmpty() ? "" : " ("+s(g,"reason")+")"),14,INK,false));
          if (tab == 1) {
            c.addView(tv("Scheduled: "+fmt(s(g,"leave_at")),13,GRAY,false));
            String code = s(g,"code"); btn(c,"👁 Preview & Confirm",NAVY,() -> verify(code)); btn(c,"🖨 Print (printer setup pending)",Color.WHITE,() -> toast("Printer setup comes next"));
          } else c.addView(tv("OUT: "+fmt(s(g,"out_at"))+"   IN: "+fmt(s(g,"in_at")),13,GRAY,false));
        }
      });
    }
  }
  void verify(String code) {
    rpc("verify_pass", json("p_code",code), r -> {
      JSONArray a = new JSONArray(r);
      if (a.length() == 0) { alert("Not valid","Pass not found or not approved."); return; }
      JSONObject g = a.getJSONObject(0);
      new AlertDialog.Builder(this).setTitle("✔ APPROVED").setMessage(s(g,"code")+"\n"+s(g,"full_name")+"\n"+s(g,"reg_no")+" · "+s(g,"dept")+" "+s(g,"class_name")+"\n"+s(g,"reason"))
        .setPositiveButton("Confirm OUT / IN",(d,w) -> rpc("mark_movement", json("p_code",s(g,"code")), m -> { toast("Recorded: "+m.replace("\"","")); securityHome(1); }))
        .setNegativeButton("Cancel",null).show();
    });
  }

  // ---------- admin ----------
  void adminHome(int tab) {
    dash("Master Administrator", new String[]{"👥 Staff / Teachers","🎓 Students","📜 Audit Logs"}, tab, this::adminHome);
    final LinearLayout b = box;
    call("GET", tab == 2 ? "/rest/v1/audit_logs?select=*&order=id.desc&limit=100" : "/rest/v1/profiles?select=*&order=full_name", null, r -> {
      if (b != box) return;
      JSONArray a = new JSONArray(r);
      if (tab == 2) {
        LinearLayout h = card(NAVY); h.addView(tv("CENTRAL AUDIT TRAIL",12,GOLD,true)); h.addView(tv(a.length()+" recent events",20,Color.WHITE,true));
        for (int i = 0; i < a.length(); i++) {
          JSONObject g = a.getJSONObject(i); LinearLayout c = card(b, Color.WHITE);
          c.addView(tv(s(g,"event")+"   "+fmt(s(g,"created_at")),15,INK,true)); c.addView(tv("Actor: "+s(g,"user_name")+" ("+s(g,"role")+")",13,GRAY,false)); c.addView(tv("Device: "+s(g,"device"),12,GRAY,false));
        }
        return;
      }
      for (int i = 0; i < a.length(); i++) {
        JSONObject p = a.getJSONObject(i); String role = s(p,"role"), req = s(p,"requested_role"), id = s(p,"id");
        boolean staff = !role.equals("student") && !role.equals("admin"), pending = role.equals("student") && !req.isEmpty();
        if (tab == 0 ? !(staff || pending) : !(role.equals("student") && req.isEmpty() && !s(p,"reg_no").isEmpty())) continue;
        LinearLayout c = card(b, Color.WHITE); c.addView(tv(s(p,"full_name"),17,INK,true));
        c.addView(tv((pending ? "wants "+req : role)+" · "+s(p,"dept")+" "+s(p,"class_name")+" · "+s(p,"reg_no"),13,GRAY,false)); c.addView(tv("📞 "+s(p,"phone"),13,GRAY,false));
        if (pending) btn(c,"Approve as "+req,NAVY,() -> call("PATCH","/rest/v1/profiles?id=eq."+id, json("role",req), x -> adminHome(tab)));
        else {
          boolean on = p.optBoolean("active",true);
          btn(c, on ? "Disable account" : "Enable account", on ? Color.rgb(200,60,60) : Color.rgb(20,130,70), () -> { JSONObject u = new JSONObject(); try { u.put("active",!on); } catch (JSONException e) {} call("PATCH","/rest/v1/profiles?id=eq."+id, u, x -> adminHome(tab)); });
        }
      }
    });
  }
}
