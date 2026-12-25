package fr.wecraft.rebirth.monde.gen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lecteur JSON minimal : le moteur tourne aussi hors du jeu (tools/mondes), sans bibliothèque. */
final class Json {
    private final String s; private int i;
    private Json(String s) { this.s = s; }
    static Obj lire(String t) { return new Obj(cast(new Json(t).val())); }
    @SuppressWarnings("unchecked") private static Map<String, Object> cast(Object o) { return (Map<String, Object>) o; }

    private void blanc() { while (i < s.length() && s.charAt(i) <= ' ') i++; }
    private Object val() {
        blanc(); char c = s.charAt(i);
        if (c == '{') { i++; Map<String, Object> m = new LinkedHashMap<>(); blanc(); if (s.charAt(i) == '}') { i++; return m; } while (true) { blanc(); String k = str(); blanc(); i++; m.put(k, val()); blanc(); if (s.charAt(i++) == '}') return m; } }
        if (c == '[') { i++; List<Object> l = new ArrayList<>(); blanc(); if (s.charAt(i) == ']') { i++; return l; } while (true) { l.add(val()); blanc(); if (s.charAt(i++) == ']') return l; } }
        if (c == '"') return str();
        if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; } if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; } if (s.startsWith("null", i)) { i += 4; return null; }
        int a = i; while (i < s.length() && "+-.eE0123456789".indexOf(s.charAt(i)) >= 0) i++; return Double.parseDouble(s.substring(a, i));
    }
    private String str() {
        StringBuilder b = new StringBuilder(); i++;
        while (true) { char c = s.charAt(i++); if (c == '"') return b.toString(); if (c == '\\') { c = s.charAt(i++); if (c == 'u') { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; } else b.append(c == 'n' ? '\n' : c == 't' ? '\t' : c); } else b.append(c); }
    }

    /** Objet avec valeurs par défaut. */
    static final class Obj {
        final Map<String, Object> m; Obj(Map<String, Object> m) { this.m = m; }
        boolean a(String k) { return m.get(k) != null; }
        double d(String k, double v) { return m.get(k) instanceof Double x ? x : v; }
        int i(String k, int v) { return m.get(k) instanceof Double x ? (int) Math.round(x) : v; }
        String s(String k, String v) { return m.get(k) instanceof String x ? x : v; }
        boolean b(String k) { return Boolean.TRUE.equals(m.get(k)); }
        Obj o(String k) { return m.get(k) instanceof Map<?, ?> x ? new Obj(cast(x)) : null; }
        @SuppressWarnings("unchecked") List<Object> l(String k) { return m.get(k) instanceof List<?> x ? (List<Object>) x : List.of(); }
        String[] t(String k) { return l(k).stream().map(String::valueOf).toArray(String[]::new); }
        List<Obj> os(String k) { List<Obj> r = new ArrayList<>(); for (Object o : l(k)) r.add(new Obj(cast(o))); return r; }
    }
}
