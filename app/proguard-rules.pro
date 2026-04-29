-keep class java.beans.** { *; }
-dontwarn java.beans.BeanInfo
-dontwarn java.beans.FeatureDescriptor
-dontwarn java.beans.IntrospectionException
-dontwarn java.beans.Introspector
-dontwarn java.beans.PropertyDescriptor
-dontwarn com.google.j2objc.annotations.ReflectionSupport
-dontwarn com.google.j2objc.annotations.RetainedWith
-dontwarn com.google.j2objc.annotations.Weak

# ========== 基础配置 ==========
-optimizationpasses 5
-dontusemixedcaseclassnames
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# ========== 系统库保护 ==========
# Java Beans
-keep class java.beans.** { *; }
-dontwarn java.beans.**

# Android核心
-keep class android.view.** { *; }
-keep interface android.view.** { *; }
-keep class android.os.Parcelable { *; }

# ========== 第三方库保护 ==========
# Gson系列
-keep class com.google.gson.** { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken { *; }

# AndroidX系列
-keep class androidx.** { *; }
-dontwarn androidx.**

# j2objc注解（仅抑制警告）
-dontwarn com.google.j2objc.annotations.**

# ========== 应用特定保护 ==========
# 代码编辑器相关
-keep class org.eclipse.tm4e.** { *; }
-keep class io.github.rosemoe.sora.** { *; }

-keep class * extends androidx.fragment.app.Fragment { *; }

# ========== 关键成员保护 ==========
# 反射相关
-keepclassmembers class * {
    public <init>();
    public <init>(...);
    public void set*(***);
    public *** get*();
    @com.google.gson.annotations.SerializedName <fields>;
}

# Native方法
-keepclasseswithmembernames class * {
    native <methods>;
}

# R类资源
-keepclassmembers class **.R$* {
    public static <fields>;
}

# Parcelable Creator
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# 枚举方法
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
# 保留DataBinding
-keep class androidx.databinding.** { *; }
-dontwarn androidx.databinding.**

# 保留所有生成的Binding类
-keep class **.databinding.*Binding { *; }

-keepclassmembers class **.databinding.*Binding {
    public static ** inflate(android.view.LayoutInflater);
    public static ** inflate(android.view.LayoutInflater, android.view.ViewGroup, boolean);
    public static ** bind(android.view.View);
}
# Rikka material 库不混淆
-keep class rikka.** { *; }
-keep interface rikka.** { *; }
-keep enum rikka.** { *; }

-keep class androidx.appcompat.** { *; }
-keep interface androidx.appcompat.** { *; }

-keep class android.view.LayoutInflater$Factory2 { *; }
-keep interface android.view.LayoutInflater$Factory2 { *; }
-keep class * implements android.view.LayoutInflater$Factory2 { *; }

# 防止 Rikka 依赖被优化
-keepclasseswithmembers class * {
    rikka.layoutinflater.view.LayoutInflaterFactory ...;
}
-dontwarn rikka.**