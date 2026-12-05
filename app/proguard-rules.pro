# MilkMate ProGuard / R8 rules.
# The application is shipped with minification disabled, but these rules keep
# the project ready for future shrinking without breaking Room / Hilt reflection.

-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-dontwarn kotlinx.**
