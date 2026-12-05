package codigo_objeto;

import analizador.codigo_intermedio.Cuadruplo;
import analizador.optimizacion.MetricasCosto;
import analizador.optimizacion.MetricasCosto.Tipo;
import analizador.optimizacion.OptimizadorLocal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * GeneradorCodigoObjeto
 * ------------------------------------------------------------
 * Ultima fase del analizador: traduce los cuadruplos (ya optimizados)
 * a codigo objeto en ensamblador 8086 (formato MASM / EMU8086).
 *
 * Reglas de traduccion:
 *   x = y            ->  MOV x, y            (por un registro si ambos son memoria)
 *   x = y + z        ->  MOV R, y / ADD R, z / MOV x, R
 *   x = y - z        ->  MOV R, y / SUB R, z / MOV x, R
 *   x = y * z        ->  MOV AX, y / MUL z   / MOV x, AX
 *   x = y / z        ->  MOV AX, y / XOR DX, DX / DIV z / MOV x, AX
 *   CMP a, b         ->  CMP a, b
 *   GOTO / JMP L     ->  JMP L
 *   Jxx L            ->  Jxx L
 *   LABEL L          ->  L:
 *
 * Las variables y temporales se declaran en .DATA como DW (16 bits).
 * Los operandos que ya son registros (AX, BX...) se usan directamente.
 * ------------------------------------------------------------
 */
public class GeneradorCodigoObjeto {

    private static final String VACIO = "_";

    /** Registros de 16 bits que se usan como auxiliares. */
    private static final String[] AUXILIARES = {"AX", "BX", "CX", "DX", "SI", "DI"};

    /** Instrucciones de 0 o 1 operando que se pasan tal cual. */
    private static final Set<String> SIMPLES = new HashSet<String>(Arrays.asList(
            "INC", "DEC", "NEG", "NOT", "PUSH", "POP", "INT", "NOP", "RET", "HLT",
            "CALL", "STC", "CLC", "STI", "CLI"));

    /** Directivas de declaracion de datos que van en .DATA. */
    private static final Set<String> DIRECTIVAS_DATOS = new HashSet<String>(Arrays.asList(
            "DB", "DW", "DD", "DQ", "EQU"));

    // ==========================================
    // RESULTADOS
    // ==========================================

    /** Un cuadruplo y las instrucciones 8086 en que se tradujo. */
    public static class Traduccion {
        private final String cuadruplo;
        private final List<String> instrucciones;

        Traduccion(String cuadruplo, List<String> instrucciones) {
            this.cuadruplo = cuadruplo;
            this.instrucciones = instrucciones;
        }

        public String getCuadruplo()              { return cuadruplo; }
        public List<String> getInstrucciones()    { return instrucciones; }
    }

    public static class Resultado {
        private final List<Traduccion> traducciones = new ArrayList<Traduccion>();
        private final Set<String> variables = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        private String programa = "";
        private int totalInstrucciones;

        public List<Traduccion> getTraducciones()  { return traducciones; }
        public Set<String> getVariables()          { return variables; }
        public String getPrograma()                { return programa; }
        /** Instrucciones del cuerpo del programa (sin etiquetas ni comentarios). */
        public int getTotalInstrucciones()         { return totalInstrucciones; }
    }

    // ==========================================
    // ESTADO INTERNO DE UNA GENERACION
    // ==========================================

    private Set<String> etiquetas;
    private List<String> avisos;
    private java.util.Map<String, String> declaracionesDatos;

    // ==========================================
    // PUNTO DE ENTRADA
    // ==========================================

