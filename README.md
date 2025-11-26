# 🎫 Booking System - Optimistic Locking Demo

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.8-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Database-blue.svg)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

Un proyecto de demostración en **Spring Boot** que implementa **Optimistic Locking** (bloqueo optimista) para gestionar reservas concurrentes de asientos en eventos, evitando condiciones de carrera (race conditions) mediante versionado de entidades JPA.

---

## 📋 Tabla de Contenidos

- [Descripción](#-descripción)
- [Características](#-características)
- [Tecnologías](#-tecnologías)
- [Arquitectura](#-arquitectura)
- [Configuración](#-configuración)
- [Conceptos Clave](#-conceptos-clave)
- [Estructura del Proyecto](#-estructura-del-proyecto)

---

## 🎯 Descripción

Este proyecto simula un **sistema de reservas de asientos** para eventos (conciertos, conferencias, etc.) donde múltiples usuarios pueden intentar reservar el mismo asiento simultáneamente. 

El objetivo principal es **demostrar cómo funciona el Optimistic Locking** en JPA/Hibernate para prevenir inconsistencias de datos cuando múltiples transacciones intentan modificar el mismo registro al mismo tiempo.

### Problema que resuelve

Sin optimistic locking, dos usuarios podrían:
1. Leer que el asiento A1 está disponible
2. Ambos intentan reservarlo
3. Ambos creen que lo reservaron exitosamente
4. **Resultado**: Doble reserva ❌

Con optimistic locking:
1. Ambos usuarios leen el asiento A1 (versión 0)
2. El primer usuario guarda y actualiza la versión a 1
3. El segundo usuario intenta guardar pero detecta que la versión cambió
4. Se lanza `OptimisticLockingFailureException`
5. **Resultado**: Solo una reserva exitosa ✅

---

## ✨ Características

- ✅ **Optimistic Locking** con `@Version` de JPA
- ✅ **Gestión de concurrencia** mediante versionado de entidades
- ✅ **Tests de integración** con simulación de múltiples hilos concurrentes
- ✅ **Relaciones JPA** (OneToMany, ManyToOne)
- ✅ **Configuración con variables de entorno** (.env support)
- ✅ **PostgreSQL** como base de datos
- ✅ **Lombok** para reducir boilerplate
- ✅ **Spring Boot DevTools** para desarrollo rápido

---

## 🛠 Tecnologías

| Tecnología | Versión | Propósito |
|-----------|---------|-----------|
| **Java** | 17 | Lenguaje de programación |
| **Spring Boot** | 3.5.8 | Framework principal |
| **Spring Data JPA** | - | Persistencia y ORM |
| **Hibernate** | - | Implementación JPA |
| **PostgreSQL** | - | Base de datos relacional |
| **Lombok** | - | Reducción de código boilerplate |
| **dotenv-java** | 3.2.0 | Gestión de variables de entorno |
| **JUnit 5** | - | Framework de testing |
| **Maven** | - | Gestión de dependencias |

---

## 🏗 Arquitectura

### Modelo de Datos

```
┌─────────────┐         ┌─────────────┐
│   Event     │         │    Seat     │
├─────────────┤         ├─────────────┤
│ id (PK)     │◄───────┤│ id (PK)     │
│ name        │  1   * ││ seatNumber  │
│ eventDate   │         ││ isReserved  │
│ createdAt   │         ││ event_id(FK)│
└─────────────┘         ││ version     │◄── Optimistic Lock
                        └─────────────┘
```

### Flujo de Reserva

```
┌──────────┐    ┌──────────────┐    ┌────────────┐    ┌──────────┐
│  Client  │───▶│BookingService│───▶│SeatRepository│───▶│PostgreSQL│
└──────────┘    └──────────────┘    └────────────┘    └──────────┘
     │                 │                    │                │
     │  reserveSeat()  │                    │                │
     ├────────────────▶│                    │                │
     │                 │  findById()        │                │
     │                 ├───────────────────▶│   SELECT...    │
     │                 │                    ├───────────────▶│
     │                 │◄───────────────────┤                │
     │                 │  Seat(version=0)   │                │
     │                 │                    │                │
     │                 │  Check + Update    │                │
     │                 │                    │                │
     │                 │  save()            │                │
     │                 ├───────────────────▶│ UPDATE WHERE   │
     │                 │                    │ version=0      │
     │                 │                    ├───────────────▶│
     │                 │◄───────────────────┤                │
     │◄────────────────┤  Seat(version=1)   │                │
     │   Success ✅     │                    │                │
```

Si otro thread intenta actualizar con `version=0` cuando ya es `version=1`:
```
❌ OptimisticLockingFailureException
```

---

## 📦 Instalación

### Prerrequisitos

- **Java 17** o superior
- **Maven 3.6+**
- **PostgreSQL 12+**
- **Git**

## ⚙️ Configuración

### Variables de Entorno

El proyecto utiliza `dotenv-java` para cargar variables de entorno desde un archivo `.env`:

| Variable | Descripción | Ejemplo |
|----------|-------------|---------|
| `POSTGRES_PASSWORD` | Contraseña de PostgreSQL | `mySecurePassword123` |

### application.yaml

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/booking_db
    username: booking_user
    password: ${POSTGRES_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
```

---

## 🚀 Uso

### Reservar un Asiento

```java
@Autowired
private BookingService bookingService;

try {
    Seat reservedSeat = bookingService.reserveSeat(1L);
    System.out.println("Asiento reservado: " + reservedSeat.getSeatNumber());
} catch (OptimisticLockingFailureException e) {
    System.out.println("El asiento ya fue reservado por otro usuario");
} catch (IllegalStateException e) {
    System.out.println("El asiento ya está reservado");
}
```

### Entidad Seat con @Version

```java
@Entity
@Table(name = "seats")
public class Seat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "seat_number", nullable = false)
    private String seatNumber;

    @Column(name = "is_reserved", nullable = false)
    private Boolean isReserved = false;

    @Version  // ← Clave para Optimistic Locking
    private Integer version;
    
    // ... getters, setters
}
```

### Test de Concurrencia

El proyecto incluye un test de integración que simula **10 hilos concurrentes** intentando reservar el mismo asiento:

```java
@Test
void testConcurrentBookingFails() throws InterruptedException {
    // Crea 10 threads que intentan reservar el asiento A1 simultáneamente
    ExecutorService executor = Executors.newFixedThreadPool(10);
    
    // Solo 1 debe tener éxito
    // Los otros 9 deben lanzar OptimisticLockingFailureException
    
    // Validaciones:
    // ✅ El asiento está reservado
    // ✅ Exactamente 9 excepciones fueron lanzadas
    // ✅ Al menos 1 es OptimisticLockingFailureException
}
```

### Resultados Esperados

```
✅ 1 thread reserva exitosamente
❌ 9 threads fallan con OptimisticLockingFailureException o IllegalStateException
```

---

## 📚 Conceptos Clave

### ¿Qué es Optimistic Locking?

**Optimistic Locking** es una estrategia de control de concurrencia que asume que los conflictos son **raros**. En lugar de bloquear registros (como en Pessimistic Locking), permite lecturas concurrentes y solo verifica conflictos al momento de escribir.

### ¿Cómo funciona @Version?

1. **Lectura**: Hibernate carga la entidad con su versión actual (ej: `version=0`)
2. **Modificación**: La aplicación modifica la entidad en memoria
3. **Escritura**: Al hacer `save()`, Hibernate ejecuta:
   ```sql
   UPDATE seats 
   SET is_reserved = true, version = 1 
   WHERE id = 1 AND version = 0
   ```
4. **Validación**: 
   - Si `version` coincide → Actualización exitosa 
   - Si `version` cambió → `OptimisticLockingFailureException` 

### Ventajas vs Pessimistic Locking

| Característica | Optimistic | Pessimistic |
|---------------|------------|-------------|
| **Bloqueos** | No bloquea | Bloquea registros |
| **Performance** | Alta (lecturas concurrentes) | Baja (esperas) |
| **Uso ideal** | Pocas escrituras concurrentes | Muchas escrituras |
| **Complejidad** | Requiere manejo de excepciones | Más simple |

---

## 📁 Estructura del Proyecto

```
booking/
├── src/
│   ├── main/
│   │   ├── java/live/iyahir/www/booking/
│   │   │   ├── config/
│   │   │   │   └── DotEnvLoader.java          # Carga variables .env
│   │   │   ├── entities/
│   │   │   │   ├── Event.java                 # Entidad Evento
│   │   │   │   └── Seat.java                  # Entidad Asiento (@Version)
│   │   │   ├── repositories/
│   │   │   │   ├── EventRepository.java
│   │   │   │   └── SeatRepository.java
│   │   │   ├── services/
│   │   │   │   └── BookingService.java        # Lógica de reserva
│   │   │   └── BookingApplication.java
│   │   └── resources/
│   │       ├── application.yaml               # Configuración Spring
│   │       └── META-INF/
│   │           └── spring.factories           # Auto-configuración
│   └── test/
│       └── java/live/iyahir/www/booking/
│           └── services/
│               └── BookingServiceIntegrationTest.java  # Test concurrencia
├── .env                                       # Variables de entorno (git-ignored)
├── .gitignore
├── pom.xml                                    # Dependencias Maven
└── README.md
```

### Convenciones de Commits

Este proyecto sigue [Conventional Commits](https://www.conventionalcommits.org/):

- `feat:` Nueva funcionalidad
- `fix:` Corrección de bugs
- `docs:` Cambios en documentación
- `test:` Añadir o modificar tests
- `refactor:` Refactorización de código
- `chore:` Tareas de mantenimiento

---