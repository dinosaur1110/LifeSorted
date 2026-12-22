# Keep domain & settings enums whose names are persisted in Room / DataStore via .name and valueOf()
-keep enum com.lifesorted.app.** { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Room entities
-keep class com.lifesorted.app.data.local.** { *; }

# Keep Android AppFunctions service, generated inventories, and serializable models for Gemini IPC
-keep class com.lifesorted.app.appfunctions.** { *; }
-keep class appfunctions_aggregated_deps.** { *; }

# Keep WorkManager worker constructor
-keep class com.lifesorted.app.core.notifications.BillingReminderWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
