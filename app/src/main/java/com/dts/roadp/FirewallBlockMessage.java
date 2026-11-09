package com.dts.roadp;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts support identifiers without displaying or executing the server HTML. */
final class FirewallBlockMessage {
    private FirewallBlockMessage() {}

    static String fromHtml(String html, String route, String table, int status) {
        if (html == null || html.isEmpty()) return null;
        String text = html.replaceAll("(?is)<(style|script)\\b[^>]*>.*?</\\1\\s*>", " ")
                .replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ").replace("&#160;", " ")
                .replaceAll("\\s+", " ");
        String attack = extract(text, "Attack");
        String message = extract(text, "Message");
        if (!Pattern.compile("Web\\s+Page\\s+Blocked", Pattern.CASE_INSENSITIVE).matcher(text).find()
                && (attack == null || message == null)) return null;
        return "Solicitud bloqueada por el firewall.\n"
                + "Ruta: " + value(route) + "\nTabla: " + value(table)
                + "\nHTTP: " + status
                + "\nAttack ID: " + value(attack)
                + "\nMessage ID: " + value(message)
                + "\nInforme estos datos a soporte.";
    }

    static String fromFailure(String route, String table, String detail) {
        String text = detail == null ? "" : detail.toLowerCase(java.util.Locale.ROOT);
        String reason;
        if (text.contains("socket closed")) {
            reason = "La conexion con el servicio se cerro antes de recibir la respuesta.";
        } else if (text.contains("timeout") || text.contains("timed out")) {
            reason = "Se agoto el tiempo de espera del servicio.";
        } else if (text.contains("sin conexi")) {
            reason = "No hay conexion de red disponible.";
        } else if (text.contains("500")) {
            reason = "El servidor devolvio un error HTTP 500. No se recibieron identificadores de bloqueo.";
        } else {
            reason = "No se pudo completar la recepcion. Informe este error a soporte.";
        }
        return "Ruta: " + value(route) + "\nTabla/etapa: "
                + (table == null || table.trim().isEmpty() ? "Prueba de conexion" : table)
                + "\n" + reason;
    }

    private static String extract(String text, String label) {
        Matcher matcher = Pattern.compile("\\b" + label + "\\s+ID\\s*:\\s*([A-Za-z0-9_-]+)",
                Pattern.CASE_INSENSITIVE).matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static String value(String value) {
        return value == null || value.trim().isEmpty() ? "No informado" : value;
    }
}
