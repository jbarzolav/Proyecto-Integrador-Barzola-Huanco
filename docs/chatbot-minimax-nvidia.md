# Chatbot: MiniMax mediante NVIDIA API Catalog

Spring conserva `POST /api/chatbot/recomendaciones` (HU16) y `POST /api/chatbot/consultas-tecnicas` (HU17) sin cambios para web ni Android. El backend intenta primero MiniMax a través de `https://integrate.api.nvidia.com/v1/chat/completions`; si no hay configuración o falla, intenta Gemini y conserva el respaldo local existente. Solo se aceptan respuestas JSON con `mensaje` y `productosIds`; los productos recomendados se validan contra los disponibles en la base de datos.

Para configurar **MiniMax M3.1 Flash** en el proceso Spring:

- `NVIDIA_API_KEY`: clave privada obtenida en NVIDIA API Catalog. No colocarla en `application.properties`, Android, frontend, chats ni Git.
- `NVIDIA_MINIMAX_MODEL`: **identificador exacto de API** (campo `model`) del modelo MiniMax M3.1 Flash tal como aparece en el ejemplo de solicitud de NVIDIA. El nombre comercial puede no coincidir con este identificador; no adivinarlo.

Reiniciar Spring tras configurar ambas variables. No reutilizar `GEMINI_API_KEY`: esa variable es únicamente el respaldo opcional de Google AI Studio. Si no hay ninguna IA disponible, las recomendaciones usan búsqueda local y las consultas técnicas muestran el mensaje alternativo existente. No se ha probado aún una respuesta real de NVIDIA: faltan la clave y el identificador exacto del modelo, que debe aportar el propietario sin compartir la clave.
