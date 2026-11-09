package com.dts.roadp;

import android.database.Cursor;
import android.util.Log;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Presentation only: never use this filter in the pricing engine. */
final class PromotionVisibility {
    static final String PARAMETER_NAME = "PROMOCIONES_CONDICIONES_OCULTAS";
    static final String DEFAULT_HIDDEN = "ZK94,ZR94";

    private PromotionVisibility() { }

    static String visibleSql(BaseDatos con, String alias) {
        String value = DEFAULT_HIDDEN;
        Cursor cursor = null;
        try {
            cursor = con.OpenDT("SELECT VALOR FROM P_PARAMEXT WHERE UPPER(TRIM(NOMBRE))='" +
                    PARAMETER_NAME + "' ORDER BY ID DESC LIMIT 1");
            // An existing empty/null value explicitly enables every condition.
            if (cursor != null && cursor.moveToFirst()) value = cursor.getString(0);
        } catch (Exception e) {
            Log.w("PromotionVisibility", "Cannot read visibility parameter; using defaults", e);
        } finally {
            if (cursor != null) cursor.close();
        }
        return predicate(value, alias);
    }

    static String predicate(String value, String alias) {
        Set<String> codes = new LinkedHashSet<>();
        if (value != null) {
            for (String token : value.toUpperCase(Locale.US).split(",")) {
                String code = token.trim();
                if (code.matches("[A-Z][A-Z0-9]{3}")) codes.add(code);
            }
        }
        StringBuilder sql = new StringBuilder("(1=1");
        for (String code : codes) {
            // Complete codes in NOMBRE, including punctuation-delimited codes.
            sql.append(" AND (' ' || UPPER(IFNULL(").append(alias)
                    .append(".NOMBRE,'')) || ' ') NOT GLOB '*[^A-Z0-9]")
                    .append(code).append("[^A-Z0-9]*'");
        }
        return sql.append(")").toString();
    }

    static String productExistsSql(String productSql, String visibleSql) {
        return "EXISTS (SELECT 1 FROM P_DESCUENTO D WHERE " + visibleSql +
                " AND (D.PRODUCTO=" + productSql +
                " OR (D.PTIPO=6 AND EXISTS (SELECT 1 FROM P_DESCUENTO_COMBO_DET CD " +
                "WHERE CD.CODDESC=D.CODDESC AND CD.PRODUCTO=" + productSql + "))))";
    }
}
