# Commercial CRM

CRM developed for an insulated panels company as part of a broader system designed to automate parts of the sales process.

The project started from a real business need: reducing the amount of time sales representatives spent on repetitive tasks such as answering common questions, collecting project information, preparing quotations, and manually updating documents.

The goal was not simply to build a CRM, but to automate the parts of the process that do not require human intervention, allowing sales representatives to focus on conversations where their involvement actually adds value.

> **Note:** This repository is a public copy of the original project. The original development repository contains sensitive business information and configuration, so its commit history is not publicly available.

---

## What problem does it solve?

Part of the sales process involved a significant amount of work that, individually, may seem small but adds up to a considerable amount of time:

* answering common questions;
* collecting project information;
* preparing quotations;
* copying information between systems;
* modifying quotations;
* generating and updating PDFs;
* exchanging multiple messages before knowing whether a customer was actually interested.

The system aims to reduce this **"hidden manual work"** by automating these tasks and delaying sales representative involvement until it is actually needed.

---

# How does it work?

The CRM is part of a broader workflow composed of the company's website, n8n automations, and this project.

The process starts on the website, where customers can either request a quotation or make an inquiry.

For quotations, there are two options. The customer can either describe their project using natural language or provide the information through a structured form. In the first case, the description is interpreted using AI through an n8n workflow. In the second case, the estimate is calculated directly from predefined values in the quotation flow, without using AI.

In both cases, the customer receives an initial estimate before deciding whether they want to contact a sales representative. This means that the sales team does not need to spend time on every initial quotation request.

The website also has a separate inquiry flow. An AI handles everything from general questions to specific details the person might want. If the customer is satisfied with the answer, the process ends there. If they need human assistance, they can request an advisor where said query is sent to the CRM.

Returning to the quote section, after receiving the estimate, when a customer press the bottom for to speak with an advisor (leave your mobile number there),  the relevant lead information is sent to the CRM. The CRM uses that information to automatically load the quotation data into the corresponding budget/PDF.

From that point, the sales representative can communicate with the customer, review the quotation, and make any necessary adjustments. If changes are required, the quotation can be refined and updated through the CRM. Once the quotation is finalized, the final PDF can be generated and sent.

The main goal is to reduce repetitive manual work and make sure that human intervention happens mainly where it actually adds value.

## Commercial workflow

The complete process can be summarized as follows:

```mermaid
flowchart TD
    WEB[SITE]

    WEB --> COT[QUOTATION]
    WEB --> CON[INQUIRY]

    COT --> DESC[Project description]
    COT --> FORM[Project description<br/>form]

    DESC --> IA[AI + n8n<br/>Interprets the description]
    FORM --> EST[Estimate]
    IA --> EST

    EST --> DEC1{Is the estimate<br/>acceptable?}
    DEC1 -->|No| FIN1[End]
    DEC1 -->|Yes| ASESOR[Request an advisor]

    CON --> IA_CON[AI answers the inquiry]
    IA_CON --> DEC2{Was the customer<br/>satisfied?}
    DEC2 -->|Yes| FIN2[End]
    DEC2 -->|No| ASESOR

    ASESOR --> DATOS[Lead + data]
    DATOS --> CRM[CRM]
    CRM --> PRES[Data and quotation<br/>automatically loaded<br/>into the PDF]
    PRES --> VEND[SALES REPRESENTATIVE]
    VEND --> CHAT[CHAT WITH THE CUSTOMER]
    CHAT --> DEC3{Does the quotation<br/>need adjustments?}

    DEC3 -->|No| PDF[Send final PDF]
    DEC3 -->|Yes| REF[Refine quotation]
    REF --> ACT[Update quotation]
    ACT --> CHAT
```

## Website entry point

### Main page

![Website main page](docs/screenshots/inicio.png)

The process starts on the website, where the customer can choose between two main options:

* **Quotation:** request an initial estimate for their project.
* **Inquiry:** ask questions about the company's products and services.

From here, the customer enters the corresponding automated flow depending on what they need.

## 1. Customer quotation

![Project description](docs/screenshots/opciones-cotizacion.png)

### Project description

![Project description](docs/screenshots/cotizador-con-ia.png)

The customer can describe their project using natural language.

