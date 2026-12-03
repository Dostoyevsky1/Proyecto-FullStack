# Zambacare

[![CI/CD](https://github.com/Dostoyevsky1/Proyecto-FullStack/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/Dostoyevsky1/Proyecto-FullStack/actions/workflows/ci-cd.yml)

Zambacare es un sistema web de gestión y seguimiento capilar. El segundo avance conecta la interfaz con un backend en Spring Boot y Spring Data JPA para administrar clientes, diagnósticos, planes de tratamiento, sesiones, evolución fotográfica y membresías mensuales.

El sistema tiene dos recorridos. El especialista gestiona la información capilar y registra cada atención. El cliente crea su cuenta, realiza un pago mensual simulado y consulta su plan, los tiempos estimados, su historial y las comparaciones de antes y después.

## Funciones implementadas

- Registro y consulta de clientes mediante Spring Data JPA.
- Diagnósticos capilares asociados a un cliente.
- Planes con objetivo, sesiones y duración estimada.
- Registro de tratamientos e historial de servicios.
- Seguimiento con fotografías guardadas dentro del proyecto.
- Portal del cliente con plan, evolución, historial y membresía.
- Creación de cuenta y pago mensual simulado.
- Validación de correos registrados con un mensaje comprensible para el usuario.
- Campaña familiar con cupón de descuento durante los primeros tres meses.
- Agenda diaria con capacidad máxima, horarios por especialista y estados de atención.
- Datos iniciales cargados automáticamente desde Spring Boot.
- Catálogo sintético de membresías mediante `List<PlanMembresiaBean>`.
- Navegación responsive con Thymeleaf y Bootstrap.

## Tecnologías

- Java 17 o superior
- Spring Boot 3
- Spring MVC
- Spring Data JPA
- Thymeleaf
- MySQL
- H2 para demostraciones sin un servidor de base de datos externo
- Bootstrap 5.3
- JavaScript Vanilla
- Maven

## Preparar MySQL

Crea una base de datos llamada `zambacare`:

```sql
CREATE DATABASE zambacare CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

La aplicación utiliza estas variables:

```text
DB_URL=jdbc:mysql://localhost:3306/zambacare?serverTimezone=America/Lima
DB_USERNAME=root
DB_PASSWORD=tu_contraseña
```

En PowerShell puedes configurarlas antes de iniciar:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/zambacare?serverTimezone=America/Lima"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="tu_contraseña"
.\mvnw.cmd spring-boot:run
```

Luego abre [http://localhost:8080](http://localhost:8080).

Si no se configuran estas variables, la aplicación utiliza automáticamente una base H2 temporal. Esto permite ejecutarla y desplegarla en Render con los datos sintéticos sin depender de un servidor MySQL externo. Para conservar los registros entre reinicios se deben configurar las variables anteriores con una base MySQL disponible en la red.

## Accesos para la exposición

El sistema autentica contra la base de datos y distingue dos roles: `ESPECIALISTA` accede a la gestión y `CLIENTE` solo a su portal.

Especialista:

```text
Correo: andrea.salazar@zambacare.pe
Contraseña: Zambacare2026
```

Cliente:

```text
Correo: valeria.mendoza@zambacare.pe
Contraseña: Valeria2026
```

El botón **Crear cuenta** permite demostrar el flujo de registro, elección de membresía y pago mensual; al terminar, la cuenta queda autenticada y continúa en la selección de plan.

## Campaña familiar

El cupón de demostración `FAMILIAZAMBA` aplica un 20 % de descuento durante los primeros tres meses. Está pensado para que los especialistas lo compartan con familiares y se valida durante el pago mensual.

## Gestión de citas

La ruta `/citas` muestra la agenda diaria del local, la ocupación, los cupos disponibles y el estado de cada atención. La agenda admite hasta 12 citas activas por día y evita que una especialista tenga dos atenciones superpuestas. Las cuentas de clientes y las reservas se administran por separado, por lo que un aumento de usuarios registrados no llena automáticamente la agenda.

## Datos iniciales

Cuando la base está vacía, `DataInitializer` registra ocho clientes y el seguimiento completo de Valeria Mendoza. Al reiniciar la aplicación, los registros no se duplican.

## Pruebas

```powershell
.\mvnw.cmd test
```

Las pruebas cargan el contexto de Spring y verifican las rutas principales con una base H2 aislada. La aplicación utiliza MySQL cuando se proporcionan `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`; de lo contrario, usa H2 temporal.

## CI/CD con GitHub Actions y Render

El flujo está definido en [`.github/workflows/ci-cd.yml`](.github/workflows/ci-cd.yml). Se activa con cada `push` a `main`, cada `pull request` hacia `main` y de forma manual desde la pestaña **Actions**.

### Qué ejecuta

| Etapa | Cuándo | Qué hace |
| --- | --- | --- |
| `Build y pruebas` | push, PR y manual | Usa JDK 17, ejecuta `./mvnw verify` y publica los reportes de pruebas. |
| `Validar imagen Docker` | Después de las pruebas | Ejecuta `docker build` con el mismo `Dockerfile` que usa Render. |
| `Desplegar en Render` | Solo `push` o ejecución manual en `main` | Llama al Deploy Hook de Render. |

Un pull request nunca despliega: solo valida. El despliegue ocurre cuando los cambios llegan a `main` y las dos etapas anteriores terminan correctamente.

### Configuración única

1. En Render, abre el servicio → **Settings** → **Deploy Hook** y copia la URL.
2. En GitHub, abre **Settings** → **Secrets and variables** → **Actions** → **New repository secret**:
   - Nombre: `RENDER_DEPLOY_HOOK_URL`
   - Valor: la URL copiada de Render.
3. En Render, desactiva el auto-deploy para evitar despliegues duplicados:
   **Settings** → **Build & Deploy** → **Auto-Deploy** → `Off`.
   Si prefieres la opción nativa de Render, selecciona **After CI Checks Pass** y deja el secreto sin configurar para que el job `deploy` se omita.
4. Opcional: en GitHub, **Settings** → **Environments** → `production`, agrega revisores para que el despliegue requiera aprobación manual.
5. Opcional: en **Settings** → **Branches**, protege `main` y exige los checks `Build y pruebas` y `Validar imagen Docker`.

### Cómo probarlo

- Crea una rama, haz un cambio y abre un pull request: se ejecutan las validaciones, pero no se despliega.
- Haz merge a `main`: se repiten las validaciones y, si ambas pasan, se llama al Deploy Hook.
- Revisa el resultado en **Actions** (GitHub) y en **Events** (Render).
- Para desplegar sin cambiar código: **Actions** → **CI/CD** → **Run workflow**.

### Rollback

En Render, abre **Events**, elige el despliegue anterior y usa **Rollback**. Como alternativa, revierte el commit en GitHub con `git revert` y deja que el pipeline vuelva a desplegar.

### Nota sobre la base de datos

Si el servicio usa la base H2 en memoria, cada despliegue reinicia los datos. Para conservarlos, configura `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` en Render con una base MySQL o PostgreSQL accesible por red.

## Alcance pendiente

La autenticación y la autorización por roles ya están implementadas con Spring Security y BCrypt. Quedan fuera de esta entrega la recuperación de contraseña, el cobro con una pasarela real y la persistencia en una base de datos externa.

La guía para preparar la exposición y el apartado de desarrollo del informe está en [GUIA_EXPOSICION_E_INFORME.md](GUIA_EXPOSICION_E_INFORME.md).
