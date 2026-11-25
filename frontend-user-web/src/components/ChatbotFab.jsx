import { useState } from 'react'
import ChatbotRecomendaciones from './ChatbotRecomendaciones.jsx'

/**
 * Rediseño UI/UX - Chatbot IA (HU 16 / HU 17) como widget flotante.
 * Botón FAB en la esquina inferior derecha que abre/cierra la ventana
 * de chat sin ocupar una página del sitio.
 */
export default function ChatbotFab() {
    const [abierto, setAbierto] = useState(false)

    return (
        <>
            <button
                type="button"
                className={`fab-chatbot${abierto ? ' abierto' : ''}`}
                onClick={() => setAbierto((valor) => !valor)}
                aria-label={abierto ? 'Cerrar el asistente' : 'Abrir el asistente IA de PulgaTec'}
                aria-expanded={abierto}
            >
                {abierto ? '✕' : <svg className="fab-chatbot-icon" viewBox="0 0 32 32" aria-hidden="true" focusable="false">
                    <path d="M16 4v4M13.5 4h5" />
                    <rect x="5" y="9" width="22" height="18" rx="6" />
                    <path d="M10 16h.01M22 16h.01M11 22h10M2 15v6M30 15v6" />
                </svg>}
            </button>

            {abierto && (
                <div className="chatbot-panel" role="dialog" aria-label="Asistente PulgaTec">
                    <div className="chatbot-panel-cabecera">
                    <strong>Asistente IA PulgaTec</strong>
                        <button
                            type="button"
                            className="modal-cerrar chatbot-cerrar"
                            onClick={() => setAbierto(false)}
                            aria-label="Cerrar el asistente"
                        >
                            ✕
                        </button>
                    </div>

                    <div className="chatbot-panel-cuerpo">
                        <ChatbotRecomendaciones />
                    </div>
                </div>
            )}
        </>
    )
}
