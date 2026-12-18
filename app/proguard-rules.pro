# Project-specific R8 rules.
#
# Feedback is written to Firebase as a plain Map, so no model classes need to
# be kept for Firebase's reflection-based serializer. Glide and Firebase ship
# their own consumer rules.

# Keep line numbers so crash reports from release builds stay readable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
