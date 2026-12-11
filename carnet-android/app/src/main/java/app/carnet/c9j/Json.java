package app.carnet.c9j;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON minimal sans dépendance. Mêmes types que le JavaScript du site :
 * objet = LinkedHashMap (ordre conservé), tableau = ArrayList, nombre = Double,
 * texte = String, booléen = Boolean, null = null.
 * La sérialisation reproduit JSON.stringify (nombres entiers sans décimale, accents non échappés).
 */
final class Json {
    private Json() {}

    static final class ParseError extends Exception {
        ParseError(String m) { super(m); }
    }

    /* ---------- lecture ---------- */
    static Object parse(String s) throws ParseError {
        P p = new P(s);
        p.ws();
        Object v = p.value(0);
        p.ws();
        if (p.i != s.length()) throw new ParseError("Texte en trop à la position " + p.i);
        return v;
    }

    private static final class P {
        final String s;
        int i = 0;
        P(String s) { this.s = s; }

        void ws() {
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') i++; else break;
            }
        }

        ParseError err(String m) { return new ParseError(m + " à la position " + i); }

        Object value(int depth) throws ParseError {
            if (depth > 200) throw err("Imbrication trop profonde");
            if (i >= s.length()) throw err("Fin inattendue");
            char c = s.charAt(i);
            switch (c) {
                case '{': return object(depth);
                case '[': return array(depth);
                case '"': return string();
                case 't': lit("true"); return Boolean.TRUE;
                case 'f': lit("false"); return Boolean.FALSE;
                case 'n': lit("null"); return null;
                default:
                    if (c == '-' || (c >= '0' && c <= '9')) return number();
                    throw err("Caractère inattendu '" + c + "'");
            }
        }

        void lit(String w) throws ParseError {
            if (!s.startsWith(w, i)) throw err("Valeur invalide");
            i += w.length();
        }

        Map<String, Object> object(int depth) throws ParseError {
            Map<String, Object> m = new LinkedHashMap<>();
            i++; ws();
            if (i < s.length() && s.charAt(i) == '}') { i++; return m; }
            while (true) {
                ws();
                if (i >= s.length() || s.charAt(i) != '"') throw err("Clé attendue");
                String k = string();
                ws();
                if (i >= s.length() || s.charAt(i) != ':') throw err("':' attendu");
                i++; ws();
                m.put(k, value(depth + 1));
                ws();
                if (i >= s.length()) throw err("Fin inattendue");
                char c = s.charAt(i++);
                if (c == '}') return m;
                if (c != ',') { i--; throw err("',' ou '}' attendu"); }
            }
        }

        List<Object> array(int depth) throws ParseError {
            List<Object> l = new ArrayList<>();
            i++; ws();
            if (i < s.length() && s.charAt(i) == ']') { i++; return l; }
            while (true) {
                ws();
                l.add(value(depth + 1));
                ws();
                if (i >= s.length()) throw err("Fin inattendue");
                char c = s.charAt(i++);
                if (c == ']') return l;
                if (c != ',') { i--; throw err("',' ou ']' attendu"); }
            }
        }

        String string() throws ParseError {
            StringBuilder b = new StringBuilder();
            i++;
            while (true) {
                if (i >= s.length()) throw err("Texte non terminé");
                char c = s.charAt(i++);
                if (c == '"') return b.toString();
                if (c < 0x20) { i--; throw err("Caractère de contrôle dans un texte"); }
                if (c != '\\') { b.append(c); continue; }
                if (i >= s.length()) throw err("Échappement incomplet");
                char e = s.charAt(i++);
                switch (e) {
                    case '"': b.append('"'); break;
                    case '\\': b.append('\\'); break;
                    case '/': b.append('/'); break;
                    case 'b': b.append('\b'); break;
                    case 'f': b.append('\f'); break;
                    case 'n': b.append('\n'); break;
                    case 'r': b.append('\r'); break;
                    case 't': b.append('\t'); break;
                    case 'u':
                        if (i + 4 > s.length()) throw err("Échappement \\u incomplet");
                        int cp = 0;
                        for (int k = 0; k < 4; k++) {
                            int d = Character.digit(s.charAt(i + k), 16);
                            if (d < 0) throw err("Échappement \\u invalide");
                            cp = cp * 16 + d;
                        }
                        i += 4;
                        b.append((char) cp);
                        break;
                    default: i--; throw err("Échappement inconnu");
                }
            }
        }

