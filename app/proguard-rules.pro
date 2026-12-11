# Keep LeetLingo data models and Firebase / Credential Manager classes safe under R8 full-mode minification
-keep class com.leetlingo.app.data.model.** { *; }

# Keep Google Identity & Credential Manager entrypoints
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Don't warn on optional reflection references
-dontwarn java.lang.invoke.StringConcatFactory
