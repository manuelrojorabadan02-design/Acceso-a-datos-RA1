# Golea · Práctica de Acceso a Datos

**Alumno** · Manuel Rojo Rabadán  
**Curso** · 2.º DAM

Golea es una práctica de gestión de un club de fútbol con datos ficticios. He partido del proyecto de inventario que acompaña al *Manual guiado RA1 · Acceso a Datos (ficheros y XML)*. La opción 1 gestiona ficheros y directorios. Las opciones 2 y 7 muestran las formas de acceso a ficheros. Las opciones 3, 4 y 5 cubren la lectura, la escritura y la conversión de XML, y la opción 6 muestra la gestión de excepciones. El apartado g recoge las pruebas propias, el plan de pruebas y el Javadoc de Golea.

## Ejecución

1. Abrir [`pom.xml`](pom.xml) como proyecto Maven en IntelliJ IDEA y recargar el proyecto con **Load Maven Changes** para resolver las dependencias.
2. Ejecutar [`ad.ra1.app.Main`](src/main/java/ad/ra1/app/Main.java) con la raíz del proyecto como directorio de trabajo (*Working directory*). Es la carpeta donde están el README y el `pom.xml`.
3. Elegir `1` para la gestión de ficheros y directorios, con tres pausas que se avanzan con Intro. La opción `2` ejecuta la demostración de acceso a los ficheros de jugadores, la `3` lee y consulta el XML, la `4` genera y modifica los XML de Golea, la `5` exporta la plantilla, la `6` demuestra cómo se gestionan los errores y la `7` compara los tiempos de lectura. La opción `0` cierra la aplicación.
4. Desde la raíz, usar `mvn clean verify` para compilar desde cero, ejecutar las pruebas y generar el JAR. Con las dependencias en caché se puede usar `mvn -o clean verify`. Para ejecutar el menú desde el JAR, usar `java -cp target/golea-ra1-1.0.jar ad.ra1.app.Main`. El [apartado g](#g-pruebas-y-documentación) recoge también la ejecución aislada de las pruebas de Golea.

IntelliJ IDEA 2026.3.0.1 tiene configurado el JDK 21 y Maven compila para Java 21. Las coordenadas del `pom.xml` son `ad.ra1.mrr:golea-ra1:1.0`. El programa usa la biblioteca estándar de Java y JUnit 6.1.3 se utiliza solo en las pruebas. Los archivos generados se guardan en `salida/`, excluida de Git salvo su archivo `.gitkeep`. Las capturas se guardan en `evidencias/`, en la raíz del proyecto.

## Índice

- [a) Gestión de ficheros y directorios](#a-gestión-de-ficheros-y-directorios)
- [b) Formas de acceso a ficheros](#b-formas-de-acceso-a-ficheros)
- [c) Lectura de XML](#c-lectura-de-xml)
- [d) Escritura y modificación de XML](#d-escritura-y-modificación-de-xml)
- [e) Conversión de XML a otros formatos](#e-conversión-de-xml-a-otros-formatos)
- [f) Gestión de excepciones](#f-gestión-de-excepciones)
- [g) Pruebas y documentación](#g-pruebas-y-documentación)

## a) Gestión de ficheros y directorios

He adaptado la opción 1 para crear y organizar en disco una plantilla ficticia del club. [`Main`](src/main/java/ad/ra1/app/Main.java) ordena los pasos en `demoFicheros` y usa el mismo `Scanner` para el menú y las pausas. [`GestorFicheros`](src/main/java/ad/ra1/ficheros/GestorFicheros.java) se encarga de las operaciones. `Path` representa una ruta en memoria y `Files` realiza las operaciones en el sistema de ficheros.

### Preparación de la carpeta

La demostración crea `salida/golea/actividad1a` con `crearDirectorio` y muestra su ruta absoluta. Como `salida/` es una ruta relativa, su ubicación depende del directorio de trabajo. Si la carpeta ya contiene datos, la demostración termina y conserva su contenido. La primera pausa llega cuando la carpeta está vacía.

En el explorador se ve la carpeta `actividad1a` vacía.

![Carpeta actividad1a vacía](evidencias/AD-1.a_antes.png)

### Creación, copia y consulta

La aplicación crea `informes/2026` y usa `crearFichero` para preparar `jugadores.txt`. Los dorsales, nombres y posiciones ficticios se guardan primero en un `String` en memoria. `Files.writeString` los escribe en disco en UTF-8. Después, `copiar` deja una copia en `informes/2026` y `mover` la renombra a `plantilla-golea.txt`. Ambos métodos aceptan un parámetro para permitir la sobrescritura, que en esta demostración está desactivada.

En la carpeta de la actividad aparecen el fichero original `jugadores.txt` y el directorio `informes`.

![Fichero jugadores.txt y directorio informes dentro de actividad1a](evidencias/AD-1.a_carpeta-eliminada.png)

Dentro de `informes/2026` se ve la copia con el nombre `plantilla-golea.txt`.

![Copia renombrada en informes/2026](evidencias/AD-1.a_copia.png)

Al abrir la copia se ven la cabecera y los tres registros de la plantilla, con el dorsal, el nombre y la posición.

![Contenido de plantilla-golea.txt en el editor de texto](evidencias/AD-1.a_contenido.png)

`listar` devuelve las entradas directas de la carpeta ordenadas por nombre. El `DirectoryStream` que se usa para obtenerlas se cierra automáticamente con `try-with-resources`. `buscarRecursivo` entra en los subdirectorios y compara cada nombre de fichero con el patrón `*.txt`. Así aparecen tanto el original como la copia renombrada. `describir` muestra el nombre, tamaño, fecha de modificación y si el original se puede leer y escribir. `tamanoTotal` suma en bytes los tamaños de los dos ficheros. La búsqueda y la suma omiten los enlaces simbólicos.

En la consola de IntelliJ se ven la creación de `jugadores.txt`, el nombre de la copia antes y después de renombrarla, y los dos ficheros encontrados con `*.txt`.

![Creación, copia, renombrado y búsqueda de los ficheros en la consola](evidencias/AD-1.a_consola.png)

### Validación de rutas y borrado

`resolverSeguro` acepta la ruta interna `informes/2026/plantilla-golea.txt` y rechaza `../../secreto.txt` sin abrir el fichero. `normalize` simplifica componentes como `..` y `startsWith` comprueba que la ruta resultante sigue dentro de la carpeta permitida. Esas dos operaciones comparan rutas. Para detectar enlaces simbólicos, el método comprueba por separado los componentes existentes.

`eliminar` puede borrar un fichero o un directorio vacío. Al probarlo con `actividad1a` llena, lanza `DirectoryNotEmptyException`, un tipo de `IOException`. El bloque `catch` muestra el fallo esperado y permite que la demostración continúe. En la segunda pausa, los dos ficheros siguen en disco y la consola muestra las operaciones realizadas hasta ese punto.

Tras la segunda pausa, `eliminarRecursivo` borra primero el contenido de cada directorio y después el directorio vacío. Si encuentra un enlace simbólico, borra el enlace. En la tercera pausa, la consola ya muestra la confirmación del borrado de `actividad1a`.

En el explorador se ve la carpeta `salida/golea` vacía tras la limpieza.

![Carpeta salida/golea vacía tras el borrado](evidencias/AD-1.a_despues.png)

En la salida final de IntelliJ se ven los 200 bytes que suman los dos ficheros, la ruta interna aceptada, el rechazo de `../../secreto.txt` y el mensaje de que el borrado simple deja la carpeta intacta. Después aparece la confirmación de que el borrado recursivo ha eliminado `actividad1a`.

![Atributos, validación de rutas y confirmación del borrado recursivo](evidencias/AD-1.a_borrado.png)

### Comprobaciones

- **Comprobación de Golea por terminal.** Comprobé en una carpeta temporal que la primera pausa deja la carpeta vacía, que la copia renombrada coincide con el original y que la tercera pausa llega con `actividad1a` eliminada. También comprobé que se rechaza la ruta que sale de la carpeta y que, si hay un archivo previo, la demostración se detiene y lo conserva.
- **JUnit del proyecto de referencia.** Con Maven y Java 21, las 10 pruebas de [`GestorFicherosTest`](src/test/java/ad/ra1/GestorFicherosTest.java) terminaron sin fallos, errores ni omisiones. Comprueban, entre otras operaciones, la sobrescritura al copiar, la búsqueda recursiva, el cálculo del tamaño y el rechazo de rutas externas.

  `mvn -o -Dtest=GestorFicherosTest test`
- **IntelliJ IDEA.** Revisé la configuración del JDK. El resultado de las pruebas indicado arriba corresponde a Maven. Para repetirlas desde el IDE se puede abrir `GestorFicherosTest` y usar **Run**.

## b) Formas de acceso a ficheros

### Del CSV al binario

En la opción 2 de [`Main`](src/main/java/ad/ra1/app/Main.java), leo seis jugadores ficticios desde [`datos/jugadores.csv`](datos/jugadores.csv). El fichero está en UTF-8 y separa los seis campos con punto y coma. En [`AccesoJugadores`](src/main/java/ad/ra1/ficheros/AccesoJugadores.java), `leerCsv` comprueba la cabecera y usa un `BufferedReader` para leer una línea cada vez. Si una fila tiene un número de campos incorrecto o un valor inválido, el mensaje indica su número de línea. Cada fila válida se convierte en un objeto [`Jugador`](src/main/java/ad/ra1/modelo/Jugador.java) y se añade a la lista en memoria.

`escribirBinario` guarda la lista en `salida/golea/actividad1b/jugadores.dat` y `leerBinario` recupera todos los registros en orden. Cada ejecución de la opción 2 vuelve a crear el contenido del binario desde el CSV. Para escribir y leer los tipos de Java utilizo `DataOutputStream` y `DataInputStream`. Sus búferes agrupan bytes en RAM y reducen las operaciones sobre el fichero en disco. Los flujos se cierran con `try-with-resources`.

### Formato binario

Cada registro ocupa **100 bytes**. Los textos reservan 20 unidades UTF-16 de 2 bytes cada una, se rellenan con `\0` y se rechazan si no caben. La lectura y la escritura mantienen el mismo orden y tamaño para que cada valor se interprete en su posición.

| Campo | Tipo | Bytes | Desplazamiento desde el inicio del registro |
| --- | --- | ---: | ---: |
| `id` | `int` | 4 | 0 |
| `nombre` | 20 unidades `char` | 40 | 4 |
| `posicion` | 20 unidades `char` | 40 | 44 |
| `dorsal` | `int` | 4 | 84 |
| `edad` | `int` | 4 | 88 |
| `cuotaMensual` | `double` | 8 | 92 |
| **Total** | | **100** | |

### Consulta y cambio de dorsal

`leerRegistro` usa `RandomAccessFile` y calcula el inicio con `índice × 100`. El índice 2, que corresponde al tercer jugador, empieza en el byte 200. Para cambiar el dorsal, `actualizarDorsal` usa `seek` para situar el cursor en el byte `200 + 84 = 284` y escribe allí un `int` de 4 bytes. Antes del salto se comprueba que el fichero contiene registros completos y que el índice existe.

La demostración busca el primer dorsal libre entre 1 y 99. Con el CSV de la práctica, el dorsal de Nora Campos pasa de 11 a 2. La aplicación vuelve a leer ese registro del disco y compara los otros cinco con lo que había leído antes.

![Cambio de dorsal del tercer jugador y confirmación de que los otros cinco conservan sus datos](evidencias/AD-1.b_aleatorio.png)

### Comparación de formas de acceso

| Forma de acceso | Ventaja | Inconveniente | Cuándo la usaría |
| --- | --- | --- | --- |
| `BufferedReader` | Lee el texto línea a línea con un búfer. | Hay que separar y convertir los campos. | Para importar el CSV. |
| `Files.readAllLines` | Devuelve una lista con todas las líneas. | El texto completo ocupa memoria. | Para consultar ficheros pequeños. |
| `Files.lines` | Permite recorrer las líneas según se necesitan. | Hay que cerrar el flujo al terminar. | Para contar líneas o procesar texto sin acumularlo. |
| `Scanner` | Ofrece métodos cómodos para leer líneas y valores. | Su análisis añade trabajo cuando solo interesa contar líneas. | Para entradas pequeñas o interactivas. |
| Binario secuencial con búfer | Recupera los campos con su tipo y en orden. | Para llegar a un registro concreto por este método hay que leer los anteriores. | Para cargar la plantilla completa. |
| Binario aleatorio con `RandomAccessFile` | Permite consultar un registro y actualizar un campo concreto. | El código depende del tamaño y del orden de los campos. | Para cambiar el dorsal de un jugador. |

Para Golea he elegido el **acceso binario aleatorio** para las actualizaciones de dorsales.\
La posición de cada jugador se calcula a partir de su índice y el tamaño fijo del registro.\
Así puedo escribir los cuatro bytes del dorsal y conservar el resto del fichero.\
El CSV sigue siendo el origen legible de la plantilla y la lectura secuencial sirve para recuperarla completa.

### Benchmark de lectura

La opción 7 ejecuta [`BenchmarkLectura`](src/main/java/ad/ra1/ficheros/BenchmarkLectura.java) sobre un fichero temporal de 200 000 líneas ficticias de Golea que ocupa 7,8 MiB. Cada método cuenta todas las líneas en cada una de sus cinco lecturas. El programa ordena los tiempos, muestra el valor central como mediana y elimina el fichero temporal al terminar.

| Método | Mediana de una ejecución con Java 21 (ms) | Líneas por lectura |
| --- | ---: | ---: |
| `BufferedReader` | 18,818 | 200 000 |
| `Files.readAllLines` | 19,193 | 200 000 |
| `Files.lines` | 17,692 | 200 000 |
| `Scanner` | 52,325 | 200 000 |

`Files.lines` obtuvo la menor mediana en esta ejecución, con 17,692 ms. Las diferencias pequeñas entre los métodos más rápidos impiden establecer un ganador general.\
Los tiempos dependen del equipo, del estado de la caché y de las condiciones de ejecución, como la carga del sistema y el calentamiento de la JVM.\
Al elegir un método también importa el consumo de memoria. `Files.readAllLines` carga todo el texto en RAM y `Files.lines` permite recorrerlo sin acumular las líneas.

![Medianas de cinco lecturas por método sobre 200 000 líneas de Golea](evidencias/AD-1.b_benchmark.png)

### Comprobaciones y evidencias

En una ejecución de la opción 2, los seis jugadores se recuperaron en el mismo orden y el binario ocupó 600 bytes. Comparé el contenido antes y después del cambio de dorsal y comprobé que la escritura se limitó al campo de cuatro bytes del tercer jugador. La lectura y la modificación rechazaron índices fuera de rango y un fichero con un registro incompleto. También comprobé el rechazo de una fila CSV con campos de menos y de un texto que supera la longitud admitida.

Las comprobaciones de Golea se realizaron aparte de la suite JUnit del proyecto de referencia. El proyecto compiló con Java 21 y las 52 pruebas de esa suite pasaron al ejecutar `mvn -o test`.

## c) Lectura de XML

### Fichero y modelo

En la opción 3 de [`Main`](src/main/java/ad/ra1/app/Main.java) leo [`datos/jugadores.xml`](datos/jugadores.xml). La raíz `<jugadores>` contiene seis elementos `<jugador>`. El identificador va como atributo `id` en la etiqueta de apertura. El nombre, la posición, el dorsal, la edad y la cuota mensual son elementos hijos cuyo valor está en el texto entre las etiquetas. La posición de Vega Salcedo se escribe como `Defensa &amp; lateral` en disco y se recupera como `Defensa & lateral`.

[`LectorJugadoresXml`](src/main/java/ad/ra1/xml/LectorJugadoresXml.java) reutiliza el modelo [`Jugador`](src/main/java/ad/ra1/modelo/Jugador.java). El identificador, el dorsal y la edad se convierten a `int` y la cuota a `double`. Ambos analizadores parten de [`XmlSeguro`](src/main/java/ad/ra1/xml/XmlSeguro.java), que bloquea el acceso externo. DOM rechaza la declaración `DOCTYPE` por configuración y StAX también la rechaza al detectar el evento correspondiente, antes de leer los jugadores.

### DOM, StAX y consultas XPath

Con `leerConDom` cargo el XML como un árbol en memoria, recorro los elementos de la raíz y convierto cada jugador. Con `leerConStax` voy pidiendo eventos al analizador, leo el atributo al encontrar la apertura del jugador y recojo el texto de cada elemento hijo. El lector StAX se cierra en `finally` y el flujo del fichero con `try-with-resources`. Las dos lecturas devuelven una lista en memoria. La opción 3 compara los seis campos de cada jugador, en el mismo orden, y muestra que coinciden los seis registros.

Las consultas XPath se evalúan sobre el árbol DOM. Uso expresiones fijas y una clase que entrega el valor numérico de cada variable solicitada por XPath.

| Consulta | Expresión | Resultado de la demostración |
| --- | --- | --- |
| Buscar por el atributo `id` | `/jugadores/jugador[number(@id) = $id]` | Con `id = 3` se obtiene a Nora Campos. |
| Filtrar por edad estrictamente mayor | `/jugadores/jugador[number(edad) > $minimo]` | Con `minimo = 23` se obtienen Leo Ribera (24), Álex Valdés (26) y Hugo Méndez (25). |

En la captura, DOM y StAX recuperan seis jugadores y coinciden en todos sus campos. La consola muestra `Defensa & lateral`. La consulta por ID 3 devuelve a Nora Campos y el filtro de edad mayor de 23 años devuelve a Leo Ribera, Álex Valdés y Hugo Méndez.

![Lectura de seis jugadores con DOM y StAX y resultados de las dos consultas XPath](evidencias/AD-1.c_lectura.png)

### Elección para un XML de 2 GB

Elegiría StAX porque procesa el fichero según avanza y evita mantener el árbol completo que construye DOM. Aun así, en esta práctica la lista crece con cada objeto `Jugador`, aunque el analizador consuma poca memoria. Para procesar 2 GB con poca memoria, trataría cada registro al llegar, por ejemplo para contarlo o enviarlo a otro destino, y seguiría con el siguiente sin conservarlos todos.

### Comprobaciones

Con Java 21 y `mvn -o test` pasaron las 52 pruebas JUnit del proyecto de referencia.

En una comprobación adicional de Golea comparé los seis campos de los seis jugadores entre DOM y StAX, comprobé la recuperación de `&` y verifiqué los resultados de ambas consultas. Con archivos temporales comprobé que ambos lectores rechazan un XML mal formado y un `DOCTYPE`, incluso cuando la declaración incluye un identificador externo sin destino de archivo ni de red.

## d) Escritura y modificación de XML

### Generación con DOM y StAX

En la opción 4 de [`Main`](src/main/java/ad/ra1/app/Main.java) leo los seis jugadores de [`datos/jugadores.xml`](datos/jugadores.xml) y genero `jugadores-dom.xml` y `jugadores-stax.xml` en `salida/golea/actividad1d/`. Con el [lector del apartado c](src/main/java/ad/ra1/xml/LectorJugadoresXml.java) compruebo que se recuperan los mismos campos que en el XML de origen y en el mismo orden. Antes de editar el fichero de DOM, guardo una copia en `jugadores-antes.xml`. Cada ejecución vuelve a generar los tres ficheros de salida y conserva el XML de `datos/`.

En [`EscritorJugadoresXml`](src/main/java/ad/ra1/xml/EscritorJugadoresXml.java), `escribirConDom` construye un árbol en RAM con la raíz `jugadores` y un elemento por jugador. El ID se establece como atributo y los demás campos se guardan como texto de elementos hijos. El transformador de [`EscritorXml`](src/main/java/ad/ra1/xml/EscritorXml.java) vuelca ese árbol a disco. Con `escribirConStax` escribo la apertura, los atributos, el texto y el cierre en orden. La lista de jugadores está en memoria, pero StAX escribe el documento sin construir otro árbol.

### Altas, cambios y bajas

Para editar `jugadores-dom.xml` lo cargo como un árbol, busco el jugador por el atributo `id` y guardo el árbol actualizado. `anadirJugador` añade el elemento al final, `actualizarDorsal` actualiza el texto de `dorsal` y `eliminarJugador` retira el elemento de la raíz. En la demostración añado el ID 7, cambio del 1 al 2 el dorsal del ID 4 y elimino el ID 2. La copia inicial conserva los datos previos a estos cambios.

| XML inicial en IntelliJ · `jugadores-antes.xml` | XML final en IntelliJ · `jugadores-dom.xml` |
| --- | --- |
| ![XML inicial con el ID 2 y el dorsal 1 en el ID 4](evidencias/AD-1.d_antes.png) | ![XML final con la baja del ID 2, el dorsal 2 en el ID 4 y el alta del ID 7](evidencias/AD-1.d_modificar.png) |

El nombre del ID 7 es `Lía & Sol <La "Zurda">`. Paso el texto tal cual a la API de XML. El escritor se encarga de representar `&` como `&amp;` y `<` como `&lt;`. En la captura de Mousepad se ven estas entidades y las comillas dobles del nombre, que son válidas tal cual en el texto de un elemento. Al leer el XML final recupero el nombre exacto, con todos sus caracteres.

![XML en Mousepad con las entidades del nombre del jugador con ID 7 y las comillas literales](evidencias/AD-1.d_xml.png)

Si intento añadir un ID repetido, recibo una excepción con el identificador que ya existe. Si intento cambiar o eliminar un ID que no existe, el método devuelve `false`. En ambos casos se rechaza la operación antes de guardar. En la consola de la opción 4 se ve que los dos XML recuperan los seis jugadores originales y que se aplican los tres cambios. También aparecen el rechazo del alta repetida del ID 7 y los rechazos del cambio y la baja del ID 999. Tras esos intentos, el XML final conserva exactamente su contenido.

![Consola con la comprobación de los dos XML, los tres cambios y las operaciones rechazadas](evidencias/AD-1.d_consola.png)

### Guardado y comprobaciones

Para guardar uso `crearTemporalJuntoA` y `reemplazar` de [`GestorFicheros`](src/main/java/ad/ra1/ficheros/GestorFicheros.java). El temporal se crea en la carpeta del destino. Solo después de cerrar la escritura se intenta sustituir el fichero con un movimiento atómico. Si el sistema de ficheros no lo admite, se usa un movimiento de sustitución normal. El bloque `finally` limpia el temporal si queda después de un error.

Compilé con Java 21 y pasaron las 52 pruebas JUnit del proyecto de referencia con `mvn -o test`.

En las comprobaciones adicionales de Golea, verifiqué los dos escritores con el lector del apartado c, las tres modificaciones y la recuperación del nombre con caracteres especiales. Comparé el contenido byte a byte tras cada operación rechazada y comprobé que ambos escritores limpian el temporal cuando falla la sustitución.

## e) Conversión de XML a otros formatos

En la opción 5 de [`Main`](src/main/java/ad/ra1/app/Main.java) convierto [`datos/jugadores.xml`](datos/jugadores.xml) en `jugadores.html`, `jugadores.csv` y `jugadores.json`. La entrada se lee directamente de `datos/` y las tres salidas se guardan en `salida/golea/actividad1e/`. Cada formato conserva el ID, el nombre, la posición, el dorsal, la edad y la cuota mensual de los seis jugadores.

El [`ConversorXml`](src/main/java/ad/ra1/xml/ConversorXml.java) carga el XML con [`XmlSeguro`](src/main/java/ad/ra1/xml/XmlSeguro.java) para aplicar las hojas XSLT 1.0 con el transformador del JDK. Las hojas describen qué hacer con el árbol y cómo escribir el resultado. Para cada salida, escribo primero en un temporal junto al destino. Solo cuando se ha cerrado la escritura se sustituye el archivo con [`GestorFicheros`](src/main/java/ad/ra1/ficheros/GestorFicheros.java). Si queda un temporal tras un fallo, se limpia.

### HTML

La hoja [`jugadores-html.xsl`](xslt/jugadores-html.xsl) genera una tabla para el navegador. `xsl:sort` ordena por nombre y `xsl:if` aplica una clase a los jugadores **mayores de 23 años**. La página explica el color verde de esas filas y muestra las cuotas con dos decimales. La salida HTML representa el ampersand como `&amp;` en el código y se lee como `Defensa & lateral` al interpretar el HTML.

Usaría HTML para presentar la plantilla a quien solo quiere consultarla.\
La tabla ordenada facilita encontrar a un jugador por su nombre.\
El resaltado permite identificar un grupo a simple vista con una explicación en la página.

En el navegador se ven los seis jugadores ordenados por nombre, con las cuotas a dos decimales. Las filas de Álex Valdés, Hugo Méndez y Leo Ribera aparecen en verde porque superan los 23 años.

![Tabla HTML de Golea ordenada por nombre con tres filas resaltadas en verde](evidencias/AD-1.e_html.png)

### CSV

La hoja [`jugadores-csv.xsl`](xslt/jugadores-csv.xsl) genera texto plano en UTF-8. La cabecera es `id;nombre;posicion;dorsal;edad;cuotaMensual` y los registros mantienen el orden del XML. El ampersand se escribe como texto. Esta versión sencilla no entrecomilla los campos. Si un campo contiene punto y coma, comillas dobles o un salto de línea, la transformación se rechaza para evitar que el dato se confunda con un separador o con otro registro.

Usaría CSV para llevar la plantilla a una hoja de cálculo.\
Una fila por jugador permite filtrar y ordenar los datos, o calcular totales de las cuotas.\
Con esta versión lo usaría solo con campos que respeten las limitaciones indicadas.

Al abrir el CSV en la hoja de cálculo se ven la cabecera y los seis jugadores repartidos en seis columnas, en el mismo orden que en el XML.

![CSV de Golea abierto en una hoja de cálculo con seis columnas y seis jugadores](evidencias/AD-1.e_csv.png)

### JSON

Para generar el JSON, el conversor usa el [lector StAX de Golea](src/main/java/ad/ra1/xml/LectorJugadoresXml.java) y los getters de [`Jugador`](src/main/java/ad/ra1/modelo/Jugador.java). El archivo contiene un objeto con la lista `jugadores`. Los campos numéricos se escriben como números y las comas solo separan registros. Se reutiliza `escaparJson` para comillas, barras invertidas, saltos de línea, retornos, tabulaciones y los demás caracteres de control por debajo de U+0020. El carácter `&` se conserva en el texto de JSON.

Usaría JSON si otra aplicación necesitara recibir los datos de la plantilla.\
Cada campo conserva su nombre y el programa que lee el archivo distingue números de textos.\
La lista permite acceder a cada jugador sin depender de la posición de las columnas.

En IntelliJ se ve la lista `jugadores` con seis objetos, los campos numéricos sin comillas y el texto `Defensa & lateral`.

![JSON de Golea abierto en IntelliJ con la lista de seis jugadores](evidencias/AD-1.e_json.png)

Las dos capturas muestran el CSV y el JSON de la misma actividad. Para la evidencia conjunta indicada en el manual reuní ambas vistas sin cambiar el contenido de los registros.

![Composición de las capturas del CSV y el JSON de la opción 5](evidencias/AD-1.e_csv_json.png)

### Comprobaciones

Con Java 21 y `mvn -o test` pasaron las 52 pruebas JUnit del proyecto de referencia. Como comprobación adicional ejecuté la opción 5 en una carpeta temporal sin ejecutar antes la opción 4. Comparé automáticamente los seis jugadores y sus seis campos con el XML. Revisé el orden, la clase de resaltado y las cuotas de la tabla HTML, la cabecera y las filas del CSV y la estructura y los tipos del JSON. El texto `Defensa & lateral` se conservó en los tres formatos una vez interpretados.

Validé el JSON con el analizador de la biblioteca estándar de Python y comprobé con datos temporales que las comillas, las barras invertidas y los caracteres de control se recuperaban al leerlo. También comprobé que el CSV rechazaba los caracteres indicados, conservaba el destino previo y limpiaba el temporal.

## f) Gestión de excepciones

En la opción 6 de [`Main`](src/main/java/ad/ra1/app/Main.java) ejecuto siete casos de error de Golea. [`ServicioGolea`](src/main/java/ad/ra1/servicio/ServicioGolea.java) llama a los lectores, al escritor o al gestor de ficheros y centraliza la traducción de sus fallos. El menú captura [`GoleaException`](src/main/java/ad/ra1/servicio/GoleaException.java) en cada caso, muestra el mensaje público y continúa con el siguiente.

| Caso | Archivo u operación | Mensaje público |
| --- | --- | --- |
| Fichero inexistente | Leer `jugadores-ausentes.xml` en la carpeta de la ejecución | No existe el fichero solicitado. |
| Fichero ya existente | Crear `ya-existe.txt` dos veces en la carpeta de la ejecución | El fichero ya existe y se ha conservado. |
| XML mal formado | [`jugadores-malformado.xml`](datos/errores-golea/jugadores-malformado.xml), con una etiqueta de cierre incorrecta | El XML no está bien formado (línea 4, columna 37). |
| XML con DOCTYPE | [`jugadores-doctype.xml`](datos/errores-golea/jugadores-doctype.xml), con una declaración sin referencias externas | El XML contiene un DOCTYPE no permitido. |
| Número incorrecto | [`jugadores-numero-incorrecto.xml`](datos/errores-golea/jugadores-numero-incorrecto.xml), con la edad escrita en letras | Hay un número con formato incorrecto. |
| Datos no válidos | [`jugadores-datos-invalidos.xml`](datos/errores-golea/jugadores-datos-invalidos.xml), con el nombre vacío | Los datos del jugador no son válidos. |
| ID duplicado | Añadir el primer jugador a una copia de `datos/jugadores.xml` | Ya existe un jugador con ese ID. |
| Acceso denegado | Traducción implementada. No se provocó cambiando permisos. | No hay permiso para acceder al fichero. |

### Orden de captura y causa original

Pongo primero las excepciones específicas. Por ejemplo, `NoSuchFileException`, `AccessDeniedException` y `FileAlreadyExistsException` van antes de `IOException`. También coloco `SAXParseException` antes de `SAXException` y `NumberFormatException` antes de `IllegalArgumentException`. Si pusiera antes la clase general, Java rechazaría los bloques específicos posteriores por quedar inalcanzables. Cuando el lector envuelve un número incorrecto en una `IllegalArgumentException`, el servicio revisa la cadena de causas para distinguirlo de los demás datos inválidos.

`GoleaException` es comprobada, así que el método que la recibe debe capturarla o declarar que la propaga con `throws`. El constructor usa `super(mensaje, causa)` para guardar el texto público y enlazar la excepción técnica. `getCause()` permite recuperar esa causa con su propia traza y sus causas encadenadas.

### Mensajes y registro técnico

La consola muestra los mensajes públicos. El `Logger` registra los fallos gestionados con nivel `WARNING` y escribe su detalle técnico en `salida/golea/actividad1f/golea.log`. Las entradas de nuevas ejecuciones se añaden al final del fichero. El gestor del registro se cierra al salir del bloque `try-with-resources`. Cada ejecución tiene una subcarpeta `casos-…/` propia para los ficheros de demostración.

En la captura se ven los siete fallos gestionados: fichero inexistente, fichero ya existente, XML mal formado con línea y columna, DOCTYPE, número incorrecto, datos no válidos e ID duplicado. La consola indica que el XML original y su copia conservan su contenido, muestra dónde queda el registro técnico y confirma que la demostración termina y vuelve al menú.

![Consola de Golea con siete casos de error, sus mensajes públicos y la confirmación de vuelta al menú](evidencias/AD-1.f_errores.png)

### Comprobaciones

Con Java 21 y `mvn -o test` pasaron las 52 pruebas JUnit del proyecto de referencia. Como comprobación adicional de Golea ejecuté dos veces la opción 6. Los siete casos mostraron el mensaje previsto y en ambas ejecuciones se volvió al menú. Comprobé que se conservaban las causas de los errores, incluida `NumberFormatException` dentro de `IllegalArgumentException`. El registro contenía las trazas y la consola quedaba libre de ellas y de rutas absolutas. La copia y el XML original conservaron sus bytes tras el rechazo del duplicado.

El acceso denegado tiene su propia traducción. No lo reproduje con una restricción de permisos real. La demostración cubre la alternativa del fichero ya existente y comprueba que su contenido se conserva.

## g) Pruebas y documentación

Conservo las **52 pruebas JUnit del proyecto de referencia**. He añadido **38 pruebas propias de Golea** en [`src/test/java/ad/ra1/golea/`](src/test/java/ad/ra1/golea/). La ejecución completa con Maven reunió **90 pruebas**. Las pruebas propias usan datos ficticios y `@TempDir` para los ficheros que generan. Se pueden ejecutar en cualquier orden y sin haber usado el menú. Para comprobar un error uso `assertThrows` con una clase que implementa `Executable`. Las comprobaciones de las demostraciones de a–f se explican en sus apartados.

| Clase de pruebas | Casos | Qué comprueba |
| --- | ---: | --- |
| [`GoleaFicherosTest`](src/test/java/ad/ra1/golea/GoleaFicherosTest.java) | 5 | Copia, protección del destino, validación de rutas, búsqueda y borrado. |
| [`GoleaAccesoTest`](src/test/java/ad/ra1/golea/GoleaAccesoTest.java) | 6 | CSV en UTF-8, binario de longitud fija, cambio de dorsal y errores de formato o de índice. |
| [`GoleaLecturaXmlTest`](src/test/java/ad/ra1/golea/GoleaLecturaXmlTest.java) | 5 | Equivalencia de DOM y StAX, XPath y rechazo de XML mal formado o con DOCTYPE. |
| [`GoleaEscrituraXmlTest`](src/test/java/ad/ra1/golea/GoleaEscrituraXmlTest.java) | 7 | Escritura DOM y StAX, caracteres especiales, altas, cambios, bajas, rechazos y limpieza de temporales. |
| [`GoleaConversionTest`](src/test/java/ad/ra1/golea/GoleaConversionTest.java) | 6 | Tabla HTML, cabecera y registros CSV, rechazo de separadores y estructura y escapes de JSON. |
| [`GoleaServicioTest`](src/test/java/ad/ra1/golea/GoleaServicioTest.java) | 9 | Operaciones de servicio, mensajes públicos, causas encadenadas y registro técnico. |

### Plan de pruebas

| ID | Funcionalidad | Entrada | Resultado esperado | Resultado obtenido | Método JUnit |
| --- | --- | --- | --- | --- | --- |
| G01 | Copiar un fichero | Informe y ruta de destino nueva | Copia idéntica y origen intacto | Ambos conservan el contenido | `copiaElInformeYConservaElOriginal` |
| G02 | Proteger el destino | Informe y copia previa con sobrescritura desactivada | `FileAlreadyExistsException` | Se lanza la excepción y se conserva la copia previa | `rechazaSobrescribirYConservaElDestino` |
| G03 | Validar una ruta | `../privado.txt` | Rechazo de la ruta exterior | `IllegalArgumentException` | `rechazaUnaRutaFueraDeLaCarpetaDeGolea` |
| G04 | Leer CSV | Dos filas UTF-8 con acentos | Dos jugadores con sus seis campos | Se recuperan ambos en el mismo orden | `leeElCsvUtf8YRecuperaTodosLosCampos` |
| G05 | Recuperar el binario | Dos jugadores en registros de 100 bytes | 200 bytes y los seis campos por jugador | Tamaño y datos correctos | `recuperaElBinarioConRegistrosDeCienBytes` |
| G06 | Cambiar un dorsal | Índice 1 y dorsal 12 | El cambio se limita al campo dorsal | Comparación byte a byte correcta | `modificaSoloLosBytesDelDorsalDelSegundoJugador` |
| G07 | Validar un índice | Índice 2 en un fichero de dos registros | `IndexOutOfBoundsException` | Se lanza la excepción esperada | `rechazaUnIndiceFueraDeRango` |
| G08 | Comparar DOM y StAX | Dos jugadores, uno con `&amp;` en el nombre | Mismos campos y recuperación de `&` | Datos y orden coinciden | `domYStaxRecuperanLosMismosCamposIncluidoElAmpersand` |
| G09 | Rechazar XML mal formado | Cierre de etiqueta incorrecto | Ambos lectores rechazan el XML | Excepción de análisis en DOM y en StAX | `losDosLectoresRechazanUnXmlMalFormado` |
| G10 | Rechazar DOCTYPE | Declaración sin referencias externas | Rechazo de los dos lectores | DOM y StAX rechazan la declaración | `losDosLectoresRechazanUnDoctypeInocuo` |
| G11 | Escribir XML con caracteres especiales | Nombre con `&`, `<` y comillas dobles | Texto escapado en disco y recuperado al leer | Los dos escritores conservan el nombre exacto | `losDosEscritoresConservanCaracteresEspeciales` |
| G12 | Añadir, cambiar y eliminar | XML temporal, alta del ID 7, dorsal del ID 2 y baja del ID 1 | Cada operación aplica únicamente su cambio | Alta, dorsal y baja correctos | `anadeUnJugadorAlFinal`, `modificaElDorsalYConservaLosDemasDatos`, `eliminaSoloElJugadorSeleccionado` |
| G13 | Rechazar un ID duplicado | Alta de un jugador que ya existe | Excepción y fichero intacto | Se conservan todos los bytes | `rechazaUnIdDuplicadoSinModificarElFichero` |
| G14 | Convertir a tres formatos | Plantilla XML ficticia de dos jugadores | HTML ordenado y resaltado, CSV con cabecera y JSON con números | Orden, campos y tipos esperados | `generaHtmlOrdenadoConResaltadoYCuotas`, `generaCsvConCabeceraYTodosLosCampos`, `generaJsonConJugadoresYNumerosSinComillas` |
| G15 | Traducir un error y registrarlo | Ruta absoluta de un fichero inexistente | Causa técnica conservada y mensaje público sin ruta | La ruta aparece en el registro y el mensaje público es genérico | `separaElMensajePublicoDeLaRutaQueSeRegistra` |

### Ejecución y resultados

Desde la raíz del proyecto con Java 21 y las dependencias disponibles en la caché local de Maven:

| Ejecución | Comando | Pruebas | Fallos | Errores | Omitidas |
| --- | --- | ---: | ---: | ---: | ---: |
| Suite completa | `mvn -o test` | 90 | 0 | 0 | 0 |
| Solo Golea | `mvn -o -Dtest='Golea*Test' test` | 38 | 0 | 0 | 0 |

En IntelliJ IDEA se puede ejecutar solo el paquete `ad.ra1.golea` haciendo clic derecho sobre él en `src/test/java` y seleccionando **Run 'Tests in ad.ra1.golea'**. En la configuración de JUnit, el directorio de trabajo es la raíz del proyecto, donde están las hojas XSLT.

La ventana **Run** de IntelliJ muestra las 38 pruebas del paquete `ad.ra1.golea` en verde.

![IntelliJ muestra 38 pruebas propias de Golea superadas](evidencias/AD-1.g_pruebas.png)

### Cobertura de las pruebas propias

Medí la **cobertura de líneas** con JaCoCo 0.8.15 instalado en el equipo, ejecutando solo las 38 pruebas de Golea. La tabla muestra líneas ejecutadas sobre líneas instrumentables de cada clase, sin sumar las clases anidadas. La medición no requirió modificar el `pom.xml`.

| Clase | Líneas ejecutadas | Cobertura de líneas |
| --- | ---: | ---: |
| `GestorFicheros` | 65 / 88 | 73,9 % |
| `AccesoJugadores` | 88 / 96 | 91,7 % |
| `Jugador` | 14 / 15 | 93,3 % |
| `XmlSeguro` | 24 / 28 | 85,7 % |
| `LectorJugadoresXml` | 62 / 68 | 91,2 % |
| `EscritorJugadoresXml` | 90 / 97 | 92,8 % |
| `ConversorXml` | 50 / 67 | 74,6 % |
| `ServicioGolea` | 61 / 84 | 72,6 % |
| `GoleaException` | 4 / 4 | 100,0 % |
| `Main` | 0 / 327 | 0,0 % |
| `BenchmarkLectura` | 0 / 51 | 0,0 % |

Tras la primera medición añadí pruebas para la creación de ficheros, la traducción de XML mal formado y datos vacíos, y la carga y alta con el servicio. Quedaron sin cubrir situaciones como la denegación real de permisos y la alternativa al movimiento atómico. La suite propia no ejecuta el menú ni el benchmark. En la cifra del conversor también se cuentan los métodos del inventario de referencia.

Para ver el informe en IntelliJ, selecciono la configuración JUnit del paquete `ad.ra1.golea`, ejecuto **Run > Run with Coverage** y abro la ventana **Coverage**. Allí despliego los paquetes de Golea y consulto la columna de líneas.

La captura corresponde a otra ejecución de las mismas 38 pruebas desde **IntelliJ IDEA**. La ventana **Coverage** muestra clases, métodos, líneas y ramas para los paquetes desplegados. En la columna **Line, %**, el total de `ad.ra1` aparece como **44 % (499/1134)**. Ese total abarca el paquete completo que muestra el IDE. Algunas filas agrupan varias clases, incluidas las anidadas. La tabla anterior conserva los resultados de la medición externa de JaCoCo por clase principal, sin sumar las anidadas.

![Cobertura de las 38 pruebas de Golea en IntelliJ con las clases desplegadas](evidencias/AD-1.g_cobertura.png)

### Javadoc

El [índice de Javadoc](docs/javadoc/index.html) permite abrir la documentación de [`Jugador`](docs/javadoc/ad/ra1/modelo/Jugador.html), [`LectorJugadoresXml`](docs/javadoc/ad/ra1/xml/LectorJugadoresXml.html) y [`ServicioGolea`](docs/javadoc/ad/ra1/servicio/ServicioGolea.html), entre otras clases. Generé la documentación con el JDK 21 y comprobé los enlaces locales desde el índice. Este es el comando que utilicé en Bash desde la raíz del proyecto:

```bash
javadoc -quiet -Xdoclint:all -Werror -notimestamp -encoding UTF-8 -docencoding UTF-8 \
  -d docs/javadoc -sourcepath src/main/java \
  src/main/java/ad/ra1/app/Main.java \
  src/main/java/ad/ra1/ficheros/{AccesoJugadores,BenchmarkLectura,GestorFicheros}.java \
  src/main/java/ad/ra1/modelo/Jugador.java \
  src/main/java/ad/ra1/servicio/{GoleaException,ServicioGolea}.java \
  src/main/java/ad/ra1/xml/{ConversorXml,EscritorJugadoresXml,EscritorXml,LectorJugadoresXml,LectorXml,XmlSeguro}.java
```

El generador de este JDK dejó en la hoja de estilos una referencia a unas fuentes que no estaban en la salida. Retiré esa referencia del Javadoc generado. La hoja conserva las alternativas de fuentes del navegador.

La captura muestra la página de `ServicioGolea` en el navegador, con la descripción de la clase y el resumen del constructor y de los métodos.

![Javadoc de ServicioGolea abierto en el navegador](evidencias/AD-1.g_javadoc.png)

### Revisión de la entrega según el manual

El apartado 8 pide un único repositorio público con la estructura Maven, las evidencias y el Javadoc generado. En la revisión local ejecuté `mvn -o clean verify` con las coordenadas definitivas. Pasaron las 90 pruebas y Maven generó `target/golea-ra1-1.0.jar`. Desde ese JAR ejecuté las siete opciones. También provoqué un error de lectura y comprobé que el menú mostraba el mensaje general y guardaba la excepción original en `salida/golea/actividad1f/golea.log`. Las medidas de cobertura anteriores se conservan como resultados de sus respectivas ejecuciones, previas a esta revisión final.

Queda pendiente publicar el avance final, comprobar que el repositorio se puede abrir sin iniciar sesión, poner su URL en la ficha de portada y entregarla en la plataforma indicada.
