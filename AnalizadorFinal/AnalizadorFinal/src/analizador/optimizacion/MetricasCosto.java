package analizador.optimizacion;

import analizador.codigo_intermedio.intermedio.Cuadruplo;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * MetricasCosto
 * ------------------------------------------------------------
 * Calcula las metricas de costo de una lista de cuadruplos.
 * Se usa ANTES de optimizar (y despues, para comparar).
 *
 * Cada tipo de instruccion tiene:
 *   - costo relativo : peso simple para comparar (editable)
 *   - ciclos 8086    : ciclos de reloj aproximados (registro de 16 bits)
 * Puedes cambiar los numeros del enum Tipo segun lo que pida tu profesor.
 * ------------------------------------------------------------
 */
public class MetricasCosto {

    public enum Tipo {
        //                nombre              relativo  ciclos 8086
        ASIGNACION      ("Asignacion (MOV)",      1,        2),
        SUMA            ("Suma (ADD)",            2,        3),
        RESTA           ("Resta (SUB)",           2,        3),
        MULTIPLICACION  ("Multiplicacion (MUL)",  5,      118),
        DIVISION        ("Division (DIV)",       10,      144),
        SALTO           ("Salto (JMP/IF)",        3,       15),
        ETIQUETA        ("Etiqueta",              0,        0),
        OTRO            ("Otra instruccion",      1,        2);

        private final String nombre;
        private final int costoRelativo;
        private final int ciclos;

        Tipo(String nombre, int costoRelativo, int ciclos) {
            this.nombre = nombre;
            this.costoRelativo = costoRelativo;
            this.ciclos = ciclos;
        }

        public String getNombre()       { return nombre; }
        public int getCostoRelativo()   { return costoRelativo; }
        public int getCiclos()          { return ciclos; }
    }

    private static final String VACIO = "_";

    private final Map<Tipo, Integer> conteo = new EnumMap<Tipo, Integer>(Tipo.class);
    private final Set<String> variables = new TreeSet<String>();
    private final Set<String> registros = new TreeSet<String>();
    private final Set<String> temporales = new TreeSet<String>();
    private final Set<String> constantes = new TreeSet<String>();
    private int totalInstrucciones;

    private MetricasCosto() {
        for (Tipo t : Tipo.values()) {
            conteo.put(t, 0);
        }
    }

    // ==========================================
    // CALCULO
    // ==========================================

    public static MetricasCosto calcular(List<Cuadruplo> codigo) {
        MetricasCosto m = new MetricasCosto();
        if (codigo == null) {
            return m;
        }
        for (Cuadruplo q : codigo) {
            Tipo tipo = clasificar(q.getOperador());
            m.conteo.put(tipo, m.conteo.get(tipo) + 1);
            m.totalInstrucciones++;

            if (tipo == Tipo.ETIQUETA) {
                continue;                 // el nombre de una etiqueta no es variable
            }
            m.registrarOperando(q.getArg1());
            m.registrarOperando(q.getArg2());
            if (tipo != Tipo.SALTO) {     // en un salto el resultado es la etiqueta destino
                m.registrarOperando(q.getResultado());
            }
        }
        return m;
    }

    /** Convierte el operador del cuadruplo (MOV, ADD, =, +, ...) en un tipo de costo. */
    public static Tipo clasificar(String operador) {
        if (operador == null) {
            return Tipo.OTRO;
        }
        String op = operador.trim().toUpperCase();
        switch (op) {
            case "=": case "MOV": case "ASIGNA": case "ASIGNACION":
                return Tipo.ASIGNACION;
            case "+": case "ADD": case "INC":
                return Tipo.SUMA;
            case "-": case "SUB": case "DEC":
                return Tipo.RESTA;
            case "*": case "MUL": case "IMUL":
                return Tipo.MULTIPLICACION;
            case "/": case "DIV": case "IDIV":
                return Tipo.DIVISION;
            case "LABEL": case "ETIQUETA":
                return Tipo.ETIQUETA;
            default:
                break;
        }
        if (op.equals("GOTO") || op.startsWith("J") || op.startsWith("IF")) {
            return Tipo.SALTO;
        }
        return Tipo.OTRO;
    }

    private void registrarOperando(String s) {
        if (s == null || s.isEmpty() || VACIO.equals(s)) {
            return;
        }
        if (s.matches("(?i)0x[0-9a-f]+|[0-9][0-9a-f]*h|\\d+(\\.\\d+)?")) {
            constantes.add(s);
        } else if (s.matches("(?i)t\\d+")) {
            temporales.add(s);
        } else if (s.matches("(?i)[A-D][XHL]|SI|DI|BP|SP")) {
            registros.add(s.toUpperCase());
        } else {
            variables.add(s);
        }
    }

    // ==========================================
    // CONSULTAS
    // ==========================================

    public int getTotalInstrucciones()      { return totalInstrucciones; }

    public int getConteo(Tipo t)            { return conteo.get(t); }

    public int getCostoTipo(Tipo t)         { return conteo.get(t) * t.getCostoRelativo(); }

    public int getCiclosTipo(Tipo t)        { return conteo.get(t) * t.getCiclos(); }

    public int getOperacionesAritmeticas() {
        return getConteo(Tipo.SUMA) + getConteo(Tipo.RESTA)
                + getConteo(Tipo.MULTIPLICACION) + getConteo(Tipo.DIVISION);
    }

    public int getCostoTotal() {
        int total = 0;
        for (Tipo t : Tipo.values()) {
            total += getCostoTipo(t);
        }
        return total;
    }

    public int getCiclosTotales() {
        int total = 0;
        for (Tipo t : Tipo.values()) {
            total += getCiclosTipo(t);
        }
        return total;
    }

    public double getCostoPromedio() {
        return totalInstrucciones == 0 ? 0 : (double) getCostoTotal() / totalInstrucciones;
    }

    public Set<String> getVariables()   { return variables; }
    public Set<String> getRegistros()   { return registros; }
    public Set<String> getTemporales()  { return temporales; }
    public Set<String> getConstantes()  { return constantes; }
}