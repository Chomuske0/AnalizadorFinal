package analizador.optimizacion;

import analizador.codigo_intermedio.intermedio.Cuadruplo;
import analizador.optimizacion.MetricasCosto.Tipo;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * OptimizadorLocal
 * ------------------------------------------------------------
 * Optimizacion LOCAL: el codigo se divide en BLOQUES BASICOS
 * (secuencias sin saltos ni etiquetas a la mitad) y cada bloque
 * se optimiza por separado, sin mirar los demas.
 *
 * Tecnicas aplicadas dentro de cada bloque (se repiten hasta que
 * ya no haya cambios):
 *   1. Propagacion de constantes y copias
 *   2. Plegado de constantes
 *   3. Simplificacion algebraica   (x+0, x*1, x*0, x-x, x/1)
 *   4. Reduccion de fuerza         (x*2 -> x+x)
 *   5. Eliminacion de subexpresiones comunes
 *   6. Eliminacion de codigo muerto
 *
 * Los operadores se reconocen con MetricasCosto.clasificar(), asi que
 * funciona igual con (=, +, -, *, /) que con (MOV, ADD, SUB, MUL, DIV).
 * ------------------------------------------------------------
 */
public class OptimizadorLocal {

    private static final String VACIO = "_";
    private static final int MAX_PASADAS = 10;

    public static final String T_PROPAGACION = "Propagacion de constantes/copias";
    public static final String T_PLEGADO = "Plegado de constantes";
    public static final String T_ALGEBRA = "Simplificacion algebraica";
    public static final String T_FUERZA = "Reduccion de fuerza";
    public static final String T_SUBEXPR = "Subexpresion comun";
    public static final String T_MUERTO = "Codigo muerto";

    /** Nombre del operador a usar al crear instrucciones nuevas (segun el estilo del generador). */
    private final Map<Tipo, String> nombres = new EnumMap<Tipo, String>(Tipo.class);

    // ==========================================
    // RESULTADOS
    // ==========================================

    /** Un bloque basico: su codigo antes, despues y los cambios aplicados. */
    public static class Bloque {
        private final int numero;
        private final List<Cuadruplo> original;
        private List<Cuadruplo> optimizado = new ArrayList<Cuadruplo>();
        private final List<String> cambios = new ArrayList<String>();
        private final Set<String> tecnicas = new LinkedHashSet<String>();

        Bloque(int numero, List<Cuadruplo> original) {
            this.numero = numero;
            this.original = original;
        }

        public int getNumero()                  { return numero; }
        public List<Cuadruplo> getOriginal()    { return original; }
        public List<Cuadruplo> getOptimizado()  { return optimizado; }
        public List<String> getCambios()        { return cambios; }
        public Set<String> getTecnicas()        { return tecnicas; }

        public int getCostoAntes()   { return MetricasCosto.calcular(original).getCostoTotal(); }
        public int getCostoDespues() { return MetricasCosto.calcular(optimizado).getCostoTotal(); }

        /** Texto con el antes, el despues y la lista de cambios del bloque. */
        public String getReporte() {
            StringBuilder sb = new StringBuilder();
            sb.append("=== BLOQUE ").append(numero)
              .append("  (instrucciones: ").append(original.size())
              .append(" -> ").append(optimizado.size())
              .append("  |  costo: ").append(getCostoAntes())
              .append(" -> ").append(getCostoDespues()).append(") ===\n");

            sb.append("Antes:\n");
            for (Cuadruplo q : original) {
                sb.append("   ").append(q.getNumero()).append(": ").append(texto(q)).append("\n");
            }

            sb.append("Despues:\n");
            if (optimizado.isEmpty()) {
                sb.append("   (bloque vacio)\n");
            }
            for (Cuadruplo q : optimizado) {
                sb.append("   ").append(q.getNumero()).append(": ").append(texto(q)).append("\n");
            }

            sb.append("Cambios aplicados:\n");
            if (cambios.isEmpty()) {
                sb.append("   (sin cambios)\n");
            }
            for (String c : cambios) {
                sb.append("   - ").append(c).append("\n");
            }
            return sb.toString();
        }
    }

    /** Resultado completo: todos los bloques y el codigo optimizado final. */
    public static class Resultado {
        private final List<Bloque> bloques = new ArrayList<Bloque>();
        private final List<Cuadruplo> codigo = new ArrayList<Cuadruplo>();

        public List<Bloque> getBloques()    { return bloques; }
        public List<Cuadruplo> getCodigo()  { return codigo; }
    }

