# Keep Room & WorkManager generated database implementations (instantiated via reflection)
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.Worker { <init>(android.content.Context, androidx.work.WorkerParameters); }
-keep class * extends androidx.work.ListenableWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }
-keep class * extends androidx.work.CoroutineWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }
-keep class com.chuhari.village.notifications.NewsSyncWorker { *; }

# Keep AndroidX App Startup Initializers
-keep class * implements androidx.startup.Initializer { <init>(); }

# Keep Android components & Firebase Messaging Service
-keep class com.chuhari.village.ChuhariVillageApplication { *; }
-keep class com.chuhari.village.MainActivity { *; }
-keep class com.chuhari.village.notifications.VillageFirebaseMessagingService { *; }

# Keep Google Credentials / Identity / Firebase Auth classes instantiated via reflection
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-keep class com.google.android.gms.common.util.AndroidUtilsLight { *; }

# Keep Kotlin stdlib sequences & coroutines safe under R8
-keep class kotlin.sequences.** { *; }
-keep class kotlinx.coroutines.android.** { *; }
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