    public Resultado generar(List<Cuadruplo> codigo) {
        Resultado r = new Resultado();
        etiquetas = new HashSet<String>();
        avisos = new ArrayList<String>();
        declaracionesDatos = new java.util.LinkedHashMap<String, String>();

        // 1. Recolectar etiquetas y declaraciones de datos (.DATA)
        for (Cuadruplo q : codigo) {
            String mn = q.getOperador() == null ? "" : q.getOperador().trim().toUpperCase();
            if (DIRECTIVAS_DATOS.contains(mn)) {
                String nombre = vacio(q.getResultado()) ? null : q.getResultado().trim();
                String valor = vacio(q.getArg1()) ? "?" : q.getArg1().trim();
                if (nombre != null) {
                    declaracionesDatos.put(nombre.toUpperCase(), nombre + " " + mn + " " + valor);
                    r.variables.add(nombre);
                }
                continue;
            }
            if (mn.equals("PROC")) {
                String n = limpia(primero(q.getResultado(), q.getArg1()));
                if (n != null) etiquetas.add(n.toUpperCase());
                continue;
            }
            Tipo t = MetricasCosto.clasificar(mn);
            if (t == Tipo.ETIQUETA) {
                String n = limpia(primero(q.getResultado(), q.getArg1()));
                if (n != null) etiquetas.add(n.toUpperCase());
            } else if (t == Tipo.SALTO) {
                String n = limpia(destino(q));
                if (n != null) etiquetas.add(n.toUpperCase());
            }
        }

        // 2. Traducir cada cuadruplo
        for (Cuadruplo q : codigo) {
            List<String> ins = new ArrayList<String>();
            avisos.clear();
            traducir(q, ins);
            for (int i = avisos.size() - 1; i >= 0; i--) {
                ins.add(0, "; AVISO: " + avisos.get(i));
            }
            r.traducciones.add(new Traduccion(OptimizadorLocal.texto(q), ins));
            registrarVariables(q, r.variables);
        }

        // 3. Armar el programa completo
        armarPrograma(r);
        return r;
    }

    // ==========================================
    // TRADUCCION DE UN CUADRUPLO
    // ==========================================

    private void traducir(Cuadruplo q, List<String> out) {
        String mn = q.getOperador() == null ? "" : q.getOperador().trim().toUpperCase();
        String a1 = vacio(q.getArg1()) ? null : q.getArg1().trim();
        String a2 = vacio(q.getArg2()) ? null : q.getArg2().trim();
        String res = vacio(q.getResultado()) ? null : q.getResultado().trim();
        Tipo tipo = MetricasCosto.clasificar(mn);

        // Directivas de datos (ya emitidas en .DATA) y fin de programa (ya emitido en END MAIN)
        if (DIRECTIVAS_DATOS.contains(mn) || mn.equals("END")) {
            return;
        }

        // Procedimientos
        if (mn.equals("PROC") && res != null) {
            out.add(res + ":");
            return;
        }
        if (mn.equals("ENDP")) {
            return;
        }

        // HALT -> HLT
        if (mn.equals("HALT")) {
            out.add("HLT");
            return;
        }

        // Instrucciones simples (INC, DEC, PUSH, INT, CALL, STC, CLC, STI, CLI ...)
        if (SIMPLES.contains(mn)) {
            String operando = a1 != null ? a1 : (res != null ? res : a2);
            out.add(operando == null ? mn : mn + " " + op(operando));
            return;
        }

        // LEA, IN, OUT
        if (mn.equals("LEA") && a1 != null && res != null) {
            out.add("LEA " + op(res) + ", " + op(a1));
            return;
        }
        if (mn.equals("IN") && a1 != null && res != null) {
            out.add("IN " + op(res) + ", " + op(a1));
            return;
        }
        if (mn.equals("OUT") && a1 != null && res != null) {
            out.add("OUT " + op(res) + ", " + op(a1));
            return;
        }

        // Operadores a nivel de bits y desplazamientos
        if (mn.equals("~") && a1 != null && res != null) {
            if (!a1.equalsIgnoreCase(res)) {
                asignar(a1, res, out);
            }
            out.add("NOT " + op(res));
            return;
        }
        if ((mn.equals("&") || mn.equals("AND") || mn.equals("|") || mn.equals("OR")
                || mn.equals("^") || mn.equals("XOR")) && a1 != null && a2 != null && res != null) {
            String opBit = (mn.equals("&") || mn.equals("AND")) ? "AND"
                    : (mn.equals("|") || mn.equals("OR")) ? "OR" : "XOR";
            bitABit(opBit, a1, a2, res, out);
            return;
        }
        if ((mn.equals("<<") || mn.equals("SHL") || mn.equals(">>") || mn.equals("SHR")
                || mn.equals("ROL") || mn.equals("ROR")) && a1 != null && a2 != null && res != null) {
            String opDesp = mn.equals("<<") ? "SHL" : mn.equals(">>") ? "SHR" : mn;
            desplazar(opDesp, a1, a2, res, out);
            return;
        }
        if (mn.equals("%") && a1 != null && a2 != null && res != null) {
            modulo(a1, a2, res, out);
            return;
        }

        // Comparacion
        if (mn.equals("CMP") && a1 != null && a2 != null) {
            comparar(a1, a2, out);
            return;
        }

        switch (tipo) {
            case ETIQUETA: {
                String n = limpia(primero(res, a1));
                out.add(n == null ? "; etiqueta sin nombre" : n + ":");
                return;
            }
            case SALTO: {
                String dest = limpia(destino(q));
                if (dest == null) {
                    out.add("; salto sin destino: " + OptimizadorLocal.texto(q));
                } else if (mn.equals("GOTO") || mn.equals("JMP")) {
                    out.add("JMP " + dest);
                } else if (mn.startsWith("J")) {
                    out.add(mn + " " + dest);
                } else if (mn.startsWith("IF")) {
                    String jxx = saltoRelacional(mn);
                    if (jxx != null) {
                        out.add(jxx + " " + dest);
                    } else {
                        out.add("; no traducido (salto condicional '" + mn + "'): "
                                + OptimizadorLocal.texto(q));
                    }
                } else {
                    out.add("; no traducido (salto condicional '" + mn + "'): "
                            + OptimizadorLocal.texto(q));
                }
                return;
            }
            case ASIGNACION:
                if (a1 != null && res != null) {
                    asignar(a1, res, out);
                    return;
                }
                break;
            case SUMA:
            case RESTA:
                if (a1 != null && a2 != null && res != null) {
                    aditiva(tipo, a1, a2, res, out);
                    return;
                }
                break;
            case MULTIPLICACION:
                if (a1 != null && a2 != null && res != null) {
                    multiplicar(a1, a2, res, out);
                    return;
                }
                break;
            case DIVISION:
                if (a1 != null && a2 != null && res != null) {
                    dividir(a1, a2, res, out);
                    return;
                }
                break;
            default:
                break;
        }
        out.add("; no traducido: " + OptimizadorLocal.texto(q));
    }

