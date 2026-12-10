# PagoFlex · Examen Transversal (DSY1105)

App Android de PagoFlex con su backend de microservicios, con los cambios pedidos para el examen transversal.

Autor: Matias Coronado

## Contenido

| Carpeta | Qué es |
|---|---|
| `PagoFlex-App` | App Android en Kotlin con Jetpack Compose (MVVM, Retrofit) |
| `PagoFlex-Microservicios` | Eureka, API Gateway, ms-usuarios y ms-compromisos (Spring Boot + MySQL) |
| `Entrega` | `PagoFlex.apk` firmado y el certificado público de la firma (`pagoflex_firma.pem`) |

## Cambios del examen transversal

- El inicio de sesión ya no muestra cuentas de prueba.
- La foto de perfil se guarda en ms-usuarios (tabla `fotos_perfil` de `db_usuarios`).
- Se pueden editar todos los datos del perfil: nombre, RUT, correo y teléfono (pide la contraseña actual).
- El nombre no acepta números, ni en la app ni en el servidor.

## Cómo ejecutar

1. MySQL encendido en el puerto 3306.
2. Encender en orden: `eurekaserver`, `ms-usuarios`, `ms-compromisos`, `apigateway`.
3. Abrir `PagoFlex-App` en IntelliJ o Android Studio y ejecutar en el emulador, o instalar `Entrega/PagoFlex.apk`.

La llave de firma (`.jks`) no se sube al repositorio.
