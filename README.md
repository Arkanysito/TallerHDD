# SansaWeigh - Taller Herramientas de Desarrollo

Microservicio para gestionar estaciones de pesaje de paquetes desarrollado sobre Spring Boot 4.x y Java 25.

---

## Guia de Inicio de la Documentacion (Docsify)

Toda la documentación detallada del proyecto (arquitectura, reglas de negocio, ciclo de vida de estados, integraciones y configuración del entorno) está construida interactivamente usando **Docsify** y alojada en la carpeta `docs/`.

### Como visualizar la documentacion interactiva localmente:

1. **Usando Python** (forma rápida y sin instalar dependencias adicionales):
   ```bash
   python -m http.server 3000 --directory docs
   ```
   Luego, abre en tu navegador: [http://localhost:3000](http://localhost:3000)

2. **Usando NodeJS / Docsify CLI**:
   Instala docsify globalmente si no lo tienes:
   ```bash
   npm install -g docsify-cli
   ```
   Sirve la documentación:
   ```bash
   docsify serve docs
   ```
   Luego, abre en tu navegador: [http://localhost:3000](http://localhost:3000)

---

## Guia Rapida del Proyecto (Spring Boot)

### Requisitos:
- **JDK 25**
- **MongoDB** en puerto `27017`
- **Redis** en puerto `6379`

### Ejecucion del Servicio:
Levanta el backend ejecutando:
```bash
./mvnw spring-boot:run
```

### Ejecucion de la Suite de Pruebas:
Ejecuta la suite de pruebas unitarias y de integración (JUnit 5 + Mockito) con:
```bash
./mvnw test
```

### Acceso a Swagger UI:
Una vez levantado el proyecto, puedes probar e interactuar con la API mediante la interfaz gráfica de Swagger expuesta en:
[http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
