package me.niteshh.pingo;

import android.Manifest;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.StrictMode;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;

/** The one screen: a WebView with the Pingo page, edge to edge, plus the permission asking the page cannot do. */
public final class MainActivity extends Activity implements Bus.Page {

    static final String ACTION_PARK = "me.niteshh.pingo.PARK";
    static final String ACTION_SHARE = "me.niteshh.pingo.SHARE";
    static final String ACTION_NEW = "me.niteshh.pingo.NEW";

    private static final int ASK_MAIN = 41;
    private static final int ASK_BACKGROUND = 42;
    private static final int ASK_BLUETOOTH = 43;
    private static final int ASK_UNLOCK = 44;
    private static final long RELOCK_AFTER_MS = 30_000;
    private static final int INK = 0xFF101B34;
    private static final String TAG = "Pingo";

    private Store store;
    private FrameLayout root;
    private WebView web;
    private Compass compass;
    private PingoBridge bridge;
    private ShellBridge shell;
    private boolean debuggable;

    private boolean resumed;
    private boolean onShell;
    private boolean pageLoaded;
    private boolean fromCache;
    private long cacheShownAt;
    private boolean compassWanted;

    // the lock: while it is shut the page is hidden, and nothing is told to it
    private LockView lockView;
    private boolean locked;
    private boolean unlocking;
    private boolean unlockedAway;
    private long leftAt;
    private String insets = "{\"top\":0,\"right\":0,\"bottom\":0,\"left\":0}";

