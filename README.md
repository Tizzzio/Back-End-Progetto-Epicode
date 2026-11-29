# TaskForge API

Backend REST per la gestione di progetti e attività.

**Stack:** Java 17, Spring Boot 3, Spring Data JPA e PostgreSQL.

## Funzionalità

TaskForge è un backend REST per organizzare progetti e attività. Permette agli utenti di collaborare, assegnare compiti, monitorarne lo stato e ricevere notifiche, con accesso protetto da JWT e ruoli differenziati. Utilizza Spring Boot e PostgreSQL e integra servizi esterni per dati dimostrativi e previsioni meteo.

- Registrazione/login con JWT e tre ruoli (`ADMIN`, `MANAGER`, `MEMBER`).
- Permessi: `ADMIN` può eliminare progetti, `MANAGER` può crearli, `MEMBER` può lavorare sulle attività.
- Solo l'amministratore può assegnare i ruoli; la registrazione pubblica crea sempre un `MEMBER`.
- Il bootstrap dell'amministratore è opzionale e usa variabili d'ambiente (mai credenziali predefinite).
- Profilo utente con immagine aggiornabile.
- Progetti, attività `FEATURE`/`BUG` (ereditarietà JPA), etichette, commenti, notifiche e snapshot meteo.
- Query con filtro, ordinamento, aggregazione per stato e ricerca combinata.
- Validazione Bean Validation e risposte di errore uniformi.
- Integrazione senza API key con JSONPlaceholder e Open-Meteo.

## Avvio

Requisiti: Java 17, Maven 3.9+, Docker.

```powershell
docker compose up -d
mvn spring-boot:run
```

Per creare il primo amministratore, impostare le variabili prima dell'avvio (PowerShell):

```powershell
$env:TASKFORGE_ADMIN_EMAIL = "admin@example.com"
$env:TASKFORGE_ADMIN_PASSWORD = "una-password-lunga-e-unica"
mvn spring-boot:run
```

La password di bootstrap deve avere almeno 12 caratteri. Al primo avvio viene creato l'account solo se l'indirizzo non esiste già. La password non viene restituita dalle API. Senza queste variabili si può registrare un membro, ma per funzioni amministrative occorre configurare un amministratore.

Variabili opzionali: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (almeno 32 caratteri), `JWT_EXPIRATION_MS`, `PORT`, `CORS_ORIGINS`, `TASKFORGE_ADMIN_EMAIL`, `TASKFORGE_ADMIN_PASSWORD`, `TASKFORGE_ADMIN_FIRST_NAME`, `TASKFORGE_ADMIN_LAST_NAME`.

## Endpoint principali

| Metodo              | Endpoint                                             | Auth                                                        |
| ------------------- | ---------------------------------------------------- | ----------------------------------------------------------- |
| POST                | `/api/auth/register`                                 | no                                                          |
| POST                | `/api/auth/login`                                    | no                                                          |
| GET/PATCH           | `/api/profile`, `/api/profile/image`                 | JWT                                                         |
| GET/POST/PUT/DELETE | `/api/projects`                                      | JWT; creazione manager/admin, eliminazione admin            |
| PUT/DELETE          | `/api/projects/{id}/members/{userId}`                | manager proprietario o admin (PUT aggiunge, DELETE rimuove) |
| GET/POST/PUT        | `/api/tasks`                                         | JWT; accesso limitato al progetto/assegnatario              |
| PATCH               | `/api/tasks/{id}/status?value=DONE`                  | JWT                                                         |
| PATCH               | `/api/tasks/{id}/labels`                             | JWT; body JSON array di ID                                  |
| GET                 | `/api/tasks/summary`                                 | JWT                                                         |
| GET/POST            | `/api/tasks/{id}/comments`                           | JWT; solo utenti con accesso al progetto                    |
| GET/POST/DELETE     | `/api/labels`                                        | lettura JWT, scrittura manager/admin, eliminazione admin    |
| GET/PATCH           | `/api/notifications`, `/api/notifications/{id}/read` | JWT; ogni utente vede solo le proprie                       |
| GET/PATCH           | `/api/users`, `/api/users/{id}/role`                 | solo admin                                                  |
| POST                | `/api/integrations/projects/{id}/weather`            | JWT                                                         |
| GET                 | `/api/integrations/demo-user`                        | JWT                                                         |

L'immagine profilo si aggiorna con `PATCH /api/profile/image` e un body JSON, per esempio:

```json
{ "url": "https://example.com/avatar.png" }
```

Per le rotte protette inviare un header `Authorization` con schema `Bearer` e il token restituito dal login. Gli errori restituiscono JSON con timestamp, stato e messaggio; dati invalidi ricevono `400`, accesso negato `403`, credenziali errate `401`, risorse inesistenti `404` e conflitti dati `409`.

Test automatici d'integrazione (database H2 isolato):

```powershell
mvn test
```

La collection Postman in `postman/TaskForge.postman_collection.json` copre le funzionalità principali. Per PostgreSQL reale, usare `docker compose up -d`.
