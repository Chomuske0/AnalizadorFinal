# Analizador Final 

- LENGUAJES Y AUTOMATAS II
- GRUPO: 6N1

# Nombres de Equipo:
- Estrada Eligio Eric
- Rojas Hernandez Pamela 
- Rene Castañeda Blancas David 
- Morales Guzmán Frida Ivette 
# Numero de Equipo:
3

---

# ANALIZADOR LÉXICO, SINTÁCTICO, SEMÁNTICO, ÁRBOLES DE EXPRESIONES, CÓDIGO INTERMEDIO Y OPTIMIZACIÓN PARA ENSAMBLADOR 8086

## Descripción

El proyecto consiste en desarrollar un analizador y optimizador de código ensamblador 8086 utilizando Java. El programa recibe como entrada un bloque de código y ejecuta las etapas de análisis léxico, sintáctico y semántico, construcción del Árbol de Expresiones (AST), generación de código intermedio, cálculo de métricas de costo y optimización local por bloques básicos.

El análisis léxico identifica los elementos que forman el código y los convierte en tokens. El análisis sintáctico verifica que los tokens estén organizados de acuerdo con la estructura del lenguaje ensamblador 8086. El análisis semántico comprueba que el código tenga sentido, verificando aspectos como variables declaradas, compatibilidad de tamaños, segmentos y destinos de saltos. A partir de los tokens válidos se construye un Árbol de Expresiones (AST) que representa jerárquicamente las instrucciones. Posteriormente se genera código intermedio en forma de cuádruplos y código de tres direcciones, se calculan métricas de costo y ciclos estimados 8086, y finalmente se aplica optimización local por bloques básicos.

Los resultados de todas las fases se muestran mediante una interfaz gráfica organizada en 7 pestañas.

## Objetivo

Desarrollar un analizador de código ensamblador 8086 en Java capaz de realizar análisis léxico, sintáctico y semántico, construir su árbol de expresiones, generar código intermedio en forma de cuádruplos, calcular métricas de costo y aplicar optimización local por bloques básicos.

## Objetivos específicos

- Identificar los diferentes elementos que forman un programa en ensamblador 8086.
- Generar tokens a partir del código ingresado.
- Detectar errores léxicos.
- Verificar la estructura de las instrucciones mediante el análisis sintáctico.
- Detectar errores sintácticos.
- Comprobar que las variables y etiquetas utilizadas estén declaradas.
- Comprobar la compatibilidad de tamaños entre operandos.
- Detectar errores semánticos.
- Construir un Árbol de Expresiones (AST) para representar jerárquicamente las operaciones y sus operandos.
- Generar código intermedio en forma de cuádruplos y código de tres direcciones a partir del AST.
- Calcular métricas de costo relativo y ciclos estimados 8086 del código intermedio generado.
- Aplicar optimización local por bloques básicos (propagación de constantes, plegado de constantes, eliminación de código muerto y eliminación de operaciones redundantes).
- Mostrar los resultados mediante una interfaz gráfica.

## Tecnología utilizada

**Java:** fue la única tecnología utilizada para desarrollar el proyecto. Se utilizó para implementar la lógica de los analizadores, la construcción del árbol, el generador de código intermedio, el optimizador local y la interfaz gráfica.

Para la interfaz gráfica se utilizaron componentes de **Java Swing**, como `JFrame`, `JTextArea`, `JButton`, `JTable`, `JTabbedPane`, `JSplitPane` y `JOptionPane`.

## Funcionamiento del proyecto

El proceso de análisis sigue el siguiente flujo:

1. Código ensamblador 8086.
2. Analizador léxico.
3. Generación de tokens.
4. Analizador sintáctico.
5. Analizador semántico.
6. Construcción del Árbol de Expresiones (AST).
7. Generación de Código Intermedio (Cuádruplos y Código de 3 Direcciones).
8. Cálculo de Métricas de Costo (antes de optimizar).
9. Optimización Local por Bloques Básicos.
10. Visualización de resultados en 7 pestañas.

## Ejemplos de prueba

### 1. Prueba del analizador léxico

**Código de prueba:**

```asm
MOV AX, BX
ADD AX, 10
MOV CX, AX
```

**Tokens que se deben reconocer:**

| Lexema | Tipo de token |
|--------|---------------|
| MOV    | Instrucción   |
| AX     | Registro      |
| ,      | Separador     |
| BX     | Registro      |
| ADD    | Instrucción   |
| 10     | Número        |
| CX     | Registro      |

Esta prueba permite comprobar que el analizador léxico identifica correctamente instrucciones, registros, números y separadores.

### 2. Prueba del analizador sintáctico

**Código de prueba:**

```asm
DATOS SEGMENT
VAR1 DW 10
DATOS ENDS

CODIGO SEGMENT
MOV AX, VAR1
ADD AX, 5
CODIGO ENDS
```

