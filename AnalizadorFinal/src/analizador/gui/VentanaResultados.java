
package analizador.gui;

// ==========================================
// IMPORTACIONES
// ==========================================

import analizador.analisis.AnalizadorSemantico;
import analizador.analisis.AnalizadorSintactico;
import analizador.arbol.ArbolExpresion;
import analizador.arbol.NodoExpresion;
import analizador.codigo_intermedio.Cuadruplo;
import analizador.codigo_intermedio.GeneradorCodigoIntermedio;
import analizador.modelo.ErrorSemantico;
import analizador.modelo.ErrorSintactico;
import analizador.modelo.Token;
import analizador.optimizacion.MetricasCosto;
import analizador.optimizacion.OptimizadorLocal;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class VentanaResultados extends JFrame {

    // ==========================================
    // DATOS DEL ANALISIS
    // ==========================================

    private List<Token> tokens;

    private List<ErrorSintactico> erroresSintacticos;
    private boolean sintaxisCorrecta;

    private List<ErrorSemantico> erroresSemanticos;
    private boolean semanticaCorrecta;

    // ==========================================
    // COMPONENTES TABLA DE TOKENS
    // ==========================================

    private JTable tablaTokens;
    private DefaultTableModel modeloTokens;

    // ==========================================
    // COMPONENTES ERRORES SINTACTICOS
    // ==========================================

    private JTable tablaErrores;
    private DefaultTableModel modeloErrores;

    // ==========================================
    // COMPONENTES ERRORES SEMANTICOS
    // ==========================================

    private JTable tablaErroresSemanticos;
    private DefaultTableModel modeloErroresSemanticos;

    // ==========================================
    // ETIQUETAS DE RESUMEN
    // ==========================================

    private JLabel etiquetaResumenLexico;
    private JLabel etiquetaResumenSintactico;
    private JLabel etiquetaResumenSemantico;

    // ==========================================
    // COMPONENTES ARBOL DE EXPRESION
    // ==========================================

    private JTextArea areaArbol;
    private NodoExpresion arbolPrograma;

    // ==========================================
    // COMPONENTES CODIGO INTERMEDIO
    // ==========================================

    private JTable tablaCuadruplos;
    private DefaultTableModel modeloCuadruplos;

    private JTextArea areaCodigoIntermedio;
    private JLabel etiquetaResumenIntermedio;

    // ==========================================
    // COMPONENTES METRICAS DE COSTO
    // ==========================================

    private MetricasCosto metricasAntes;

    private JTable tablaMetricas;
    private DefaultTableModel modeloMetricas;

    private JTable tablaDesglose;
    private DefaultTableModel modeloDesglose;

    private JLabel etiquetaResumenMetricas;

    // ==========================================
    // COMPONENTES OPTIMIZACION LOCAL
    // ==========================================

    private List<Cuadruplo> cuadruplosGenerados;

    private JTable tablaOptimizados;
    private DefaultTableModel modeloOptimizados;

    private JTextArea areaCodigoOptimizado;
    private JLabel etiquetaResumenOptimizacion;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public VentanaResultados(List<Token> tokens) {

        super("Resultado del Analisis Lexico, Sintactico y Semantico");

        this.tokens = tokens;

        // 1. ANALISIS SINTACTICO

        this.sintaxisCorrecta =
                AnalizadorSintactico.analizar(tokens);

        this.erroresSintacticos =
                AnalizadorSintactico.getErrores();

        // 2. ANALISIS SEMANTICO

        if (this.sintaxisCorrecta) {

            this.semanticaCorrecta =
                    AnalizadorSemantico.analizar(tokens);

            this.erroresSemanticos =
                    AnalizadorSemantico.getErrores();

        } else {

            this.semanticaCorrecta = false;

            this.erroresSemanticos =
                    new ArrayList<ErrorSemantico>();
        }

        // 3. ARBOL DE EXPRESION

        this.arbolPrograma =
                ArbolExpresion.construir(tokens);

        // CONSTRUIR INTERFAZ

        construirInterfaz();

        // CARGAR RESULTADOS

        cargarDatosLexico();
        cargarDatosSintactico();
        cargarDatosSemantico();
        cargarDatosArbol();
        cargarDatosIntermedio();
        cargarDatosMetricas();
        cargarDatosOptimizacion();
    }

    // ==========================================
    // CONSTRUIR INTERFAZ
    // ==========================================

    private void construirInterfaz() {

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        setSize(1050, 750);

        setLocationRelativeTo(null);

        setLayout(new BorderLayout(10, 10));

        // TITULO

        JLabel titulo = new JLabel(
                "Resultado del Analisis",
                SwingConstants.CENTER
        );

        titulo.setFont(
                new Font("Arial", Font.BOLD, 16)
        );

        titulo.setBorder(
                BorderFactory.createEmptyBorder(10, 10, 0, 10)
        );

        add(titulo, BorderLayout.NORTH);

        // PESTAÑAS

        JTabbedPane pestanas = new JTabbedPane();

        pestanas.addTab(
                "Tokens (Lexico)",
                construirPanelTokens()
        );

        pestanas.addTab(
                "Analisis Sintactico",
                construirPanelSintactico()
        );

        pestanas.addTab(
                "Analisis Semantico",
                construirPanelSemantico()
        );

        pestanas.addTab(
                "Arbol de Expresion",
                construirPanelArbol()
        );

        pestanas.addTab(
                "Codigo Intermedio",
                construirPanelIntermedio()
        );

        pestanas.addTab(
                "Metricas de Costo (Antes)",
                construirPanelMetricas()
        );

        pestanas.addTab(
                "Optimizacion Local",
                construirPanelOptimizacion()
        );

        add(pestanas, BorderLayout.CENTER);
    }

    // ==========================================
    // PANEL ANALISIS LEXICO
    // ==========================================

    private JPanel construirPanelTokens() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        String[] columnas = {
            "Linea",
            "Token",
            "Lexema"
        };

        modeloTokens = new DefaultTableModel(columnas, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaTokens = new JTable(modeloTokens);

        tablaTokens.setFont(
                new Font("Consolas", Font.PLAIN, 13)
        );

        tablaTokens.setRowHeight(22);

        tablaTokens.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 13)
        );

        panel.add(
                new JScrollPane(tablaTokens),
                BorderLayout.CENTER
        );

        etiquetaResumenLexico = new JLabel();

        etiquetaResumenLexico.setBorder(
                BorderFactory.createEmptyBorder(5, 10, 10, 10)
        );

        panel.add(
                etiquetaResumenLexico,
                BorderLayout.SOUTH
        );

        return panel;
    }

    // ==========================================
    // PANEL ANALISIS SINTACTICO
    // ==========================================

    private JPanel construirPanelSintactico() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        etiquetaResumenSintactico = new JLabel();

        etiquetaResumenSintactico.setFont(
                new Font("Arial", Font.BOLD, 15)
        );

        etiquetaResumenSintactico.setBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        );

        panel.add(
                etiquetaResumenSintactico,
                BorderLayout.NORTH
        );

        String[] columnas = {
            "Linea",
            "Descripcion del error"
        };

        modeloErrores = new DefaultTableModel(columnas, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaErrores = new JTable(modeloErrores);

        tablaErrores.setFont(
                new Font("Consolas", Font.PLAIN, 13)
        );

        tablaErrores.setRowHeight(22);

        tablaErrores.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 13)
        );

        tablaErrores.getColumnModel()
                .getColumn(0).setPreferredWidth(60);

        tablaErrores.getColumnModel()
                .getColumn(1).setPreferredWidth(500);

        panel.add(
                new JScrollPane(tablaErrores),
                BorderLayout.CENTER
        );

        return panel;
    }

    // ==========================================
    // PANEL ANALISIS SEMANTICO
    // ==========================================

    private JPanel construirPanelSemantico() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        etiquetaResumenSemantico = new JLabel();

        etiquetaResumenSemantico.setFont(
                new Font("Arial", Font.BOLD, 15)
        );

        etiquetaResumenSemantico.setBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        );

        panel.add(
                etiquetaResumenSemantico,
                BorderLayout.NORTH
        );

        String[] columnas = {
            "Linea",
            "Descripcion del error"
        };

        modeloErroresSemanticos =
                new DefaultTableModel(columnas, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaErroresSemanticos =
                new JTable(modeloErroresSemanticos);

        tablaErroresSemanticos.setFont(
                new Font("Consolas", Font.PLAIN, 13)
        );

        tablaErroresSemanticos.setRowHeight(22);

        tablaErroresSemanticos.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 13)
        );

        tablaErroresSemanticos.getColumnModel()
                .getColumn(0).setPreferredWidth(60);

        tablaErroresSemanticos.getColumnModel()
                .getColumn(1).setPreferredWidth(500);

        panel.add(
                new JScrollPane(tablaErroresSemanticos),
                BorderLayout.CENTER
        );

        return panel;
    }

    // ==========================================
    // CARGAR DATOS DEL ANALISIS LEXICO
    // ==========================================

    private void cargarDatosLexico() {

        List<Token> lista = getTokens();

        for (int i = 0; i < lista.size(); i++) {

            Token t = lista.get(i);

            Object[] fila = {
                t.getLinea(),
                t.getToken(),
                t.getLexema()
            };

            modeloTokens.addRow(fila);
        }

        etiquetaResumenLexico.setText(
                "Total de tokens reconocidos: " + lista.size()
        );
    }

    // ==========================================
    // CARGAR DATOS DEL ANALISIS SINTACTICO
    // ==========================================

    private void cargarDatosSintactico() {

        List<ErrorSintactico> lista =
                getErroresSintacticos();

        if (isSintaxisCorrecta()) {

            etiquetaResumenSintactico.setText(
                    "El programa es sintacticamente CORRECTO."
            );

            etiquetaResumenSintactico.setForeground(
                    new Color(0, 128, 0)
            );

        } else {

            etiquetaResumenSintactico.setText(
                    "El programa NO es correcto. Se encontraron "
                    + lista.size()
                    + " error(es) de sintaxis:"
            );

            etiquetaResumenSintactico.setForeground(
                    new Color(178, 34, 34)
            );

            for (int i = 0; i < lista.size(); i++) {

                ErrorSintactico e = lista.get(i);

                Object[] fila = {
                    e.getLinea(),
                    e.getMensaje()
                };

                modeloErrores.addRow(fila);
            }
        }
    }

    // ==========================================
    // CARGAR DATOS DEL ANALISIS SEMANTICO
    // ==========================================

    private void cargarDatosSemantico() {

        List<ErrorSemantico> lista =
                getErroresSemanticos();

        if (!isSintaxisCorrecta()) {

            etiquetaResumenSemantico.setText(
                    "El analisis semantico no se ejecuto "
                    + "porque existen errores sintacticos."
            );

            etiquetaResumenSemantico.setForeground(
                    new Color(178, 34, 34)
            );

            return;
        }

        if (isSemanticaCorrecta()) {

            etiquetaResumenSemantico.setText(
                    "El programa es semanticamente CORRECTO."
            );

            etiquetaResumenSemantico.setForeground(
                    new Color(0, 128, 0)
            );

            return;
        }

        etiquetaResumenSemantico.setText(
                "El programa NO es semanticamente correcto. "
                + "Se encontraron "
                + lista.size()
                + " error(es) semantico(s):"
        );

        etiquetaResumenSemantico.setForeground(
                new Color(178, 34, 34)
        );

        for (int i = 0; i < lista.size(); i++) {

            ErrorSemantico e = lista.get(i);

            Object[] fila = {
                e.getLinea(),
                e.getMensaje()
            };

            modeloErroresSemanticos.addRow(fila);
        }
    }

    // ==========================================
    // GETTERS Y SETTERS
    // ==========================================

    public List<Token> getTokens() {
        return tokens;
    }

    public void setTokens(List<Token> tokens) {
        this.tokens = tokens;
    }

    public List<ErrorSintactico> getErroresSintacticos() {
        return erroresSintacticos;
    }

    public void setErroresSintacticos(
            List<ErrorSintactico> erroresSintacticos) {

        this.erroresSintacticos = erroresSintacticos;
    }

    public boolean isSintaxisCorrecta() {
        return sintaxisCorrecta;
    }

    public void setSintaxisCorrecta(boolean sintaxisCorrecta) {
        this.sintaxisCorrecta = sintaxisCorrecta;
    }

    public List<ErrorSemantico> getErroresSemanticos() {
        return erroresSemanticos;
    }

    public void setErroresSemanticos(
            List<ErrorSemantico> erroresSemanticos) {

        this.erroresSemanticos = erroresSemanticos;
    }

    public boolean isSemanticaCorrecta() {
        return semanticaCorrecta;
    }

    public void setSemanticaCorrecta(boolean semanticaCorrecta) {
        this.semanticaCorrecta = semanticaCorrecta;
    }

    public JTable getTablaTokens() {
        return tablaTokens;
    }

    public void setTablaTokens(JTable tablaTokens) {
        this.tablaTokens = tablaTokens;
    }

    public JTable getTablaErrores() {
        return tablaErrores;
    }

    public void setTablaErrores(JTable tablaErrores) {
        this.tablaErrores = tablaErrores;
    }

    public JTable getTablaErroresSemanticos() {
        return tablaErroresSemanticos;
    }

    public void setTablaErroresSemanticos(
            JTable tablaErroresSemanticos) {

        this.tablaErroresSemanticos = tablaErroresSemanticos;
    }

    // ==========================================
    // PANEL ARBOL DE EXPRESION
    // ==========================================

    private JPanel construirPanelArbol() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        JLabel etiqueta = new JLabel(
                "Arbol de Expresion del Programa (AST)",
                SwingConstants.CENTER
        );

        etiqueta.setFont(
                new Font("Arial", Font.BOLD, 14)
        );

        etiqueta.setBorder(
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        );

        panel.add(etiqueta, BorderLayout.NORTH);

        areaArbol = new JTextArea();

        areaArbol.setFont(
                new Font("Consolas", Font.PLAIN, 13)
        );

        areaArbol.setEditable(false);

        areaArbol.setBackground(new Color(245, 245, 245));

        areaArbol.setBorder(
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        );

        panel.add(
                new JScrollPane(areaArbol),
                BorderLayout.CENTER
        );

        return panel;
    }

    // ==========================================
    // CARGAR DATOS DEL ARBOL DE EXPRESION
    // ==========================================

    private void cargarDatosArbol() {

        if (arbolPrograma == null
                || arbolPrograma.getHijos().isEmpty()) {

            areaArbol.setText(
                    "No se pudo construir el arbol de expresion.\n"
                    + "Verifique que el codigo de entrada no este vacio."
            );

            return;
        }

        areaArbol.setText(
                ArbolExpresion.arbolATexto(arbolPrograma)
        );

        areaArbol.setCaretPosition(0);
    }

    // ==========================================
    // PANEL CODIGO INTERMEDIO
    // ==========================================

    private JPanel construirPanelIntermedio() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        JLabel etiqueta = new JLabel(
                "Codigo Intermedio (Cuadruplos / Tres Direcciones)",
                SwingConstants.CENTER
        );

        etiqueta.setFont(
                new Font("Arial", Font.BOLD, 14)
        );

        etiqueta.setBorder(
                BorderFactory.createEmptyBorder(8, 10, 4, 10)
        );

        etiquetaResumenIntermedio =
                new JLabel("", SwingConstants.CENTER);

        etiquetaResumenIntermedio.setBorder(
                BorderFactory.createEmptyBorder(0, 10, 6, 10)
        );

        JPanel norte = new JPanel(new GridLayout(2, 1));

        norte.add(etiqueta);
        norte.add(etiquetaResumenIntermedio);

        panel.add(norte, BorderLayout.NORTH);

        modeloCuadruplos = new DefaultTableModel(
                new String[]{
                    "No.", "Linea", "Operador",
                    "Arg 1", "Arg 2", "Resultado"
                }, 0) {

            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        tablaCuadruplos = new JTable(modeloCuadruplos);

        tablaCuadruplos.setRowHeight(22);

        tablaCuadruplos.setFont(
                new Font("Consolas", Font.PLAIN, 13)
        );

        areaCodigoIntermedio = new JTextArea();

        areaCodigoIntermedio.setFont(
                new Font("Consolas", Font.PLAIN, 13)
        );

        areaCodigoIntermedio.setEditable(false);

        areaCodigoIntermedio.setBackground(
                new Color(245, 245, 245)
        );

        areaCodigoIntermedio.setBorder(
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        );

        JSplitPane division = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tablaCuadruplos),
                new JScrollPane(areaCodigoIntermedio)
        );

        division.setResizeWeight(0.55);

        panel.add(division, BorderLayout.CENTER);

        return panel;
    }

    // ==========================================
    // CARGAR DATOS DEL CODIGO INTERMEDIO
    // ==========================================

    private void cargarDatosIntermedio() {

        modeloCuadruplos.setRowCount(0);

        if (!sintaxisCorrecta || !semanticaCorrecta) {

            etiquetaResumenIntermedio.setText(
                    "No se genero codigo intermedio: "
                    + "corrija primero los errores sintacticos/semanticos."
            );

            etiquetaResumenIntermedio.setForeground(
                    new Color(180, 0, 0)
            );

            areaCodigoIntermedio.setText("");

            return;
        }

        List<Cuadruplo> cuadruplos =
                GeneradorCodigoIntermedio.generar(arbolPrograma);

        this.cuadruplosGenerados = cuadruplos;

        for (int i = 0; i < cuadruplos.size(); i++) {

            Cuadruplo c = cuadruplos.get(i);

            modeloCuadruplos.addRow(new Object[]{
                c.getNumero(),
                c.getLinea(),
                c.getOperador(),
                c.getArg1(),
                c.getArg2(),
                c.getResultado()
            });
        }

        etiquetaResumenIntermedio.setText(
                "Cuadruplos generados: " + cuadruplos.size()
        );

        etiquetaResumenIntermedio.setForeground(
                new Color(0, 120, 0)
        );

        areaCodigoIntermedio.setText(
                GeneradorCodigoIntermedio.aTexto(cuadruplos)
        );

        areaCodigoIntermedio.setCaretPosition(0);
    }

    // ==========================================
    // PANEL OPTIMIZACION LOCAL POR BLOQUES
    // ==========================================

    private JPanel construirPanelOptimizacion() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        JLabel etiqueta = new JLabel(
                "OPTIMIZACION LOCAL POR BLOQUES BASICOS",
                SwingConstants.CENTER
        );

        etiqueta.setFont(
                new Font("Arial", Font.BOLD, 16)
        );

        etiqueta.setBorder(
                BorderFactory.createEmptyBorder(10, 10, 5, 10)
        );

        etiquetaResumenOptimizacion =
                new JLabel("Esperando optimizacion...", SwingConstants.CENTER);

        etiquetaResumenOptimizacion.setBorder(
                BorderFactory.createEmptyBorder(5, 10, 8, 10)
        );

        JPanel norte = new JPanel(new GridLayout(2, 1));

        norte.add(etiqueta);
        norte.add(etiquetaResumenOptimizacion);

        panel.add(norte, BorderLayout.NORTH);

        // TABLA DE CODIGO OPTIMIZADO

        modeloOptimizados = new DefaultTableModel(
                new String[]{
                    "No.", "Linea", "Operador",
                    "Arg 1", "Arg 2", "Resultado"
                }, 0) {

            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        tablaOptimizados = new JTable(modeloOptimizados);

        tablaOptimizados.setRowHeight(23);

        tablaOptimizados.setFont(
                new Font("Consolas", Font.PLAIN, 13)
        );

        tablaOptimizados.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 12)
        );

        // DETALLE DE LOS BLOQUES

        areaCodigoOptimizado = new JTextArea();

        areaCodigoOptimizado.setEditable(false);

        areaCodigoOptimizado.setFont(
                new Font("Consolas", Font.PLAIN, 13)
        );

        areaCodigoOptimizado.setBackground(
                new Color(245, 245, 245)
        );

        areaCodigoOptimizado.setBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        );

        // DIVISION DE LA VENTANA

        JSplitPane division = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tablaOptimizados),
                new JScrollPane(areaCodigoOptimizado)
        );

        division.setResizeWeight(0.40);
        division.setDividerLocation(250);

        panel.add(division, BorderLayout.CENTER);

        return panel;
    }

    // ==========================================
    // CARGAR DATOS DE LA OPTIMIZACION LOCAL
    // ==========================================

    private void cargarDatosOptimizacion() {

        modeloOptimizados.setRowCount(0);

        if (!sintaxisCorrecta
                || !semanticaCorrecta
                || cuadruplosGenerados == null) {

            etiquetaResumenOptimizacion.setText(
                    "No se aplico optimizacion: "
                    + "no hay codigo intermedio generado."
            );

            etiquetaResumenOptimizacion.setForeground(
                    new Color(180, 0, 0)
            );

            areaCodigoOptimizado.setText("");

            return;
        }

        // ======================================
        // OPTIMIZAR POR BLOQUES BASICOS
        // ======================================

        OptimizadorLocal optimizador =
                new OptimizadorLocal();

        OptimizadorLocal.Resultado resultado =
                optimizador.optimizarPorBloques(cuadruplosGenerados);

        List<Cuadruplo> optimizado =
                resultado.getCodigo();

        // ======================================
        // CARGAR TABLA DEL CODIGO OPTIMIZADO
        // ======================================

        for (int i = 0; i < optimizado.size(); i++) {

            Cuadruplo c = optimizado.get(i);

            modeloOptimizados.addRow(new Object[]{
                c.getNumero(),
                c.getLinea(),
                c.getOperador(),
                c.getArg1(),
                c.getArg2(),
                c.getResultado()
            });
        }

        // ======================================
        // CALCULAR RESUMEN
        // ======================================

        int antes = cuadruplosGenerados.size();

        int despues = optimizado.size();

        int eliminados = antes - despues;

        int cantidadBloques = resultado.getBloques().size();

        etiquetaResumenOptimizacion.setText(
                "Bloques: " + cantidadBloques
                + "  |  Cuadruplos: " + antes
                + " -> " + despues
                + "  |  Eliminados: " + eliminados
        );

        etiquetaResumenOptimizacion.setForeground(
                new Color(0, 120, 0)
        );

        // ======================================
        // MOSTRAR REPORTE POR BLOQUES
        // ======================================

        areaCodigoOptimizado.setText(
                resultado.getReporte()
        );

        areaCodigoOptimizado.setCaretPosition(0);
    }

    // ==========================================
    // PANEL METRICAS DE COSTO ANTES DE OPTIMIZAR
    // ==========================================

    private JPanel construirPanelMetricas() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        JLabel etiqueta = new JLabel(
                "Metricas de Costo del Codigo Intermedio (ANTES de optimizar)",
                SwingConstants.CENTER
        );

        etiqueta.setFont(
                new Font("Arial", Font.BOLD, 14)
        );

        etiqueta.setBorder(
                BorderFactory.createEmptyBorder(8, 10, 4, 10)
        );

        etiquetaResumenMetricas =
                new JLabel("", SwingConstants.CENTER);

        etiquetaResumenMetricas.setBorder(
                BorderFactory.createEmptyBorder(0, 10, 6, 10)
        );

        JPanel norte = new JPanel(new GridLayout(2, 1));

        norte.add(etiqueta);
        norte.add(etiquetaResumenMetricas);

        panel.add(norte, BorderLayout.NORTH);

        // TABLA RESUMEN

        modeloMetricas = new DefaultTableModel(
                new String[]{"Metrica", "Valor"}, 0) {

            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        tablaMetricas = new JTable(modeloMetricas);

        tablaMetricas.setRowHeight(22);

        tablaMetricas.setFont(
                new Font("Consolas", Font.PLAIN, 13)
        );

        tablaMetricas.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 13)
        );

        tablaMetricas.getColumnModel()
                .getColumn(0).setPreferredWidth(380);

        tablaMetricas.getColumnModel()
                .getColumn(1).setPreferredWidth(200);

        // TABLA DESGLOSE

        modeloDesglose = new DefaultTableModel(
                new String[]{
                    "Tipo de instruccion",
                    "Cantidad",
                    "Costo unit.",
                    "Costo total",
                    "Ciclos unit. 8086",
                    "Ciclos total"
                }, 0) {

            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        tablaDesglose = new JTable(modeloDesglose);

        tablaDesglose.setRowHeight(22);

        tablaDesglose.setFont(
                new Font("Consolas", Font.PLAIN, 13)
        );

        tablaDesglose.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 13)
        );

        JSplitPane division = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tablaMetricas),
                new JScrollPane(tablaDesglose)
        );

        division.setResizeWeight(0.6);

        panel.add(division, BorderLayout.CENTER);

        return panel;
    }

    // ==========================================
    // CARGAR METRICAS DE COSTO
    // ==========================================

    private void cargarDatosMetricas() {

        modeloMetricas.setRowCount(0);
        modeloDesglose.setRowCount(0);

        if (!sintaxisCorrecta
                || !semanticaCorrecta
                || cuadruplosGenerados == null) {

            etiquetaResumenMetricas.setText(
                    "No se calcularon metricas: "
                    + "no hay codigo intermedio generado."
            );

            etiquetaResumenMetricas.setForeground(
                    new Color(180, 0, 0)
            );

            return;
        }

        // CALCULAR METRICAS ANTES DE OPTIMIZAR

        metricasAntes =
                MetricasCosto.calcular(cuadruplosGenerados);

        MetricasCosto m = metricasAntes;

        modeloMetricas.addRow(new Object[]{
            "Total de cuadruplos (instrucciones)",
            m.getTotalInstrucciones()
        });

        modeloMetricas.addRow(new Object[]{
            "Asignaciones",
            m.getConteo(MetricasCosto.Tipo.ASIGNACION)
        });

        modeloMetricas.addRow(new Object[]{
            "Operaciones aritmeticas (total)",
            m.getOperacionesAritmeticas()
        });

        modeloMetricas.addRow(new Object[]{
            "   Sumas",
            m.getConteo(MetricasCosto.Tipo.SUMA)
        });

        modeloMetricas.addRow(new Object[]{
            "   Restas",
            m.getConteo(MetricasCosto.Tipo.RESTA)
        });

        modeloMetricas.addRow(new Object[]{
            "   Multiplicaciones",
            m.getConteo(MetricasCosto.Tipo.MULTIPLICACION)
        });

        modeloMetricas.addRow(new Object[]{
            "   Divisiones",
            m.getConteo(MetricasCosto.Tipo.DIVISION)
        });

        modeloMetricas.addRow(new Object[]{
            "Saltos",
            m.getConteo(MetricasCosto.Tipo.SALTO)
        });

        modeloMetricas.addRow(new Object[]{
            "Etiquetas",
            m.getConteo(MetricasCosto.Tipo.ETIQUETA)
        });

        modeloMetricas.addRow(new Object[]{
            "Variables distintas",
            m.getVariables().size() + "  " + m.getVariables()
        });

        modeloMetricas.addRow(new Object[]{
            "Registros distintos",
            m.getRegistros().size() + "  " + m.getRegistros()
        });

        modeloMetricas.addRow(new Object[]{
            "Temporales distintos",
            m.getTemporales().size() + "  " + m.getTemporales()
        });

        modeloMetricas.addRow(new Object[]{
            "Constantes distintas",
            m.getConstantes().size() + "  " + m.getConstantes()
        });

        modeloMetricas.addRow(new Object[]{
            "COSTO RELATIVO TOTAL",
            m.getCostoTotal()
        });

        modeloMetricas.addRow(new Object[]{
            "CICLOS ESTIMADOS 8086",
            m.getCiclosTotales()
        });

        modeloMetricas.addRow(new Object[]{
            "Costo promedio por instruccion",
            String.format("%.2f", m.getCostoPromedio())
        });

        // DESGLOSE POR TIPO DE INSTRUCCION

        MetricasCosto.Tipo[] tipos =
                MetricasCosto.Tipo.values();

        for (int i = 0; i < tipos.length; i++) {

            MetricasCosto.Tipo t = tipos[i];

            if (m.getConteo(t) == 0) {
                continue;
            }

            modeloDesglose.addRow(new Object[]{
                t.getNombre(),
                m.getConteo(t),
                t.getCostoRelativo(),
                m.getCostoTipo(t),
                t.getCiclos(),
                m.getCiclosTipo(t)
            });
        }

        etiquetaResumenMetricas.setText(
                "Costo relativo: " + m.getCostoTotal()
                + "  |  Ciclos estimados 8086: " + m.getCiclosTotales()
                + "  |  Instrucciones: " + m.getTotalInstrucciones()
        );

        etiquetaResumenMetricas.setForeground(
                new Color(0, 120, 0)
        );
    }
}
