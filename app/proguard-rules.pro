# TuTouch R8 / ProGuard Rules

# Preserve entry points referenced by AndroidManifest.xml
-keep public class com.tutouch.app.TuTouchApp
-keep public class com.tutouch.app.MainActivity
-keep public class com.tutouch.app.bluetooth.BluetoothHidService
-keep public class com.tutouch.app.bluetooth.TuTouchTileService
-keep public class com.tutouch.app.widget.TuTouchWidgetProvider
-keep class com.tutouch.app.bluetooth.BluetoothHidService$LocalBinder { *; }

# Keep enum entries used for persisted HostProfile IDs and RemoteAction dispatch
-keepclassmembers enum com.tutouch.app.hid.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep line numbers for clean crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