    // ---------- x = y ----------
    private void asignar(String a1, String res, List<String> out) {
        if (a1.equalsIgnoreCase(res)) {
            return;                                   // x = x: no hace falta codigo
        }
        if (esRegistro(res) || esRegistro(a1) || esConstante(a1)) {
            out.add("MOV " + op(res) + ", " + op(a1));
        } else {
            String r = libre(a1, res);                // memoria -> memoria: por un registro
            out.add("MOV " + r + ", " + op(a1));
            out.add("MOV " + op(res) + ", " + r);
        }
    }

    // ---------- x = y + z   /   x = y - z ----------
    private void aditiva(Tipo tipo, String a1, String a2, String res, List<String> out) {
        String mn = (tipo == Tipo.SUMA) ? "ADD" : "SUB";
        String r = esRegistro(res) ? res.toUpperCase() : libre(a1, a2, res);

        if (a1.equalsIgnoreCase(r)) {
            out.add(mn + " " + r + ", " + op(a2));
        } else if (a2.equalsIgnoreCase(r)) {
            if (tipo == Tipo.SUMA) {
                out.add("ADD " + r + ", " + op(a1));  // suma conmutativa
            } else {
                out.add("NEG " + r);                  // r = a1 - r
                out.add("ADD " + r + ", " + op(a1));
            }
        } else {
            out.add("MOV " + r + ", " + op(a1));
            out.add(mn + " " + r + ", " + op(a2));
        }
        if (!r.equalsIgnoreCase(res)) {
            out.add("MOV " + op(res) + ", " + r);
        }
    }

    // ---------- x = y * z ----------
    private void multiplicar(String a1, String a2, String res, List<String> out) {
        String x = a1;
        String y = a2;
        if (a2.equalsIgnoreCase("AX")) {              // multiplicacion conmutativa
            x = a2;
            y = a1;
        }
        if (!x.equalsIgnoreCase("AX")) {
            out.add("MOV AX, " + op(x));
        }
        String fuente = op(y);
        if (esConstante(y)) {                         // MUL no acepta inmediatos
            String r = libre(x, y, res, "AX", "DX");
            out.add("MOV " + r + ", " + op(y));
            fuente = r;
        }
        out.add("MUL " + fuente);
        if (!res.equalsIgnoreCase("AX")) {
            out.add("MOV " + op(res) + ", AX");
        }
    }

    // ---------- x = y / z ----------
    private void dividir(String a1, String a2, String res, List<String> out) {
        String fuente = op(a2);
        String p = padre(a2);
        if (esConstante(a2) || p.equals("AX") || p.equals("DX")) {
            String r = libre(a1, a2, res, "AX", "DX");
            out.add("MOV " + r + ", " + op(a2));      // el divisor no puede ser AX, DX ni inmediato
            fuente = r;
        }
        if (!a1.equalsIgnoreCase("AX")) {
            out.add("MOV AX, " + op(a1));
        }
        out.add("XOR DX, DX");
        out.add("DIV " + fuente);
        if (!res.equalsIgnoreCase("AX")) {
            out.add("MOV " + op(res) + ", AX");
        }
    }

