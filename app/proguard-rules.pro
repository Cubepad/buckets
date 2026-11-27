# Project-specific R8 rules.
# Hilt, Room, Navigation (type-safe routes) and kotlinx.serialization ship their own consumer rules.

# Keep source file / line numbers so release crash stack traces stay readable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