El analizador sintáctico debe verificar que las instrucciones tengan la estructura esperada. Por ejemplo, `MOV AX, VAR1` contiene una instrucción y dos operandos separados por una coma.

**Pruebas de error sintáctico:**

- `MOV AX` → falta un operando.
- `MOV AX, BX, CX` → cantidad incorrecta de operandos.

### 3. Prueba del analizador semántico

**Código de prueba correcto:**

```asm
DATOS SEGMENT
VAR1 DW 10
VAR2 DW 200
DATOS ENDS

CODIGO SEGMENT
ASSUME CS:CODIGO, DS:DATOS

INICIO:
MOV AX, DATOS
MOV DS, AX
MOV BX, VAR1
ADD BX, VAR2
CMP BX, 0
JZ FIN
INC BX

FIN:
HLT

CODIGO ENDS
END INICIO
```

Este código permite comprobar variables declaradas, segmentos, etiquetas, instrucciones y destinos de saltos.

**Pruebas de errores semánticos:**

| Prueba | Código | Resultado esperado |
|--------|--------|--------------------|
| Variable no declarada | `MOV BX, VAR3` | VAR3 no fue declarada. |
| Tamaños incompatibles | `VAR1 DB 10` / `MOV BX, VAR1` | VAR1 es BYTE y BX es WORD. |
| Salto a etiqueta inexistente | `JZ FINAL` | FINAL no está declarada como etiqueta. |
| Declaración duplicada | `VAR1 DW 10` / `VAR1 DW 20` | VAR1 fue declarada dos veces. |
| SEGMENT sin ENDS | `DATOS SEGMENT` / `VAR1 DW 10` | El segmento no fue cerrado correctamente. |
| ASSUME con segmento inexistente | `ASSUME CS:PROGRAMA, DS:DATOS` | PROGRAMA no fue declarado. |

## Árbol de Expresiones (AST)

Como resultado del análisis estructural, el programa genera un Árbol de Sintaxis Abstracta en formato de texto. Esto permite comprobar que el analizador comprende la jerarquía de las instrucciones siguiendo la regla de **operador-operando** (la instrucción o declaración actúa como nodo padre, y los registros o valores como nodos hijos).

**Ejemplo de generación:**
Código original:
```asm
MOV AX, DATOS
ADD AX, 10
```

Árbol generado:
```text
PROGRAMA
├── MOV
│   ├── AX
│   └── DATOS
└── ADD
    ├── AX
    └── 10
```

## Tokens principales

Durante el análisis léxico se pueden reconocer diferentes tipos de elementos:

| Tipo | Ejemplos |
|------|----------|
| Instrucciones | MOV, ADD, SUB, CMP, AND, OR, XOR, TEST, XCHG |
| Registros | AX, BX, CX, DX, SI, DI, BP, SP |
| Registros de byte | AL, AH, BL, BH, CL, CH, DL, DH |
| Directivas | SEGMENT, ENDS, ASSUME, DB, DW, PROC, ENDP, END |
| Identificadores | VAR1, VAR2, DATOS, CODIGO, INICIO, FIN |
| Números | 10, 200, 0 |
| Separadores | `,` y `:` |

## Diferencia entre las fases del analizador

**Análisis léxico:** identifica qué es cada elemento del código y genera los tokens.

**Análisis sintáctico:** verifica cómo están organizados los tokens y si cumplen la estructura esperada.

**Análisis semántico:** verifica que el código tenga sentido, por ejemplo, que las variables existan, que los tamaños sean compatibles y que los saltos tengan destinos válidos.

**Árbol de Expresiones:** organiza los elementos jerárquicamente para representar las acciones y los valores sobre los que operan.

**Código Intermedio:** traduce el árbol de expresiones a una representación simplificada en forma de cuádruplos y código de tres direcciones.

**Métricas de Costo:** analiza el código intermedio generado antes de optimizar para contar instrucciones, operandos, costo relativo total y ciclos estimados de reloj del procesador 8086.

**Optimización Local:** divide el código intermedio en bloques básicos y reduce instrucciones redundantes o innecesarias conservando el comportamiento del programa.

## Código Intermedio (Cuádruplos)

Cuando el programa es sintáctica y semánticamente correcto, el generador (`GeneradorCodigoIntermedio`) recorre el Árbol de Expresiones (AST) y produce código de tres direcciones en forma de **cuádruplos**: `(Operador, Arg 1, Arg 2, Resultado)`. En la interfaz gráfica se muestran 6 columnas: `No.`, `Linea`, `Operador`, `Arg 1`, `Arg 2` y `Resultado`.

### Reglas de traducción

