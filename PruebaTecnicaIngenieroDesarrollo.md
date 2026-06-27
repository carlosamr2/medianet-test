Prueba Técnica · Ingeniero de Desarrollo 

**PRUEBA TÉCNICA Ingeniero de Desarrollo** 

Backend Java / Spring Boot + Frontend Angular Arquitectura de Microservicios · Desarrollo Asistido por IA 

**==> picture [418 x 404] intentionally omitted <==**

Confidencial 

Página 3 

Prueba Técnica · Ingeniero de Desarrollo 

## **1. Contexto y Objetivo** 

Una entidad financiera está modernizando su plataforma core. El objetivo es construir un sistema bancario compuesto por microservicios REST que gestione clientes, cuentas y movimientos, junto con una interfaz web para la operación y consulta. El proyecto busca evaluar la capacidad del candidato para diseñar, implementar, probar y desplegar una solución completa aplicando buenas prácticas de ingeniería de software. 

Adicionalmente, y como eje diferenciador de esta prueba, se evaluará el uso de Inteligencia Artificial aplicada al desarrollo: la capacidad de incorporar asistentes y/o agentes de IA para acelerar el ciclo de desarrollo sin sacrificar calidad, así como la habilidad para validar críticamente lo que la IA produce. 

## **Esta prueba está dirigida a un perfil Ingenieor de desarrollo, por lo que se espera autonomía técnica, decisiones de diseño justificadas y un entregable funcional, probado y desplegable.** 

## **1.1. Qué se evalúa** 

- Diseño y arquitectura: separación de responsabilidades, patrones (Repository, capas, hexagonal opcional) y modelado de dominio. 

- Calidad del código: legibilidad, manejo de excepciones, validaciones y cobertura de pruebas. 

- Dominio full-stack: backend en Java/Spring Boot y frontend en Angular consumiendo la API. 

- Pruebas: unitarias e integración, con reporte de cobertura. 

- Despliegue: contenerización con Docker y orquestación mínima con docker-compose. 

- Uso de IA aplicada al desarrollo: evidencias, agentes/asistentes y validación humana de lo generado. 

## **2. Alcance por Perfil** 

Esta prueba consolida un alcance objetivo para el perfil Ingeniero de desarrollo. El candidato debe completar la totalidad del alcance descrito a continuación. 

|**Perfil**|**Alcance esperado**|
|---|---|
|Ingeniero<br>(objetivo)|Separar la solución en 2 microservicios: (Cliente, Persona) y (Cuenta,<br>Movimientos), con comunicación entre ellos. Cumplir F1, F2, F3, F4, F5 y F6.<br>Frontend Angular para operar la API. Despliegue con Docker. Evidencia de uso de<br>IA en el desarrollo (Sección 6).|
|||



## **4. Modelo de Dominio** 

Se deben implementar las siguientes entidades. Cada una debe manejar su clave primaria y, donde se indique, claves únicas. 

Confidencial 

Página 5 

Prueba Técnica · Ingeniero de Desarrollo 

## **4.1. Persona (clase base)** 

- Atributos: nombre, género, edad, identificación, dirección, teléfono. 

- Debe manejar su clave primaria (PK). 

## **4.2. Cliente** 

- Entidad que hereda de Persona. 

- Atributos propios: clienteId, contraseña, estado. 

- Debe tener clave única (PK). 

## **4.3. Cuenta** 

- Atributos: número de cuenta, tipo de cuenta, saldo inicial, estado. 

- Debe manejar su clave única. 

## **4.4. Movimiento** 

- Atributos: fecha, tipo de movimiento, valor, saldo. 

- Debe manejar su clave única y su relación con la cuenta. 

## **5. Funcionalidades del API** 

La API REST debe exponer los verbos HTTP correspondientes (GET, POST, PUT, PATCH, DELETE) sobre los recursos indicados. 

## **5.1. F1 — CRUDs** 

Generación de operaciones de Crear, Leer, Actualizar y Eliminar para las entidades Cliente, Cuenta y Movimiento. Endpoints: 

- /clientes 

- /cuentas 

- /movimientos 

## **5.2. F2 — Registro de movimientos** 

- Un movimiento puede tener valores positivos (depósito) o negativos (retiro). 

- Al registrar un movimiento debe actualizarse el saldo disponible de la cuenta. 

- Se debe llevar el registro histórico de las transacciones realizadas. 

## **5.3. F3 — Validación de saldo** 

- Al realizar un movimiento que exceda el saldo disponible, se debe alertar con el mensaje “Saldo no disponible”. 

- Defina, según su criterio, la mejor manera de capturar y exponer el error (manejo centralizado de excepciones). 

## **5.4. F4 — Reportes (Estado de cuenta)** 

- Generar un reporte de “Estado de cuenta” filtrando por rango de fechas y cliente. 

Confidencial 

Página 6 

Prueba Técnica · Ingeniero de Desarrollo 

- Debe incluir: cuentas asociadas con sus respectivos saldos y el detalle de movimientos de las cuentas. 

- Endpoint: /reportes?fecha={rango}&cliente={id} 

- El servicio debe retornar la información en formato JSON. 

## _Ejemplo de estructura JSON esperada por registro:_ 

```
{   "Fecha": "10/2/2022",   "Cliente": "Marianela Montalvo",   "Numero Cuenta": "225487",
"Tipo": "Corriente",   "Saldo Inicial": 100,   "Estado": true,   "Movimiento": 600,   "Saldo
Disponible": 700 }
```