    // ==========================================
    // PUNTO DE ENTRADA
    // ==========================================

    /** Devuelve solo el codigo optimizado (la lista original no se modifica). */
    public List<Cuadruplo> optimizar(List<Cuadruplo> codigo) {
        return optimizarPorBloques(codigo).getCodigo();
    }

    /** Divide en bloques basicos, optimiza cada uno y devuelve el detalle por bloque. */
    public Resultado optimizarPorBloques(List<Cuadruplo> codigo) {
        detectarNombres(codigo);

        Resultado resultado = new Resultado();
        int n = 1;
        for (List<Cuadruplo> trozo : dividirEnBloques(codigo)) {
            Bloque bloque = new Bloque(n++, trozo);
            optimizarBloque(bloque);
            resultado.bloques.add(bloque);
            resultado.codigo.addAll(bloque.optimizado);
        }
        for (int i = 0; i < resultado.codigo.size(); i++) {
            resultado.codigo.get(i).setNumero(i + 1);
        }
        return resultado;
    }

    // ==========================================
    // 1. BLOQUES BASICOS
    // ==========================================
    // Una etiqueta INICIA un bloque nuevo; un salto lo TERMINA.

    private List<List<Cuadruplo>> dividirEnBloques(List<Cuadruplo> codigo) {
        List<List<Cuadruplo>> bloques = new ArrayList<List<Cuadruplo>>();
        List<Cuadruplo> actual = new ArrayList<Cuadruplo>();

        for (Cuadruplo q : codigo) {
            Tipo tipo = MetricasCosto.clasificar(q.getOperador());

            if (tipo == Tipo.ETIQUETA && !actual.isEmpty()) {
                bloques.add(actual);
                actual = new ArrayList<Cuadruplo>();
            }
            actual.add(q);
            if (tipo == Tipo.SALTO) {
                bloques.add(actual);
                actual = new ArrayList<Cuadruplo>();
            }
        }
        if (!actual.isEmpty()) {
            bloques.add(actual);
        }
        return bloques;
    }

    // ==========================================
    // OPTIMIZACION DE UN BLOQUE
    // ==========================================

    private void optimizarBloque(Bloque bloque) {
        List<Cuadruplo> actual = new ArrayList<Cuadruplo>();
        for (Cuadruplo q : bloque.original) {
            actual.add(copiar(q));            // se trabaja con copias
        }

        for (int pasada = 0; pasada < MAX_PASADAS; pasada++) {
            int antes = bloque.cambios.size();
            actual = propagarYSimplificar(actual, bloque);
            actual = subexpresionesComunes(actual, bloque);
            actual = eliminarCodigoMuerto(actual, bloque);
            if (bloque.cambios.size() == antes) {
                break;                        // ya no hay mas cambios
            }
        }
        bloque.optimizado = actual;
    }

    // ---------- Propagacion + plegado + algebra + reduccion de fuerza ----------

    private List<Cuadruplo> propagarYSimplificar(List<Cuadruplo> bloque, Bloque info) {
        List<Cuadruplo> out = new ArrayList<Cuadruplo>();
        Map<String, String> valores = new HashMap<String, String>();   // variable -> constante o copia

        for (Cuadruplo q : bloque) {
            Tipo tipo = MetricasCosto.clasificar(q.getOperador());
            String res = q.getResultado();

            if (!esOperable(q, tipo)) {
                out.add(q);
                if (tipo != Tipo.SALTO && tipo != Tipo.ETIQUETA) {
                    // instruccion desconocida: puede modificar cualquiera de sus operandos
                    invalidar(valores, q.getArg1());
                    invalidar(valores, q.getArg2());
                    invalidar(valores, res);
                }
                continue;
            }

            // --- propagacion ---
            String a1 = sustituir(q.getArg1(), valores);
            String a2 = (tipo == Tipo.ASIGNACION) ? q.getArg2() : sustituir(q.getArg2(), valores);
            boolean sustituido = !a1.equals(q.getArg1()) || !a2.equals(q.getArg2());
            String intermedio = textoInstr(tipo, a1, a2, res);
            if (sustituido) {
                registrar(info, T_PROPAGACION, texto(q) + "  ->  " + intermedio);
            }

            // --- plegado / algebra / reduccion de fuerza ---
            Tipo nTipo = tipo;
            String tecnica = null;
            if (tipo != Tipo.ASIGNACION) {
                Simple s = simplificar(tipo, a1, a2);
                if (s != null) {
                    nTipo = s.tipo;
                    a1 = s.a1;
                    a2 = s.a2;
                    tecnica = s.tecnica;
                }
            }

            Cuadruplo resultado = q;
            if (sustituido || tecnica != null) {
                resultado = nuevo(q.getLinea(), nTipo, a1, a2, res);
                if (tecnica != null) {
                    registrar(info, tecnica, intermedio + "  ->  " + texto(resultado));
                }
            }
            out.add(resultado);

            // --- actualizar los valores conocidos ---
            invalidar(valores, res);
            if (nTipo == Tipo.ASIGNACION && !res.equals(a1)) {
                valores.put(res, a1);
            }
        }
        return out;
    }

