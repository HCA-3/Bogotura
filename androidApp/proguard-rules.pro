# Reglas de ofuscación y endurecimiento R8 para BogoRuta (Release)

# Eliminar logs de depuración en compilaciones de producción para evitar fuga de información
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Conservar metadatos necesarios para Kotlin Coroutines, ViewModel y OSMDroid
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.example.bogoruta.presentation.viewmodel.** { *; }
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**