    // ---------------------------------------------------------------- lifecycle

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = Store.get(this);
        debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (debuggable) {
            WebView.setWebContentsDebuggingEnabled(true);
            // test builds shout when something is kept in memory or left open by mistake
            StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder()
                    .detectActivityLeaks()
                    .detectLeakedClosableObjects()
                    .detectLeakedRegistrationObjects()
                    .detectLeakedSqlLiteObjects()
                    .penaltyLog()
                    .build());
        }
        Notifier.channels(this);
        bridge = new PingoBridge(this);
        shell = new ShellBridge(this);
        compass = new Compass(this);
        buildWindow();
        buildWeb();
        applySecure();
        if (lockWanted()) lock();
        Bus.attach(this);
        Intent first = getIntent();
        adoptBuiltInServer();
        adoptDebugServer(first);
        route(first);
        load();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (adoptDebugServer(intent)) load();
        route(intent);
    }

    @Override
    protected void onStart() {
        super.onStart();
        // away for a while: the lock closes again
        if (!locked && !unlocking && leftAt != 0 && lockWanted()
                && SystemClock.elapsedRealtime() - leftAt > RELOCK_AFTER_MS) lock();
        if (locked) promptUnlock();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (web != null) web.onResume();
        applyCompass();
        if (unlockedAway && !locked) {
            unlockedAway = false;
            Bus.live("unlocked", new JSONObject());
        }
        WatchService.refresh(); // the screen is on: look more often
        Bus.live("perms", new JSONObject()); // they may have changed in Settings
        Bus.live("resumed", new JSONObject()); // the page cannot tell by itself that it is in front again
        if (fromCache && online() && System.currentTimeMillis() - cacheShownAt > 20_000) showApp(); // back online
    }

    @Override
    protected void onPause() {
        resumed = false;
        compass.stop();
        if (web != null) web.onPause();
        WatchService.refresh(); // the screen is off: back to the calm pace
        super.onPause();
    }

    @Override
    protected void onStop() {
        if (!unlocking) leftAt = SystemClock.elapsedRealtime();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Bus.detach(this);
        compass.stop();
        dropWeb();
        super.onDestroy();
    }

    /** Lets go of the page and everything it holds, so a closed screen can be freed. */
    private void dropWeb() {
        if (web == null) return;
        root.removeView(web);
        web.removeJavascriptInterface("PingoNative");
        web.removeJavascriptInterface("PingoShell");
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(null);
        web.destroy();
        web = null;
    }

    // ---------------------------------------------------------------- Bus.Page

    @Override
    public boolean active() {
        return resumed && !onShell && pageLoaded && !locked;
    }

    @Override
    public void evaluate(String script, ValueCallback<String> done) {
        runOnUiThread(() -> {
            if (web != null) web.evaluateJavascript(script, done);
        });
    }

    // ---------------------------------------------------------------- window

    private void buildWindow() {
        Window window = getWindow();
        window.setStatusBarColor(0);
        window.setNavigationBarColor(0);
        if (Build.VERSION.SDK_INT >= 29) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
        } else {
            window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        root = new FrameLayout(this);
        root.setBackgroundColor(INK);
        root.setOnApplyWindowInsetsListener((view, windowInsets) -> {
            applyInsets(windowInsets);
            return windowInsets;
        });
        setContentView(root);
    }

    @SuppressWarnings("deprecation")
    private void applyInsets(WindowInsets windowInsets) {
        int top;
        int right;
        int bottom;
        int left;
        int keyboard;
        if (Build.VERSION.SDK_INT >= 30) {
            Insets bars = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            top = bars.top;
            right = bars.right;
            bottom = bars.bottom;
            left = bars.left;
            keyboard = windowInsets.isVisible(WindowInsets.Type.ime()) ? windowInsets.getInsets(WindowInsets.Type.ime()).bottom : 0;
        } else {
            top = windowInsets.getSystemWindowInsetTop();
            right = windowInsets.getSystemWindowInsetRight();
            left = windowInsets.getSystemWindowInsetLeft();
            bottom = windowInsets.getStableInsetBottom();
            keyboard = Math.max(0, windowInsets.getSystemWindowInsetBottom() - bottom);
        }
        // With the keyboard up the page is made shorter, so what it shows stays above the keyboard.
        if (keyboard > 0) bottom = 0;
        if (root.getPaddingBottom() != keyboard) root.setPadding(0, 0, 0, keyboard);
        float density = getResources().getDisplayMetrics().density;
        try {
            JSONObject css = new JSONObject()
                    .put("top", Math.round(top / density))
                    .put("right", Math.round(right / density))
                    .put("bottom", Math.round(bottom / density))
                    .put("left", Math.round(left / density));
            String next = css.toString();
            if (!next.equals(insets)) {
                insets = next;
                Bus.live("insets", css);
            }
        } catch (JSONException e) {
            // numbers always fit
        }
    }

    String insetsJson() {
        return insets;
    }

    /** Light icons (true) or dark icons (false) in the status and navigation bars. */
    void bar(boolean lightIcons) {
        runOnUiThread(() -> {
            Window window = getWindow();
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController controller = window.getInsetsController();
                if (controller == null) return;
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(lightIcons ? 0 : mask, mask);
            } else {
                View decor = window.getDecorView();
                int flags = decor.getSystemUiVisibility();
                int mask = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                decor.setSystemUiVisibility(lightIcons ? flags & ~mask : flags | mask);
            }
        });
    }

    // ---------------------------------------------------------------- the page

    private void buildWeb() {
        web = new WebView(this);
        web.setBackgroundColor(INK);
        root.addView(web, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false); // the local pages come from assets, which this does not block
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setGeolocationEnabled(false); // the app gives the page positions itself
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSafeBrowsingEnabled(true);

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage message) {
                if (debuggable) Log.d(TAG, "page: " + message.message() + " (" + message.sourceId() + ":" + message.lineNumber() + ")");
                return true;
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                request.deny();
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin, false, false);
            }
        });

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !stays(request.getUrl());
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("http".equals(uri.getScheme()) && !sameOrigin(uri)
                        && (uri.getHost() == null || !Net.isPrivateHost(uri.getHost()))) {
                    // plain http leaves the phone unprotected: only the person's own network gets it
                    return new WebResourceResponse("text/plain", "utf-8", 403, "Blocked", Collections.emptyMap(),
                            new ByteArrayInputStream(new byte[0]));
                }
                return null;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (!onShell) {
                    pageLoaded = true;
                    WatchService.refresh(); // the page is up: sample at the pace of someone looking at it
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) failed();
            }

            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
                if (request.isForMainFrame() && response.getStatusCode() >= 500) failed();
            }

            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                // the page crashed or was killed to free memory: start it again
                dropWeb();
                buildWeb();
                if (locked) conceal(true);
                load();
                return true;
            }
        });
    }

    /** The page may go to its own server and to the app's local pages; anything else opens elsewhere. */
    private boolean stays(Uri uri) {
        if (isShell(uri) || sameOrigin(uri)) return true;
        String scheme = uri.getScheme() == null ? "" : uri.getScheme();
        if (scheme.equals("http") || scheme.equals("https") || scheme.equals("mailto") || scheme.equals("tel") || scheme.equals("geo")) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException e) {
                // nothing can open it
            }
        }
        return false;
    }

    private static boolean isShell(Uri uri) {
        return "file".equals(uri.getScheme()) && uri.getPath() != null && uri.getPath().startsWith("/android_asset/");
    }

    private boolean sameOrigin(Uri uri) {
        String server = store.server();
        if (server.isEmpty()) return false;
        Uri mine = Uri.parse(server);
        return mine.getScheme() != null && mine.getScheme().equalsIgnoreCase(uri.getScheme())
                && mine.getHost() != null && mine.getHost().equalsIgnoreCase(uri.getHost())
                && port(mine) == port(uri);
    }

    private static int port(Uri uri) {
        if (uri.getPort() != -1) return uri.getPort();
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    private void load() {
        if (store.server().isEmpty()) showShell("setup");
        else showApp();
    }

    /** The Pingo page of the person's server. */
    void showApp() {
        runOnUiThread(() -> {
            if (web == null) return; // the screen was closed meanwhile
            onShell = false;
            pageLoaded = false;
            fromCache = false;
            web.removeJavascriptInterface("PingoShell");
            web.addJavascriptInterface(bridge, "PingoNative");
            web.getSettings().setCacheMode(WebSettings.LOAD_DEFAULT);
            web.loadUrl(store.server() + "/");
        });
    }

    private void showShell(String mode) {
        runOnUiThread(() -> {
            if (web == null) return;
            onShell = true;
            pageLoaded = false;
            web.removeJavascriptInterface("PingoNative");
            web.addJavascriptInterface(shell, "PingoShell");
            web.getSettings().setCacheMode(WebSettings.LOAD_DEFAULT);
            web.loadUrl("file:///android_asset/shell.html?mode=" + mode);
            bar(true);
        });
    }

    /** The server did not answer: try what the phone has saved, then the "cannot reach" page. */
    private void failed() {
        if (onShell) return;
        if (!fromCache && !store.server().isEmpty()) {
            fromCache = true;
            cacheShownAt = System.currentTimeMillis();
            web.getSettings().setCacheMode(WebSettings.LOAD_CACHE_ONLY);
            web.loadUrl(store.server() + "/");
        } else {
            fromCache = false;
            showShell("offline");
        }
    }

    private boolean online() {
        ConnectivityManager connectivity = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (connectivity == null) return false;
        Network network = connectivity.getActiveNetwork();
        NetworkCapabilities capabilities = network == null ? null : connectivity.getNetworkCapabilities(network);
        return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    // ---------------------------------------------------------------- from the setup page

    void retry() {
        showApp();
    }

    void showSetup() {
        showShell("setup");
    }

    String lastServer() {
        return store.lastServer();
    }

    String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    void useServer(String origin) {
        store.setServer(origin);
        showApp();
    }

    /** Settings, "Change server": nothing of the old account stays, and the setup page opens. */
    void changeServer() {
        WatchService.stop(this);
        AlarmPlayer.stop(this);
        Core.get(this).forget();
        store.forgetServer();
        Notifier.cancelEverything(this);
        showShell("setup");
    }

    /** A build made for one server (see build-apk.sh) opens it straight away the first time. */
    private void adoptBuiltInServer() {
        String address = getString(R.string.default_server);
        if (!store.server().isEmpty() || address.isEmpty()) return;
        String[] error = new String[1];
        String origin = Net.normalize(address, error);
        if (origin != null) store.setServer(origin);
    }

    /** For testing on an emulator: a debug build takes the server address from the launch command. */
    private boolean adoptDebugServer(Intent intent) {
        if (!debuggable || intent == null || !intent.hasExtra("server")) return false;
        String[] error = new String[1];
        String origin = Net.normalize(intent.getStringExtra("server"), error);
        if (origin == null || origin.equals(store.server())) return false;
        store.setServer(origin);
        return true;
    }

    // ---------------------------------------------------------------- shortcuts and notifications

    private void route(Intent intent) {
        if (intent == null) return;
        String name = null;
        if (ACTION_PARK.equals(intent.getAction())) name = "park";
        else if (ACTION_SHARE.equals(intent.getAction())) name = "share";
        else if (ACTION_NEW.equals(intent.getAction())) name = "new";
        if (name != null) {
            try {
                Bus.send(this, "intent", new JSONObject().put("action", name));
            } catch (JSONException e) {
                // a fixed word always fits
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (onShell || locked) {
            moveTaskToBack(true);
            return;
        }
        evaluate("(function(){try{return !!window.PingoHost&&PingoHost.back()===true}catch(e){return false}})()", result -> {
            if (!"true".equals(result)) moveTaskToBack(true); // keeps watching in the background
        });
    }

    // ---------------------------------------------------------------- privacy

    private boolean lockWanted() {
        return store.pref("lock", false) && Permissions.secure(this);
    }

    private void lock() {
        if (locked) return;
        locked = true;
        if (lockView == null) lockView = new LockView(this, this::promptUnlock);
        if (lockView.getParent() == null) {
            root.addView(lockView, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }
        conceal(true);
        WatchService.refresh();
    }

    private void unlock() {
        if (!locked) return;
        locked = false;
        leftAt = 0;
        if (lockView != null) root.removeView(lockView);
        conceal(false);
        WatchService.refresh();
        if (resumed) Bus.live("unlocked", new JSONObject());
        else unlockedAway = true; // told in onResume: the page is not in front yet
    }

    /** Hides the page from sight and from screen readers while locked. */
    private void conceal(boolean hidden) {
        if (web == null) return;
        web.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
        web.setImportantForAccessibility(hidden
                ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS : View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }

    /** The phone's own screen-lock question: fingerprint, face, PIN, pattern or password. */
    private void promptUnlock() {
        if (!locked || unlocking) return;
        KeyguardManager keyguard = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        Intent confirm = keyguard == null || !keyguard.isDeviceSecure() ? null
                : keyguard.createConfirmDeviceCredentialIntent("Unlock Pingo", "Your places and reminders are private");
        if (confirm == null) {
            unlock(); // the phone has no screen lock any more: there is nothing to ask
            return;
        }
        unlocking = true;
        try {
            startActivityForResult(confirm, ASK_UNLOCK);
        } catch (ActivityNotFoundException e) {
            unlocking = false;
            unlock();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code != ASK_UNLOCK) return;
        unlocking = false;
        if (result == RESULT_OK) unlock();
    }

    /** Settings, Privacy: "Hide in recent apps" blanks the preview and blocks screenshots. */
    void privacyChanged() {
        runOnUiThread(this::applySecure);
    }

    private void applySecure() {
        if (store.pref("hideRecents", false)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    // ---------------------------------------------------------------- what the page asks for

    void compass(boolean wanted) {
        compassWanted = wanted;
        runOnUiThread(this::applyCompass);
    }

    private void applyCompass() {
        if (compassWanted && resumed) compass.start();
        else compass.stop();
    }

    void share(String text) {
        runOnUiThread(() -> {
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
            try {
                startActivity(Intent.createChooser(send, "Share my location"));
            } catch (ActivityNotFoundException e) {
                // nothing to share with
            }
        });
    }

    void openSettings(String screen) {
        runOnUiThread(() -> {
            Intent intent;
            String pkg = getPackageName();
            switch (screen == null ? "" : screen) {
                case "battery":
                    intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + pkg));
                    break;
                case "notifications":
                    intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg);
                    break;
                case "fullscreen":
                    intent = Build.VERSION.SDK_INT >= 34
                            ? new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + pkg))
                            : appDetails();
                    break;
                case "dnd":
                    intent = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
                    break;
                default:
                    intent = appDetails();
            }
            try {
                startActivity(intent);
            } catch (ActivityNotFoundException e) {
                try {
                    startActivity(appDetails());
                } catch (ActivityNotFoundException ignored) {
                    // no settings app: nothing more to do
                }
            }
        });
    }

    private Intent appDetails() {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
    }

    // ---------------------------------------------------------------- permissions

    void ask(String kind) {
        runOnUiThread(() -> {
            switch (kind == null ? "" : kind) {
                case "bluetooth":
                    askBluetooth();
                    break;
                case "notifications":
                    askNotifications();
                    break;
                case "location":
                    request(locationNeeds(), ASK_MAIN);
                    break;
                default: {
                    List<String> need = locationNeeds();
                    if (Build.VERSION.SDK_INT >= 33 && !Permissions.granted(this, Manifest.permission.POST_NOTIFICATIONS)) {
                        need.add(Manifest.permission.POST_NOTIFICATIONS);
                    }
                    request(need, ASK_MAIN);
                }
            }
        });
    }

    private List<String> locationNeeds() {
        List<String> need = new ArrayList<>();
        if (!Permissions.granted(this, Manifest.permission.ACCESS_FINE_LOCATION)) need.add(Manifest.permission.ACCESS_FINE_LOCATION);
        if (!Permissions.granted(this, Manifest.permission.ACCESS_COARSE_LOCATION)) need.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        return need;
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !Permissions.granted(this, Manifest.permission.POST_NOTIFICATIONS)
                && (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) || !store.flag("askedNotifications"))) {
            store.setFlag("askedNotifications");
            request(Collections.singletonList(Manifest.permission.POST_NOTIFICATIONS), ASK_MAIN);
        } else {
            openSettings("notifications"); // already said no for good, or it is blocked in Settings
        }
    }

    private void askBluetooth() {
        if (Build.VERSION.SDK_INT < 31 || Permissions.bluetooth(this)) {
            Bus.live("perms", new JSONObject());
            return;
        }
        if (shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT) || !store.flag("askedBluetooth")) {
            store.setFlag("askedBluetooth");
            request(Collections.singletonList(Manifest.permission.BLUETOOTH_CONNECT), ASK_BLUETOOTH);
        } else {
            openSettings("app");
        }
    }

    /** Background location is asked on its own: from Android 11 the system takes the person to Settings for it. */
    private void askBackground() {
        if (Build.VERSION.SDK_INT < 29 || !Permissions.granted(this, Manifest.permission.ACCESS_FINE_LOCATION)
                || Permissions.granted(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
            askBattery();
            return;
        }
        requestPermissions(new String[] {Manifest.permission.ACCESS_BACKGROUND_LOCATION}, ASK_BACKGROUND);
    }

    /** One system question, once: "let Pingo run without limits?". Without it some phones stop the watching. */
    private void askBattery() {
        if (Permissions.battery(this) || store.flag("askedBattery")) return;
        store.setFlag("askedBattery");
        openSettings("battery");
    }

    private void request(List<String> need, int code) {
        if (need.isEmpty()) {
            if (code == ASK_MAIN) askBackground();
            return;
        }
        requestPermissions(need.toArray(new String[0]), code);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        Bus.live("perms", new JSONObject());
        if (code == ASK_MAIN) {
            boolean precise = Permissions.granted(this, Manifest.permission.ACCESS_FINE_LOCATION);
            if (precise) {
                askBackground();
            } else if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                    && results.length > 0 && wantedLocation(permissions)) {
                openSettings("app"); // the phone will not ask again: Settings is the only way
            }
        } else if (code == ASK_BACKGROUND) {
            askBattery();
        }
    }

    private static boolean wantedLocation(String[] permissions) {
        for (String permission : permissions) {
            if (Manifest.permission.ACCESS_FINE_LOCATION.equals(permission)
                    || Manifest.permission.ACCESS_COARSE_LOCATION.equals(permission)) return true;
        }
        return false;
    }
}