    // ---------- CMP a, b ----------
    private void comparar(String a1, String a2, List<String> out) {
        if (esConstante(a1) || (!esRegistro(a1) && !esConstante(a2) && !esRegistro(a2))) {
            String r = libre(a1, a2);                 // CMP no admite constante a la izquierda ni memoria-memoria
            out.add("MOV " + r + ", " + op(a1));
            out.add("CMP " + r + ", " + op(a2));
        } else {
            out.add("CMP " + op(a1) + ", " + op(a2));
        }
    }

    // ---------- AND / OR / XOR ----------
    private void bitABit(String mn, String a1, String a2, String res, List<String> out) {
        String r = esRegistro(res) ? res.toUpperCase() : libre(a1, a2, res);
        if (a1.equalsIgnoreCase(r)) {
            out.add(mn + " " + r + ", " + op(a2));
        } else if (a2.equalsIgnoreCase(r)) {
            out.add(mn + " " + r + ", " + op(a1));
        } else {
            out.add("MOV " + r + ", " + op(a1));
            out.add(mn + " " + r + ", " + op(a2));
        }
        if (!r.equalsIgnoreCase(res)) {
            out.add("MOV " + op(res) + ", " + r);
        }
    }

    // ---------- SHL / SHR / ROL / ROR ----------
    private void desplazar(String mn, String a1, String a2, String res, List<String> out) {
        String r = esRegistro(res) ? res.toUpperCase() : libre(a1, a2, res, "CX");
        if (!a1.equalsIgnoreCase(r)) {
            out.add("MOV " + r + ", " + op(a1));
        }
        if (a2.trim().equals("1") || a2.trim().equalsIgnoreCase("CL")) {
            out.add(mn + " " + r + ", " + op(a2));
        } else {
            out.add("MOV CL, " + op(a2));
            out.add(mn + " " + r + ", CL");
        }
        if (!r.equalsIgnoreCase(res)) {
            out.add("MOV " + op(res) + ", " + r);
        }
    }

    // ---------- x = y % z ----------
    private void modulo(String a1, String a2, String res, List<String> out) {
        String fuente = op(a2);
        String p = padre(a2);
        if (esConstante(a2) || p.equals("AX") || p.equals("DX")) {
            String r = libre(a1, a2, res, "AX", "DX");
            out.add("MOV " + r + ", " + op(a2));
            fuente = r;
        }
        if (!a1.equalsIgnoreCase("AX")) {
            out.add("MOV AX, " + op(a1));
        }
        out.add("XOR DX, DX");
        out.add("DIV " + fuente);
        if (!res.equalsIgnoreCase("DX")) {
            out.add("MOV " + op(res) + ", DX");
        }
    }

    private String saltoRelacional(String mn) {
        switch (mn) {
            case "IF==": return "JE";
            case "IF!=": return "JNE";
            case "IF>":  return "JG";
            case "IF<":  return "JL";
            case "IF>=": return "JGE";
            case "IF<=": return "JLE";
            default:     return null;
        }
    }

    // ==========================================
    // PROGRAMA COMPLETO
    // ==========================================

    private void armarPrograma(Resultado r) {
        StringBuilder sb = new StringBuilder();
        sb.append("; ==================================================\n");
        sb.append("; CODIGO OBJETO - PROCESADOR 8086\n");
        sb.append("; Generado a partir del codigo intermedio optimizado\n");
        sb.append("; ==================================================\n");
        sb.append(".MODEL SMALL\n");
        sb.append(".STACK 100h\n\n");

        sb.append(".DATA\n");
        if (r.variables.isEmpty()) {
            sb.append("    ; (sin variables)\n");
        }
        for (String v : r.variables) {
            String decl = declaracionesDatos.get(v.toUpperCase());
            if (decl != null) {
                sb.append("    ").append(decl).append("\n");
            } else {
                sb.append("    ").append(v).append(" DW 0\n");
            }
        }

        sb.append("\n.CODE\n");
        sb.append("MAIN PROC\n");
        sb.append("    MOV AX, @DATA\n");
        sb.append("    MOV DS, AX\n\n");

        int total = 0;
        for (Traduccion t : r.traducciones) {
            List<String> ins = t.getInstrucciones();
            if (ins.isEmpty()) {
                continue;
            }
            boolean soloEtiqueta = ins.size() == 1 && ins.get(0).endsWith(":");
            if (!soloEtiqueta) {
                sb.append("    ; ").append(t.getCuadruplo()).append("\n");
            }
            for (String linea : ins) {
                if (linea.endsWith(":")) {
                    sb.append(linea).append("\n");
                } else {
                    sb.append("    ").append(linea).append("\n");
                    if (!linea.startsWith(";")) total++;
                }
            }
        }

        sb.append("\n    MOV AX, 4C00h\n");
        sb.append("    INT 21h\n");
        sb.append("MAIN ENDP\n");
        sb.append("END MAIN\n");

        r.programa = sb.toString();
        r.totalInstrucciones = total;
    }