    private static class Simple {
        final Tipo tipo;
        final String a1;
        final String a2;
        final String tecnica;

        Simple(Tipo tipo, String a1, String a2, String tecnica) {
            this.tipo = tipo;
            this.a1 = a1;
            this.a2 = a2;
            this.tecnica = tecnica;
        }
    }

    private Simple copia(String valor) {
        return new Simple(Tipo.ASIGNACION, valor, VACIO, T_ALGEBRA);
    }

    private Simple simplificar(Tipo tipo, String a1, String a2) {
        Double x = numero(a1);
        Double y = numero(a2);

        // Plegado de constantes
        if (x != null && y != null) {
            String r = plegar(tipo, a1, a2);
            return r == null ? null : new Simple(Tipo.ASIGNACION, r, VACIO, T_PLEGADO);
        }

        switch (tipo) {
            case SUMA:
                if (esValor(y, 0)) return copia(a1);              // x + 0
                if (esValor(x, 0)) return copia(a2);              // 0 + x
                break;
            case RESTA:
                if (esValor(y, 0)) return copia(a1);              // x - 0
                if (a1.equals(a2)) return copia("0");             // x - x
                break;
            case MULTIPLICACION:
                if (esValor(y, 1)) return copia(a1);              // x * 1
                if (esValor(x, 1)) return copia(a2);              // 1 * x
                if (esValor(x, 0) || esValor(y, 0)) return copia("0");   // x * 0
                if (esValor(y, 2)) return new Simple(Tipo.SUMA, a1, a1, T_FUERZA);   // x * 2 -> x + x
                if (esValor(x, 2)) return new Simple(Tipo.SUMA, a2, a2, T_FUERZA);   // 2 * x -> x + x
                break;
            case DIVISION:
                if (esValor(y, 1)) return copia(a1);              // x / 1
                break;
            default:
                break;
        }
        return null;
    }

    // ---------- Subexpresiones comunes ----------

    private List<Cuadruplo> subexpresionesComunes(List<Cuadruplo> bloque, Bloque info) {
        List<Cuadruplo> out = new ArrayList<Cuadruplo>();
        Map<String, Cuadruplo> disponibles = new HashMap<String, Cuadruplo>();

        for (Cuadruplo q : bloque) {
            Tipo tipo = MetricasCosto.clasificar(q.getOperador());
            String res = q.getResultado();

            if (!esOperable(q, tipo)) {
                out.add(q);
                if (tipo != Tipo.SALTO && tipo != Tipo.ETIQUETA) {
                    quitarDisponibles(disponibles, q.getArg1());
                    quitarDisponibles(disponibles, q.getArg2());
                    quitarDisponibles(disponibles, res);
                }
                continue;
            }

            if (tipo != Tipo.ASIGNACION) {
                Cuadruplo previo = disponibles.get(clave(tipo, q.getArg1(), q.getArg2()));
                if (previo != null) {
                    Cuadruplo reemplazo = nuevo(q.getLinea(), Tipo.ASIGNACION,
                            previo.getResultado(), VACIO, res);
                    registrar(info, T_SUBEXPR, texto(q) + "  ->  " + texto(reemplazo));
                    q = reemplazo;
                    tipo = Tipo.ASIGNACION;
                }
            }
            out.add(q);

            quitarDisponibles(disponibles, res);
            if (tipo != Tipo.ASIGNACION
                    && !res.equals(q.getArg1()) && !res.equals(q.getArg2())) {
                disponibles.put(clave(tipo, q.getArg1(), q.getArg2()), q);
            }
        }
        return out;
    }

    // ---------- Codigo muerto ----------
    // Recorre el bloque de atras hacia adelante.
    //  - Una escritura es muerta si el destino se sobrescribe despues sin leerse.
    //  - Un temporal (t1, t2...) que nadie lee despues tambien es muerto.
    //  - Las demas variables y registros se consideran vivos al salir del bloque.

