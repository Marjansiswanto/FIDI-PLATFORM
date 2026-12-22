package id.fidi.wifiscanner;

import android.webkit.JavascriptInterface;

/** Narrow JS bridge; native code owns permissions, scanning and persistence. */
public final class AndroidBridge {
    public interface Actions { void scanWifi(); void exportCsv(); }
    private final Actions actions;
    public AndroidBridge(Actions actions) { this.actions = actions; }
    @JavascriptInterface public void scanWifi() { actions.scanWifi(); }
    @JavascriptInterface public void exportCsv() { actions.exportCsv(); }
}
