# Keep runtime metadata used by annotations, reflection and Kotlin/Java interop.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Preserve source/line metadata for readable crash and mapping diagnostics.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# OkHttp and AndroidX libraries publish their own consumer rules.
# Add narrowly scoped keep rules here only when a verified reflection/JNI use requires them.
