# Keep Android entry points for Dot-phill
-keep public class id.zulhanpedia.dotphill.MainActivity { *; }
-keep public class id.zulhanpedia.dotphill.BridgeNotificationListener { *; }
-keep public class id.zulhanpedia.dotphill.PillOverlayService { *; }
-keep public class id.zulhanpedia.dotphill.BootReceiver { *; }
-keep class id.zulhanpedia.dotphill.** { *; }
-dontwarn kotlin.**
-dontwarn kotlinx.coroutines.**
