package com.orangeoffer.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String BASE = "https://services.orange.eg";
    private static final String CHANNEL = "MobinilAndMe";
    private static final int ORANGE = Color.rgb(255,121,0);
    private static final int BG = Color.rgb(250,248,246);
    private static final int INK = Color.rgb(38,38,38);
    private static final int MUTED = Color.rgb(125,125,125);

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private LinearLayout root, content, actions;
    private TextView title, subtitle, stepLabel;
    private EditText phoneInput, passwordInput, channelInput;
    private String phone, accessToken, channelPassword;
    private JSONArray offers = new JSONArray(), appGroups = new JSONArray();
    private int step = 0, offerIndex = -1, validityIndex = -1, quotaIndex = -1;
    private JSONObject selectedOffer, selectedLayer, selectedDetail;
    private boolean busy = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        showLogin();
    }

    private int dp(float n) {
        return (int)(n * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(16));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setGravity(Gravity.RIGHT);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void baseScreen(String heading, String desc) {
        root = column();
        root.setBackgroundColor(BG);
        root.setPadding(dp(20), dp(20), dp(20), dp(16));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("orange", 27, ORANGE, true);
        brand.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        top.addView(brand, new LinearLayout.LayoutParams(0, dp(48), 1));
        TextView tag = text("DESIGN YOUR OFFER", 10, MUTED, true);
        tag.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        top.addView(tag);
        root.addView(top);

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(235,229,223));
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, dp(1));
        dl.bottomMargin = dp(24);
        root.addView(divider, dl);

        stepLabel = text("ORANGE • عروضك على مزاجك", 11, ORANGE, true);
        root.addView(stepLabel);
        title = text(heading, 25, INK, true);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2);
        tl.topMargin = dp(5);
        root.addView(title, tl);
        subtitle = text(desc, 13, MUTED, false);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(4);
        sl.bottomMargin = dp(20);
        root.addView(subtitle, sl);

        ScrollView scroll = new ScrollView(this);
        content = column();
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = dp(16);
        root.addView(actions, al);
        setContentView(root);
    }

    private void addField(String label, EditText input) {
        TextView l = text(label, 13, INK, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(14);
        lp.bottomMargin = dp(6);
        content.addView(l, lp);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setPadding(dp(14), 0, dp(14), 0);
        input.setTextDirection(View.TEXT_DIRECTION_LTR);
        input.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        input.setBackground(shape(Color.WHITE, Color.rgb(232,226,220)));
        content.addView(input, new LinearLayout.LayoutParams(-1, dp(52)));
    }

    private EditText edit(String hint, boolean secret) {
        EditText e = new EditText(this);
        e.setHint(hint);
        if (secret) e.setInputType(129);
        return e;
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTextColor(primary ? Color.WHITE : INK);
        b.setBackground(shape(primary ? ORANGE : Color.rgb(241,237,233), 0));
        return b;
    }

    private void addButtonRow(Button left, Button right) {
        actions.removeAllViews();
        if (left != null) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(50), 1);
            p.rightMargin = dp(8);
            actions.addView(left, p);
        }
        if (right != null) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(50), 1);
            if (left != null) p.leftMargin = dp(8);
            actions.addView(right, p);
        }
    }

    private void showLogin() {
        baseScreen("اختار عرضك بطريقتك", "سجّل الدخول لتحميل العروض المتاحة على خطك.");
        TextView info = text("بيانات الدخول تُستخدم لإتمام طلب API ولا تُحفظ في ملفات التطبيق.", 12, MUTED, false);
        info.setBackground(shape(Color.WHITE, Color.rgb(240,234,228)));
        info.setPadding(dp(14), dp(14), dp(14), dp(14));
        content.addView(info);
        phoneInput = edit("01xxxxxxxxx", false);
        phoneInput.setInputType(3);
        addField("رقم الهاتف", phoneInput);
        passwordInput = edit("كلمة مرور Orange", true);
        addField("كلمة مرور Orange", passwordInput);
        channelInput = edit("كلمة مرور القناة", true);
        addField("كلمة مرور القناة", channelInput);
        Button login = button("تسجيل الدخول وتحميل العروض  ←", true);
        addButtonRow(null, login);
        login.setOnClickListener(v -> doLogin());
    }

    private void doLogin() {
        phone = phoneInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        channelPassword = channelInput.getText().toString();
        if (!phone.matches("\\d{11}") || password.isEmpty() || channelPassword.isEmpty()) {
            message("تأكد من رقم الهاتف وكلمة المرور وكلمة مرور القناة.");
            return;
        }
        setBusy(true, "جاري تسجيل الدخول وتحميل العروض...");
        worker.execute(() -> {
            try {
                accessToken = login(phone, password, channelPassword);
                JSONObject data = inquire(phone, password, accessToken, channelPassword);
                JSONArray eligible = data.optJSONObject("EligibleOffers") == null
                    ? new JSONArray()
                    : data.optJSONObject("EligibleOffers").optJSONArray("Offers");
                if (eligible == null || eligible.length() == 0) throw new Exception("لا توجد عروض متاحة.");
                offers = eligible;
                appGroups = data.optJSONArray("ApplicationFamilyGroups");
                if (appGroups == null) appGroups = new JSONArray();
                runOnUiThread(() -> {
                    passwordInput.setText("");
                    setBusy(false, null);
                    step = 0; offerIndex = validityIndex = quotaIndex = -1;
                    showWizard();
                });
            } catch (Exception ex) {
                runOnUiThread(() -> { setBusy(false, null); message(ex.getMessage()); });
            }
        });
    }

    private JSONObject post(String path, JSONObject payload, boolean login, String token) throws Exception {
        URL url = new URL(BASE + path);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(30000);
        c.setReadTimeout(30000);
        c.setDoOutput(true);
        c.setRequestProperty("User-Agent", login ? "okhttp/4.10.0" : "okhttp/4.12.0");
        c.setRequestProperty("Connection", "Keep-Alive");
        c.setRequestProperty("Accept-Encoding", "gzip");
        c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        if (!login) {
            c.setRequestProperty("IsAndroid", "true");
            c.setRequestProperty("OsVersion", "16");
            c.setRequestProperty("AppVersion", "10.4.3");
            c.setRequestProperty("isEasyLogin", "true");
            c.setRequestProperty("Token", token);
        }
        byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
        c.getOutputStream().write(bytes);
        int status = c.getResponseCode();
        InputStream stream = status >= 400 ? c.getErrorStream() : c.getInputStream();
        String body = "";
        if (stream != null) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096]; int n;
            while ((n = stream.read(buf)) != -1) out.write(buf, 0, n);
            body = out.toString("UTF-8");
            stream.close();
        }
        c.disconnect();
        if (status != 200) throw new Exception("استجابة Orange: HTTP " + status + "\n" + body.substring(0, Math.min(450, body.length())));
        try {
            return new JSONObject(body);
        } catch (JSONException e) {
            if (body.contains("Request Rejected") || body.contains("Support ID")) {
                throw new Exception("بوابة حماية Orange رفضت الطلب. لم يتم تجاوز الحماية.\n" + body.replaceAll("<[^>]*>", " ").trim().substring(0, Math.min(350, body.replaceAll("<[^>]*>", " ").trim().length())));
            }
            throw new Exception("السيرفر لم يُرجع JSON صالحاً.");
        }
    }

    private String login(String number, String password, String channelPass) throws Exception {
        JSONObject channel = new JSONObject();
        channel.put("ChannelName", CHANNEL);
        channel.put("Password", channelPass);
        JSONObject p = new JSONObject();
        p.put("appVersion", "9.0.1");
        p.put("channel", channel);
        p.put("dialNumber", number);
        p.put("isAndroid", true);
        p.put("lang", "ar");
        p.put("password", password);
        JSONObject data = post("/SignIn.svc/SignInUser", p, true, null);
        JSONObject result = data.optJSONObject("SignInUserResult");
        String token = result == null ? null : result.optString("AccessToken", "");
        if (token == null || token.isEmpty()) throw new Exception("لم يتم العثور على AccessToken.");
        return token;
    }

    private JSONObject inquire(String number, String password, String token, String channelPass) throws Exception {
        JSONObject p = new JSONObject();
        p.put("ChannelName", CHANNEL);
        p.put("ChannelPassword", channelPass);
        p.put("Dial", number);
        p.put("Language", "ar");
        p.put("Password", password);
        JSONObject data = post("/APIs/Promotions/api/DesignYourOffer/Inquire", p, false, token);
        if (data.optInt("ErrorCode", -1) != 0) throw new Exception(data.optString("ErrorDescription", "تعذر تحميل العروض."));
        return data;
    }

    private void setBusy(boolean value, String message) {
        busy = value;
        if (value) {
            content.removeAllViews();
            ProgressBar bar = new ProgressBar(this);
            content.addView(bar);
            TextView t = text(message, 14, MUTED, false);
            t.setGravity(Gravity.CENTER);
            content.addView(t);
            actions.removeAllViews();
        }
    }

    private void showWizard() {
        if (step == 0) renderTypes();
        else if (step == 1) renderValidities();
        else if (step == 2) renderQuotas();
        else renderReview();
    }

    private JSONObject currentOffer() { return offers.optJSONObject(offerIndex); }
    private JSONArray currentLayers() { return currentOffer().optJSONArray("ValidityLayerItems"); }
    private JSONObject currentLayer() { return currentLayers().optJSONObject(validityIndex); }
    private JSONArray currentDetails() { return currentLayer().optJSONArray("OfferDetailsItems"); }

    private void card(String titleText, String desc, boolean chosen, Runnable action) {
        LinearLayout box = column();
        box.setPadding(dp(16), dp(15), dp(16), dp(15));
        box.setBackground(shape(chosen ? Color.rgb(255,248,242) : Color.WHITE,
            chosen ? ORANGE : Color.rgb(235,229,223)));
        TextView t = text(titleText, 16, INK, true);
        TextView s = text(desc, 12, MUTED, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(4);
        box.addView(t); box.addView(s, sp);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(10);
        content.addView(box, p);
        box.setOnClickListener(v -> action.run());
    }

    private void renderTypes() {
        baseScreen("اختار نوع العرض", "الخطوة 1 من 4 • اختار النوع المناسب ليك.");
        for (int i=0;i<offers.length();i++) {
            final int index=i;
            JSONObject o=offers.optJSONObject(i);
            card(o.optString("OfferTypeTitle","عرض"), "اضغط لاختيار هذا النوع", offerIndex==i, () -> {
                offerIndex=index; validityIndex=-1; quotaIndex=-1; step=1; showWizard();
            });
        }
        Button exit=button("تسجيل الخروج",false);
        addButtonRow(null,exit);
        exit.setOnClickListener(v -> showLogin());
    }

    private void renderValidities() {
        baseScreen("حدد مدة الصلاحية", "الخطوة 2 من 4 • " + currentOffer().optString("OfferTypeTitle"));
        JSONArray layers=currentLayers();
        for(int i=0;i<layers.length();i++){
            final int index=i; JSONObject l=layers.optJSONObject(i);
            JSONObject vi=l.optJSONObject("ValidityItem"); if(vi==null)vi=new JSONObject();
            String label=vi.optString("Validity","") + " " + vi.optString("Title","");
            JSONArray details=l.optJSONArray("OfferDetailsItems");
            card(label, (details==null?0:details.length())+" اختيارات كمية متاحة", validityIndex==i, () -> {
                validityIndex=index;quotaIndex=-1;step=2;showWizard();
            });
        }
        Button back=button("رجوع",false); Button exit=button("إلغاء",true);
        addButtonRow(back,exit);
        back.setOnClickListener(v->{step=0;showWizard();});
        exit.setOnClickListener(v->showLogin());
    }

    private void renderQuotas() {
        JSONObject vi=currentLayer().optJSONObject("ValidityItem"); if(vi==null)vi=new JSONObject();
        baseScreen("اختار الكمية", "الخطوة 3 من 4 • "+vi.optString("Validity","")+" "+vi.optString("Title",""));
        JSONArray details=currentDetails();
        for(int i=0;i<details.length();i++){
            final int index=i; JSONObject d=details.optJSONObject(i);
            String extra=d.isNull("ExtraQuota")?"غير متاح":d.optString("ExtraQuota");
            String price=d.optString("DiscountedPrice", d.optString("Price","—"));
            if(price.equals("null")||price.isEmpty())price=d.optString("Price","—");
            String unit=d.optString("PriceUnitOfMeasurement","جنيه");
            String desc="إضافي: "+extra+"   •   السعر: "+price+" "+unit;
            card("الكمية: "+d.optString("Quota"),desc,quotaIndex==i,()->{
                quotaIndex=index;step=3;showWizard();
            });
        }
        Button back=button("رجوع",false); Button exit=button("إلغاء",true);
        addButtonRow(back,exit);
        back.setOnClickListener(v->{step=1;showWizard();});
        exit.setOnClickListener(v->showLogin());
    }

    private void renderReview() {
        selectedOffer=currentOffer();
        selectedLayer=currentLayer();
        selectedDetail=currentDetails().optJSONObject(quotaIndex);
        JSONObject vi=selectedLayer.optJSONObject("ValidityItem"); if(vi==null)vi=new JSONObject();
        String extra=selectedDetail.isNull("ExtraQuota")?"غير متاح":selectedDetail.optString("ExtraQuota");
        String price=selectedDetail.optString("DiscountedPrice",selectedDetail.optString("Price","—"));
        if(price.equals("null")||price.isEmpty())price=selectedDetail.optString("Price","—");
        String unit=selectedDetail.optString("PriceUnitOfMeasurement","جنيه");
        baseScreen("مراجعة العرض", "الخطوة 4 من 4 • راجع البيانات قبل التفعيل.");
        addSummary("نوع العرض",selectedOffer.optString("OfferTypeTitle"));
        addSummary("مدة الصلاحية",vi.optString("Validity")+" "+vi.optString("Title"));
        addSummary("الكمية",selectedDetail.optString("Quota"));
        addSummary("الوحدات الإضافية",extra);
        addSummary("السعر",price+" "+unit);
        TextView note=text("لن يتم إرسال طلب التفعيل إلا بعد إدخال كلمة المرور وتأكيد العملية.",12,MUTED,false);
        note.setPadding(0,dp(16),0,dp(8));content.addView(note);
        Button back=button("تعديل الاختيار",false); Button confirm=button("متابعة للتأكيد  ←",true);
        addButtonRow(back,confirm);
        back.setOnClickListener(v->{step=2;showWizard();});
        confirm.setOnClickListener(v->confirmRedeem());
    }

    private void addSummary(String label,String value) {
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14),dp(14),dp(14),dp(14));
        row.setBackground(shape(Color.WHITE,Color.rgb(237,231,225)));
        TextView l=text(label,13,MUTED,false); l.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        TextView val=text(value,14,INK,true); val.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
        row.addView(l,new LinearLayout.LayoutParams(0,-2,1));
        row.addView(val);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);
        content.addView(row,p);
    }

    private void confirmRedeem() {
        EditText pass=edit("كلمة مرور التفعيل",true);
        LinearLayout box=column();box.setPadding(dp(8),dp(4),dp(8),dp(4));
        box.addView(text("أدخل كلمة مرور التفعيل، ثم أكد إرسال الطلب.",13,INK,false));
        box.addView(pass);
        new AlertDialog.Builder(this).setTitle("تأكيد طلب التفعيل")
            .setView(box)
            .setNegativeButton("رجوع", (d,w)->{})
            .setPositiveButton("متابعة", (d,w)->{
                String redeemPass=pass.getText().toString();
                if(redeemPass.isEmpty()){message("أدخل كلمة مرور التفعيل.");return;}
                new AlertDialog.Builder(this)
                    .setTitle("تأكيد نهائي")
                    .setMessage("هل أنت متأكد من إرسال طلب التفعيل إلى Orange؟")
                    .setNegativeButton("لا، رجوع",(dd,ww)->{})
                    .setPositiveButton("نعم، أرسل الطلب",(dd,ww)->sendRedeem(redeemPass))
                    .show();
            }).show();
    }

    private void sendRedeem(String redeemPass) {
        setBusy(true,"جاري إرسال طلب التفعيل...");
        worker.execute(()->{
            try{
                JSONObject p=new JSONObject();
                p.put("ApplicationId",JSONObject.NULL);
                p.put("ChannelName",CHANNEL);
                p.put("ChannelPassword",channelPassword);
                p.put("Dial",phone);
                p.put("Language","ar");
                p.put("OfferType",selectedOffer.opt("OfferTypeId"));
                p.put("OfferValidity",selectedDetail.opt("Validity"));
                if(selectedDetail.isNull("Validity")) {
                    JSONObject vi=selectedLayer.optJSONObject("ValidityItem");
                    p.put("OfferValidity",vi==null?JSONObject.NULL:vi.opt("Validity"));
                }
                p.put("Password",redeemPass);
                p.put("Quota",selectedDetail.opt("Quota"));
                JSONObject result=post("/APIs/Promotions/api/DesignYourOffer/RedeemOffer",p,false,accessToken);
                runOnUiThread(()->{
                    setBusy(false,null);
                    baseScreen("رد Orange", "تم استلام رد من السيرفر. راجع التفاصيل لتعرف نتيجة الطلب.");
                    TextView response=text(result.toString(),11,INK,false);
                    response.setTextIsSelectable(true);
                    response.setBackground(shape(Color.WHITE,Color.rgb(235,229,223)));
                    response.setPadding(dp(12),dp(12),dp(12),dp(12));
                    content.addView(response);
                    Button done=button("إنهاء",true);addButtonRow(null,done);
                    done.setOnClickListener(v->showLogin());
                });
            }catch(Exception ex){runOnUiThread(()->{setBusy(false,null);message(ex.getMessage());});}
        });
    }

    private void message(String msg) {
        new AlertDialog.Builder(this).setTitle("Orange Offer").setMessage(msg==null?"حدث خطأ غير معروف.":msg)
            .setPositiveButton("حسنًا",null).show();
    }

    @Override public void onBackPressed() {
        if(busy)return;
        if(step==3){step=2;showWizard();}
        else if(step==2){step=1;showWizard();}
        else if(step==1){step=0;showWizard();}
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        worker.shutdownNow();
    }
}
