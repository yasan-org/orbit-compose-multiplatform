# Narrowing a return type leaves okio's `Source.buffer()` returning a type that its bytecode does not, which the
# JVM rejects with a "VerifyError: Bad return type" when it first uses the class (Okio__OkioKt).
-optimizations !method/specialization/returntype