This description is sent to an n8n workflow, where the OpenAI API interprets the information and generates an estimate based on the details that can be extracted from the description.

The customer receives the estimate before deciding whether they want to contact a sales representative.

### Project description form

![Project description form](docs/screenshots/cotizador-con-formulario.png)
![Project description form](docs/screenshots/estimacion-del-formulario.png)

The customer can also provide the project information through a structured form.

In this case, no AI is involved. The values used to calculate the estimate are already defined in the quotation flow.

The customer receives an estimate before deciding whether they want to continue.

---

## 2. Customer inquiry

### AI inquiry

![AI inquiry](docs/screenshots/consultas-ia.png)
![AI inquiry](docs/screenshots/chat-consulta.png)

The website also provides a separate inquiry flow.

An AI answers questions about the company's products and available information.

If the customer is satisfied with the answer, the process ends there.

If the customer needs human assistance, they can request an advisor and their information is sent to the CRM.

---

## 3. Lead enters the CRM

### Lead management

![Lead management](docs/screenshots/estimacion-y-hablar-con-acesor.png)

When the customer requests an advisor, the information collected during the previous steps is sent to the CRM.

This allows the sales representative to receive the lead with the relevant project information and context already available, instead of having to collect everything manually.

---

## 4. Automatically loaded quotation

### Quotation management

![Quotation management](docs/screenshots/inicio-sesion-crm.png)
![Quotation management](docs/screenshots/panel-inicial-crm.png)
![Quotation management](docs/screenshots/detalles-lead.png)

The CRM uses the information received from the website to automatically populate the quotation data.

The sales representative can review the information and make any necessary changes before continuing with the customer.

---

## 5. Conversation and final adjustments

### Customer conversation

![Customer conversation](docs/screenshots/chat-lead.png)

The sales representative can communicate with the customer directly and make the final adjustments to the quotation when required.

If no changes are necessary, the quotation can proceed directly to the final document.

If changes are required, the quotation is refined and updated before generating the final PDF.

---

## 6. Final PDF

### Generated PDF

![Generated PDF](docs/screenshots/pdf-presupuesto.png)

Once the quotation is finalized, the system generates the final PDF using the updated quotation data.

This avoids manually editing the document every time information changes and reduces another repetitive part of the sales process.

---

# Where does the business value come from?

The system is mainly designed to create value in three areas.

## 1. Fewer repetitive inquiries for sales representatives

Questions that can be answered automatically do not need to consume a sales representative's time.

A sales representative only gets involved when the customer explicitly requests human assistance.

This reduces a large number of small tasks that, accumulated throughout the day, can represent a significant amount of working time.

---

## 2. Customers are pre-qualified before reaching the sales representative

Instead of having the sales representative start a conversation from scratch, the customer first receives an estimate.

If the estimate is not suitable, the process ends without using the sales representative's time.

If the customer wants to continue, they request assistance and the CRM receives the information already provided during the process.

The sales representative therefore receives a lead with context such as:

* project information;
* customer-provided data;
* project description;
* generated estimate;
* contact information.

This reduces the amount of back-and-forth required to reach an actual quotation.

---

## 3. Automated quotation generation

When the lead reaches the CRM, the information received is used to automatically populate the corresponding quotation data.

The sales representative can review the information and communicate with the customer to make any final adjustments.

If no changes are necessary, the final document can be generated.

If changes are required, the sales representative and the customer can go through a final back-and-forth process, and the quotation can be updated from the CRM.

The PDF is generated from that information, avoiding the need to manually edit the document every time a value changes.

---

# The CRM

This repository mainly contains the CRM backend responsible for managing leads coming from the different website flows.

Its main responsibilities include:

* receiving and synchronizing leads;
* managing customer information;
* managing quotations;
* loading and updating quotation data;
* generating PDFs;
* regenerating quotations after modifications;
* managing users;
* managing roles and permissions;
* assigning leads to sales representatives;
* claiming and releasing leads;
* replying to customers from the CRM.

---

# Architecture

The backend is organized using a **Hexagonal Architecture (Ports & Adapters)** approach.

The main idea is to separate application logic from concrete infrastructure implementations.

For example, the application can work against an interface such as:

```text
LeadRepository
```