    private List<Cuadruplo> eliminarCodigoMuerto(List<Cuadruplo> bloque, Bloque info) {
        LinkedList<Cuadruplo> out = new LinkedList<Cuadruplo>();
        Map<String, Boolean> vivo = new HashMap<String, Boolean>();

        for (int i = bloque.size() - 1; i >= 0; i--) {
            Cuadruplo q = bloque.get(i);
            Tipo tipo = MetricasCosto.clasificar(q.getOperador());
            boolean operable = esOperable(q, tipo);
            String res = q.getResultado();

            if (operable) {
                if (tipo == Tipo.ASIGNACION && res.equals(q.getArg1())) {
                    registrar(info, T_MUERTO, texto(q) + "  ->  (eliminada: asignacion a si misma)");
                    continue;
                }
                if (!estaVivo(vivo, res)) {
                    registrar(info, T_MUERTO, texto(q) + "  ->  (eliminada: el resultado no se usa)");
                    continue;
                }
                vivo.put(res, false);      // el valor anterior de res ya no importa
            }

            marcarLeido(vivo, q.getArg1());
            marcarLeido(vivo, q.getArg2());
            if (!operable && tipo != Tipo.SALTO && tipo != Tipo.ETIQUETA) {
                marcarLeido(vivo, res);    // instruccion desconocida: se asume que lee todo
            }
            out.addFirst(q);
        }
        return new ArrayList<Cuadruplo>(out);
    }

    // ==========================================
    // UTILIDADES
    // ==========================================

    private boolean esOperable(Cuadruplo q, Tipo tipo) {
        String a1 = q.getArg1();
        String a2 = q.getArg2();
        String r = q.getResultado();
        if (tipo == Tipo.ASIGNACION) {
            return !vacio(a1) && !vacio(r);
        }
        if (tipo == Tipo.SUMA || tipo == Tipo.RESTA
                || tipo == Tipo.MULTIPLICACION || tipo == Tipo.DIVISION) {
            return !vacio(a1) && !vacio(a2) && !vacio(r);
        }
        return false;
    }

    private void registrar(Bloque b, String tecnica, String detalle) {
        b.cambios.add("[" + tecnica + "] " + detalle);
        b.tecnicas.add(tecnica);
    }

    private void invalidar(Map<String, String> valores, String nombre) {
        if (vacio(nombre)) {
            return;
        }
        valores.remove(nombre);
        List<String> quitar = new ArrayList<String>();
        for (Map.Entry<String, String> e : valores.entrySet()) {
            if (e.getValue().equals(nombre)) {
                quitar.add(e.getKey());
            }
        }
        for (String k : quitar) {
            valores.remove(k);
        }
    }

    private void quitarDisponibles(Map<String, Cuadruplo> disp, String nombre) {
        if (vacio(nombre)) {
            return;
        }
        List<String> quitar = new ArrayList<String>();
        for (Map.Entry<String, Cuadruplo> e : disp.entrySet()) {
            Cuadruplo c = e.getValue();
            if (nombre.equals(c.getArg1()) || nombre.equals(c.getArg2())
                    || nombre.equals(c.getResultado())) {
                quitar.add(e.getKey());
            }
        }
        for (String k : quitar) {
            disp.remove(k);
        }
    }

    private String sustituir(String arg, Map<String, String> valores) {
        String v = valores.get(arg);
        return v != null ? v : arg;
    }

    private String clave(Tipo tipo, String a1, String a2) {
        if ((tipo == Tipo.SUMA || tipo == Tipo.MULTIPLICACION) && a1.compareTo(a2) > 0) {
            String t = a1;
            a1 = a2;
            a2 = t;                           // a+b == b+a
        }
        return tipo.name() + "|" + a1 + "|" + a2;
    }

    private boolean estaVivo(Map<String, Boolean> vivo, String nombre) {
        Boolean b = vivo.get(nombre);
        if (b != null) {
            return b;
        }
        return !esTemporal(nombre);           // temporales mueren al salir del bloque
    }

    private void marcarLeido(Map<String, Boolean> vivo, String nombre) {
        if (!vacio(nombre) && numero(nombre) == null) {
            vivo.put(nombre, true);
        }
    }

    private boolean vacio(String s) {
        return s == null || s.isEmpty() || VACIO.equals(s);
    }

    private boolean esTemporal(String s) {
        return s != null && s.matches("(?i)t\\d+");
    }

    private static boolean esValor(Double d, double v) {
        return d != null && d.doubleValue() == v;
    }

