<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
    <!-- La salida text escribe caracteres en UTF-8 sin generar etiquetas HTML. -->
    <xsl:output method="text" encoding="UTF-8"/>

    <!-- template aplica esta regla al elemento raíz. -->
    <xsl:template match="/jugadores">
        <!-- El CSV sencillo del proyecto no entrecomilla campos. if rechaza datos ambiguos. -->
        <xsl:variable name="campos" select="jugador/@id | jugador/*"/>
        <xsl:if test="$campos[contains(., ';') or contains(., '&quot;') or contains(., '&#10;') or contains(., '&#13;')]">
            <xsl:message terminate="yes">El CSV sencillo no admite punto y coma, comillas ni saltos de línea en los campos.</xsl:message>
        </xsl:if>
        <xsl:text>id;nombre;posicion;dorsal;edad;cuotaMensual&#10;</xsl:text>
        <!-- for-each mantiene el orden del XML y value-of escribe cada dato. -->
        <xsl:for-each select="jugador">
            <xsl:value-of select="@id"/><xsl:text>;</xsl:text>
            <xsl:value-of select="nombre"/><xsl:text>;</xsl:text>
            <xsl:value-of select="posicion"/><xsl:text>;</xsl:text>
            <xsl:value-of select="dorsal"/><xsl:text>;</xsl:text>
            <xsl:value-of select="edad"/><xsl:text>;</xsl:text>
            <xsl:value-of select="cuotaMensual"/><xsl:text>&#10;</xsl:text>
        </xsl:for-each>
    </xsl:template>
</xsl:stylesheet>
