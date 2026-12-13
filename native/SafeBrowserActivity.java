package com.mijuego.app;

import android.app.Activity;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Navegador con lista cerrada. Solo se cargan paginas cuyo dominio esta en ALLOWED y no esta en BLOCKED.
 * No hay opcion para desactivar el filtro: la lista vive en el codigo.
 */
public class SafeBrowserActivity extends Activity {
    // Dominios permitidos (incluye subdominios).
    static final String[] ALLOWED = {
        "wikipedia.org", "wikimedia.org", "wiktionary.org", "openstreetmap.org",
        "nasa.gov", "gutenberg.org", "loc.gov", "youtube.com", "youtu.be", "claude.ai"
    };
    // Dominios bloqueados siempre, aunque coincidieran con la lista anterior.
    static final String[] BLOCKED = {
        "scrollx.com", "scrollx.org", "scrollx.net", "youjizz.com", "youjizz.net",
        "rule34.xxx", "rule34.com", "gelbooru.com", "gelbooru.org", "safebooru.org",
        "erome.com", "xnxx.es"
    };

    private WebView web;
    private EditText address;

    static boolean matches(String host, String[] list) {
        if (host == null) return false;
        String h = host.toLowerCase(Locale.ROOT);
        for (String d : list) {
            if (h.equals(d) || h.endsWith("." + d)) return true;
        }
        return false;
    }

    private String[] userBlocked = new String[0];

    boolean isAllowedUrl(Uri uri) {
        if (uri == null) return false;
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equals("https") || scheme.equals("http"))) return false;
        String host = uri.getHost();
        return matches(host, ALLOWED) && !matches(host, BLOCKED) && !matches(host, userBlocked);
    }

    private static String blockedHtml(String what) {
        String safe = what == null ? "" : what.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'></head>"
            + "<body style='font-family:sans-serif;padding:28px;background:#f4f4f7;color:#1b1b22'>"
            + "<h2>🔒 Sitio bloqueado</h2><p>" + safe + "</p>"
            + "<p>Esta direccion no esta en la lista de sitios permitidos del club.</p></body></html>";
    }

    private void showBlocked(String what) {
        web.loadDataWithBaseURL(null, blockedHtml(what), "text/html", "UTF-8", null);
    }

    private void go(String text) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) return;
        if (!t.contains("://")) t = "https://" + t;
        Uri uri = Uri.parse(t);
        if (t.contains(" ") || uri.getHost() == null || !uri.getHost().contains(".")) {
            showBlocked(text);
            return;
        }
        if (isAllowedUrl(uri)) web.loadUrl(uri.toString());
        else showBlocked(uri.getHost());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        java.util.ArrayList<String> extra = getIntent().getStringArrayListExtra("blocked");
        if (extra != null) userBlocked = extra.toArray(new String[0]);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#f4f4f7"));
        root.setFitsSystemWindows(true);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(8, 8, 8, 8);

        Button back = new Button(this);
        back.setText("◀");
        back.setOnClickListener(v -> { if (web.canGoBack()) web.goBack(); });

        address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("Direccion permitida");
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setOnEditorActionListener((v, actionId, event) -> {
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER;
            if (actionId == EditorInfo.IME_ACTION_GO || enter) { go(address.getText().toString()); return true; }
            return false;
        });

        Button goBtn = new Button(this);
        goBtn.setText("➜");
        goBtn.setOnClickListener(v -> go(address.getText().toString()));

        Button close = new Button(this);
        close.setText("✕");
        close.setOnClickListener(v -> finish());

        bar.addView(back);
        bar.addView(address, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(goBtn);
        bar.addView(close);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if (isAllowedUrl(u)) return false;
                String scheme = u.getScheme();
                if ("data".equals(scheme) || "about".equals(scheme)) return false;
                showBlocked(u.getHost() != null ? u.getHost() : u.toString());
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (request.isForMainFrame() && !isAllowedUrl(request.getUrl())) {
                    String scheme = request.getUrl().getScheme();
                    if (!"data".equals(scheme) && !"about".equals(scheme)) {
                        String host = request.getUrl().getHost();
                        return new WebResourceResponse("text/html", "UTF-8",
                            new ByteArrayInputStream(blockedHtml(host).getBytes(StandardCharsets.UTF_8)));
                    }
                }
                return null;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (url != null && url.startsWith("http")) address.setText(url);
            }
        });

        root.addView(bar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(web, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        String start = getIntent().getStringExtra("url");
        if (start == null) start = "https://es.wikipedia.org/";
        go(start);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (web != null) { web.stopLoading(); web.destroy(); web = null; }
        super.onDestroy();
    }
}
