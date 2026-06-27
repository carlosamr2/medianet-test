-- Seed clientes (idempotente)
INSERT INTO cliente.cliente (nombre, genero, edad, identificacion, direccion, telefono, cliente_id, contrasena, estado)
SELECT 'Jose Lema', 'M', 35, '1700000001', 'Otavalo sn y principal', '098254785', 'CLI001', '1234', true
WHERE NOT EXISTS (SELECT 1 FROM cliente.cliente WHERE cliente_id = 'CLI001');

INSERT INTO cliente.cliente (nombre, genero, edad, identificacion, direccion, telefono, cliente_id, contrasena, estado)
SELECT 'Marianela Montalvo', 'F', 30, '1700000002', 'Amazonas y NNUU', '097548965', 'CLI002', '5678', true
WHERE NOT EXISTS (SELECT 1 FROM cliente.cliente WHERE cliente_id = 'CLI002');

INSERT INTO cliente.cliente (nombre, genero, edad, identificacion, direccion, telefono, cliente_id, contrasena, estado)
SELECT 'Juan Osorio', 'M', 40, '1700000003', '13 junio y Equinoccial', '098874587', 'CLI003', '1245', true
WHERE NOT EXISTS (SELECT 1 FROM cliente.cliente WHERE cliente_id = 'CLI003');
