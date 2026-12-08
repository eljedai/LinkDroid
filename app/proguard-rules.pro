# Kadb implementa el protocolo ADB; sus clases se instancian desde la app.
-keep class com.flyfishxu.kadb.** { *; }
-dontwarn com.flyfishxu.kadb.**

# BouncyCastle se usa para el emparejamiento y los certificados. Sus proveedores y
# factorías resuelven clases por nombre, así que se conserva el paquete completo.
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**

# Dependencias opcionales que BouncyCastle referencia pero no se empaquetan.
-dontwarn javax.naming.**
-dontwarn javax.mail.**
-dontwarn org.slf4j.**
-dontwarn org.apache.**
