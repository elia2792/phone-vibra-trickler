package com.esnoo.vibratrickler;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.usb.UsbConstants;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbManager;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class MainActivity extends Activity {
    private static final int REQ_CAMERA = 1001;
    private WebView webView;
    private Vibrator vibrator;
    private ServerSocket localServer;
    private int localPort = 0;
    private byte[] cachedHtmlBytes;
    private long lastBackPressMs = 0;

    // USB-OTG Serial per Arduino Mega (CDC-ACM / CH340 / CP210x / FTDI)
    private static final String ACTION_USB_PERMISSION = "com.esnoo.vibratrickler.USB_PERMISSION";
    private UsbDeviceConnection usbConn;
    private UsbInterface usbIface;
    private UsbEndpoint usbEpIn;
    private UsbEndpoint usbEpOut;
    private volatile boolean usbRunning = false;
    private Thread usbReadThread;
    private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_USB_PERMISSION.equals(intent.getAction())) {
                boolean granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false);
                UsbDevice dev = intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                if (granted && dev != null) {
                    openUsbDevice(dev);
                } else {
                    notifyJsSerial("USB_ERR Permesso negato");
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }

        initVibrator();
        cachedHtmlBytes = loadAssetBytes("phone_trickler.html");
        startLocalLoopbackServer();

        webView = new WebView(this);
        setContentView(webView);
        hideSystemUI();

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);

        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
        IntentFilter filter = new IntentFilter(ACTION_USB_PERMISSION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(usbReceiver, filter);
        }
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> request.grant(request.getResources()));
            }
        });

        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        } else {
            loadApp();
        }
    }

    @SuppressWarnings("deprecation")
    private void initVibrator() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            if (vm != null) {
                vibrator = vm.getDefaultVibrator();
            }
        }
        if (vibrator == null) {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        loadApp();
    }

    private void loadApp() {
        if (localPort > 0) {
            webView.loadUrl("http://127.0.0.1:" + localPort + "/phone_trickler.html");
        }
    }

    @SuppressWarnings("deprecation")
    private void hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController ctrl = getWindow().getInsetsController();
            if (ctrl != null) {
                ctrl.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                ctrl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            );
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUI();
    }

    @Override
    public void onBackPressed() {
        long now = System.currentTimeMillis();
        if (now - lastBackPressMs < 2000) {
            super.onBackPressed();
        } else {
            lastBackPressMs = now;
            Toast.makeText(this, "Premi ancora Indietro per uscire", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (vibrator != null) vibrator.cancel();
    }

    @Override
    protected void onDestroy() {
        closeUsb();
        try { unregisterReceiver(usbReceiver); } catch (Exception ignored) {}
        super.onDestroy();
        if (vibrator != null) vibrator.cancel();
        if (localServer != null) {
            try { localServer.close(); } catch (IOException ignored) {}
        }
    }

    private byte[] loadAssetBytes(String filename) {
        try (InputStream in = getAssets().open(filename);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } catch (IOException e) {
            return ("<html><body style='background:#111;color:#fff'>Errore asset: " + e.getMessage() + "</body></html>").getBytes();
        }
    }

    private void startLocalLoopbackServer() {
        try {
            localServer = new ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"));
            localPort = localServer.getLocalPort();
            Thread t = new Thread(() -> {
                while (localServer != null && !localServer.isClosed()) {
                    try {
                        Socket client = localServer.accept();
                        handleClient(client);
                    } catch (IOException ignored) {
                        break;
                    }
                }
            });
            t.setDaemon(true);
            t.start();
        } catch (IOException ignored) {}
    }

    private void handleClient(Socket client) {
        Thread worker = new Thread(() -> {
            try (Socket c = client;
                 InputStream in = c.getInputStream();
                 OutputStream out = c.getOutputStream()) {
                byte[] reqBuf = new byte[4096];
                int read = in.read(reqBuf);
                String reqLine = read > 0 ? new String(reqBuf, 0, Math.min(read, 128)) : "";
                if (reqLine.contains("/favicon.ico")) {
                    out.write("HTTP/1.1 204 No Content\r\nConnection: close\r\n\r\n".getBytes());
                    out.flush();
                    return;
                }
                byte[] body = cachedHtmlBytes;
                String header = "HTTP/1.1 200 OK\r\n"
                        + "Content-Type: text/html; charset=utf-8\r\n"
                        + "Content-Length: " + body.length + "\r\n"
                        + "Cache-Control: no-store\r\n"
                        + "Connection: close\r\n\r\n";
                out.write(header.getBytes());
                out.write(body);
                out.flush();
            } catch (IOException ignored) {}
        });
        worker.setDaemon(true);
        worker.start();
    }

    public class AndroidBridge {
        @JavascriptInterface
        public boolean isNativeApp() {
            return true;
        }

        @JavascriptInterface
        public String getDeviceModel() {
            return Build.MANUFACTURER + " " + Build.MODEL;
        }

        @JavascriptInterface
        public boolean hasAmplitudeControl() {
            return vibrator != null
                    && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && vibrator.hasAmplitudeControl();
        }

        private int maxAmplitude() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null && vibrator.hasAmplitudeControl()) {
                return 255;
            }
            return VibrationEffect.DEFAULT_AMPLITUDE;
        }

        private AudioAttributes alarmAttrs() {
            return new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
        }

        @SuppressWarnings("deprecation")
        private void triggerEffect(VibrationEffect effect) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                VibrationAttributes attrs = new VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build();
                vibrator.vibrate(effect, attrs);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(effect, alarmAttrs());
            }
        }

        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public void vibrate(int ms) {
            if (vibrator == null || !vibrator.hasVibrator()) return;
            if (ms <= 0) {
                vibrator.cancel();
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                triggerEffect(VibrationEffect.createOneShot(ms, maxAmplitude()));
            } else {
                vibrator.vibrate(ms, alarmAttrs());
            }
        }

        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public void vibratePattern(int fastMs, int pauseMs, int slowMs) {
            if (vibrator == null || !vibrator.hasVibrator()) return;
            long[] timings = new long[]{0, fastMs, pauseMs, fastMs, pauseMs, slowMs};
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                int amp = maxAmplitude();
                if (amp == VibrationEffect.DEFAULT_AMPLITUDE) {
                    triggerEffect(VibrationEffect.createWaveform(timings, -1));
                } else {
                    int[] amps = new int[]{0, amp, 0, amp, 0, amp};
                    triggerEffect(VibrationEffect.createWaveform(timings, amps, -1));
                }
            } else {
                vibrator.vibrate(timings, -1, alarmAttrs());
            }
        }

        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public void startContinuousVibrate() {
            if (vibrator == null || !vibrator.hasVibrator()) return;
            long[] timings = new long[]{0, 10000};
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                int amp = maxAmplitude();
                if (amp == VibrationEffect.DEFAULT_AMPLITUDE) {
                    triggerEffect(VibrationEffect.createWaveform(timings, 0));
                } else {
                    int[] amps = new int[]{0, amp};
                    triggerEffect(VibrationEffect.createWaveform(timings, amps, 0));
                }
            } else {
                vibrator.vibrate(timings, 0, alarmAttrs());
            }
        }

        @JavascriptInterface
        public void stopVibrate() {
            if (vibrator != null) vibrator.cancel();
        }

        @JavascriptInterface
        public boolean setTorch(boolean on) {
            try {
                CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
                if (cm == null) return false;
                for (String id : cm.getCameraIdList()) {
                    CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                    Boolean hasFlash = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                    if (Boolean.TRUE.equals(hasFlash) && facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                        cm.setTorchMode(id, on);
                        return true;
                    }
                }
            } catch (Exception ignored) {}
            return false;
        }

        @JavascriptInterface
        public boolean usbIsConnected() {
            return usbConn != null && usbRunning;
        }

        @JavascriptInterface
        public String usbConnect() {
            UsbManager um = (UsbManager) getSystemService(Context.USB_SERVICE);
            if (um == null) return "NO_USB_SERVICE";
            for (UsbDevice dev : um.getDeviceList().values()) {
                if (isSerialUsbDevice(dev)) {
                    if (um.hasPermission(dev)) {
                        return openUsbDevice(dev) ? "CONNECTED" : "OPEN_FAIL";
                    } else {
                        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? PendingIntent.FLAG_MUTABLE : 0;
                        PendingIntent pi = PendingIntent.getBroadcast(MainActivity.this, 0, new Intent(ACTION_USB_PERMISSION), flags);
                        um.requestPermission(dev, pi);
                        return "PERMISSION_REQUESTED";
                    }
                }
            }
            return "NO_DEVICE";
        }

        @JavascriptInterface
        public void usbDisconnect() {
            closeUsb();
        }

        @JavascriptInterface
        public boolean usbSend(String cmd) {
            if (usbConn == null || usbEpOut == null || cmd == null) return false;
            try {
                byte[] data = (cmd.endsWith("\n") ? cmd : cmd + "\n").getBytes("UTF-8");
                int sent = usbConn.bulkTransfer(usbEpOut, data, data.length, 1000);
                Log.d("VibraUSB", "usbSend(" + cmd + ") -> " + sent);
                return sent > 0;
            } catch (Exception e) {
                Log.e("VibraUSB", "usbSend err", e);
                return false;
            }
        }
    }

    private boolean isSerialUsbDevice(UsbDevice dev) {
        int vid = dev.getVendorId();
        if (vid == 0x2341 || vid == 0x2A03 || vid == 0x1A86 || vid == 0x10C4 || vid == 0x0403) return true;
        for (int i = 0; i < dev.getInterfaceCount(); i++) {
            int cls = dev.getInterface(i).getInterfaceClass();
            if (cls == UsbConstants.USB_CLASS_CDC_DATA || cls == UsbConstants.USB_CLASS_COMM || cls == UsbConstants.USB_CLASS_VENDOR_SPEC) {
                return true;
            }
        }
        return false;
    }

    private boolean openUsbDevice(UsbDevice dev) {
        closeUsb();
        UsbManager um = (UsbManager) getSystemService(Context.USB_SERVICE);
        if (um == null) return false;
        UsbDeviceConnection conn = um.openDevice(dev);
        if (conn == null) return false;

        UsbInterface dataIface = null;
        UsbEndpoint epIn = null;
        UsbEndpoint epOut = null;
        for (int i = 0; i < dev.getInterfaceCount(); i++) {
            UsbInterface iface = dev.getInterface(i);
            UsbEndpoint inCandidate = null;
            UsbEndpoint outCandidate = null;
            for (int e = 0; e < iface.getEndpointCount(); e++) {
                UsbEndpoint ep = iface.getEndpoint(e);
                if (ep.getType() == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    if (ep.getDirection() == UsbConstants.USB_DIR_IN) inCandidate = ep;
                    else outCandidate = ep;
                }
            }
            if (inCandidate != null && outCandidate != null) {
                dataIface = iface;
                epIn = inCandidate;
                epOut = outCandidate;
                break;
            }
        }
        if (dataIface == null) {
            conn.close();
            return false;
        }
        for (int i = 0; i < dev.getInterfaceCount(); i++) {
            conn.claimInterface(dev.getInterface(i), true);
        }

        // Configura 115200 8N1 per Arduino Mega (CDC-ACM, CH340, CP210x o FTDI)
        int vid = dev.getVendorId();
        Log.d("VibraUSB", "openUsbDevice VID=" + Integer.toHexString(vid) + " PID=" + Integer.toHexString(dev.getProductId()));
        if (vid == 0x1A86) { // CH340
            conn.controlTransfer(0x40, 0xA1, 0, 0, null, 0, 1000);
            conn.controlTransfer(0x40, 0x9A, 0x1312, 0xCC03, null, 0, 1000); // 115200
            conn.controlTransfer(0x40, 0x9A, 0x0F2C, 0x0008, null, 0, 1000);
            conn.controlTransfer(0x40, 0x9A, 0x2518, 0x00C3, null, 0, 1000); // 8N1
            conn.controlTransfer(0x40, 0xA4, 0x9F, 0, null, 0, 1000);       // DTR+RTS active (active low)
        } else if (vid == 0x10C4) { // CP210x
            conn.controlTransfer(0x41, 0x00, 0x0001, 0, null, 0, 1000);
            byte[] baud = new byte[]{(byte)0x00, (byte)0xC2, (byte)0x01, (byte)0x00};
            conn.controlTransfer(0x41, 0x1E, 0, 0, baud, 4, 1000);
        } else if (vid == 0x0403) { // FTDI
            conn.controlTransfer(0x40, 0x00, 0, 0, null, 0, 1000);
            conn.controlTransfer(0x40, 0x03, 26, 0, null, 0, 1000); // 115200
            conn.controlTransfer(0x40, 0x01, 0x0303, 0, null, 0, 1000);
        } else { // Standard CDC-ACM (Arduino Mega 2560 16U2)
            byte[] lc = new byte[]{(byte)0x00, (byte)0xC2, (byte)0x01, (byte)0x00, 0, 0, 8};
            conn.controlTransfer(0x21, 0x20, 0, 0, lc, 7, 1000);
            conn.controlTransfer(0x21, 0x22, 0x03, 0, null, 0, 1000);
        }

        usbConn = conn;
        usbIface = dataIface;
        usbEpIn = epIn;
        usbEpOut = epOut;
        usbRunning = true;

        notifyJsSerial("USB_CONNECTED");
        usbReadThread = new Thread(() -> {
            byte[] buf = new byte[256];
            StringBuilder sb = new StringBuilder();
            while (usbRunning && usbConn != null) {
                int len = usbConn.bulkTransfer(usbEpIn, buf, buf.length, 250);
                if (len > 0) {
                    for (int i = 0; i < len; i++) {
                        char c = (char) (buf[i] & 0xFF);
                        if (c == '\n' || c == '\r') {
                            if (sb.length() > 0) {
                                final String line = sb.toString().trim();
                                sb.setLength(0);
                                notifyJsSerial(line);
                            }
                        } else if (sb.length() < 120) {
                            sb.append(c);
                        }
                    }
                }
            }
        });
        usbReadThread.start();
        return true;
    }

    private void closeUsb() {
        usbRunning = false;
        if (usbConn != null) {
            try {
                if (usbIface != null) usbConn.releaseInterface(usbIface);
                usbConn.close();
            } catch (Exception ignored) {}
        }
        usbConn = null;
        usbIface = null;
        usbEpIn = null;
        usbEpOut = null;
        notifyJsSerial("USB_DISCONNECTED");
    }

    private void notifyJsSerial(final String line) {
        if (webView == null) return;
        final String safe = line.replace("\\", "\\\\").replace("'", "\\'");
        runOnUiThread(() -> webView.evaluateJavascript(
                "if(window.onArduinoSerial){window.onArduinoSerial('" + safe + "');}", null));
    }
}
