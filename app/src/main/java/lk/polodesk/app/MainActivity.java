package lk.polodesk.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.view.Gravity;
import android.view.View;
import android.webkit.*;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

public class MainActivity extends Activity {
    // Your hosted index.html address
    static final String APP_URL = "https://polobear.vercel.app";
    private WebView web;
    private ValueCallback<Uri[]> fileCallback;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        FrameLayout root = new FrameLayout(this);
        root.addView(web);
        final View splash = makeSplash();
        root.addView(splash);
        setContentView(root);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setDownloadListener((url, agent, disposition, mime, length) -> {
            if (url.startsWith("http")) startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        });
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView v, String url) {
                splash.postDelayed(() -> splash.setVisibility(View.GONE), 1500);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (Uri.parse(APP_URL).getHost().equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest r) {
                if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                    r.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                else r.deny();
            }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                startActivityForResult(i, 1);
                return true;
            }
        });
        requestPermissions(new String[]{Manifest.permission.CAMERA}, 2);
        web.loadUrl(APP_URL);
        new Thread(this::checkOnline).start();
    }

    // Loading screen: logo in the middle, developer name at the bottom
    private View makeSplash() {
        float d = getResources().getDisplayMetrics().density;
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(0xFF0B1F3A);
        f.setClickable(true);
        ImageView logo = new ImageView(this);
        File saved = new File(getFilesDir(), "logo.png");
        Bitmap bmp = saved.exists() ? BitmapFactory.decodeFile(saved.getPath()) : null;
        if (bmp != null) logo.setImageBitmap(bmp); else logo.setImageResource(R.drawable.logo);
        f.addView(logo, new FrameLayout.LayoutParams((int) (160 * d), (int) (160 * d), Gravity.CENTER));
        TextView by = new TextView(this);
        by.setText("Developed by Kaaladeva");
        by.setTextColor(0xFFF2C14E);
        by.setTextSize(15);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        p.bottomMargin = (int) (40 * d);
        f.addView(by, p);
        return f;
    }

    // Fetches the newest logo (shown next launch) and checks for a new app version
    private void checkOnline() {
        try (InputStream in = new URL(APP_URL + "/logo.png").openStream()) {
            File tmp = new File(getFilesDir(), "logo.tmp");
            Files.copy(in, tmp.toPath(), StandardCopyOption.REPLACE_EXISTING);
            if (BitmapFactory.decodeFile(tmp.getPath()) != null) tmp.renameTo(new File(getFilesDir(), "logo.png"));
        } catch (Exception ignored) {}
        try (Scanner sc = new Scanner(new URL(APP_URL + "/version.txt").openStream())) {
            long latest = Long.parseLong(sc.next().trim());
            if (latest > getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode())
                runOnUiThread(() -> new AlertDialog.Builder(this)
                        .setTitle("New update available")
                        .setPositiveButton("Update", (d, w) -> startActivity(new Intent(Intent.ACTION_VIEW,
                                Uri.parse(APP_URL + "/PoloBear.apk"))))
                        .setNegativeButton("Later", null).show());
        } catch (Exception ignored) {}
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            fileCallback = null;
        }
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
