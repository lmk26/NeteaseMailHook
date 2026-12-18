-keep class io.github.lmk26.neteasemailhook.ModernHookEntry {
    public <init>();
    <methods>;
}
-keep class io.github.lmk26.neteasemailhook.HookEntry {
    public <init>();
    <methods>;
}

-keep class io.github.libxposed.** { *; }
-keep class de.robv.android.xposed.** { *; }
-dontwarn io.github.libxposed.**
-dontwarn de.robv.android.xposed.**
