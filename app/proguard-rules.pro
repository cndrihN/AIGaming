# Keep runtime-visible annotations and signatures used by Android and Kotlin reflection.
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Preserve Parcelable/Serializable implementations and their required creators.
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# R8 already includes optimized Android defaults; avoid broad package keep rules
# so app code and unused resources remain eligible for shrinking.
