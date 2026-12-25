# Keep rules for this project.
#
# Important:
# Avoid broad package-level -keep rules here. AndroidX/Compose/ML Kit libraries
# already ship consumer rules, and broad keep rules can block R8 shrinking,
# causing very large APKs.
#
# Add highly-targeted keep rules only when you hit runtime reflection issues.

# Keep WebView JavascriptInterface methods from R8 full-mode removal/obfuscation
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