        Double number() throws ParseError {
            int st = i;
            if (s.charAt(i) == '-') i++;
            if (i >= s.length()) throw err("Nombre invalide");
            if (s.charAt(i) == '0') i++;
            else if (s.charAt(i) >= '1' && s.charAt(i) <= '9') { while (i < s.length() && isDigit(s.charAt(i))) i++; }
            else throw err("Nombre invalide");
            if (i < s.length() && s.charAt(i) == '.') {
                i++;
                int d0 = i;
                while (i < s.length() && isDigit(s.charAt(i))) i++;
                if (i == d0) throw err("Nombre invalide");
            }
            if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
                i++;
                if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) i++;
                int d0 = i;
                while (i < s.length() && isDigit(s.charAt(i))) i++;
                if (i == d0) throw err("Nombre invalide");
            }
            return Double.valueOf(Double.parseDouble(s.substring(st, i)));
        }

        static boolean isDigit(char c) { return c >= '0' && c <= '9'; }
    }

    /* ---------- écriture ---------- */
    static String stringify(Object v) {
        StringBuilder b = new StringBuilder(256);
        write(b, v);
        return b.toString();
    }

    @SuppressWarnings("unchecked")
    private static void write(StringBuilder b, Object v) {
        if (v == null) { b.append("null"); return; }
        if (v instanceof String) { quote(b, (String) v); return; }
        if (v instanceof Boolean) { b.append(((Boolean) v) ? "true" : "false"); return; }
        if (v instanceof Number) { b.append(numberToString(((Number) v).doubleValue())); return; }
        if (v instanceof Map) {
            b.append('{');
            boolean first = true;
            for (Map.Entry<String, Object> e : ((Map<String, Object>) v).entrySet()) {
                if (!first) b.append(',');
                first = false;
                quote(b, e.getKey());
                b.append(':');
                write(b, e.getValue());
            }
            b.append('}');
            return;
        }
        if (v instanceof List) {
            b.append('[');
            boolean first = true;
            for (Object o : (List<Object>) v) {
                if (!first) b.append(',');
                first = false;
                write(b, o);
            }
            b.append(']');
            return;
        }
        throw new IllegalArgumentException("Type non supporté : " + v.getClass());
    }

    /** Équivalent de String(nombre) de JavaScript, pour les valeurs courantes. */
    static String numberToString(double d) {
        if (Double.isNaN(d) || Double.isInfinite(d)) return "null";
        if (d == 0) return "0";
        if (d == Math.rint(d) && Math.abs(d) < 1e21) {
            return Math.abs(d) < 1e15 ? new BigDecimal(d).toPlainString() : new BigDecimal(Double.toString(d)).stripTrailingZeros().toPlainString();
        }
        double a = Math.abs(d);
        if (a >= 1e-6 && a < 1e21) return new BigDecimal(Double.toString(d)).stripTrailingZeros().toPlainString();
        // Écriture exponentielle à la JavaScript : 1e-7, 1.5e+21
        String t = Double.toString(d); // ex. 1.5E-7
        int e = t.indexOf('E');
        String mant = t.substring(0, e), exp = t.substring(e + 1);
        if (mant.endsWith(".0")) mant = mant.substring(0, mant.length() - 2);
        if (!exp.startsWith("-")) exp = "+" + exp;
        return mant + "e" + exp;
    }

    private static void quote(StringBuilder b, String s) {
        b.append('"');
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\b': b.append("\\b"); break;
                case '\f': b.append("\\f"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    boolean lone = Character.isHighSurrogate(c) ? !(k + 1 < s.length() && Character.isLowSurrogate(s.charAt(k + 1)))
                        : Character.isLowSurrogate(c) && !(k > 0 && Character.isHighSurrogate(s.charAt(k - 1)));
                    if (c < 0x20 || lone) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
            }
        }
        b.append('"');
    }
}