| Instrucción 8086 | Cuádruplo | Código de 3 Direcciones |
|-------------------|-----------|------------------------|
| `MOV AX, 10` | `(=, 10, _, AX)` | `AX = 10` |
| `ADD AX, BX` | `(+, AX, BX, AX)` | `AX = AX + BX` |
| `SUB AX, 5` | `(-, AX, 5, AX)` | `AX = AX - 5` |
| `INC AX` | `(+, AX, 1, AX)` | `AX = AX + 1` |
| `DEC BX` | `(-, BX, 1, BX)` | `BX = BX - 1` |
| `MUL BX` | `(*, AX, BX, AX)` | `AX = AX * BX` |
| `DIV BX` | `(%, AX, BX, DX)` y `(/, AX, BX, AX)` | `DX = AX % BX` / `AX = AX / BX` |
| `CMP AX, 5` | `(cmp, AX, 5, _)` | `cmp AX, 5` |
| `JZ FIN` | `(if==, AX, 5, FIN)` | `if AX == 5 goto FIN` |
| `JMP INICIO` | `(goto, _, _, INICIO)` | `goto INICIO` |
| `LOOP CICLO` | `(-, CX, 1, CX)` y `(if!=, CX, 0, CICLO)` | `CX = CX - 1` / `if CX != 0 goto CICLO` |
| `HLT` | `(halt, _, _, _)` | `halt` |

### Ejemplo de generación

Código original:
```asm
MOV AX, DATOS
MOV DS, AX
MOV BX, VAR1
ADD BX, VAR2
CMP BX, 0
JZ FIN
INC BX
FIN:
HLT
```

Cuádruplos generados:

| No. | Operador | Arg 1 | Arg 2 | Resultado |
|:---:|----------|-------|-------|-----------|
| 1 | `=` | DATOS | _ | AX |
| 2 | `=` | AX | _ | DS |
| 3 | `=` | VAR1 | _ | BX |
| 4 | `+` | BX | VAR2 | BX |
| 5 | `cmp` | BX | 0 | _ |
| 6 | `if==` | BX | 0 | FIN |
| 7 | `+` | BX | 1 | BX |
| 8 | `label` | _ | _ | FIN |
| 9 | `halt` | _ | _ | _ |

Código de tres direcciones equivalente:
```text
    AX = DATOS
    DS = AX
    BX = VAR1
    BX = BX + VAR2
    cmp BX, 0
    if BX == 0 goto FIN
    BX = BX + 1
FIN:
    halt
```

## Métricas de Costo

La clase `MetricasCosto` evalúa los cuádruplos generados **antes de optimizar** para medir el costo computacional del programa. Identifica variables, registros, temporales (`T1`, `T2`, ...) y constantes distintas, además de contabilizar cada tipo de instrucción con los siguientes pesos:

| Tipo de instrucción | Costo relativo | Ciclos estimados 8086 |
|---------------------|:--------------:|:---------------------:|
| Asignación (`MOV`, `=`) | 1 | 2 |
| Suma (`ADD`, `INC`, `+`) | 2 | 3 |
| Resta (`SUB`, `DEC`, `-`) | 2 | 3 |
| Multiplicación (`MUL`, `IMUL`, `*`) | 5 | 118 |
| División (`DIV`, `IDIV`, `/`) | 10 | 144 |
| Salto (`JMP`, `GOTO`, `Jxx`, `if...`) | 3 | 15 |
| Etiqueta (`label`) | 0 | 0 |
| Otra instrucción | 1 | 2 |

## Optimización Local por Bloques Básicos

La clase `OptimizadorLocal` divide la lista de cuádruplos en **bloques básicos** (iniciando un nuevo bloque al encontrar una etiqueta y terminándolo al encontrar un salto) y ejecuta hasta 10 pasadas iterativas por bloque aplicando cuatro técnicas de optimización local:

1. **Propagación de constantes:** sustituye variables/registros cuyo valor constante o copia es conocido dentro del bloque.
2. **Plegado de constantes:** evalúa en tiempo de compilación operaciones aritméticas entre dos constantes numéricas (decimales o hexadecimales).
3. **Eliminación de código muerto:** recorre el bloque de atrás hacia adelante y descarta asignaciones a sí mismas (`x = x`) e instrucciones cuyo resultado no es leído posteriormente ni corresponde a la salida del bloque.
4. **Eliminación de operaciones redundantes:**
   - Identidades algebraicas (`x + 0`, `x - 0`, `x - x = 0`, `x * 1`, `x * 0 = 0`, `x / 1`).
   - Reducción de fuerza (`x * 2` → `x + x`).
   - Eliminación de subexpresiones comunes reutilizando cálculos previos disponibles en el bloque.

En la pestaña **Optimizacion Local** se muestra la tabla de cuádruplos optimizados junto con el reporte detallado por bloque (instrucciones antes/después, costo antes/después y técnicas aplicadas).

## Conclusión

El proyecto permite aplicar todas las etapas del proceso de análisis y optimización de un compilador sobre código ensamblador 8086. La integración del análisis léxico, sintáctico y semántico junto con el Árbol de Expresiones, la generación de código intermedio en cuádruplos, el análisis de métricas de costo y la optimización local por bloques básicos permite validar la estructura y semántica del programa, traducirlo a una representación intermedia y mejorar su eficiencia.
