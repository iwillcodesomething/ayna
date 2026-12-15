package ayna.cekirdek.json

/**
 * Küçük JSON yazıcısı. Meta dışa aktarımları gibi ASCII dışındaki her karakteri \uXXXX
 * olarak kaçırır. Desteklenen değerler: Map, List, String, Number, Boolean, null.
 */
object JsonYazici {
    fun yaz(deger: Any?, girinti: Int = 2): String = StringBuilder().also { yaz(deger, it, girinti, 0) }.toString()

    private fun yaz(d: Any?, sb: StringBuilder, girinti: Int, derinlik: Int) {
        when (d) {
            null -> sb.append("null")
            is String -> dize(d, sb)
            is Boolean -> sb.append(d)
            is Int, is Long -> sb.append(d)
            is Double -> sb.append(if (d.isFinite()) d.toString() else "null")
            is Map<*, *> -> {
                if (d.isEmpty()) { sb.append("{}"); return }
                sb.append('{')
                var ilk = true
                for ((k, v) in d) {
                    if (!ilk) sb.append(',')
                    ilk = false
                    satir(sb, girinti, derinlik + 1)
                    dize(k.toString(), sb)
                    sb.append(if (girinti > 0) ": " else ":")
                    yaz(v, sb, girinti, derinlik + 1)
                }
                satir(sb, girinti, derinlik)
                sb.append('}')
            }
            is List<*> -> {
                if (d.isEmpty()) { sb.append("[]"); return }
                sb.append('[')
                d.forEachIndexed { i, v ->
                    if (i > 0) sb.append(',')
                    satir(sb, girinti, derinlik + 1)
                    yaz(v, sb, girinti, derinlik + 1)
                }
                satir(sb, girinti, derinlik)
                sb.append(']')
            }
            else -> throw IllegalArgumentException("Desteklenmeyen JSON değeri: ${d::class}")
        }
    }

    private fun satir(sb: StringBuilder, girinti: Int, derinlik: Int) {
        if (girinti <= 0) return
        sb.append('\n')
        repeat(girinti * derinlik) { sb.append(' ') }
    }

    private fun dize(s: String, sb: StringBuilder) {
        sb.append('"')
        for (c in s) {
            when {
                c == '"' -> sb.append("\\\"")
                c == '\\' -> sb.append("\\\\")
                c == '\n' -> sb.append("\\n")
                c == '\r' -> sb.append("\\r")
                c == '\t' -> sb.append("\\t")
                c.code < 0x20 || c.code > 0x7E -> sb.append("\\u").append(String.format("%04x", c.code))
                else -> sb.append(c)
            }
        }
        sb.append('"')
    }
}
