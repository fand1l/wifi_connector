# Shizuku starts this class by name in its own process, and calls its constructor reflectively.
-keep class app.wmap.shizuku.WifiShellService { <init>(...); }
-keep class app.wmap.shizuku.IWifiShell** { *; }
