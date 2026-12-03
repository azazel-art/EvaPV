-- @name: listarCuentasCerradasDelDia
SELECT id_Cuenta,
       codigo_Cuenta,
       nombre_Cuenta,
       mesa,
       cantidad_Personas,
       total_Cuenta,
       fecha_Apertura,
       fecha_Cierre
FROM dbo.Cuentas_Mesa
WHERE estado = 'CERRADA'
  AND CAST(fecha_Cierre AS DATE) = CAST(GETDATE() AS DATE)
ORDER BY fecha_Cierre DESC;

-- @name: totalCuentasCerradasDelDia
SELECT COUNT(*) AS total_Cuentas,
       ISNULL(SUM(total_Cuenta), 0.00) AS monto_Total
FROM dbo.Cuentas_Mesa
WHERE estado = 'CERRADA'
  AND CAST(fecha_Cierre AS DATE) = CAST(GETDATE() AS DATE);