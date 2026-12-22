# My Multimedia Manager — backend

Backend aplikacji My Multimedia Manager: listy książek, filmów i gier użytkownika. Spring Boot 4 (Java 25) działa jako AWS Lambda za API Gateway. Dane są w DynamoDB, a użytkownicy w Cognito.

Frontend: osobne repozytorium `my-mutlimedia-manager-front` (React + Vite, hostowany na AWS Amplify).

## Architektura

```
Przeglądarka ──ID token──▶ API Gateway (authorizer Cognito) ──▶ Lambda (Spring Boot) ──▶ DynamoDB
                                                                     │
                                                                     ├─▶ Cognito (klucze publiczne do weryfikacji tokenów)
                                                                     ├─▶ Secrets Manager (prod/admin/data)
                                                                     └─▶ lubimyczytac.pl, filmweb.pl, gry-online.pl (pobieranie danych produktów)
```

- Całą infrastrukturę opisuje `template.yaml` (AWS SAM): API, Lambdę, pulę Cognito, tabele DynamoDB i uprawnienia IAM.
- Token jest sprawdzany dwa razy: przez authorizer w API Gateway i w samym backendzie (`JwtTokenDecoder`). Backend sprawdza podpis, pulę, klienta aplikacji, typ tokena i ważność.

## Zmienne środowiskowe

| Zmienna | Wymagana | Opis |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | tak | Profil Springa. Wyznacza nazwy tabel DynamoDB: `mmm_<profil>_Users` itd. Na AWS: `prod`. |
| `COGNITO_USER_POOL_ID` | tak | ID puli użytkowników Cognito, np. `eu-central-1_AbCdEf123`. Służy do sprawdzenia wystawcy tokena i pobrania kluczy publicznych. |
| `COGNITO_CLIENT_ID` | tak | ID klienta aplikacji (App client) w tej puli. Backend akceptuje tylko tokeny wystawione dla tego klienta. |
| `APPLICATION_CORS_ALLOWED_ORIGINS` | nie | Adresy frontendu, które mogą wywoływać API, rozdzielone przecinkami. Domyślnie `http://localhost:3000`. Na AWS: `https://www.my-multimedia-manager.com`. |

Na AWS wszystkie te zmienne ustawia `template.yaml`. `COGNITO_USER_POOL_ID` i `COGNITO_CLIENT_ID` są brane z zasobów zdefiniowanych w tym samym szablonie, więc nie trzeba ich nigdzie wpisywać ręcznie.

**Bez `COGNITO_USER_POOL_ID` i `COGNITO_CLIENT_ID` aplikacja się uruchomi, ale odrzuci każdy token (401).** W logu pojawi się wtedy:

```
Cognito user pool id or client id is not set, every token will be rejected
```

Wartości znajdziesz w AWS Console → Cognito → User pools → pula „MyMultimediaManagerUserPool” (User pool ID) → App clients (Client ID). Są to te same wartości co `VITE_USER_POOL_ID` i `VITE_CLIENT_ID` w pliku `.env.local` frontendu.

## Uruchomienie lokalne

Wymagania: JDK 25, Maven, dostęp do AWS (region `eu-central-1`) z uprawnieniami do tabel DynamoDB i sekretu `prod/admin/data`. Dane logowania AWS są brane ze standardowego łańcucha SDK, np. `~/.aws/credentials` albo `aws sso login`.

1. Ustaw zmienne środowiskowe, w terminalu albo w IntelliJ: Run configuration → Environment variables.

   ```bash
   export SPRING_PROFILES_ACTIVE=prod
   ```

   ```bash
   export COGNITO_USER_POOL_ID=<User pool ID>
   ```

   ```bash
   export COGNITO_CLIENT_ID=<Client ID>
   ```

2. Uruchom klasę `wrzesniak.rafal.my.multimedia.manager.MyMultimediaManagerApplication`. Backend nasłuchuje na `http://localhost:8080`.
3. Uruchom frontend (`yarn start`, port 3000). Bez ustawionego `VITE_API_URL` wywołuje on `http://localhost:8080`.

> **Uwaga:** w `template.yaml` istnieją tylko tabele `mmm_prod_*`, więc lokalnie z profilem `prod` pracujesz na **produkcyjnych danych**.

## Testy

```bash
mvn test
```

Testy nie potrzebują dostępu do AWS ani prawdziwego Cognito. Tokeny w testach są podpisywane kluczem generowanym w teście.

## CI/CD

| Workflow | Kiedy | Co robi |
|---|---|---|
| `.github/workflows/sam-pipeline.yml` | push na `master` | `sam build` i `sam deploy` stosu `sam-my-multimedia-manager`. Do AWS loguje się przez OIDC (rola `GitHubDeployRole`), bez kluczy w sekretach. |
| `.github/workflows/test-cron-job.yml` | każdy pull request do `master`, codziennie w nocy, ręcznie | `mvn clean test` |

Dependabot (`.github/dependabot.yml`) raz na kwartał otwiera pull requesty z aktualizacjami zależności Mavena i akcji GitHuba.

Merge do `master` od razu wdraża zmiany na produkcję, więc przed merge'em sprawdź, czy testy na pull requeście przeszły.
