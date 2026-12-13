package com.mijuego.app;

import android.content.Intent;

import com.getcapacitor.JSArray;
import java.util.ArrayList;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "SafeBrowser")
public class SafeBrowserPlugin extends Plugin {
    @PluginMethod
    public void open(PluginCall call) {
        String url = call.getString("url", "https://es.wikipedia.org/");
        Intent intent = new Intent(getActivity(), SafeBrowserActivity.class);
        intent.putExtra("url", url);
        ArrayList<String> extra = new ArrayList<>();
        JSArray arr = call.getArray("blocked");
        if (arr != null) {
            for (int i = 0; i < arr.length() && i < 300; i++) {
                String d = arr.optString(i, "").trim().toLowerCase();
                if (!d.isEmpty()) extra.add(d);
            }
        }
        intent.putStringArrayListExtra("blocked", extra);
        getActivity().startActivity(intent);
        call.resolve();
    }
}
