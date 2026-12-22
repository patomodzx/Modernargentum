# ─────────────────────────────────────────────────────────────
#  ARGENTUM · R8 — ofuscación total
#  Créditos: PatoModzX · Team ModzX — Todos los derechos reservados.
#  NO se conserva NINGÚN nombre legible de las clases de la app.
#  Solo se mantienen los puntos de entrada que declara el manifiesto
#  (MainActivity y los servicios lo hace el propio R8 vía <manifest>).
# ─────────────────────────────────────────────────────────────
-optimizationpasses 5
-repackageclasses ""
-allowaccessmodification
-overloadaggressively

# Evita advertencias de clases opcionales del framework (multi-release)
-dontwarn android.os.**
-dontwarn android.app.**
