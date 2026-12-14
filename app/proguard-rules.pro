# Grid Studio ProGuard rules.
# Custom views are inflated from XML and referenced by name, so keep them.
-keep class com.satyammishra.gridstudio.ui.** { *; }
-keep class com.satyammishra.gridstudio.model.** { *; }

# Material Components / AndroidX keep rules are bundled with the libraries.
-dontwarn androidx.**

# Google ID token parsing uses reflection-free data classes, but R8 should not
# rename the credential types referenced by the Credential Manager result.
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class com.satyammishra.gridstudio.auth.** { *; }
