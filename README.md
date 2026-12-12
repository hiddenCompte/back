# secure-auth (Spring Boot + Spring Security + MySQL + Docker)

## Demarrer
    docker compose up -d --build
    docker compose ps -a

## Tester
    bash test.sh

API : http://localhost:8081  (MySQL : port 3307 sur la machine)

## Postman
GET  /api/auth/csrf       (a appeler en premier, et avant logout)
POST /api/auth/register   {"email":"ali@test.com","password":"MotDePasseTresLong1"}
POST /api/auth/login      meme corps
GET  /api/auth/me
POST /api/auth/logout
Chaque POST exige l'en-tete X-XSRF-TOKEN = valeur du cookie XSRF-TOKEN.

## En cas d'erreur
    docker compose logs --tail=80 app

## Arreter
    docker compose down

## Avant la production
HTTPS et COOKIE_SECURE=true, mots de passe forts dans .env, limitation de debit,
verification d'email, mot de passe oublie, MFA, tests d'integration.
