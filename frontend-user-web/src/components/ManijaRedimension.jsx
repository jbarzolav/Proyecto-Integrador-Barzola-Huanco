export default function ManijaRedimension({
    lado = 'derecho',
    ancho,
    minimo,
    maximo,
    etiqueta,
    onRedimensionar
}) {
    function obtenerAncho(evento) {
        if (lado === 'izquierdo') return window.innerWidth - evento.clientX
        const contenedor = evento.currentTarget.parentElement
        return evento.clientX - contenedor.getBoundingClientRect().left
    }

    function iniciarArrastre(evento) {
        if (evento.button !== 0) return
        evento.preventDefault()
        evento.currentTarget.setPointerCapture(evento.pointerId)
    }

    function actualizarArrastre(evento) {
        if (!evento.currentTarget.hasPointerCapture(evento.pointerId)) return
        onRedimensionar(Math.min(maximo, Math.max(minimo, obtenerAncho(evento))))
    }

    function ajustarTeclado(evento) {
        const paso = evento.shiftKey ? 40 : 16
        let siguiente
        if (evento.key === 'ArrowRight') siguiente = ancho + (lado === 'derecho' ? paso : -paso)
        else if (evento.key === 'ArrowLeft') siguiente = ancho + (lado === 'derecho' ? -paso : paso)
        else if (evento.key === 'Home') siguiente = minimo
        else if (evento.key === 'End') siguiente = maximo
        else return
        evento.preventDefault()
        onRedimensionar(Math.min(maximo, Math.max(minimo, siguiente)))
    }

    return (
        <div
            className={`manija-redimension manija-redimension-${lado}`}
            role="separator"
            aria-orientation="vertical"
            aria-label={etiqueta}
            aria-valuemin={minimo}
            aria-valuemax={maximo}
            aria-valuenow={Math.round(ancho)}
            tabIndex={0}
            onPointerDown={iniciarArrastre}
            onPointerMove={actualizarArrastre}
            onKeyDown={ajustarTeclado}
        >
            <span aria-hidden="true" />
        </div>
    )
}
