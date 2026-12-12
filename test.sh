#!/usr/bin/env bash
# Test complet de l'API : bash test.sh
URL=http://localhost:8081/api/auth
JAR=$(mktemp)
trap 'rm -f "$JAR"' EXIT
BODY='{"email":"ali@test.com","password":"MotDePasseTresLong1"}'

token() { awk '$6=="XSRF-TOKEN" {print $7}' "$JAR"; }
call()  { curl -s -o /dev/null -w '%{http_code}' -c "$JAR" -b "$JAR" "$@"; }
check() { if [ "$2" = "$3" ]; then echo "OK     $1 ($3)"; else echo "ECHEC  $1 : attendu $2, recu $3"; exit 1; fi; }
post()  { call -X POST -H "X-XSRF-TOKEN: $(token)" -H "Content-Type: application/json" "$@"; }

check "csrf"        200 "$(call $URL/csrf)"
check "inscription" 202 "$(post -d "$BODY" $URL/register)"
check "connexion"   200 "$(post -d "$BODY" $URL/login)"
check "profil"      200 "$(call $URL/me)"
call $URL/csrf >/dev/null
check "deconnexion" 204 "$(post $URL/logout)"
check "apres sortie" 401 "$(call $URL/me)"
