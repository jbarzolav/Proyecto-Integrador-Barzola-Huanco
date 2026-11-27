package com.ejemplo.backenduserapi.entity;

/** Acciones de negocio autorizadas para persistir en el historial de auditoría. */
public enum AccionAuditoria {
    LOGIN,
    LOGOUT,
    CAMBIO_ROL,
    DESACTIVAR_CUENTA,
    REACTIVAR_CUENTA,
    RESTABLECIMIENTO_CONTRASENA
}
