package analizador.gui;

import analizador.analisis.AnalizadorSemantico;

import analizador.analisis.AnalizadorSintactico;
import analizador.arbol.ArbolExpresion;
import analizador.arbol.NodoExpresion;
import analizador.codigo_intermedio.Cuadruplo;
import analizador.codigo_intermedio.GeneradorCodigoIntermedio;
import analizador.modelo.ErrorSemantico;
import analizador.modelo.ErrorSintactico;
import analizador.modelo.Token;
import codigo_objeto.GeneradorCodigoObjeto;   // <-- NUEVO
import analizador.optimizacion.MetricasCosto;      // <-- NUEVO
import analizador.optimizacion.OptimizadorLocal;   // <-- NUEVO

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

    // Analisis sintactico
    private List<ErrorSintactico> erroresSintacticos;
    private boolean sintaxisCorrecta;

    // Analisis semantico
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
    // COMPONENTES METRICAS DE COSTO (ANTES)   <-- NUEVO
    // ==========================================

    private MetricasCosto metricasAntes;
    private JTable tablaMetricas;
    private DefaultTableModel modeloMetricas;
    private JTable tablaDesglose;
    private DefaultTableModel modeloDesglose;
    private JLabel etiquetaResumenMetricas;

    // ==========================================
    // COMPONENTES OPTIMIZACION LOCAL   <-- NUEVO
    // ==========================================

    private List<Cuadruplo> cuadruplosGenerados;
    private JTable tablaOptimizados;
    private DefaultTableModel modeloOptimizados;
    private JTextArea areaCodigoOptimizado;
    private JLabel etiquetaResumenOptimizacion;
    private OptimizadorLocal.Resultado resultadoOptimizacion;
    private List<Cuadruplo> cuadruplosOptimizados;

    // ==========================================
    // COMPONENTES METRICAS DE COSTO (DESPUES)   <-- NUEVO
    // ==========================================

    private MetricasCosto metricasDespues;
    private DefaultTableModel modeloComparacion;
    private DefaultTableModel modeloCostoBloques;
    private JLabel etiquetaResumenDespues;

    // ==========================================
    // COMPONENTES CODIGO OBJETO   <-- NUEVO
    // ==========================================

    private DefaultTableModel modeloObjeto;
    private JTextArea areaCodigoObjeto;
    private JLabel etiquetaResumenObjeto;
    private String programaObjeto;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public VentanaResultados(List<Token> tokens) {

        super("Resultado del Analisis Lexico, Sintactico y Semantico");

        this.tokens = tokens;

        // ==========================================
        // 1. ANALISIS SINTACTICO
        // ==========================================

        this.sintaxisCorrecta =
                AnalizadorSintactico.analizar(tokens);

        this.erroresSintacticos =
                AnalizadorSintactico.getErrores();

        // ==========================================
        // 2. ANALISIS SEMANTICO
        // ==========================================
        // El analisis semantico solamente se ejecuta
        // si el programa es sintacticamente correcto.

        if (this.sintaxisCorrecta) {

            this.semanticaCorrecta =
                    AnalizadorSemantico.analizar(tokens);

            this.erroresSemanticos =
                    AnalizadorSemantico.getErrores();

        } else {

            // Si hay errores sintacticos,
            // el analisis semantico no se ejecuta.

            this.semanticaCorrecta = false;

            this.erroresSemanticos =
                    new ArrayList<ErrorSemantico>();
        }

        // ==========================================
        // 3. ARBOL DE EXPRESION
        // ==========================================

        this.arbolPrograma = ArbolExpresion.construir(tokens);

        // ==========================================
        // CONSTRUIR INTERFAZ
        // ==========================================

        construirInterfaz();

        // ==========================================
        // CARGAR RESULTADOS
        // ==========================================

        cargarDatosLexico();

        cargarDatosSintactico();

        cargarDatosSemantico();

        cargarDatosArbol();

        cargarDatosIntermedio();

        cargarDatosMetricas();       // <-- NUEVO (costos ANTES de optimizar)

        cargarDatosOptimizacion();   // <-- NUEVO

        cargarDatosMetricasDespues(); // <-- NUEVO (costos DESPUES de optimizar)

        cargarDatosObjeto();          // <-- NUEVO (codigo objeto 8086)
    }

    // ==========================================
    // CONSTRUIR INTERFAZ
    // ==========================================

    private void construirInterfaz() {

        setDefaultCloseOperation(
                JFrame.DISPOSE_ON_CLOSE
        );

        setSize(1050, 750);

        setLocationRelativeTo(null);

        setLayout(
                new BorderLayout(10, 10)
        );

        // ==========================================
        // TITULO
        // ==========================================

        JLabel titulo =
                new JLabel(
                        "Resultado del Analisis",
                        SwingConstants.CENTER
                );

        titulo.setFont(
                new Font(
                        "Arial",
                        Font.BOLD,
                        16
                )
        );

        titulo.setBorder(
                BorderFactory.createEmptyBorder(
                        10,
                        10,
                        0,
                        10
                )
        );

        add(
                titulo,
                BorderLayout.NORTH
        );

        // ==========================================
        // PESTANAS
        // ==========================================

        JTabbedPane pestanas =
                new JTabbedPane();

        // Pestaña del analizador lexico
        pestanas.addTab(
                "Tokens (Lexico)",
                construirPanelTokens()
        );

        // Pestaña del analizador sintactico
        pestanas.addTab(
                "Analisis Sintactico",
                construirPanelSintactico()
        );

        // Pestaña del analizador semantico
        pestanas.addTab(
                "Analisis Semantico",
                construirPanelSemantico()
        );

        // Pestaña del arbol de expresion
        pestanas.addTab(
                "Arbol de Expresion",
                construirPanelArbol()
        );

        // Pestaña del codigo intermedio
        pestanas.addTab(
                "Codigo Intermedio",
                construirPanelIntermedio()
        );

        // Pestaña de metricas de costo (antes de optimizar)   <-- NUEVO
        pestanas.addTab(
                "Metricas de Costo (Antes)",
                construirPanelMetricas()
        );

        // Pestaña de la optimizacion local   <-- NUEVO
        pestanas.addTab(
                "Optimizacion Local",
                construirPanelOptimizacion()
        );

        // Pestaña de metricas de costo (despues de optimizar)   <-- NUEVO
        pestanas.addTab(
                "Metricas de Costo (Despues)",
                construirPanelMetricasDespues()
        );

        // Pestaña del codigo objeto   <-- NUEVO
        pestanas.addTab(
                "Codigo Objeto",
                construirPanelObjeto()
        );

        add(
                pestanas,
                BorderLayout.CENTER
        );
    }

    // ==========================================
    // PANEL ANALISIS LEXICO
    // ==========================================

    private JPanel construirPanelTokens() {

        JPanel panel =
                new JPanel(
                        new BorderLayout(5, 5)
                );

        // ==========================================
        // TABLA DE TOKENS
        // ==========================================

        String[] columnas = {
            "Linea",
            "Token",
            "Lexema"
        };

        modeloTokens =
                new DefaultTableModel(
                        columnas,
                        0
                ) {

            @Override
            public boolean isCellEditable(
                    int row,
                    int column) {

                return false;
            }
        };

        tablaTokens =
                new JTable(
                        modeloTokens
                );

        tablaTokens.setFont(
                new Font(
                        "Consolas",
                        Font.PLAIN,
                        13
                )
        );

        tablaTokens.setRowHeight(22);

        tablaTokens
                .getTableHeader()
                .setFont(
                        new Font(
                                "Arial",
                                Font.BOLD,
                                13
                        )
                );

        panel.add(
                new JScrollPane(
                        tablaTokens
                ),
                BorderLayout.CENTER
        );

        // ==========================================
        // RESUMEN LEXICO
        // ==========================================

        etiquetaResumenLexico =
                new JLabel();

        etiquetaResumenLexico.setBorder(
                BorderFactory.createEmptyBorder(
                        5,
                        10,
                        10,
                        10
                )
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

        JPanel panel =
                new JPanel(
                        new BorderLayout(5, 5)
                );

        // ==========================================
        // RESUMEN SINTACTICO
        // ==========================================

        etiquetaResumenSintactico =
                new JLabel();

        etiquetaResumenSintactico.setFont(
                new Font(
                        "Arial",
                        Font.BOLD,
                        15
                )
        );

        etiquetaResumenSintactico.setBorder(
                BorderFactory.createEmptyBorder(
                        10,
                        10,
                        10,
                        10
                )
        );

        panel.add(
                etiquetaResumenSintactico,
                BorderLayout.NORTH
        );

        // ==========================================
        // TABLA DE ERRORES
        // ==========================================

        String[] columnas = {
            "Linea",
            "Descripcion del error"
        };

        modeloErrores =
                new DefaultTableModel(
                        columnas,
                        0
                ) {

            @Override
            public boolean isCellEditable(
                    int row,
                    int column) {

                return false;
            }
        };

        tablaErrores =
                new JTable(
                        modeloErrores
                );

        tablaErrores.setFont(
                new Font(
                        "Consolas",
                        Font.PLAIN,
                        13
                )
        );

        tablaErrores.setRowHeight(22);

        tablaErrores
                .getTableHeader()
                .setFont(
                        new Font(
                                "Arial",
                                Font.BOLD,
                                13
                        )
                );

        tablaErrores
                .getColumnModel()
                .getColumn(0)
                .setPreferredWidth(60);

        tablaErrores
                .getColumnModel()
                .getColumn(1)
                .setPreferredWidth(500);

        panel.add(
                new JScrollPane(
                        tablaErrores
                ),
                BorderLayout.CENTER
        );

        return panel;
    }

    // ==========================================
    // PANEL ANALISIS SEMANTICO
    // ==========================================

    private JPanel construirPanelSemantico() {

        JPanel panel =
                new JPanel(
                        new BorderLayout(5, 5)
                );

        // ==========================================
        // RESUMEN SEMANTICO
        // ==========================================

        etiquetaResumenSemantico =
                new JLabel();

        etiquetaResumenSemantico.setFont(
                new Font(
                        "Arial",
                        Font.BOLD,
                        15
                )
        );

        etiquetaResumenSemantico.setBorder(
                BorderFactory.createEmptyBorder(
                        10,
                        10,
                        10,
                        10
                )
        );

        panel.add(
                etiquetaResumenSemantico,
                BorderLayout.NORTH
        );

        // ==========================================
        // TABLA DE ERRORES SEMANTICOS
        // ==========================================

        String[] columnas = {
            "Linea",
            "Descripcion del error"
        };

        modeloErroresSemanticos =
                new DefaultTableModel(
                        columnas,
                        0
                ) {

            @Override
            public boolean isCellEditable(
                    int row,
                    int column) {

                return false;
            }
        };

        tablaErroresSemanticos =
                new JTable(
                        modeloErroresSemanticos
                );

        tablaErroresSemanticos.setFont(
                new Font(
                        "Consolas",
                        Font.PLAIN,
                        13
                )
        );

        tablaErroresSemanticos.setRowHeight(22);

        tablaErroresSemanticos
                .getTableHeader()
                .setFont(
                        new Font(
                                "Arial",
                                Font.BOLD,
                                13
                        )
                );

        tablaErroresSemanticos
                .getColumnModel()
                .getColumn(0)
                .setPreferredWidth(60);

        tablaErroresSemanticos
                .getColumnModel()
                .getColumn(1)
                .setPreferredWidth(500);

        panel.add(
                new JScrollPane(
                        tablaErroresSemanticos
                ),
                BorderLayout.CENTER
        );

        return panel;
    }

    // ==========================================
    // CARGAR DATOS DEL ANALISIS LEXICO
    // ==========================================

    private void cargarDatosLexico() {

        List<Token> lista =
                getTokens();

        for (int i = 0;
                i < lista.size();
                i++) {

            Token t =
                    lista.get(i);

            Object[] fila = {
                t.getLinea(),
                t.getToken(),
                t.getLexema()
            };

            modeloTokens.addRow(
                    fila
            );
        }

        etiquetaResumenLexico.setText(
                "Total de tokens reconocidos: "
                + lista.size()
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
                    new Color(
                            0,
                            128,
                            0
                    )
            );

        } else {

            etiquetaResumenSintactico.setText(
                    "El programa NO es correcto. "
                    + "Se encontraron "
                    + lista.size()
                    + " error(es) de sintaxis:"
            );

            etiquetaResumenSintactico.setForeground(
                    new Color(
                            178,
                            34,
                            34
                    )
            );

            for (int i = 0;
                    i < lista.size();
                    i++) {

                ErrorSintactico e =
                        lista.get(i);

                Object[] fila = {
                    e.getLinea(),
                    e.getMensaje()
                };

                modeloErrores.addRow(
                        fila
                );
            }
        }
    }

    // ==========================================
    // CARGAR DATOS DEL ANALISIS SEMANTICO
    // ==========================================

    private void cargarDatosSemantico() {

        List<ErrorSemantico> lista =
                getErroresSemanticos();

        // ==========================================
        // SI EXISTEN ERRORES SINTACTICOS
        // ==========================================

        if (!isSintaxisCorrecta()) {

            etiquetaResumenSemantico.setText(
                    "El analisis semantico no se ejecuto "
                    + "porque existen errores sintacticos."
            );

            etiquetaResumenSemantico.setForeground(
                    new Color(
                            178,
                            34,
                            34
                    )
            );

            return;
        }

        // ==========================================
        // SI NO HAY ERRORES SEMANTICOS
        // ==========================================

        if (isSemanticaCorrecta()) {

            etiquetaResumenSemantico.setText(
                    "El programa es semanticamente CORRECTO."
            );

            etiquetaResumenSemantico.setForeground(
                    new Color(
                            0,
                            128,
                            0
                    )
            );

            return;
        }

        // ==========================================
        // SI HAY ERRORES SEMANTICOS
        // ==========================================

        etiquetaResumenSemantico.setText(
                "El programa NO es semanticamente correcto. "
                + "Se encontraron "
                + lista.size()
                + " error(es) semantico(s):"
        );

        etiquetaResumenSemantico.setForeground(
                new Color(
                        178,
                        34,
                        34
                )
        );

        for (int i = 0;
                i < lista.size();
                i++) {

            ErrorSemantico e =
                    lista.get(i);

            Object[] fila = {
                e.getLinea(),
                e.getMensaje()
            };

            modeloErroresSemanticos.addRow(
                    fila
            );
        }
    }

    // ==========================================
    // GETTERS Y SETTERS
    // ==========================================

    public List<Token> getTokens() {
        return tokens;
    }

    public void setTokens(
            List<Token> tokens) {

        this.tokens = tokens;
    }

    public List<ErrorSintactico>
            getErroresSintacticos() {

        return erroresSintacticos;
    }

    public void setErroresSintacticos(
            List<ErrorSintactico>
                    erroresSintacticos) {

        this.erroresSintacticos =
                erroresSintacticos;
    }

    public boolean isSintaxisCorrecta() {
        return sintaxisCorrecta;
    }

    public void setSintaxisCorrecta(
            boolean sintaxisCorrecta) {

        this.sintaxisCorrecta =
                sintaxisCorrecta;
    }

    public List<ErrorSemantico>
            getErroresSemanticos() {

        return erroresSemanticos;
    }

    public void setErroresSemanticos(
            List<ErrorSemantico>
                    erroresSemanticos) {

        this.erroresSemanticos =
                erroresSemanticos;
    }

    public boolean isSemanticaCorrecta() {
        return semanticaCorrecta;
    }

    public void setSemanticaCorrecta(
            boolean semanticaCorrecta) {

        this.semanticaCorrecta =
                semanticaCorrecta;
    }

    public JTable getTablaTokens() {
        return tablaTokens;
    }

    public void setTablaTokens(
            JTable tablaTokens) {

        this.tablaTokens =
                tablaTokens;
    }

    public JTable getTablaErrores() {
        return tablaErrores;
    }

    public void setTablaErrores(
            JTable tablaErrores) {

        this.tablaErrores =
                tablaErrores;
    }

    public JTable getTablaErroresSemanticos() {
        return tablaErroresSemanticos;
    }

    public void setTablaErroresSemanticos(
            JTable tablaErroresSemanticos) {

        this.tablaErroresSemanticos =
                tablaErroresSemanticos;
    }

    // ==========================================
    // PANEL ARBOL DE EXPRESION
    // ==========================================

    private JPanel construirPanelArbol() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        // Etiqueta de titulo
        JLabel etiqueta = new JLabel(
                "Arbol de Expresion del Programa (AST)",
                SwingConstants.CENTER
        );
        etiqueta.setFont(new Font("Arial", Font.BOLD, 14));
        etiqueta.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        panel.add(etiqueta, BorderLayout.NORTH);

        // Area de texto donde se dibuja el arbol
        areaArbol = new JTextArea();
        areaArbol.setFont(new Font("Consolas", Font.PLAIN, 13));
        areaArbol.setEditable(false);
        areaArbol.setBackground(new Color(245, 245, 245));
        areaArbol.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JScrollPane scroll = new JScrollPane(areaArbol);
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    // ==========================================
    // CARGAR DATOS DEL ARBOL DE EXPRESION
    // ==========================================

    private void cargarDatosArbol() {
        if (arbolPrograma == null || arbolPrograma.getHijos().isEmpty()) {
            areaArbol.setText("No se pudo construir el arbol de expresion.\n"
                    + "Verifique que el codigo de entrada no este vacio.");
            return;
        }
        areaArbol.setText(ArbolExpresion.arbolATexto(arbolPrograma));
        areaArbol.setCaretPosition(0);
    }

    // ==========================================
    // PANEL CODIGO INTERMEDIO (CUADRUPLOS)
    // ==========================================

    private JPanel construirPanelIntermedio() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        JLabel etiqueta = new JLabel(
                "Codigo Intermedio (Cuadruplos / Tres Direcciones)",
                SwingConstants.CENTER
        );
        etiqueta.setFont(new Font("Arial", Font.BOLD, 14));
        etiqueta.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));

        etiquetaResumenIntermedio = new JLabel("", SwingConstants.CENTER);
        etiquetaResumenIntermedio.setBorder(
                BorderFactory.createEmptyBorder(0, 10, 6, 10));

        JPanel norte = new JPanel(new GridLayout(2, 1));
        norte.add(etiqueta);
        norte.add(etiquetaResumenIntermedio);
        panel.add(norte, BorderLayout.NORTH);

        // Tabla de cuadruplos
        modeloCuadruplos = new DefaultTableModel(
                new String[]{"No.", "Linea", "Operador", "Arg 1", "Arg 2", "Resultado"}, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        tablaCuadruplos = new JTable(modeloCuadruplos);
        tablaCuadruplos.setRowHeight(22);
        tablaCuadruplos.setFont(new Font("Consolas", Font.PLAIN, 13));

        // Codigo de tres direcciones en texto
        areaCodigoIntermedio = new JTextArea();
        areaCodigoIntermedio.setFont(new Font("Consolas", Font.PLAIN, 13));
        areaCodigoIntermedio.setEditable(false);
        areaCodigoIntermedio.setBackground(new Color(245, 245, 245));
        areaCodigoIntermedio.setBorder(
                BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JSplitPane division = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tablaCuadruplos),
                new JScrollPane(areaCodigoIntermedio));
        division.setResizeWeight(0.55);
        panel.add(division, BorderLayout.CENTER);

        return panel;
    }

    // ==========================================
    // CARGAR DATOS DEL CODIGO INTERMEDIO
    // ==========================================

    private void cargarDatosIntermedio() {

        modeloCuadruplos.setRowCount(0);

        // Solo se genera si el programa paso el analisis sintactico y semantico
        if (!sintaxisCorrecta || !semanticaCorrecta) {
            etiquetaResumenIntermedio.setText(
                    "No se genero codigo intermedio: corrija primero los errores sintacticos/semanticos.");
            etiquetaResumenIntermedio.setForeground(new Color(180, 0, 0));
            areaCodigoIntermedio.setText("");
            return;
        }

        List<Cuadruplo> cuadruplos =
                GeneradorCodigoIntermedio.generar(arbolPrograma);

        this.cuadruplosGenerados = cuadruplos;   // <-- NUEVO: se guarda para optimizar

        for (int i = 0; i < cuadruplos.size(); i++) {
            Cuadruplo c = cuadruplos.get(i);
            modeloCuadruplos.addRow(new Object[]{
                c.getNumero(), c.getLinea(), c.getOperador(),
                c.getArg1(), c.getArg2(), c.getResultado()
            });
        }

        etiquetaResumenIntermedio.setText(
                "Cuadruplos generados: " + cuadruplos.size());
        etiquetaResumenIntermedio.setForeground(new Color(0, 120, 0));

        areaCodigoIntermedio.setText(
                GeneradorCodigoIntermedio.aTexto(cuadruplos));
        areaCodigoIntermedio.setCaretPosition(0);
    }

    // ==========================================
    // PANEL OPTIMIZACION LOCAL   <-- NUEVO
    // ==========================================

    private JPanel construirPanelOptimizacion() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        JLabel etiqueta = new JLabel(
                "Optimizacion Local por Bloques Basicos",
                SwingConstants.CENTER
        );
        etiqueta.setFont(new Font("Arial", Font.BOLD, 14));
        etiqueta.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));

        etiquetaResumenOptimizacion = new JLabel("", SwingConstants.CENTER);
        etiquetaResumenOptimizacion.setBorder(
                BorderFactory.createEmptyBorder(0, 10, 6, 10));

        JPanel norte = new JPanel(new GridLayout(2, 1));
        norte.add(etiqueta);
        norte.add(etiquetaResumenOptimizacion);
        panel.add(norte, BorderLayout.NORTH);

        // Tabla de cuadruplos optimizados
        modeloOptimizados = new DefaultTableModel(
                new String[]{"Bloque", "Instr. antes", "Instr. despues",
                    "Costo antes", "Costo despues", "Tecnicas aplicadas"}, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        tablaOptimizados = new JTable(modeloOptimizados);
        tablaOptimizados.setRowHeight(22);
        tablaOptimizados.setFont(new Font("Consolas", Font.PLAIN, 13));

        // Codigo de tres direcciones optimizado en texto
        areaCodigoOptimizado = new JTextArea();
        areaCodigoOptimizado.setFont(new Font("Consolas", Font.PLAIN, 13));
        areaCodigoOptimizado.setEditable(false);
        areaCodigoOptimizado.setBackground(new Color(245, 245, 245));
        areaCodigoOptimizado.setBorder(
                BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JSplitPane division = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tablaOptimizados),
                new JScrollPane(areaCodigoOptimizado));
        division.setResizeWeight(0.55);
        panel.add(division, BorderLayout.CENTER);

        return panel;
    }

    // ==========================================
    // CARGAR DATOS DE LA OPTIMIZACION LOCAL   <-- NUEVO
    // ==========================================

    private void cargarDatosOptimizacion() {

        modeloOptimizados.setRowCount(0);

        if (!sintaxisCorrecta || !semanticaCorrecta || cuadruplosGenerados == null) {
            etiquetaResumenOptimizacion.setText(
                    "No se aplico optimizacion: no hay codigo intermedio generado.");
            etiquetaResumenOptimizacion.setForeground(new Color(180, 0, 0));
            areaCodigoOptimizado.setText("");
            return;
        }

        // Optimizacion local: se divide en bloques basicos y se optimiza cada uno
        resultadoOptimizacion =
                new OptimizadorLocal().optimizarPorBloques(cuadruplosGenerados);
        cuadruplosOptimizados = resultadoOptimizacion.getCodigo();

        StringBuilder reporte = new StringBuilder();
        for (OptimizadorLocal.Bloque b : resultadoOptimizacion.getBloques()) {
            modeloOptimizados.addRow(new Object[]{
                "Bloque " + b.getNumero(),
                b.getOriginal().size(),
                b.getOptimizado().size(),
                b.getCostoAntes(),
                b.getCostoDespues(),
                b.getTecnicas().isEmpty()
                        ? "(sin cambios)"
                        : String.join(", ", b.getTecnicas())
            });
            reporte.append(b.getReporte()).append("\n");
        }

        reporte.append("=== CODIGO OPTIMIZADO FINAL ===\n");
        reporte.append(GeneradorCodigoIntermedio.aTexto(cuadruplosOptimizados));

        etiquetaResumenOptimizacion.setText(
                "Bloques basicos: " + resultadoOptimizacion.getBloques().size()
                + "  |  Cuadruplos: " + cuadruplosGenerados.size()
                + " -> " + cuadruplosOptimizados.size());
        etiquetaResumenOptimizacion.setForeground(new Color(0, 120, 0));

        areaCodigoOptimizado.setText(reporte.toString());
        areaCodigoOptimizado.setCaretPosition(0);
    }

    // ==========================================
    // PANEL METRICAS DE COSTO (ANTES)   <-- NUEVO
    // ==========================================

    private JPanel construirPanelMetricas() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        JLabel etiqueta = new JLabel(
                "Metricas de Costo del Codigo Intermedio (ANTES de optimizar)",
                SwingConstants.CENTER
        );
        etiqueta.setFont(new Font("Arial", Font.BOLD, 14));
        etiqueta.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));

        etiquetaResumenMetricas = new JLabel("", SwingConstants.CENTER);
        etiquetaResumenMetricas.setBorder(
                BorderFactory.createEmptyBorder(0, 10, 6, 10));

        JPanel norte = new JPanel(new GridLayout(2, 1));
        norte.add(etiqueta);
        norte.add(etiquetaResumenMetricas);
        panel.add(norte, BorderLayout.NORTH);

        // Tabla resumen: Metrica / Valor
        modeloMetricas = new DefaultTableModel(
                new String[]{"Metrica", "Valor"}, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        tablaMetricas = new JTable(modeloMetricas);
        tablaMetricas.setRowHeight(22);
        tablaMetricas.setFont(new Font("Consolas", Font.PLAIN, 13));
        tablaMetricas.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        tablaMetricas.getColumnModel().getColumn(0).setPreferredWidth(380);
        tablaMetricas.getColumnModel().getColumn(1).setPreferredWidth(200);

        // Tabla desglose por tipo de instruccion
        modeloDesglose = new DefaultTableModel(
                new String[]{"Tipo de instruccion", "Cantidad", "Costo unit.",
                    "Costo total", "Ciclos unit. 8086", "Ciclos total"}, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        tablaDesglose = new JTable(modeloDesglose);
        tablaDesglose.setRowHeight(22);
        tablaDesglose.setFont(new Font("Consolas", Font.PLAIN, 13));
        tablaDesglose.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));

        JSplitPane division = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tablaMetricas),
                new JScrollPane(tablaDesglose));
        division.setResizeWeight(0.6);
        panel.add(division, BorderLayout.CENTER);

        return panel;
    }

    // ==========================================
    // CARGAR METRICAS DE COSTO (ANTES)   <-- NUEVO
    // ==========================================

    private void cargarDatosMetricas() {

        modeloMetricas.setRowCount(0);
        modeloDesglose.setRowCount(0);

        if (!sintaxisCorrecta || !semanticaCorrecta || cuadruplosGenerados == null) {
            etiquetaResumenMetricas.setText(
                    "No se calcularon metricas: no hay codigo intermedio generado.");
            etiquetaResumenMetricas.setForeground(new Color(180, 0, 0));
            return;
        }

        // Se guarda para poder compararlo despues contra el codigo optimizado
        metricasAntes = MetricasCosto.calcular(cuadruplosGenerados);
        MetricasCosto m = metricasAntes;

        modeloMetricas.addRow(new Object[]{"Total de cuadruplos (instrucciones)", m.getTotalInstrucciones()});
        modeloMetricas.addRow(new Object[]{"Asignaciones", m.getConteo(MetricasCosto.Tipo.ASIGNACION)});
        modeloMetricas.addRow(new Object[]{"Operaciones aritmeticas (total)", m.getOperacionesAritmeticas()});
        modeloMetricas.addRow(new Object[]{"   Sumas", m.getConteo(MetricasCosto.Tipo.SUMA)});
        modeloMetricas.addRow(new Object[]{"   Restas", m.getConteo(MetricasCosto.Tipo.RESTA)});
        modeloMetricas.addRow(new Object[]{"   Multiplicaciones", m.getConteo(MetricasCosto.Tipo.MULTIPLICACION)});
        modeloMetricas.addRow(new Object[]{"   Divisiones", m.getConteo(MetricasCosto.Tipo.DIVISION)});
        modeloMetricas.addRow(new Object[]{"Saltos", m.getConteo(MetricasCosto.Tipo.SALTO)});
        modeloMetricas.addRow(new Object[]{"Etiquetas", m.getConteo(MetricasCosto.Tipo.ETIQUETA)});
        modeloMetricas.addRow(new Object[]{"Variables distintas", m.getVariables().size() + "  " + m.getVariables()});
        modeloMetricas.addRow(new Object[]{"Registros distintos", m.getRegistros().size() + "  " + m.getRegistros()});
        modeloMetricas.addRow(new Object[]{"Temporales distintos", m.getTemporales().size() + "  " + m.getTemporales()});
        modeloMetricas.addRow(new Object[]{"Constantes distintas", m.getConstantes().size() + "  " + m.getConstantes()});
        modeloMetricas.addRow(new Object[]{"COSTO RELATIVO TOTAL", m.getCostoTotal()});
        modeloMetricas.addRow(new Object[]{"CICLOS ESTIMADOS 8086", m.getCiclosTotales()});
        modeloMetricas.addRow(new Object[]{"Costo promedio por instruccion",
            String.format("%.2f", m.getCostoPromedio())});

        MetricasCosto.Tipo[] tipos = MetricasCosto.Tipo.values();
        for (int i = 0; i < tipos.length; i++) {
            MetricasCosto.Tipo t = tipos[i];
            if (m.getConteo(t) == 0) {
                continue;   // solo se muestran los tipos que aparecen
            }
            modeloDesglose.addRow(new Object[]{
                t.getNombre(), m.getConteo(t), t.getCostoRelativo(),
                m.getCostoTipo(t), t.getCiclos(), m.getCiclosTipo(t)
            });
        }

        etiquetaResumenMetricas.setText(
                "Costo relativo: " + m.getCostoTotal()
                + "  |  Ciclos estimados 8086: " + m.getCiclosTotales()
                + "  |  Instrucciones: " + m.getTotalInstrucciones());
        etiquetaResumenMetricas.setForeground(new Color(0, 120, 0));
    }

    // ==========================================
    // PANEL METRICAS DE COSTO (DESPUES)   <-- NUEVO
    // ==========================================

    private JPanel construirPanelMetricasDespues() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        JLabel etiqueta = new JLabel(
                "Metricas de Costo: ANTES vs DESPUES de la optimizacion local",
                SwingConstants.CENTER
        );
        etiqueta.setFont(new Font("Arial", Font.BOLD, 14));
        etiqueta.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));

        etiquetaResumenDespues = new JLabel("", SwingConstants.CENTER);
        etiquetaResumenDespues.setBorder(
                BorderFactory.createEmptyBorder(0, 10, 6, 10));

        JPanel norte = new JPanel(new GridLayout(2, 1));
        norte.add(etiqueta);
        norte.add(etiquetaResumenDespues);
        panel.add(norte, BorderLayout.NORTH);

        // Tabla comparativa general
        modeloComparacion = new DefaultTableModel(
                new String[]{"Metrica", "Antes", "Despues", "Ahorro"}, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        JTable tablaComparacion = new JTable(modeloComparacion);
        tablaComparacion.setRowHeight(22);
        tablaComparacion.setFont(new Font("Consolas", Font.PLAIN, 13));
        tablaComparacion.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        tablaComparacion.getColumnModel().getColumn(0).setPreferredWidth(300);

        // Tabla de costo por bloque
        modeloCostoBloques = new DefaultTableModel(
                new String[]{"Bloque", "Instr. antes", "Instr. despues",
                    "Costo antes", "Costo despues", "Ahorro", "Mejora %",
                    "Ciclos antes", "Ciclos despues"}, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        JTable tablaCostoBloques = new JTable(modeloCostoBloques);
        tablaCostoBloques.setRowHeight(22);
        tablaCostoBloques.setFont(new Font("Consolas", Font.PLAIN, 13));
        tablaCostoBloques.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));

        JSplitPane division = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tablaComparacion),
                new JScrollPane(tablaCostoBloques));
        division.setResizeWeight(0.6);
        panel.add(division, BorderLayout.CENTER);

        return panel;
    }

    // ==========================================
    // CARGAR METRICAS DE COSTO (DESPUES)   <-- NUEVO
    // ==========================================

    private void cargarDatosMetricasDespues() {

        modeloComparacion.setRowCount(0);
        modeloCostoBloques.setRowCount(0);

        if (resultadoOptimizacion == null || metricasAntes == null) {
            etiquetaResumenDespues.setText(
                    "No hay costos que comparar: no se genero ni optimizo el codigo intermedio.");
            etiquetaResumenDespues.setForeground(new Color(180, 0, 0));
            return;
        }

        MetricasCosto a = metricasAntes;
        metricasDespues = MetricasCosto.calcular(cuadruplosOptimizados);
        MetricasCosto d = metricasDespues;

        agregarComparacion("Total de cuadruplos", a.getTotalInstrucciones(), d.getTotalInstrucciones());
        agregarComparacion("Asignaciones",
                a.getConteo(MetricasCosto.Tipo.ASIGNACION), d.getConteo(MetricasCosto.Tipo.ASIGNACION));
        agregarComparacion("Operaciones aritmeticas", a.getOperacionesAritmeticas(), d.getOperacionesAritmeticas());
        agregarComparacion("   Sumas",
                a.getConteo(MetricasCosto.Tipo.SUMA), d.getConteo(MetricasCosto.Tipo.SUMA));
        agregarComparacion("   Restas",
                a.getConteo(MetricasCosto.Tipo.RESTA), d.getConteo(MetricasCosto.Tipo.RESTA));
        agregarComparacion("   Multiplicaciones",
                a.getConteo(MetricasCosto.Tipo.MULTIPLICACION), d.getConteo(MetricasCosto.Tipo.MULTIPLICACION));
        agregarComparacion("   Divisiones",
                a.getConteo(MetricasCosto.Tipo.DIVISION), d.getConteo(MetricasCosto.Tipo.DIVISION));
        agregarComparacion("Saltos",
                a.getConteo(MetricasCosto.Tipo.SALTO), d.getConteo(MetricasCosto.Tipo.SALTO));
        agregarComparacion("Variables distintas", a.getVariables().size(), d.getVariables().size());
        agregarComparacion("Registros distintos", a.getRegistros().size(), d.getRegistros().size());
        agregarComparacion("Temporales distintos", a.getTemporales().size(), d.getTemporales().size());
        agregarComparacion("Constantes distintas", a.getConstantes().size(), d.getConstantes().size());
        agregarComparacion("COSTO RELATIVO TOTAL", a.getCostoTotal(), d.getCostoTotal());
        agregarComparacion("CICLOS ESTIMADOS 8086", a.getCiclosTotales(), d.getCiclosTotales());

        modeloComparacion.addRow(new Object[]{
            "Costo promedio por instruccion",
            String.format("%.2f", a.getCostoPromedio()),
            String.format("%.2f", d.getCostoPromedio()),
            String.format("%.2f", a.getCostoPromedio() - d.getCostoPromedio())
        });

        // Costo por bloque
        for (OptimizadorLocal.Bloque b : resultadoOptimizacion.getBloques()) {
            MetricasCosto ba = MetricasCosto.calcular(b.getOriginal());
            MetricasCosto bd = MetricasCosto.calcular(b.getOptimizado());
            modeloCostoBloques.addRow(new Object[]{
                "Bloque " + b.getNumero(),
                ba.getTotalInstrucciones(), bd.getTotalInstrucciones(),
                ba.getCostoTotal(), bd.getCostoTotal(),
                ba.getCostoTotal() - bd.getCostoTotal(),
                porcentaje(ba.getCostoTotal(), bd.getCostoTotal()),
                ba.getCiclosTotales(), bd.getCiclosTotales()
            });
        }

        etiquetaResumenDespues.setText(
                "Costo relativo: " + a.getCostoTotal() + " -> " + d.getCostoTotal()
                + " (" + porcentaje(a.getCostoTotal(), d.getCostoTotal()) + " de mejora)"
                + "  |  Ciclos 8086: " + a.getCiclosTotales() + " -> " + d.getCiclosTotales());
        etiquetaResumenDespues.setForeground(new Color(0, 120, 0));
    }

    private void agregarComparacion(String nombre, int antes, int despues) {
        modeloComparacion.addRow(new Object[]{nombre, antes, despues, antes - despues});
    }

    private String porcentaje(int antes, int despues) {
        if (antes == 0) {
            return "0.0%";
        }
        return String.format("%.1f%%", 100.0 * (antes - despues) / antes);
    }

    // ==========================================
    // PANEL CODIGO OBJETO   <-- NUEVO
    // ==========================================

    private JPanel construirPanelObjeto() {

        JPanel panel = new JPanel(new BorderLayout(5, 5));

        JLabel etiqueta = new JLabel(
                "Codigo Objeto (Ensamblador 8086)",
                SwingConstants.CENTER
        );
        etiqueta.setFont(new Font("Arial", Font.BOLD, 14));
        etiqueta.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));

        etiquetaResumenObjeto = new JLabel("", SwingConstants.CENTER);
        etiquetaResumenObjeto.setBorder(
                BorderFactory.createEmptyBorder(0, 10, 6, 10));

        JPanel norte = new JPanel(new GridLayout(2, 1));
        norte.add(etiqueta);
        norte.add(etiquetaResumenObjeto);
        panel.add(norte, BorderLayout.NORTH);

        // Tabla: cuadruplo optimizado -> instrucciones 8086
        modeloObjeto = new DefaultTableModel(
                new String[]{"Cuadruplo optimizado", "Instrucciones 8086"}, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        JTable tablaObjeto = new JTable(modeloObjeto);
        tablaObjeto.setRowHeight(22);
        tablaObjeto.setFont(new Font("Consolas", Font.PLAIN, 13));
        tablaObjeto.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        tablaObjeto.getColumnModel().getColumn(0).setPreferredWidth(220);
        tablaObjeto.getColumnModel().getColumn(1).setPreferredWidth(480);

        // Programa completo
        areaCodigoObjeto = new JTextArea();
        areaCodigoObjeto.setFont(new Font("Consolas", Font.PLAIN, 13));
        areaCodigoObjeto.setEditable(false);
        areaCodigoObjeto.setBackground(new Color(245, 245, 245));
        areaCodigoObjeto.setBorder(
                BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JSplitPane division = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tablaObjeto),
                new JScrollPane(areaCodigoObjeto));
        division.setResizeWeight(0.4);
        panel.add(division, BorderLayout.CENTER);

        // Boton para guardar el .asm
        JButton botonGuardar = new JButton("Guardar como .asm");
        botonGuardar.addActionListener(e -> guardarCodigoObjeto());
        JPanel sur = new JPanel();
        sur.add(botonGuardar);
        panel.add(sur, BorderLayout.SOUTH);

        return panel;
    }

    // ==========================================
    // CARGAR CODIGO OBJETO   <-- NUEVO
    // ==========================================

    private void cargarDatosObjeto() {

        modeloObjeto.setRowCount(0);
        programaObjeto = null;

        if (cuadruplosOptimizados == null) {
            etiquetaResumenObjeto.setText(
                    "No se genero codigo objeto: no hay codigo intermedio optimizado.");
            etiquetaResumenObjeto.setForeground(new Color(180, 0, 0));
            areaCodigoObjeto.setText("");
            return;
        }

        GeneradorCodigoObjeto.Resultado objeto =
                new GeneradorCodigoObjeto().generar(cuadruplosOptimizados);

        for (GeneradorCodigoObjeto.Traduccion t : objeto.getTraducciones()) {
            modeloObjeto.addRow(new Object[]{
                t.getCuadruplo(),
                t.getInstrucciones().isEmpty()
                        ? "(sin codigo)"
                        : String.join("  |  ", t.getInstrucciones())
            });
        }

        programaObjeto = objeto.getPrograma();
        areaCodigoObjeto.setText(programaObjeto);
        areaCodigoObjeto.setCaretPosition(0);

        etiquetaResumenObjeto.setText(
                "Cuadruplos traducidos: " + objeto.getTraducciones().size()
                + "  |  Instrucciones 8086: " + objeto.getTotalInstrucciones()
                + "  |  Variables en .DATA: " + objeto.getVariables().size());
        etiquetaResumenObjeto.setForeground(new Color(0, 120, 0));
    }

    private void guardarCodigoObjeto() {

        if (programaObjeto == null) {
            JOptionPane.showMessageDialog(this,
                    "No hay codigo objeto para guardar.",
                    "Aviso",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser selector = new JFileChooser();
        selector.setSelectedFile(new java.io.File("programa.asm"));

        if (selector.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (java.io.PrintWriter pw =
                    new java.io.PrintWriter(selector.getSelectedFile(), "UTF-8")) {
                pw.print(programaObjeto);
            } catch (java.io.IOException ex) {
                JOptionPane.showMessageDialog(this,
                        "No se pudo guardar el archivo: " + ex.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}