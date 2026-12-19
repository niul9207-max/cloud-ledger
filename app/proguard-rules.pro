# Retrofit / Gson 反射用到的模型与接口
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.example.yunzhangben.data.remote.** { *; }
-keep class com.example.yunzhangben.data.model.** { *; }

# WorkManager 通过反射实例化 Worker
-keep class com.example.yunzhangben.worker.** { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keepnames class * extends androidx.work.ListenableWorker

-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**
