# BlackBox & Reflection Keep Rules
-keep class top.niunaijun.blackbox.** { *; }
-keep class top.niunaijun.blackboxa.** { *; }
-keep class top.niunaijun.jnihook.** { *; }
-keep class black.** { *; }
-keep class mirror.** { *; }
-keep class android.** { *; }
-keep class com.android.** { *; }
-keep class org.lsposed.** { *; }
-keep class rikka.shizuku.** { *; }
-keep class androidx.work.WorkManager { *; }
-keep class io.nexusclone.controls.TouchInjectorMain { *; }

-keep class top.niunaijun.blackreflection.** { *; }
-keep @top.niunaijun.blackreflection.annotation.BClass class * { *; }
-keep @top.niunaijun.blackreflection.annotation.BClassName class * { *; }
-keep @top.niunaijun.blackreflection.annotation.BClassNameNotProcess class * { *; }
-keepclasseswithmembernames class * {
    @top.niunaijun.blackreflection.annotation.BField.* <methods>;
    @top.niunaijun.blackreflection.annotation.BFieldNotProcess.* <methods>;
    @top.niunaijun.blackreflection.annotation.BFieldSetNotProcess.* <methods>;
    @top.niunaijun.blackreflection.annotation.BFieldCheckNotProcess.* <methods>;
    @top.niunaijun.blackreflection.annotation.BMethod.* <methods>;
    @top.niunaijun.blackreflection.annotation.BStaticField.* <methods>;
    @top.niunaijun.blackreflection.annotation.BStaticMethod.* <methods>;
    @top.niunaijun.blackreflection.annotation.BMethodCheckNotProcess.* <methods>;
    @top.niunaijun.blackreflection.annotation.BConstructor.* <methods>;
    @top.niunaijun.blackreflection.annotation.BConstructorNotProcess.* <methods>;
}

-dontwarn android.**
-dontwarn com.android.**
-dontwarn black.**
-dontwarn top.niunaijun.**
-dontwarn org.lsposed.**
-dontwarn org.osmdroid.**
-dontwarn okhttp3.**
-dontwarn okio.**
