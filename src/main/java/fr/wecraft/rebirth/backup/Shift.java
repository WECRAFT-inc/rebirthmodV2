package fr.wecraft.rebirth.backup;

import com.google.gson.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Décale une sauvegarde quand le vaisseau a été recollé ailleurs : toute position située dans l'enveloppe de l'ancien
 * vaisseau est déplacée du même vecteur, quelle que soit sa forme (x/y/z, tableau, position compacte, texte, JSON).
 * Le reste (monde d'origine, planètes, spawn hors du vaisseau) n'est pas touché.
 */
public final class Shift {
    private final AABB from;
    private final int dx, dy, dz;
    public int moved;

    public Shift(AABB old, int dx, int dy, int dz) { this.from = old.inflate(48); this.dx = dx; this.dy = dy; this.dz = dz; }

    private boolean in(double x, double y, double z) { return from.contains(x, y, z); }
    private boolean in(long p) { return in(BlockPos.getX(p), BlockPos.getY(p), BlockPos.getZ(p)); }
    private long move(long p) { moved++; return BlockPos.asLong(BlockPos.getX(p) + dx, BlockPos.getY(p) + dy, BlockPos.getZ(p) + dz); }

    /** Suites de clés qui forment une position. */
    private static final String[][] AXES = {{"x", "y", "z"}, {"X", "Y", "Z"}, {"lx", "ly", "lz"}, {"x0", "y0", "z0"}, {"x1", "y1", "z1"}, {"x2", "y2", "z2"}, {"minX", "minY", "minZ"}, {"maxX", "maxY", "maxZ"}, {"SpawnX", "SpawnY", "SpawnZ"}, {"TileX", "TileY", "TileZ"}, {"ox", "oy", "oz"}, {"px", "py", "pz"}, {"tx", "ty", "tz"}};
    /** Longs qui sont des dates ou des compteurs, jamais des positions. */
    private static final Pattern NOT_POS = Pattern.compile("(?i).*(time|date|until|since|eta|day|seed|energy|amount|forced|removeat|last|uuid|balance).*");
    private static final Pattern TRIPLE = Pattern.compile("(-?\\d{1,8})([ ,;/_]{1,2})(-?\\d{1,5})\\2(-?\\d{1,8})");
    private static final Pattern LONG = Pattern.compile("-?\\d{8,19}");

    /* ------------------------------------------------ NBT */

    public Tag tag(Tag t, String key) {
        switch (t) {
            case CompoundTag c -> { compound(c); return c; }
            case ListTag l -> {
                if (l.size() == 3 && l.get(0) instanceof NumericTag a && l.get(1) instanceof NumericTag b && l.get(2) instanceof NumericTag d && !(a instanceof ByteTag) && !(a instanceof LongTag) && !key.equals("Motion") && in(a.getAsDouble(), b.getAsDouble(), d.getAsDouble())) {
                    l.setTag(0, num(a, dx)); l.setTag(1, num(b, dy)); l.setTag(2, num(d, dz)); moved++; return l;
                }
                for (int i = 0; i < l.size(); i++) l.setTag(i, tag(l.get(i), key));
                return l;
            }
            case IntArrayTag a -> {
                int[] v = a.getAsIntArray();
                if (v.length != 3 && v.length != 6) return a;      // 4 entiers : un UUID
                for (int i = 0; i + 2 < v.length; i += 3) if (!in(v[i], v[i + 1], v[i + 2])) return a;
                for (int i = 0; i + 2 < v.length; i += 3) { v[i] += dx; v[i + 1] += dy; v[i + 2] += dz; }
                moved++; return new IntArrayTag(v);
            }
            case LongArrayTag a -> { long[] v = a.getAsLongArray(); if (!NOT_POS.matcher(key).matches()) for (int i = 0; i < v.length; i++) if (in(v[i])) v[i] = move(v[i]); return new LongArrayTag(v); }
            case LongTag a -> { return !NOT_POS.matcher(key).matches() && in(a.getAsLong()) ? LongTag.valueOf(move(a.getAsLong())) : a; }
            case StringTag s -> { return StringTag.valueOf(text(s.getAsString(), key)); }
            default -> { return t; }
        }
    }

    private static Tag num(NumericTag t, double d) {
        return switch (t) { case IntTag i -> IntTag.valueOf(i.getAsInt() + (int) d); case FloatTag f -> FloatTag.valueOf(f.getAsFloat() + (float) d); case DoubleTag f -> DoubleTag.valueOf(f.getAsDouble() + d); default -> t; };
    }

    private void compound(CompoundTag c) {
        for (String[] a : AXES)
            if (c.get(a[0]) instanceof NumericTag x && c.get(a[1]) instanceof NumericTag y && c.get(a[2]) instanceof NumericTag z && in(x.getAsDouble(), y.getAsDouble(), z.getAsDouble())) {
                c.put(a[0], num(x, dx)); c.put(a[1], num(y, dy)); c.put(a[2], num(z, dz)); moved++;
            }
        // ponts : tranches de hauteur seules
        if (c.contains("y0", Tag.TAG_INT) && c.contains("y1", Tag.TAG_INT) && !c.contains("x0")) for (String k : new String[]{"y0", "y1"}) if (c.getInt(k) >= from.minY && c.getInt(k) <= from.maxY) c.putInt(k, c.getInt(k) + dy);
        for (String k : new ArrayList<>(c.getAllKeys())) {
            Tag t = tag(c.get(k), k); String nk = keyText(k);
            if (!nk.equals(k)) c.remove(k);
            c.put(nk, t);
        }
    }

    /* ------------------------------------------------ textes et JSON */

    private String keyText(String k) { return k.length() < 5 || k.length() > 80 ? k : triples(k, true); }

    private String text(String s, String key) {
        String t = s.stripLeading();
        if (t.startsWith("{") || t.startsWith("[")) {
            try { int n = moved; JsonElement e = json(JsonParser.parseString(s), key); return moved == n ? s : e.toString(); } catch (JsonParseException e) { return s; }
        }
        return s.length() > 200 ? s : triples(s, false);
    }

    private String triples(String s, boolean longs) {
        if (LONG.matcher(s).matches()) {
            try { long v = Long.parseLong(s); return (longs || v > 1L << 42 || v < 0) && in(v) ? Long.toString(move(v)) : s; } catch (NumberFormatException e) { return s; }
        }
        Matcher m = TRIPLE.matcher(s); StringBuilder b = new StringBuilder();
        while (m.find()) {
            int x = Integer.parseInt(m.group(1)), y = Integer.parseInt(m.group(3)), z = Integer.parseInt(m.group(4));
            if (in(x, y, z)) { moved++; m.appendReplacement(b, Matcher.quoteReplacement((x + dx) + m.group(2) + (y + dy) + m.group(2) + (z + dz))); } else m.appendReplacement(b, Matcher.quoteReplacement(m.group()));
        }
        return m.appendTail(b).toString();
    }

    private static boolean isNum(JsonElement e) { return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber(); }
    private static JsonPrimitive num(JsonElement e, int d) { String s = e.getAsString(); return s.contains(".") || s.contains("E") ? new JsonPrimitive(e.getAsDouble() + d) : new JsonPrimitive(e.getAsLong() + d); }

    private JsonElement json(JsonElement e, String key) {
        if (e.isJsonArray()) {
            JsonArray a = e.getAsJsonArray();
            if ((a.size() == 3 || a.size() == 6) && a.asList().stream().allMatch(Shift::isNum) && in(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble())) {
                for (int i = 0; i < a.size(); i += 3) { a.set(i, num(a.get(i), dx)); a.set(i + 1, num(a.get(i + 1), dy)); a.set(i + 2, num(a.get(i + 2), dz)); }
                moved++; return a;
            }
            for (int i = 0; i < a.size(); i++) a.set(i, json(a.get(i), key));
            return a;
        }
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            for (String[] x : AXES)
                if (isNum(o.get(x[0])) && isNum(o.get(x[1])) && isNum(o.get(x[2])) && in(o.get(x[0]).getAsDouble(), o.get(x[1]).getAsDouble(), o.get(x[2]).getAsDouble())) {
                    o.add(x[0], num(o.get(x[0]), dx)); o.add(x[1], num(o.get(x[1]), dy)); o.add(x[2], num(o.get(x[2]), dz)); moved++;
                }
            JsonObject out = new JsonObject();
            for (Map.Entry<String, JsonElement> en : o.entrySet()) out.add(keyText(en.getKey()), json(en.getValue(), en.getKey()));
            return out;
        }
        if (isNum(e)) {
            String s = e.getAsString();
            if (s.contains(".") || NOT_POS.matcher(key).matches() || !LONG.matcher(s).matches()) return e;
            long v = e.getAsLong();
            return (v > 1L << 42 || v < 0) && in(v) ? new JsonPrimitive(move(v)) : e;
        }
        return e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() ? new JsonPrimitive(text(e.getAsString(), key)) : e;
    }

    /** Contrôle rapide, lancé par l'autotest : chaque forme de position est décalée, le reste ne bouge pas. */
    public static String check() {
        Shift s = new Shift(new AABB(1000, 60, 1000, 1200, 160, 1400), 500, 10, -300);
        CompoundTag c = new CompoundTag();
        c.putLong("p", new BlockPos(1100, 100, 1200).asLong()); c.putLong("time", new BlockPos(1100, 100, 1200).asLong());
        c.putIntArray("pos", new int[]{1100, 100, 1200}); c.putInt("x", 1100); c.putInt("y", 100); c.putInt("z", 1200);
        c.putString("k", "minecraft:overworld|1100,100,1200"); c.putString("j", "{\"cells\":[[1100,100,1200],[5,5,5]],\"n\":3}");
        c.putInt("a1100,100,1200", 1); c.putLong("far", new BlockPos(5, 5, 5).asLong());
        s.tag(c, "");
        boolean ok = c.getLong("p") == new BlockPos(1600, 110, 900).asLong() && c.getLong("time") == new BlockPos(1100, 100, 1200).asLong() && c.getIntArray("pos")[0] == 1600 && c.getInt("z") == 900
                && c.getString("k").equals("minecraft:overworld|1600,110,900") && c.getString("j").equals("{\"cells\":[[1600,110,900],[5,5,5]],\"n\":3}") && c.contains("a1600,110,900") && c.getLong("far") == new BlockPos(5, 5, 5).asLong();
        return ok ? null : c.toString();
    }
}
