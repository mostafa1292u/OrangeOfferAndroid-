package com.orangeoffer.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.TranslateAnimation;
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
    // كلمة مرور القناة مضمنة حسب طلب المستخدم؛ يمكن استخراجها من APK.
    private static final String CHANNEL_PASSWORD = "ig3yh*mk5l42@oj7QAR8yF";
    private static final int ORANGE = Color.rgb(255,121,0);
    private static final int BG = Color.rgb(250,248,246);
    private static final int INK = Color.rgb(38,38,38);
    private static final int MUTED = Color.rgb(125,125,125);

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private LinearLayout root, content, actions;
    private TextView title, subtitle, stepLabel;
    private EditText phoneInput, passwordInput;
    private String phone, accessToken, channelPassword;
    private JSONArray offers = new JSONArray(), appGroups = new JSONArray();
    private int step = 0, offerIndex = -1, validityIndex = -1, quotaIndex = -1;
    private JSONObject selectedOffer, selectedLayer, selectedDetail;
    private boolean busy = false;
    private int catalogCategory = 0; // 0 وحدات، 1 ميجابايت، 2 دقائق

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
        Button login = button("تسجيل الدخول وتحميل العروض  ←", true);
        addButtonRow(null, login);
        login.setOnClickListener(v -> doLogin());
    }

    private void doLogin() {
        if (busy) return;

        phone = phoneInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        channelPassword = CHANNEL_PASSWORD;

        if (!phone.matches("\\d{11}") || password.isEmpty()) {
            markError(phoneInput);
            if (password.isEmpty()) markError(passwordInput);
            message("تأكد من كتابة رقم الهاتف المكوّن من 11 رقمًا وكلمة المرور.");
            return;
        }

        setBusy(true, "جاري تسجيل الدخول وتحميل العروض...");

        worker.execute(() -> {
            try {
                try {
                    accessToken = login(phone, password, channelPassword);
                } catch (Exception loginEx) {
                    String err = loginEx.getMessage() == null
                        ? "" : loginEx.getMessage().toLowerCase();

                    boolean invalid =
                        err.contains("401") ||
                        err.contains("unauthorized") ||
                        err.contains("login_invalid_credentials") ||
                        (err.contains("access") && err.contains("token")) ||
                        err.contains("accesstoken") ||
                        err.contains("invalid") ||
                        err.contains("password") ||
                        err.contains("dial") ||
                        err.contains("phone") ||
                        err.contains("كلمة المرور") ||
                        err.contains("رقم الهاتف");

                    runOnUiThread(() -> {
                        setBusy(false, null);

                        if (invalid) {
                            showLoginMessage(
                                "رقم الهاتف أو كلمة المرور غير صحيحة. تأكد من البيانات وحاول مرة أخرى.",
                                true
                            );
                        } else {
                            showLoginMessage(
                                "تعذر تسجيل الدخول. تحقق من اتصال الإنترنت وحاول مرة أخرى.",
                                false
                            );
                        }
                    });
                    return;
                }

                JSONObject data = inquire(phone, password, accessToken, channelPassword);

                JSONArray eligible = data.optJSONObject("EligibleOffers") == null
                    ? new JSONArray()
                    : data.optJSONObject("EligibleOffers").optJSONArray("Offers");

                if (eligible == null || eligible.length() == 0) {
                    throw new Exception("لا توجد عروض متاحة على هذا الخط حاليًا.");
                }

                offers = eligible;
                appGroups = data.optJSONArray("ApplicationFamilyGroups");
                if (appGroups == null) appGroups = new JSONArray();

                runOnUiThread(() -> {
                    passwordInput.setText("");
                    clearError(phoneInput);
                    clearError(passwordInput);
                    setBusy(false, null);
                    step = 0;
                    catalogCategory = 0;
                    offerIndex = validityIndex = quotaIndex = -1;
                    selectDefaultOfferForCategory();
                    if (offerIndex < 0) {
                        for (int c = 1; c <= 2 && offerIndex < 0; c++) {
                            catalogCategory = c;
                            selectDefaultOfferForCategory();
                        }
                    }
                    showWizard();
                });

            } catch (Exception ex) {
                runOnUiThread(() -> {
                    setBusy(false, null);
                    String error = ex.getMessage() == null
                        ? "حدث خطأ أثناء تحميل العروض." : ex.getMessage();

                    showLoginMessage("تعذر تحميل العروض: " + error, false);
                });
            }
        });
    }

    private void showLoginMessage(String error, boolean invalidCredentials) {
        showLogin();

        phoneInput.setText(phone);
        passwordInput.setText("");

        if (invalidCredentials) {
            markError(phoneInput);
            markError(passwordInput);
        }

        TextView errorText = text(error, 14, Color.rgb(190, 35, 35), true);
        errorText.setPadding(dp(8), dp(12), dp(8), dp(12));
        content.addView(errorText, 0);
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
        if (status == 401 && login) {
            throw new Exception("LOGIN_INVALID_CREDENTIALS");
        }

        if (status != 200) {
            throw new Exception("استجابة Orange: HTTP " + status + "\n"
                + body.substring(0, Math.min(450, body.length())));
        }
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
        String token = result == null ? "" : result.optString("AccessToken", "");

        if (token == null || token.trim().isEmpty()
                || token.equalsIgnoreCase("null")
                || token.equalsIgnoreCase("failed")
                || token.equalsIgnoreCase("fail")) {
            throw new Exception("LOGIN_INVALID_CREDENTIALS");
        }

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
        renderTypes();
    }

    private JSONObject currentOffer() { return offers.optJSONObject(offerIndex); }
    private JSONArray currentLayers() {
        JSONObject o = currentOffer();
        JSONArray a = o == null ? null : o.optJSONArray("ValidityLayerItems");
        return a == null ? new JSONArray() : a;
    }
    private JSONObject currentLayer() { return currentLayers().optJSONObject(validityIndex); }
    private JSONArray currentDetails() {
        JSONObject l = currentLayer();
        JSONArray a = l == null ? null : l.optJSONArray("OfferDetailsItems");
        return a == null ? new JSONArray() : a;
    }

    private void selectDefaultOfferForCategory() {
        int preferred = -1;
        int first = -1;
        for (int i = 0; i < offers.length(); i++) {
            JSONObject o = offers.optJSONObject(i);
            if (o == null || categoryOf(o) != catalogCategory) continue;
            if (first < 0) first = i;
            if (isOrangePick(o)) { preferred = i; break; }
        }
        offerIndex = preferred >= 0 ? preferred : first;
        validityIndex = 0;
        quotaIndex = 0;
        if (offerIndex >= 0) {
            JSONArray layers = currentLayers();
            if (layers.length() == 0) validityIndex = -1;
            else {
                JSONArray details = currentDetails();
                if (details.length() == 0) quotaIndex = -1;
            }
        } else {
            validityIndex = quotaIndex = -1;
        }
    }

    private void renderTypes() {
        baseScreen("اختار عرضك", "العروض المتاحة لخطك • ابدأ من الوحدات ويمكنك التبديل بين الأنواع.");

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER);
        String[] names = {"الوحدات", "الميجابايت", "الدقائق"};
        for (int i = 0; i < names.length; i++) {
            final int category = i;
            Button tab = button(names[i], catalogCategory == i);
            tab.setTextSize(12);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, dp(46), 1);
            tp.setMargins(dp(3), 0, dp(3), dp(18));
            tabs.addView(tab, tp);
            tab.setOnClickListener(v -> {
                catalogCategory = category;
                selectDefaultOfferForCategory();
                renderTypes();
            });
        }
        content.addView(tabs);

        if (offerIndex < 0 || currentOffer() == null || categoryOf(currentOffer()) != catalogCategory) {
            selectDefaultOfferForCategory();
        }

        JSONObject offer = currentOffer();
        if (offer == null) {
            TextView empty = text("لا توجد عروض من هذا النوع حاليًا.", 15, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(30), 0, dp(30));
            content.addView(empty);
            addBottomSummary(0, "—");
            Button logout = button("تسجيل الخروج", false);
            addButtonRow(null, logout);
            logout.setOnClickListener(v -> showLogin());
            return;
        }

        TextView daysTitle = text("اختيار عدد الأيام", 20, INK, true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(18);
        titleParams.bottomMargin = dp(12);
        content.addView(daysTitle, titleParams);

        JSONArray layers = currentLayers();
        LinearLayout daysStrip = new LinearLayout(this);
        daysStrip.setOrientation(LinearLayout.HORIZONTAL);
        HorizontalScrollView daysScroll = new HorizontalScrollView(this);
        daysScroll.setHorizontalScrollBarEnabled(false);
        daysScroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        daysScroll.addView(daysStrip);
        for (int i = 0; i < layers.length(); i++) {
            final int index = i;.optJSONArray("ApplicationFamilyGroups");
                if (appGroups == null) appGroups = new JSONArray();

                runOnUiThread(() -> {
                    passwordInput.setText("");
                    clearError(phoneInput);
                    clearError(passwordInput);
                    setBusy(false, null);
                    step = 0;
                    offerIndex = validityIndex = quotaIndex = -1;
                    showWizard();
                });

            } catch (Exception ex) {
                runOnUiThread(() -> {
                    setBusy(false, null);
                    String error = ex.getMessage() == null
                        ? "حدث خطأ أثناء تحميل العروض." : ex.getMessage();

                    showLoginMessage("تعذر تحميل العروض: " + error, false);
                });
            }
        });
    }

    private void showLoginMessage(String error, boolean invalidCredentials) {
        showLogin();

        phoneInput.setText(phone);
        passwordInput.setText("");

        if (invalidCredentials) {
            markError(phoneInput);
            markError(passwordInput);
        }

        TextView errorText = text(error, 14, Color.rgb(190, 35, 35), true);
        errorText.setPadding(dp(8), dp(12), dp(8), dp(12));
        content.addView(errorText, 0);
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
        if (status == 401 && login) {
            throw new Exception("LOGIN_INVALID_CREDENTIALS");
        }

        if (status != 200) {
            throw new Exception("استجابة Orange: HTTP " + status + "\n"
                + body.substring(0, Math.min(450, body.length())));
        }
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
        String token = result == null ? "" : result.optString("AccessToken", "");

        if (token == null || token.trim().isEmpty()
                || token.equalsIgnoreCase("null")
                || token.equalsIgnoreCase("failed")
                || token.equalsIgnoreCase("fail")) {
            throw new Exception("LOGIN_INVALID_CREDENTIALS");
        }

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
        baseScreen("اختار عرضك", "العروض المتاحة لخطك • ابدأ من الوحدات ويمكنك التبديل بين الأنواع.");
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER);
        String[] names = {"الوحدات", "الميجابايت", "الدقائق"};
        for (int i = 0; i < names.length; i++) {
            final int category = i;
            Button tab = button(names[i], catalogCategory == i);
            tab.setTextSize(12);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, dp(44), 1);
            tp.setMargins(dp(3), 0, dp(3), dp(12));
            tabs.addView(tab, tp);
            tab.setOnClickListener(v -> { catalogCategory = category; renderTypes(); });
        }
        content.addView(tabs);

        boolean hasOrangePicks = false;
        for (int i = 0; i < offers.length(); i++) {
            JSONObject o = offers.optJSONObject(i);
            if (o != null && isOrangePick(o) && categoryOf(o) == catalogCategory) hasOrangePicks = true;
        }
        if (hasOrangePicks) {
            TextView favTitle = text("اختيارات Orange المميزة", 17, ORANGE, true);
            LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
            fp.bottomMargin = dp(10);
            content.addView(favTitle, fp);
            for (int i = 0; i < offers.length(); i++) {
                JSONObject o = offers.optJSONObject(i);
                if (o != null && isOrangePick(o) && categoryOf(o) == catalogCategory) addCatalogOffer(o, i, true);
            }
        }

        TextView allTitle = text(hasOrangePicks ? "باقي العروض" : "العروض المتاحة", 17, INK, true);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2);
        ap.topMargin = dp(8); ap.bottomMargin = dp(10);
        content.addView(allTitle, ap);
        int count = 0;
        for (int i = 0; i < offers.length(); i++) {
            JSONObject o = offers.optJSONObject(i);
            if (o != null && categoryOf(o) == catalogCategory && !isOrangePick(o)) {
                addCatalogOffer(o, i, false); count++;
            }
        }
        if (!hasOrangePicks && count == 0) {
            TextView empty = text("لا توجد عروض من هذا النوع حاليًا.", 14, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(24), 0, dp(24));
            content.addView(empty);
        }
        Button exit=button("تسجيل الخروج",false);
        addButtonRow(null,exit);
        exit.setOnClickListener(v -> showLogin());
    }

    private int categoryOf(JSONObject offer) {
        String value = (offer.optString("OfferTypeTitle", "") + " " + offer.optString("OfferTypeName", "")).toLowerCase();
        if (value.contains("ميجا") || value.contains("ميجابايت") || value.contains("mb") || value.contains("data")) return 1;
        if (value.contains("دقيق") || value.contains("minutes") || value.contains("minute") || value.contains("voice")) return 2;
        return 0;
    }

    // تُقرأ علامات التمييز فقط إذا أرسلها API صراحةً؛ لا نخترع ترشيحات من عندنا.
    private boolean isOrangePick(JSONObject offer) {
        return offer.optBoolean("IsFavorite", false) || offer.optBoolean("IsFeatured", false)
            || offer.optBoolean("IsRecommended", false) || offer.optBoolean("IsSpecialOffer", false)
            || offer.optBoolean("IsBestOffer", false);
    }

    private void addCatalogOffer(JSONObject offer, int index, boolean featured) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(12), dp(12), dp(12));
        row.setBackground(shape(Color.WHITE, featured ? ORANGE : Color.rgb(235,229,223)));
        LinearLayout info = column();
        TextView name = text(offer.optString("OfferTypeTitle", "عرض Orange"), 15, INK, true);
        TextView desc = text(featured ? "اختيار مميز من Orange" : "اضغط لعرض تفاصيل وباقات هذا العرض", 11, MUTED, false);
        info.addView(name); info.addView(desc);
        row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = text("‹", 26, ORANGE, true);
        arrow.setGravity(Gravity.CENTER);
        row.addView(arrow, new LinearLayout.LayoutParams(dp(28), dp(36)));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.bottomMargin = dp(9);
        content.addView(row, rp);
        row.setOnClickListener(v -> {
            offerIndex = index; validityIndex = -1; quotaIndex = -1; step = 1; showWizard();
        });
    }

    private void renderValidities() {
        JSONObject offer = currentOffer();
        baseScreen("اختار عدد الأيام", "اختر مدة العرض من الاختيارات التي أرسلها سيرفر Orange.");
        TextView offerName = text(offer.optString("OfferTypeTitle", "عرض Orange"), 14, ORANGE, true);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.bottomMargin = dp(12);
        content.addView(offerName, np);

        JSONArray layers = currentLayers();
        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        horizontal.setHorizontalScrollBarEnabled(false);
        LinearLayout choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < layers.length(); i++) {
            final int index = i;
            JSONObject layer = layers.optJSONObject(i);
            if (layer == null) continue;
            JSONObject validity = layer.optJSONObject("ValidityItem");
            if (validity == null) validity = new JSONObject();
            String days = validity.optString("Validity", "");
            String titleText = validity.optString("Title", "");
            String label = (days + " " + titleText).trim();
            if (label.isEmpty()) label = "اختيار " + (i + 1);

            LinearLayout item = column();
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(15), dp(16), dp(15), dp(16));
            item.setMinimumWidth(dp(104));
            boolean selected = validityIndex == i;
            item.setBackground(shape(selected ? Color.rgb(255, 242, 232) : Color.WHITE,
                selected ? ORANGE : Color.rgb(235, 229, 223)));
            TextView dayText = text(days.isEmpty() ? label : days, 20, selected ? ORANGE : INK, true);
            dayText.setGravity(Gravity.CENTER);
            item.addView(dayText);
            if (!titleText.isEmpty() && !titleText.equals(days)) {
                TextView sub = text(titleText, 11, MUTED, false);
                sub.setGravity(Gravity.CENTER);
                item.addView(sub);
            }
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-2, dp(82));
            ip.rightMargin = dp(8);
            choices.addView(item, ip);
            item.setOnClickListener(v -> {
                validityIndex = index;
                quotaIndex = -1;
                step = 2;
                showWizard();
            });
        }
        horizontal.addView(choices);
        content.addView(horizontal, new LinearLayout.LayoutParams(-1, dp(94)));

        TextView hint = text("اسحب يمينًا ويسارًا لرؤية باقي مدد الصلاحية.", 11, MUTED, false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(8);
        content.addView(hint, hp);

        Button back = button("رجوع", false);
        Button exit = button("إلغاء", true);
        addButtonRow(back, exit);
        back.setOnClickListener(v -> { step = 0; showWizard(); });
        exit.setOnClickListener(v -> showLogin());
    }

    private void renderQuotas() {
        JSONObject validity = currentLayer().optJSONObject("ValidityItem");
        if (validity == null) validity = new JSONObject();
        String days = (validity.optString("Validity", "") + " " + validity.optString("Title", "")).trim();
        baseScreen("اختار عدد الوحدات", "الكميات والأسعار المعروضة هنا واردة مباشرة من سيرفر Orange.");
        TextView validityLabel = text("مدة العرض: " + days, 13, ORANGE, true);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, -2);
        vp.bottomMargin = dp(12);
        content.addView(validityLabel, vp);

        JSONArray details = currentDetails();
        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        horizontal.setHorizontalScrollBarEnabled(false);
        LinearLayout choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.HORIZONTAL);

        for (int i = 0; i < details.length(); i++) {
            final int index = i;
            JSONObject detail = details.optJSONObject(i);
            if (detail == null) continue;

            String quota = detail.optString("Quota", "—");
            String extra = detail.isNull("ExtraQuota") ? "" : detail.optString("ExtraQuota", "");
            String price = detail.optString("DiscountedPrice", detail.optString("Price", "—"));
            if (price.equals("null") || price.isEmpty()) price = detail.optString("Price", "—");
            String unit = detail.optString("PriceUnitOfMeasurement", "جنيه");
            boolean selected = quotaIndex == i;

            LinearLayout item = column();
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(14), dp(14), dp(14), dp(14));
            item.setMinimumWidth(dp(128));
            item.setBackground(shape(selected ? Color.rgb(255, 242, 232) : Color.WHITE,
                selected ? ORANGE : Color.rgb(235, 229, 223)));

            TextView quantity = text(quota, 20, selected ? ORANGE : INK, true);
            quantity.setGravity(Gravity.CENTER);
            item.addView(quantity);

            TextView unitLabel = text("وحدة", 11, MUTED, false);
            unitLabel.setGravity(Gravity.CENTER);
            item.addView(unitLabel);

            if (!extra.isEmpty()) {
                TextView extraLabel = text("إضافي " + extra, 11, MUTED, false);
                extraLabel.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
                ep.topMargin = dp(5);
                item.addView(extraLabel, ep);
            }

            TextView priceLabel = text(price + " " + unit, 13, INK, true);
            priceLabel.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, -2);
            pp.topMargin = dp(7);
            item.addView(priceLabel, pp);

            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-2, dp(112));
            ip.rightMargin = dp(8);
            choices.addView(item, ip);
            item.setOnClickListener(v -> {
                quotaIndex = index;
                step = 3;
                showWizard();
            });
        }

        horizontal.addView(choices);
        content.addView(horizontal, new LinearLayout.LayoutParams(-1, dp(124)));

        TextView hint = text("اسحب يمينًا ويسارًا لرؤية باقي كميات الوحدات المتاحة.", 11, MUTED, false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(8);
        content.addView(hint, hp);

        Button back = button("رجوع", false);
        Button exit = button("إلغاء", true);
        addButtonRow(back, exit);
        back.setOnClickListener(v -> { step = 1; showWizard(); });
        exit.setOnClickListener(v -> showLogin());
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

    private void markError(EditText field) {
        if (field == null) return;
        field.setBackground(shape(Color.rgb(255, 239, 239), Color.rgb(220, 35, 35)));
        TranslateAnimation shake = new TranslateAnimation(-dp(8), dp(8), 0, 0);
        shake.setDuration(65); shake.setRepeatCount(5); shake.setRepeatMode(Animation.REVERSE);
        field.startAnimation(shake);
    }

    private void clearError(EditText field) {
        if (field != null) field.setBackground(shape(Color.WHITE, Color.rgb(232,226,220)));
    }

    private void message(String msg) {
        TextView body = text(msg == null ? "حدث خطأ غير معروف." : msg, 14, Color.rgb(190, 20, 20), true);
        body.setPadding(dp(8), dp(12), dp(8), dp(12));
        body.setBackground(shape(Color.rgb(255, 242, 242), Color.rgb(220, 35, 35)));
        new AlertDialog.Builder(this).setTitle("تعذر إكمال العملية")
            .setView(body).setPositiveButton("حسنًا", null).show();
        body.setAlpha(0.25f);
        body.animate().alpha(1f).setDuration(350).start();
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
