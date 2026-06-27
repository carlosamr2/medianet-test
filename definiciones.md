## Contexto
Este proyecto es una prueba técnica cuyo objetivo es construir un
sistema bancario compuesto por microservicios REST que gestione clientes, cuentas y
movimientos, junto con una interfaz web para la operación y consulta.

El alcance de este proyecto es bajo y limitado a lo que se solicita
en el documento técnico, por lo que no se contemplan items más alla de lo estipulado.

## Herramientas
Para este proyecto usaremos el siguiente stack tecnológico:
- CachyOS
- Docker y Docker compose
- Java 25
- Spring boot 4.06 con Maven
- Angular 13 (TypeScript)
- Angular Material 13
- Bootstap 5.2
- PostgreSQL 15
- JPA / Hibernate
- Springdoc OpenAPI
- JMeter

## Requerimientos

los requerimientos funcionales y no funcionales se detallan en [este documento](PruebaTecnicaIngenieroDesarrollo.md)

## Arquitectura

Este proyecto es una aplicación Fullstack, Angular + Spring boot (2 microservicios) + PostgreSQL. Todo orquestado mediante Docker compose.

### Backend
Para la arquitectura del backend se debe tomar en cuenta del requerimiento de separar Spring boot en 2 microservicio, se propone el uso de clean architecture, para reducir el acoplamiento y mejorar la cohesión
sin embargo esto es sujeto a debate, ya que se debe evaluar en base al alcance para evitar overkill
decartados monolitos modulares
Es válido proponer otro diseño arquitectónico, muy probablemente iremos por Layered acoplado a Spring boot
Aplicar SOLID, DRY y KISS lo más que se pueda

### Frontend

Aplicar SOLID, DRY y KISS lo más que se pueda

Verificar factibilidad de clean architecture
arquitectura por capas vs feature-based, analizar todas las opciones y evitar overkill

## Pruebas

Para las pruebas usar JMeter y documentar con Springdoc, se requiere

- Pruebas unitarias
    1) Implementar al menos 1 prueba unitaria sobre la entidad de dominio Cliente.
    2) Como mínimo se requieren 2 pruebas unitarias de endpoints en total.
- Pruebas de integración
    1) Implementar al menos 1 prueba de integración (por ejemplo, registro de movimiento que valide saldo y persistencia).

## Despliegue
Para levantar todos los servicios se utilizará Docker compose, no son necesarios pipelines debido al alcance del proyecto

## Consideraciones adicionales

enfocarse en los atributos de calidad: rendimiento (performance eficiency), escalabilidad (flexibility) y resiliencia (reliability). basado en ISO 25010