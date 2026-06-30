# SansaWeigh - Sistema de Pesaje de Paquetes

Bienvenido a la documentación oficial del microservicio **SansaWeigh**, desarrollado para la gestión de estaciones de pesaje de paquetes.

---

## 1. Introducción al Caso
La empresa de logística **SansaWeigh** requiere un microservicio para gestionar estaciones de pesaje de paquetes. Las principales responsabilidades del sistema son:
- Clasificar los paquetes por su peso en la unidad propietaria **Sansa (S)**.
- Calcular y validar tarifas e integrar reglas dinámicas de procesamiento.
- Persistir el historial de pesaje y transiciones en **MongoDB**.
- Optimizar el acceso a las especificaciones de las balanzas utilizando **Redis** como caché de 120 segundos.
- Integrarse de forma resiliente con una API externa de especificaciones de balanzas con reintentos exponenciales y fallback local.

---

## 2. Arquitectura del Sistema
El proyecto está implementado sobre **Spring Boot 4.0.5** y **Java 25**, siguiendo la estructura de capas tradicional promovida en el curso:

```
cl.usm.tallerhdd
├── TallerhddApplication.java         # Clase principal
├── controllers                       # Controladores REST expuestos
│   ├── WeighingController.java
│   └── MockExternalScaleController.java  # Mock de API externa para testing local
├── entities                          # Modelos de dominio, documentos y DTOs
│   ├── RegistroPesaje.java           # Documento MongoDB
│   ├── ScaleSpecification.java       # Estructura de especificación de balanza
│   ├── WeighingState.java            # Enum de la maquina de estados
│   ├── WeightCategory.java           # Enum de categorias de peso
│   ├── CreateWeighingRequest.java    # DTO creacion
│   ├── UpdateWeighingStateRequest.java # DTO actualizacion
│   └── WeighingResponse.java         # DTO respuesta
├── exceptions                        # Control de excepciones y global handler
│   ├── BusinessRuleException.java
│   ├── IllegalWeighingStateException.java
│   └── GlobalExceptionHandler.java
├── repositories                      # Acceso a datos (MongoDB)
│   └── RegistroPesajeRepository.java
└── services                          # Logica de negocio e integracion
    ├── ExternalScaleClient.java      # Cliente API externa + Cache Redis
    ├── WeighingService.java          # Interfaz de servicio
    └── WeighingServiceImpl.java      # Implementacion de reglas de negocio
```

---

## 3. Especificaciones y Reglas de Negocio

### A. Unidad de Medida Propietaria
El sistema realiza la conversión automática de kilogramos a la unidad propietaria **Sansa (S)** usando la equivalencia exacta:
$$\text{Sansas} = \frac{\text{Kilogramos}}{1.337}$$

### B. Clasificación por Peso
Los paquetes se clasifican según su peso en Sansas en tres categorías:
1. **Liviano**: Hasta 10 Sansas inclusive ($W \le 10.0$).
2. **Mediano**: Más de 10 y hasta 50 Sansas ($10.0 < W \le 50.0$).
3. **Pesado**: Más de 50 Sansas ($W > 50.0$).

### C. Restricciones de Procesamiento
- **Restricción Horaria (Paquetes Pesados)**: No se permite registrar ni procesar paquetes de categoría **Pesado** en horario nocturno (entre las **20:00 y las 06:00** horas del servidor).
- **Regla de Balanza Prima**: Si la balanza utilizada tiene un ID que corresponde a un **número primo** (ej. 101, 103, etc.), dicha balanza **no puede registrar paquetes Pesados durante días calendario impares** (días 1, 3, 5, etc. del mes).

### D. Capacidad Máxima de la Balanza
Antes de registrar un pesaje, el sistema consulta dinámicamente las especificaciones de la balanza. Si el peso registrado en kilogramos excede el campo `maxCapacity` de la balanza, la operación es rechazada con un error de negocio.

---

## 4. Ciclo de Vida y Transición de Estados
Cada registro de pesaje posee una máquina de estados estricta con el siguiente flujo de transiciones:

$$\text{INGRESADO} \longrightarrow \text{PESADO} \longrightarrow \text{APROBADO o RECHAZADO} \longrightarrow \text{DESPACHADO}$$

- **Regla Estricta**: Un paquete solo puede pasar a `APROBADO` o `RECHAZADO` tras haber estado en estado `PESADO`.
- **Excepciones**: Cualquier intento de realizar una transición no válida lanzará una excepción `IllegalWeighingStateException`, respondiendo al cliente con un código de estado **HTTP 400 Bad Request**.

---

## 5. Integración Resiliente y Fallback Redis

El cliente `ExternalScaleClient` realiza consultas HTTP a la API externa de balanzas implementando los siguientes mecanismos de resiliencia:
1. **Reintentos Exponenciales**: En caso de fallas transitorias de red, realiza un máximo de **3 reintentos** con tiempo de espera incremental ($500\text{ms} \rightarrow 1000\text{ms} \rightarrow 2000\text{ms}$).
2. **Caché Redis (TTL 120s)**: Las consultas exitosas se guardan en Redis por 120 segundos.
3. **Resiliencia ante Caídas (Fallback)**: Si la API falla tras los reintentos, el cliente recupera la especificación desde el caché de Redis. Si no existe en el caché, carga una especificación por defecto almacenada en Redis con el ID `"-1"`.

---

## 6. Configuración del Entorno y Ejecución

### Prerrequisitos
- **Java**: JDK 25 instalado.
- **MongoDB**: Levantado localmente en el puerto `27017` (BD: `tallerhdd`).
- **Redis**: Levantado localmente en el puerto `6379`.

### Construcción y Ejecución
1. Clonar el repositorio.
2. Compilar y ejecutar con Maven Wrapper:
   ```bash
   ./mvnw spring-boot:run
   ```
3. Ejecutar pruebas unitarias y de integración:
   ```bash
   ./mvnw test
   ```

---

## 7. API y Swagger UI
- **Especificación OpenAPI**: Se encuentra ubicada en el archivo local [openapi.yaml](file:///C:/Users/Benjamín/Desktop/HDD/Taller/docs/openapi.yaml).
- **Swagger UI**: Interfaz gráfica interactiva disponible levantando el proyecto en:
  [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
