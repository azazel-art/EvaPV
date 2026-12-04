-- @name: listarCuentasCerradasDelDia
SELECT id_Cuenta,
       codigo_Cuenta,
       nombre_Cuenta,
       mesa,
       cantidad_Personas,
       ISNULL(metodo_Pago, 'Efectivo') AS metodo_Pago,
       estado,
       total_Cuenta,
       fecha_Apertura,
       fecha_Cierre
FROM dbo.Cuentas_Mesa
WHERE estado IN ('PAGADA', 'CERRADA')
  AND id_Corte IS NULL
ORDER BY fecha_Cierre DESC;

-- @name: totalCuentasCerradasDelDia
SELECT COUNT(*) AS total_Cuentas,
       ISNULL(SUM(total_Cuenta), 0.00) AS monto_Total
FROM dbo.Cuentas_Mesa
WHERE estado IN ('PAGADA', 'CERRADA')
  AND id_Corte IS NULL;