without directly depending on whether the data is stored in memory or PostgreSQL.

The general structure is:

```text
src/main/java/com/crm/chatwootcrm/

├── domain/
│   └── model/
│
├── application/
│   ├── port/
│   │   ├── in/
│   │   └── out/
│   └── service/
│
├── adapter/
│   ├── in/
│   │   └── rest/
│   └── out/
│       ├── chatwoot/
│       ├── parsing/
│       ├── pdf/
│       └── persistence/
│
└── config/
```

---

# Chatwoot integration

The CRM also integrates with Chatwoot to receive and synchronize information related to conversations.

Some of the endpoints used include:

```text
POST /api/v1/chatwoot/accounts/{accountId}/conversations/{conversationId}/sync

POST /api/v1/chatwoot/webhooks/messages
```

The received information can be used to update the lead's data inside the CRM.

---

# User management

The system includes authentication and authorization to separate user responsibilities.

It includes:

* login and logout;
* BCrypt-protected passwords;
* user management;
* invitations;
* initial administrator setup;
* roles and permissions.

The roles currently used are:

```text
ADMIN
SENIOR
JUNIOR
```

Each role has different permissions within the system.

---

# Lead and quotation management

The CRM allows sales representatives to manage the commercial workflow from the panel.

Some of the main operations include:

```text
GET  /api/v1/leads
GET  /api/v1/leads/{leadId}

PUT  /api/v1/leads/{leadId}/quote

POST /api/v1/leads/{leadId}/claim
POST /api/v1/leads/{leadId}/release
POST /api/v1/leads/{leadId}/assign

POST /api/v1/leads/{leadId}/reply

GET  /api/v1/leads/{leadId}/pdf
POST /api/v1/leads/{leadId}/pdf/regenerate
```

These operations allow leads to be viewed and managed, quotation information to be modified, and quotation documents to be generated or regenerated.

---

# Persistence

The project uses PostgreSQL for data persistence.

It also includes an in-memory implementation that facilitates development and certain tests.

The separation through interfaces keeps the application logic decoupled from the concrete persistence implementation.

JSONB is used for certain structures associated with lead information.

---

# Testing

The project includes tests for different parts of the application, mainly covering:

* authentication;
* lead management;
* message processing;
* serialization;
* quotation data input.

---

# Deployment

The application is containerized using Docker and was prepared for deployment using Render.

```text
Docker
   │
   └── Spring Boot
           │
           └── PostgreSQL
```

---

# Technologies

### Backend

* Java
* Spring Boot
* Spring Security
* JDBC / JdbcTemplate
* PostgreSQL

### Integrations

* Chatwoot
* Twilio
* OpenAI API (through the n8n workflow)

### Infrastructure

* Docker
* Render
* n8n

### API

* REST
* OpenAPI / Swagger

### Architecture

* Hexagonal Architecture
* Ports & Adapters
* Separation between domain, application, and infrastructure

---

# AI-assisted development

The project was developed with the assistance of AI-based programming tools, mainly **OpenAI Codex**.

I used these tools to help with implementation, exploring alternatives, debugging, and refactoring.

The business problem, the overall system flow, and the main architectural decisions came from the actual needs of the business and the design I developed during the project.

Since I am still learning, another important part of the project was using these tools to explore technologies and software patterns that I was not yet fully familiar with.

For that reason, I consider this project an example of **AI-assisted software development**, rather than a claim that every line of code was manually written by me.

---

# Current status

The project represents a functional implementation of a solution designed around a real commercial workflow.

There are still areas that can be improved, including:

* expanding test coverage;
* improving documentation;
* adding CI/CD;
* improving observability and logging;
* further refining some backend responsibilities;
* continuing to strengthen security.

---

# About the project

This project started from a concrete need within a real company.

The main idea was to identify where the sales team was spending time on repetitive tasks and build a solution capable of automating those parts of the process.

The end goal is for the sales representative to get involved mainly when their judgment actually adds value:

> **Automation handles filtering, collecting, and preparing the information; the sales representative handles the conversation, adjustments, and closing.**

---

## Author

**Julián Morales**

Computer Engineering student at Universidad de la República, Uruguay.

Interested in backend development, software architecture, and building systems that solve real-world problems.