    // ==========================================
    // UTILIDADES
    // ==========================================

    /** Variables y temporales que hay que declarar en .DATA. */
    private void registrarVariables(Cuadruplo q, Set<String> variables) {
        String mn = q.getOperador() == null ? "" : q.getOperador().trim().toUpperCase();
        if (DIRECTIVAS_DATOS.contains(mn) || mn.equals("END") || mn.equals("PROC") || mn.equals("ENDP")) {
            return;
        }
        Tipo t = MetricasCosto.clasificar(mn);
        if (t == Tipo.ETIQUETA) {
            return;
        }
        agregarSiMemoria(q.getArg1(), variables);
        agregarSiMemoria(q.getArg2(), variables);
        if (t != Tipo.SALTO) {
            agregarSiMemoria(q.getResultado(), variables);
        }
    }

    private void agregarSiMemoria(String s, Set<String> variables) {
        if (vacio(s)) {
            return;
        }
        String n = s.trim();
        if (!n.startsWith("[") && !esConstante(n) && !esRegistro(n) && !etiquetas.contains(n.toUpperCase())) {
            variables.add(n);
        }
    }

    /** Elige un registro auxiliar que no sea ninguno de los operandos dados. */
    private String libre(String... usados) {
        for (String reg : AUXILIARES) {
            boolean ocupado = false;
            for (String u : usados) {
                if (u != null && padre(u).equals(reg)) {
                    ocupado = true;
                    break;
                }
            }
            if (!ocupado) {
                return reg;
            }
        }
        return "AX";
    }

    /** AL, AH -> AX ; BL, BH -> BX ; etc. Si no es registro devuelve "". */
    private String padre(String s) {
        if (s == null || !esRegistro(s)) {
            return "";
        }
        String u = s.trim().toUpperCase();
        if (u.length() == 2 && (u.charAt(1) == 'L' || u.charAt(1) == 'H') && u.charAt(0) <= 'D') {
            return u.charAt(0) + "X";
        }
        return u;
    }

    /** Da formato a un operando; las constantes 0x.. se pasan a la notacion 0..h del ensamblador. */
    private String op(String s) {
        String t = s.trim();
        if (esRegistro(t)) {
            return t.toUpperCase();
        }
        if (t.matches("(?i)0x[0-9a-f]+")) {
            return "0" + t.substring(2).toUpperCase() + "h";
        }
        if (t.matches("[-+]?\\d+\\.\\d+")) {
            long entero = (long) Double.parseDouble(t);
            avisos.add("el 8086 solo maneja enteros; " + t + " se trunca a " + entero);
            return String.valueOf(entero);
        }
        return t;
    }

    private boolean esRegistro(String s) {
        return s != null && s.trim().matches("(?i)[A-D][XHL]|SI|DI|BP|SP|CS|DS|ES|SS");
    }

    private boolean esConstante(String s) {
        return s != null
                && s.trim().matches("(?i)0x[0-9a-f]+|[0-9][0-9a-f]*h|[-+]?\\d+(\\.\\d+)?");
    }

    private boolean vacio(String s) {
        return s == null || s.trim().isEmpty() || VACIO.equals(s.trim());
    }

    private String primero(String a, String b) {
        if (!vacio(a)) return a;
        if (!vacio(b)) return b;
        return null;
    }

    private String destino(Cuadruplo q) {
        String d = primero(q.getResultado(), q.getArg1());
        return d != null ? d : (vacio(q.getArg2()) ? null : q.getArg2());
    }

    private String limpia(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        while (t.endsWith(":")) {
            t = t.substring(0, t.length() - 1).trim();
        }
        return t.isEmpty() ? null : t;
    }
}