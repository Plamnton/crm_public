# Chatwoot CRM Backend

Este repo junta el backend en Spring Boot y un panel comercial simple para laburar leads que vienen desde Chatwoot. La idea es que quede claro qué hace cada cosa, sin vueltas raras.

## Qué hace

- lee conversaciones y mensajes entrantes desde Chatwoot
- ordena datos de cotización y arma leads
- sincroniza `priority`, `labels` y `custom_attributes`
- genera presupuesto en PDF
- deja editar la cotización y volver a generar el PDF
- expone endpoints para un panel de vendedores
- sirve un panel propio en `/seller-panel/`
- maneja login, bootstrap del primer admin e invitaciones por rol

## Cómo está dividido

```text
src/main/java/com/crm/chatwootcrm
├── domain
│   └── model              -> reglas y entidades del negocio
├── application
│   ├── port/in            -> casos de uso
│   ├── port/out           -> contratos con sistemas externos
│   └── service            -> orquestación
├── adapter
│   ├── in/rest            -> API REST y DTOs
│   └── out
│       ├── chatwoot       -> integración con Chatwoot
│       ├── parsing        -> extracción de datos desde mensajes
│       ├── pdf            -> generación de presupuestos
│       └── persistence    -> repositorio en memoria
└── config                 -> configuración de Spring
```

## Requisitos

- Java 21
- Maven 3.9+ o `./mvnw`

## Configuración

Copiá tu `.env.example` a `.env` y completá lo necesario.

Variables que usa el proyecto:

```bash
CHATWOOT_ENABLED=true
CHATWOOT_BASE_URL=https://chatwoot.ejemplo.test
CHATWOOT_API_TOKEN=tu_token
CHATWOOT_INBOX_NAME=whatsapp
APP_AUTH_USERS_FILE=./data/users.json
APP_AUTH_INVITATIONS_FILE=./data/invitations.json
QUOTE_BRANDING_COMPANY_NAME=Mi empresa
QUOTE_BRANDING_TAX_ID=123456780019
QUOTE_BRANDING_CONTACT_PHONE=+59800000000
QUOTE_BRANDING_CONTACT_EMAIL=ventas@ejemplo.test
QUOTE_BRANDING_FOOTER_LINE=Presupuesto generado por el sistema
```

Si `CHATWOOT_ENABLED=false`, el backend usa un modo mock para que puedas probar local sin depender de Chatwoot.

## Cómo correrlo

```bash
mvn spring-boot:run
```

Si preferís empaquetar:

```bash
mvn clean package
java -jar target/chatwoot-crm-backend-0.0.1-SNAPSHOT.jar
```

## API principal

### Auth y sesiones

```http
GET /api/v1/auth/bootstrap-status
POST /api/v1/auth/bootstrap-admin
POST /api/v1/auth/login
POST /api/v1/auth/logout
DELETE /api/v1/auth/account
GET /api/v1/auth/me
POST /api/v1/auth/register
```

### Usuarios

```http
GET /api/v1/admin/users
GET /api/v1/admin/invitations
POST /api/v1/admin/invitations
```

### Chatwoot

```http
POST /api/v1/chatwoot/accounts/{accountId}/conversations/{conversationId}/sync
POST /api/v1/chatwoot/webhooks/messages
```

### Leads

```http
GET /api/v1/leads
GET /api/v1/leads/{leadId}
PUT /api/v1/leads/{leadId}/quote
GET /api/v1/leads/{leadId}/pdf
POST /api/v1/leads/{leadId}/pdf/regenerate
POST /api/v1/leads/{leadId}/claim
POST /api/v1/leads/{leadId}/release
POST /api/v1/leads/{leadId}/assign
POST /api/v1/leads/{leadId}/reply
```

## Panel comercial

Ruta:

```text
http://localhost:8080/seller-panel/
```

Ahí podés:

- ver los leads importados
- filtrar por estado, urgencia, rol y respuesta
- tomar, liberar y asignar chats según permisos
- editar la cotización
- regenerar y abrir el PDF
- iniciar el bootstrap del primer admin si hace falta

## Reglas de visibilidad

- `ADMIN`: ve todo y puede administrar usuarios e invitaciones
- `SENIOR`: ve la bandeja compartida y sus chats tomados
- `JUNIOR`: ve la bandeja compartida, pero no los chats ya tomados por un senior