    /** Devuelve el valor numerico de una constante (decimal, 0x.. o ..h) o null si no lo es. */
    private Double numero(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        try {
            if (t.matches("(?i)0x[0-9a-f]+")) {
                return (double) Long.parseLong(t.substring(2), 16);
            }
            if (t.matches("(?i)[0-9][0-9a-f]*h")) {
                return (double) Long.parseLong(t.substring(0, t.length() - 1), 16);
            }
            if (t.matches("[-+]?\\d+(\\.\\d+)?")) {
                return Double.valueOf(t);
            }
        } catch (NumberFormatException e) {
            // no es constante
        }
        return null;
    }

    private String plegar(Tipo tipo, String s1, String s2) {
        double x = numero(s1);
        double y = numero(s2);
        boolean enteros = !s1.contains(".") && !s2.contains(".");
        double r;
        switch (tipo) {
            case SUMA:           r = x + y; break;
            case RESTA:          r = x - y; break;
            case MULTIPLICACION: r = x * y; break;
            case DIVISION:
                if (y == 0) {
                    return null;              // no se pliega una division entre cero
                }
                r = x / y;
                break;
            default:
                return null;
        }
        if (enteros) {
            return String.valueOf((long) r);  // aritmetica entera (como el 8086)
        }
        return String.valueOf(r);
    }

    // ---------- Construccion de cuadruplos ----------

    private Cuadruplo copiar(Cuadruplo q) {
        Cuadruplo c = new Cuadruplo(q.getLinea(), q.getOperador(), q.getArg1(),
                q.getArg2(), q.getResultado(), q.getCodigo());
        c.setNumero(q.getNumero());
        return c;
    }

    private Cuadruplo nuevo(int linea, Tipo tipo, String a1, String a2, String res) {
        return new Cuadruplo(linea, nombres.get(tipo), a1, a2, res,
                textoInstr(tipo, a1, a2, res));
    }

    private static String textoInstr(Tipo tipo, String a1, String a2, String res) {
        if (tipo == Tipo.ASIGNACION) {
            return res + " = " + a1;
        }
        return res + " = " + a1 + " " + simbolo(tipo) + " " + a2;
    }

    private static String simbolo(Tipo tipo) {
        switch (tipo) {
            case SUMA:           return "+";
            case RESTA:          return "-";
            case MULTIPLICACION: return "*";
            case DIVISION:       return "/";
            default:             return "=";
        }
    }

    /** Forma legible de un cuadruplo. */
    public static String texto(Cuadruplo q) {
        String c = q.getCodigo();
        if (c != null && !c.trim().isEmpty()) {
            return c.trim();
        }
        return "(" + q.getOperador() + ", " + q.getArg1() + ", "
                + q.getArg2() + ", " + q.getResultado() + ")";
    }

    /**
     * Averigua que nombres de operador usa el generador (MOV/ADD/... o =/+/...)
     * para crear instrucciones nuevas con el mismo estilo.
     */
    private void detectarNombres(List<Cuadruplo> codigo) {
        nombres.clear();
        boolean ensamblador = false;

        for (Cuadruplo q : codigo) {
            String op = q.getOperador();
            Tipo t = MetricasCosto.clasificar(op);
            boolean aritOAsigna = t == Tipo.ASIGNACION || t == Tipo.SUMA || t == Tipo.RESTA
                    || t == Tipo.MULTIPLICACION || t == Tipo.DIVISION;
            if (!aritOAsigna) {
                continue;
            }
            if (op.matches("(?i)[A-Z]+")) {
                ensamblador = true;
            }
            String mayus = op.trim().toUpperCase();
            if (!mayus.equals("INC") && !mayus.equals("DEC")
                    && !mayus.equals("IMUL") && !mayus.equals("IDIV")) {
                if (!nombres.containsKey(t)) {
                    nombres.put(t, op);
                }
            }
        }

        if (!nombres.containsKey(Tipo.ASIGNACION)) nombres.put(Tipo.ASIGNACION, ensamblador ? "MOV" : "=");
        if (!nombres.containsKey(Tipo.SUMA))       nombres.put(Tipo.SUMA, ensamblador ? "ADD" : "+");
        if (!nombres.containsKey(Tipo.RESTA))      nombres.put(Tipo.RESTA, ensamblador ? "SUB" : "-");
        if (!nombres.containsKey(Tipo.MULTIPLICACION)) nombres.put(Tipo.MULTIPLICACION, ensamblador ? "MUL" : "*");
        if (!nombres.containsKey(Tipo.DIVISION))   nombres.put(Tipo.DIVISION, ensamblador ? "DIV" : "/");
    }
}