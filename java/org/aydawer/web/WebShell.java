package org.aydawer.web;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Base64;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.util.Locale;

public class WebShell {
    private static final String HOST = "appassets.androidplatform.net";
    private static final int PICK = 4711;
    private static Activity act;
    private static WebView web;
    private static TextToSpeech tts;
    private static ValueCallback<Uri[]> fileCallback;

    public static void start(Activity activity, final String root) {
        act = activity;
        tts = new TextToSpeech(act, status -> {});
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            public void onStart(String id) {}
            public void onDone(String id) { done(id); }
            public void onError(String id) { done(id); }
        });

        web = new WebView(act);
        web.setBackgroundColor(0xFF050712);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "AndroidBridge");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (!HOST.equals(u.getHost())) return null;
                String name = u.getLastPathSegment();
                try {
                    File f = new File(root, name);
                    if (name.equals("index.html")) {
                        byte[] b = new byte[(int) f.length()];
                        try (DataInputStream in = new DataInputStream(new FileInputStream(f))) { in.readFully(b); }
                        String html = new String(b, "UTF-8").replaceFirst("<head>", "<head><script src=\"bridge.js\"></script>");
                        return new WebResourceResponse("text/html", "UTF-8", new ByteArrayInputStream(html.getBytes("UTF-8")));
                    }
                    String mime = name.endsWith(".js") ? "application/javascript" : "image/png";
                    return new WebResourceResponse(mime, null, new FileInputStream(f));
                } catch (Exception e) {
                    return null;
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (HOST.equals(r.getUrl().getHost())) return false;
                act.startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl()));
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                for (String res : request.getResources()) {
                    String p = res.equals(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
                            ? Manifest.permission.CAMERA : Manifest.permission.RECORD_AUDIO;
                    if (act.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                        act.requestPermissions(new String[]{p}, 4712);
                        request.deny();
                        return;
                    }
                }
                request.grant(request.getResources());
            }

            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                String[] types = params.getAcceptTypes();
                i.setType(types.length > 0 && types[0].startsWith("image/") ? "image/*" : "*/*");
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
                act.startActivityForResult(i, PICK);
                return true;
            }
        });

        web.setOnKeyListener((v, code, e) -> {
            if (code != KeyEvent.KEYCODE_BACK) return false;
            if (e.getAction() == KeyEvent.ACTION_UP) {
                web.evaluateJavascript("(function(){var o=document.querySelector('.modal-bg.open');"
                        + "if(o){if(o.id==='camModal')document.getElementById('camCancelBtn').click();else o.classList.remove('open');return true}"
                        + "var s=document.querySelector('.sidebar.mobile-open');if(s){s.classList.remove('mobile-open');return true}return false})()",
                        r -> { if (!"true".equals(r)) act.moveTaskToBack(true); });
            }
            return true;
        });

        act.getWindow().setSoftInputMode(16); // klavye açılınca ekranı küçült
        act.addContentView(web, new ViewGroup.LayoutParams(-1, -1));
        web.requestFocus();
        web.loadUrl("https://" + HOST + "/index.html");
    }

    public static void onResult(int request, int result, Intent data) {
        if (request != PICK || fileCallback == null) return;
        Uri[] uris = null;
        if (result == Activity.RESULT_OK && data != null) {
            ClipData c = data.getClipData();
            if (c != null) {
                uris = new Uri[c.getItemCount()];
                for (int i = 0; i < uris.length; i++) uris[i] = c.getItemAt(i).getUri();
            } else if (data.getData() != null) {
                uris = new Uri[]{data.getData()};
            }
        }
        final Uri[] out = uris;
        final ValueCallback<Uri[]> cb = fileCallback;
        fileCallback = null;
        act.runOnUiThread(() -> cb.onReceiveValue(out));
    }

    private static void done(final String id) {
        act.runOnUiThread(() -> web.evaluateJavascript("window.__ttsDone('" + id + "')", null));
    }

    public static class Bridge {
        @JavascriptInterface
        public void speak(String text, String lang, String id) {
            tts.setLanguage(Locale.forLanguageTag(lang));
            tts.speak(text, TextToSpeech.QUEUE_ADD, null, id);
        }

        @JavascriptInterface
        public void stopSpeak() { tts.stop(); }

        @JavascriptInterface
        public void copy(String text) {
            ((ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE))
                    .setPrimaryClip(ClipData.newPlainText("Aydawer", text));
        }

        @JavascriptInterface
        public void save(String name, String b64, String mime) {
            String msg = "İndirilenler klasörüne kaydedildi: " + name;
            try {
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri u = act.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                try (OutputStream o = act.getContentResolver().openOutputStream(u)) {
                    o.write(Base64.decode(b64, Base64.DEFAULT));
                }
            } catch (Exception e) {
                msg = "Kaydedilemedi: " + e.getMessage();
            }
            final String m = msg;
            act.runOnUiThread(() -> Toast.makeText(act, m, Toast.LENGTH_LONG).show());
        }
    }
}
