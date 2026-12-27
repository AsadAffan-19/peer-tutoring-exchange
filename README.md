# Peer Tutoring Exchange

Spring Boot Lab 02 · Scaler School of Technology

A campus directory for finding a classmate to learn from. A tutor can post several offers. Each offer belongs to one existing tutor. The app has no login, so use sample contact details and keep it local.

## First run

You need a JDK (Java 17 or newer) and internet for Maven's first download. The Maven wrapper is included. In IntelliJ, open the folder containing `pom.xml`, select the JDK and open the Terminal tab.

For an immediate **read-only preview**, open `src/main/resources/static/index.html` directly in a browser. It shows fictional tutors and offers. The preview never writes to the database.

For a **working demo** without installing PostgreSQL, run this from the project folder.

```sh
./mvnw -Pdemo spring-boot:run
```

On Windows use `mvnw.cmd` in place of `./mvnw`. On macOS or Linux, if permission is denied, run `chmod +x mvnw` once.

Open [the directory](http://127.0.0.1:8080/) after the terminal says the application has started. Click **Add tutor**, then **New offer**. Alternatively, **Load sample data** writes five profiles and six offers to an empty directory. The demo uses an H2 database file in `data/`. Stop it with Ctrl+C. Restart with the same command from the same folder to keep the data.

## PostgreSQL setup (default)

PostgreSQL is a separate program. Spring Boot connects to an existing database. Hibernate creates and updates the tables inside it.

1. Start your local PostgreSQL server. If you use Homebrew on a Mac and have no server installed, the following is one setup option. The client package `libpq` alone does not run a server.

   ```sh
   brew install postgresql@17
   brew services start postgresql@17
   export PATH="$(brew --prefix postgresql@17)/bin:$PATH"
   export DB_USER="$(whoami)"
   createdb peer_tutoring
   ```

2. If you already have a PostgreSQL server, skip the preceding Homebrew commands. Use pgAdmin to create a database called `peer_tutoring` owned by your login, or run `createdb -U postgres peer_tutoring` once. Set `DB_USER` to that login. It defaults to `postgres`.
3. If your account needs a password, in macOS zsh run `read -s "DB_PASSWORD?Database password: "` and then `export DB_PASSWORD`. For IntelliJ's Run button, set the variables in the run configuration instead. Keep passwords out of Git.
4. Run `./mvnw spring-boot:run` from the same terminal or run `PeerTutoringExchangeApplication.main` in IntelliJ. Open [the app](http://127.0.0.1:8080/). An empty directory is expected because this database is separate from the demo.

In `src/main/resources/application.properties`, `DB_URL` defaults to `jdbc:postgresql://localhost:5432/peer_tutoring`. Here `localhost` is your computer, `5432` is the database port and `peer_tutoring` is the database name. Port `8080` belongs to the web app. Change `DB_URL` if your server is elsewhere. Only run one copy of the app at a time.

If the connection is refused, check that the server is running and the port matches. For a login error, check `DB_USER` and `DB_PASSWORD`. For a missing database, create it with the same name as the end of the URL.

## Follow one request in 25 minutes

**0–5 minutes.** Create Asha Rao with email `asha@example.test`, bio “Teaches Java to beginners” and tag `java`. Open [all profiles](http://127.0.0.1:8080/api/profiles) and find her generated ID. If you loaded samples, use the existing Asha.

**5–10 minutes.** Create “Java collections practice” for Asha, with “Beginner exercises on lists and maps” as the description and `collections` as the tag. Open [all offers](http://127.0.0.1:8080/api/listings). Compare the offer's `ownerId` with Asha's `id`. Each table generates its own IDs. Two equal numbers can refer to different records.

**10–20 minutes.** In `src/main/java/edu/sst/peertutoringexchange`, follow the method named `create` for an offer.

1. The browser sends JSON to `POST /api/listings`. Spring Boot starts the web server and connects the Java classes.
2. `TutoringOfferController` receives a `TutoringOfferCreateRequest`. This DTO (data transfer object) lists the fields the caller can send. `@Valid` checks required fields before calling the service.
3. `TutoringOfferService` looks up the tutor. An unknown ID gives 404. Otherwise the service builds a `TutoringOffer` entity, the Java representation of a database row.
4. `TutoringOfferRepository.save` lets JPA and Hibernate write the row. `@ManyToOne` stores the tutor reference in the `owner_id` foreign key. A second offer can use the same key.
5. The service copies the saved fields into a response DTO inside the transaction, while it can still read the tags. The browser gets HTTP 201, the generated offer ID and the owner ID.

**20–25 minutes.** Open [request 15](requests.http) and replace the offer ID placeholder with the actual number. Send that PATCH request to edit only the title. Retrieve it again. Explain why the owner and tags stay the same. Then try an unknown owner and point to the line that rejects it.

## API and data choices

Each resource has its own create, replace, patch and response Java records in `dto/`. The controllers accept request records and return response records. Only responses contain generated IDs.

- Profile writes use `name`, `email`, `bio`, and `tags`. Emails are saved in lowercase and have a unique database constraint. Keeping the same email during an edit is allowed.
- Offer writes use `title`, `description`, `tags`, and `ownerId`. The description includes the learner level, as in the lab example. The response contains the owner's ID instead of a nested profile.
- POST creates a row (201). PUT requires every editable field. PATCH changes just the supplied non-null fields. An omitted field or explicit JSON `null` on PATCH means “leave unchanged”. A supplied tag array replaces all tags. PUT and PATCH preserve the ID and return 200.
- Each tag is a separate value in `profile_tags` or `offer_tags`. Tags are trimmed, lowercased and deduplicated. Use 1–10 tags of up to 40 characters each. Commas separate tags in the UI. A full tag is matched without regard to case by the JPQL query. The browser also offers free-text search on the loaded cards.
- GET returns 200. Lists with no matches return `[]`. Missing records or owners return 404, invalid fields return 400, and duplicate email returns 409.

## Request examples

Run these on an empty database. Replace 1 with the actual ID from the first response if different.

```sh
curl -i http://127.0.0.1:8080/api/profiles -H 'Content-Type: application/json' \
  -d '{"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}'

curl -i http://127.0.0.1:8080/api/listings -H 'Content-Type: application/json' \
  -d '{"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":1}'

curl 'http://127.0.0.1:8080/api/profiles/search?tag=JaVa'
curl 'http://127.0.0.1:8080/api/listings/search?tag=Collections'
curl http://127.0.0.1:8080/api/listings/by-owner/1
```

The full [request checklist](requests.http) covers all 13 endpoints. Run the blocks in sequence with IntelliJ HTTP Client or copy them into Postman. The two create requests save the returned IDs in IntelliJ. In Postman, substitute them manually. Use a fresh email if Asha already exists.

To see the relationship in PostgreSQL, run this in the query editor.

```sql
SELECT p.name, o.title, o.owner_id
FROM tutor_profiles p
JOIN tutoring_offers o ON o.owner_id = p.id;
```

## Verification

Verified locally on December 27, 2026 with Java 24 (targeting Java 17), Spring Boot 4.1.2 and PostgreSQL 15.20.

- Ran the three Spring MockMvc integration tests in `ExchangeIT` against the separate PostgreSQL database `peer_tutoring_test`. All three passed with zero failures, zero errors and zero skipped tests. The tests exercise all 13 routes, case-insensitive tag searches, full and partial updates, response DTOs, and 400, 404 and 409 responses.
- In the main PostgreSQL database, SQL queries returned six tutor profiles and six tutoring offers. The offer with owner ID 6 matched Ayush Rao's profile, confirming the stored relationship.
- After restarting Spring Boot, `GET /api/profiles/6` returned Ayush Rao's existing profile, including his original bio and the `java` tag. This confirmed that tutor data persists across application restarts.
- The H2 alternative demo and executable JAR build were not part of the final PostgreSQL verification.

To repeat the integration tests locally, create a dedicated database and use your PostgreSQL login. For example, on a Mac:

```sh
createdb peer_tutoring_test
DB_USER="$(whoami)" DB_URL=jdbc:postgresql://localhost:5432/peer_tutoring_test ./mvnw -Dtest=ExchangeIT test
```

Create the test database only once. The test transactions roll back their records. For a manual persistence check, save a profile and offer, restart with the same configuration, and look up both IDs again.
