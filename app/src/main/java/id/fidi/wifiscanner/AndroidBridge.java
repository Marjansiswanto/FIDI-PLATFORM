package id.fidi.wifiscanner;

import android.webkit.JavascriptInterface;

/** Narrow JS bridge; native code owns permissions, scanning and persistence. */
public final class AndroidBridge {
    public interface Actions { void scanWifi(); void scanCellular(); void exportCsv(); String getWifiTargetsJson(); void setThematicLayer(String id, String title, String type, boolean visible); void saveAoi(String id, String name, double minLat, double minLon, double maxLat, double maxLon); void requestEvidenceInspector(); }
    private final Actions actions;
    public AndroidBridge(Actions actions) { this.actions = actions; }
    @JavascriptInterface public void scanWifi() { actions.scanWifi(); }
    @JavascriptInterface public void scanCellular() { actions.scanCellular(); }
    @JavascriptInterface public void exportCsv() { actions.exportCsv(); }
    @JavascriptInterface public String getWifiTargetsJson() { return actions.getWifiTargetsJson(); }
    @JavascriptInterface public void setThematicLayer(String id, String title, String type, boolean visible) { actions.setThematicLayer(id,title,type,visible); }
    @JavascriptInterface public void saveAoi(String id, String name, double minLat, double minLon, double maxLat, double maxLon) { actions.saveAoi(id,name,minLat,minLon,maxLat,maxLon); }
}
