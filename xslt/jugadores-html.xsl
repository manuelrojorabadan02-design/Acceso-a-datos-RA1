<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
    <!-- La salida html genera etiquetas para el navegador y escapa los caracteres del texto. -->
    <xsl:output method="html" encoding="UTF-8" indent="yes"/>
    <xsl:decimal-format name="cuotas" decimal-separator="," grouping-separator="."/>

    <!-- template define cómo transformar el elemento raíz del XML. -->
    <xsl:template match="/jugadores">
        <html lang="es">
            <head>
                <title>Golea · Jugadores</title>
                <style>
                    body { font-family: sans-serif; margin: 2rem; color: #182529; }
                    table { border-collapse: collapse; }
                    th, td { border: 1px solid #87999d; padding: 0.5rem 0.8rem; text-align: left; }
                    th { background: #20434a; color: #ffffff; }
                    .mayor { background: #e2f1e5; }
                </style>
            </head>
            <body>
                <h1>Golea · Jugadores</h1>
                <p>Las filas de color verde identifican a los jugadores mayores de 23 años.</p>
                <table>
                    <thead>
                        <tr>
                            <th scope="col">ID</th>
                            <th scope="col">Nombre</th>
                            <th scope="col">Posición</th>
                            <th scope="col">Dorsal</th>
                            <th scope="col">Edad</th>
                            <th scope="col">Cuota mensual</th>
                        </tr>
                    </thead>
                    <tbody>
                        <!-- for-each recorre los jugadores y sort fija el orden de presentación. -->
                        <xsl:for-each select="jugador">
                            <xsl:sort select="nombre" lang="es"/>
                            <tr>
                                <!-- if añade la clase a la fila cuando la edad supera 23. -->
                                <xsl:if test="number(edad) &gt; 23">
                                    <xsl:attribute name="class">mayor</xsl:attribute>
                                </xsl:if>
                                <!-- value-of extrae el valor del atributo o del elemento indicado. -->
                                <td><xsl:value-of select="@id"/></td>
                                <td><xsl:value-of select="nombre"/></td>
                                <td><xsl:value-of select="posicion"/></td>
                                <td><xsl:value-of select="dorsal"/></td>
                                <td><xsl:value-of select="edad"/></td>
                                <td><xsl:value-of select="format-number(cuotaMensual, '0,00', 'cuotas')"/></td>
                            </tr>
                        </xsl:for-each>
                    </tbody>
                </table>
            </body>
        </html>
    </xsl:template>
</xsl:stylesheet>