## **5.5. F5 — Pruebas unitarias** 

- Implementar al menos 1 prueba unitaria sobre la entidad de dominio Cliente. 

- Como mínimo se requieren 2 pruebas unitarias de endpoints en total. 

## **5.6. F6 — Pruebas de integración** 

- Implementar al menos 1 prueba de integración (por ejemplo, registro de movimiento que valide saldo y persistencia). 

## **5.7. F7 — Despliegue en contenedores** 

- Toda la solución (microservicios, base de datos y frontend) debe poder levantarse mediante Docker. 

**==> picture [226 x 227] intentionally omitted <==**

Confidencial 

Página 7 

Prueba Técnica · Ingeniero de Desarrollo 

## **6. Inteligencia Artificial Aplicada al Desarrollo** 

**Este es un componente central y obligatorio de la prueba. No se evalúa solo el resultado, sino cómo el candidato integra IA en su flujo de trabajo para optimizar tiempos y la capacidad de validar críticamente lo que la IA genera.** 

## **6.1. Reto: construir un agente o asistente de apoyo al desarrollo** 

El candidato debe diseñar e implementar (o configurar) al menos UNA de las siguientes opciones, y documentarla. El objetivo es demostrar pensamiento de automatización con IA, no solo el uso puntual de un chatbot. 

1. Agente / asistente de desarrollo: un agente que ayude a optimizar tareas repetitivas del proyecto. Ejemplos válidos: generación de DTOs y mappers a partir del modelo, generación de pruebas unitarias a partir de una clase, generación de la colección Postman desde el contrato OpenAPI, o un asistente que revise el código contra una checklist de buenas prácticas. 

2. Agente funcional dentro de la solución: por ejemplo, un endpoint asistido por IA que genere un resumen en lenguaje natural del estado de cuenta de un cliente a partir de los movimientos, o que clasifique movimientos. 

3. Pipeline asistido por IA: scripts o configuración (por ejemplo en VS Code / línea de comandos) que usen un modelo para acelerar scaffolding, refactors o generación de documentación, con resultados reproducibles. 

## **6.2. Qué se debe entregar como evidencia de IA** 

Incluir una carpeta ai/ en el repositorio con la siguiente estructura mínima: 

**Archivo / carpeta Contenido** ai/prompts.md Prompts utilizados (resumen), organizados por objetivo: scaffolding, pruebas, documentación, agente, etc. ai/generations/ Fragmentos relevantes generados por la IA (borradores, código, tests). ai/decisions.md Qué se aceptó, qué se corrigió manualmente y por qué (validación humana). Decisiones de diseño influenciadas por la IA. ai/agent/ Código y/o configuración del agente o asistente construido, con instrucciones para ejecutarlo. 

## **6.3. Criterios de evaluación de la IA** 

- Pertinencia: la IA se usó para resolver problemas reales del proyecto, no de forma decorativa. 

- Optimización: se evidencia ahorro de tiempo o reducción de errores. 

- Criterio humano: el candidato detecta y corrige errores o alucinaciones de la IA. 

- Reproducibilidad: el agente/asistente puede ejecutarse y los prompts están documentados. 

Confidencial 

Página 8 

Prueba Técnica · Ingeniero de Desarrollo 

## **7. Casos de Uso (Datos de Ejemplo)** 

## **7.1. Creación de clientes** 

||||||
|---|---|---|---|---|
|**Nombre**|**Dirección**|**Teléfono**|**Contraseña**|**Estado**|
|Jose Lema|Otavalo sn y principal|098254785|1234|True|
||||||
|Marianela Montalvo|Amazonas y NNUU|097548965|5678|True|
|Juan Osorio|13 junio y Equinoccial|098874587|1245|True|



## **7.2. Creación de cuentas** 

||||||
|---|---|---|---|---|
|**7.2. Creación de**|**cuentas**||||
||||||
|**N° Cuenta**|**Tipo**|**Saldo Inicial**|**Estado**|**Cliente**|
|478758|Ahorro|2000|True|Jose Lema|
||||||
|225487|Corriente|100|True|Marianela Montalvo|
|495878|Ahorros|0|True|Juan Osorio|
||||||
|496825|Ahorros|540|True|Marianela Montalvo|



## **7.3. Nueva cuenta corriente para Jose Lema** 

||||||
|---|---|---|---|---|
|**N° Cuenta**|**Tipo**|**Saldo Inicial**|**Estado**|**Cliente**|
|585545|Corriente|1000|True|Jose Lema|



## **7.4. Movimientos a realizar** 

|||||
|---|---|---|---|
|**N° Cuenta**|**Tipo**|**Saldo Inicial**|**Movimiento**|
|478758|Ahorro|2000|Retiro de 575|
|||||
|225487|Corriente|100|Depósito de 600|
|495878|Ahorros|0|Depósito de 150|
|||||
|496825|Ahorros|540|Retiro de 540|



## **7.5. Reporte de movimientos por fecha y cliente** 

|||||||
|---|---|---|---|---|---|
|**Fecha**|**Cliente**|**N° Cuenta**|**Movimiento**|**Saldo Inicial**|**Saldo Disp.**|
|10/2/2022|Marianela Montalvo|225487|600|100|700|
|||||||
|8/2/2022|Marianela Montalvo|496825|-540|540|0|

