<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
  <xsl:output method="html" encoding="UTF-8" indent="yes"/>

  <xsl:template match="/">
    <html>
      <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8"/>
        <title>SpotBugs Report</title>
        <style>
          body { font-family: Arial, Helvetica, sans-serif; margin: 20px; }
          .bug { border: 1px solid #ddd; padding: 10px; margin-bottom: 12px; border-radius: 4px; }
          .bug h2 { margin: 0 0 6px 0; font-size: 16px; }
          .meta { color: #555; font-size: 13px; margin-bottom: 6px; }
          pre { background: #f8f8f8; padding: 8px; overflow: auto; }
        </style>
      </head>
      <body>
        <h1>SpotBugs Report</h1>
        <xsl:apply-templates select="/BugCollection/BugInstance"/>
      </body>
    </html>
  </xsl:template>

  <xsl:template match="BugInstance">
    <div class="bug">
      <h2>
        <xsl:value-of select="@type"/>
        <xsl:text> </xsl:text>
        (<xsl:value-of select="@abbrev"/>)
      </h2>
      <div class="meta">
        <strong>Category:</strong> <xsl:value-of select="@category"/> &#160; 
        <strong>Priority:</strong> <xsl:value-of select="@priority"/>
      </div>

      <div>
        <strong>Short:</strong>
        <span><xsl:value-of select="ShortMessage"/></span>
      </div>

      <xsl:if test="LongMessage">
        <div>
          <strong>Details:</strong>
          <pre><xsl:value-of select="LongMessage"/></pre>
        </div>
      </xsl:if>

      <div>
        <strong>Class:</strong> <xsl:value-of select="Class/@classname"/>
      </div>
      <div>
        <strong>Method:</strong> <xsl:value-of select="Method/@name"/>
      </div>
      <div>
        <strong>Source:</strong>
        <xsl:value-of select="SourceLine/@sourcepath"/>
        <xsl:text> : </xsl:text>
        <xsl:value-of select="SourceLine/@start"/>
      </div>
    </div>
  </xsl:template>

</xsl:stylesheet>
