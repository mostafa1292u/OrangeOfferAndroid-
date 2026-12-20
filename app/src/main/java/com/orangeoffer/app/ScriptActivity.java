
package com.orangeoffer.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import android.view.ViewGroup;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ScriptActivity extends Activity {

    private final ExecutorService worker =
            Executors.newSingleThreadExecutor();

    private EditText input;
    private TextView output;
    private Button runButton;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        root.setBackgroundColor(Color.rgb(250, 248, 246));

        TextView title = new TextView(this);
        title.setText("Python Tools");
        title.setTextSize(25);
        title.setTextColor(Color.rgb(255, 121, 0));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 12, 0, 24);
        root.addView(title);

        TextView description = new TextView(this);
        description.setText("تجربة تشغيل سكربت Python داخل الهاتف");
        description.setTextSize(15);
        description.setTextColor(Color.DKGRAY);
        root.addView(description);

        input = new EditText(this);
        input.setHint("اكتب رسالة للتجربة");
        input.setSingleLine(true);
        root.addView(input);

        runButton = new Button(this);
        runButton.setText("تشغيل السكربت");
        root.addView(runButton);

        output = new TextView(this);
        output.setText("ستظهر نتيجة تشغيل Python هنا.");
        output.setTextSize(15);
        output.setTextColor(Color.DKGRAY);
        output.setPadding(12, 24, 12, 24);
        root.addView(output);

        Button back = new Button(this);
        back.setText("العودة إلى Orange Offer");
        root.addView(back);

        setContentView(root);

        runButton.setOnClickListener(v -> runScript());

        back.setOnClickListener(v -> finish());
    }

    private void runScript() {

        String message = input.getText().toString();

        runButton.setEnabled(false);
        output.setText("جاري تشغيل Python...");

        worker.execute(() -> {

            try {

                String result = PythonRunner.runExample(
                        getApplicationContext(),
                        message
                );

                runOnUiThread(() -> {
                    output.setText(result);
                    runButton.setEnabled(true);
                });

            } catch (Exception e) {

                runOnUiThread(() -> {
                    output.setText(
                            "حدث خطأ أثناء تشغيل Python:\n" +
                            e.getMessage()
                    );
                    runButton.setEnabled(true);
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
