-- Seed cuentas (denormalizado: clienteId + nombreCliente)
INSERT INTO cuenta.cuenta (numero_cuenta, tipo_cuenta, saldo_inicial, saldo, estado, cliente_id, nombre_cliente)
SELECT '478758', 'Ahorro', 2000.00, 2000.00, true, 'CLI001', 'Jose Lema'
WHERE NOT EXISTS (SELECT 1 FROM cuenta.cuenta WHERE numero_cuenta = '478758');

INSERT INTO cuenta.cuenta (numero_cuenta, tipo_cuenta, saldo_inicial, saldo, estado, cliente_id, nombre_cliente)
SELECT '225487', 'Corriente', 100.00, 100.00, true, 'CLI002', 'Marianela Montalvo'
WHERE NOT EXISTS (SELECT 1 FROM cuenta.cuenta WHERE numero_cuenta = '225487');

INSERT INTO cuenta.cuenta (numero_cuenta, tipo_cuenta, saldo_inicial, saldo, estado, cliente_id, nombre_cliente)
SELECT '495878', 'Ahorros', 0.00, 0.00, true, 'CLI003', 'Juan Osorio'
WHERE NOT EXISTS (SELECT 1 FROM cuenta.cuenta WHERE numero_cuenta = '495878');

INSERT INTO cuenta.cuenta (numero_cuenta, tipo_cuenta, saldo_inicial, saldo, estado, cliente_id, nombre_cliente)
SELECT '496825', 'Ahorros', 540.00, 540.00, true, 'CLI002', 'Marianela Montalvo'
WHERE NOT EXISTS (SELECT 1 FROM cuenta.cuenta WHERE numero_cuenta = '496825');

INSERT INTO cuenta.cuenta (numero_cuenta, tipo_cuenta, saldo_inicial, saldo, estado, cliente_id, nombre_cliente)
SELECT '585545', 'Corriente', 1000.00, 1000.00, true, 'CLI001', 'Jose Lema'
WHERE NOT EXISTS (SELECT 1 FROM cuenta.cuenta WHERE numero_cuenta = '585545');

-- Movimientos iniciales (deltas con signo; el saldo de cada movimiento refleja el resultado).
-- 478758: Retiro 575 -> 2000 - 575 = 1425
INSERT INTO cuenta.movimiento (cuenta_id, fecha, tipo_movimiento, valor, saldo, idempotency_key)
SELECT c.id, TIMESTAMP '2022-02-10 12:00:00', 'RETIRO', -575.00, 1425.00, 'seed-478758-r575'
FROM cuenta.cuenta c
WHERE c.numero_cuenta = '478758'
  AND NOT EXISTS (SELECT 1 FROM cuenta.movimiento WHERE idempotency_key = 'seed-478758-r575');

UPDATE cuenta.cuenta SET saldo = 1425.00
WHERE numero_cuenta = '478758'
  AND EXISTS (SELECT 1 FROM cuenta.movimiento WHERE idempotency_key = 'seed-478758-r575');

-- 225487: Deposito 600 -> 100 + 600 = 700
INSERT INTO cuenta.movimiento (cuenta_id, fecha, tipo_movimiento, valor, saldo, idempotency_key)
SELECT c.id, TIMESTAMP '2022-02-10 12:00:00', 'DEPOSITO', 600.00, 700.00, 'seed-225487-d600'
FROM cuenta.cuenta c
WHERE c.numero_cuenta = '225487'
  AND NOT EXISTS (SELECT 1 FROM cuenta.movimiento WHERE idempotency_key = 'seed-225487-d600');

UPDATE cuenta.cuenta SET saldo = 700.00
WHERE numero_cuenta = '225487'
  AND EXISTS (SELECT 1 FROM cuenta.movimiento WHERE idempotency_key = 'seed-225487-d600');

-- 495878: Deposito 150 -> 0 + 150 = 150
INSERT INTO cuenta.movimiento (cuenta_id, fecha, tipo_movimiento, valor, saldo, idempotency_key)
SELECT c.id, TIMESTAMP '2022-02-10 12:00:00', 'DEPOSITO', 150.00, 150.00, 'seed-495878-d150'
FROM cuenta.cuenta c
WHERE c.numero_cuenta = '495878'
  AND NOT EXISTS (SELECT 1 FROM cuenta.movimiento WHERE idempotency_key = 'seed-495878-d150');

UPDATE cuenta.cuenta SET saldo = 150.00
WHERE numero_cuenta = '495878'
  AND EXISTS (SELECT 1 FROM cuenta.movimiento WHERE idempotency_key = 'seed-495878-d150');

-- 496825: Retiro 540 -> 540 - 540 = 0
INSERT INTO cuenta.movimiento (cuenta_id, fecha, tipo_movimiento, valor, saldo, idempotency_key)
SELECT c.id, TIMESTAMP '2022-02-08 12:00:00', 'RETIRO', -540.00, 0.00, 'seed-496825-r540'
FROM cuenta.cuenta c
WHERE c.numero_cuenta = '496825'
  AND NOT EXISTS (SELECT 1 FROM cuenta.movimiento WHERE idempotency_key = 'seed-496825-r540');

UPDATE cuenta.cuenta SET saldo = 0.00
WHERE numero_cuenta = '496825'
  AND EXISTS (SELECT 1 FROM cuenta.movimiento WHERE idempotency_key = 'seed-496825-r540');
