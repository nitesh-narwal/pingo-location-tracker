package me.niteshh.pingo;

import android.webkit.JavascriptInterface;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.SSLException;
import org.json.JSONException;
import org.json.JSONObject;

/** What the setup and "cannot reach your server" pages can do. Only those local pages get this. */
final class ShellBridge {

    private final MainActivity activity;

    ShellBridge(MainActivity activity) {
        this.activity = activity;
    }

    @JavascriptInterface
    public String info() {
        try {
            return new JSONObject()
                    .put("version", activity.versionName())
                    .put("server", activity.lastServer())
                    .toString();
        } catch (JSONException e) {
            return "{}";
        }
    }

    @JavascriptInterface
    public String insets() {
        return activity.insetsJson();
    }

    /** Checks the address and, if it is a Pingo server, opens it. The answer comes back to shellDone() in the page. */
    @JavascriptInterface
    public void connect(String id, String address) {
        new Thread(() -> {
            String[] error = new String[1];
            String origin = Net.normalize(address, error);
            String problem = origin == null ? error[0] : check(origin);
            if (problem != null) {
                activity.evaluate("window.shellDone&&shellDone(" + JSONObject.quote(id) + ",false," + JSONObject.quote(problem) + ")", null);
                return;
            }
            activity.evaluate("window.shellDone&&shellDone(" + JSONObject.quote(id) + ",true,'')", null);
            activity.useServer(origin);
        }, "pingo-connect").start();
    }

    @JavascriptInterface
    public void retry() {
        activity.retry();
    }

    @JavascriptInterface
    public void change() {
        activity.showSetup();
    }

    /** Null if the address answers like a Pingo server, otherwise what to tell the person. */
    private static String check(String origin) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(origin + "/api/v1/config").openConnection();
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(6000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/json");
            if (connection.getResponseCode() != 200) return "That address answered, but it does not look like a Pingo server.";
            String body = read(connection.getInputStream());
            return body.contains("registrationOpen") ? null : "That address answered, but it does not look like a Pingo server.";
        } catch (SSLException e) {
            return "The secure connection failed. Check the certificate of that server.";
        } catch (IOException e) {
            return "Could not reach that server. Check the address and that your phone is online.";
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static String read(InputStream in) throws IOException {
        try (InputStream stream = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int total = 0;
            int count;
            while ((count = stream.read(buffer)) != -1 && total < 4096) {
                out.write(buffer, 0, count);
                total += count;
            }
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }
}
