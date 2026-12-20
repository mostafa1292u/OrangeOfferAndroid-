
package com.orangeoffer.app;

import android.content.Context;

import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

public class PythonRunner {

    public static String runExample(
            Context context,
            String message
    ) throws Exception {

        if (!Python.isStarted()) {
            Python.start(
                new AndroidPlatform(context.getApplicationContext())
            );
        }

        Python python = Python.getInstance();

        return python.getModule("scripts.example")
                .callAttr("run", message)
                .toString();
    }
}
