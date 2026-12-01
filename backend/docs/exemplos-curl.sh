#!/usr/bin/env bash
# Fluxo JWT completo: login -> rotas protegidas -> refresh -> logout.
# Uso:  BASE=http://localhost:8080 ./docs/exemplos-curl.sh email@exemplo.com 'SuaSenha#123'
set -euo pipefail

BASE="${BASE:-http://localhost:8080}"
EMAIL="${1:?informe o email}"
SENHA="${2:?informe a senha}"
campo() { sed -E "s/.*\"$1\":\"([^\"]+)\".*/\1/"; }

echo "1) Login: devolve access token (JWT) e refresh token"
RESP=$(curl -s -X POST "$BASE/auth/login" -H "Content-Type: application/json" \
  -d "{\"email\":\"$EMAIL\",\"senha\":\"$SENHA\"}")
ACCESS=$(echo "$RESP" | campo accessToken)
REFRESH=$(echo "$RESP" | campo refreshToken)
if [[ "$ACCESS" == *"{"* ]]; then echo "Falha no login: $RESP"; exit 1; fi
echo "   access token: ${ACCESS:0:30}...  (JWT: cabeçalho.dados.assinatura)"

AUTH=(-H "Authorization: Bearer $ACCESS")
echo; echo "2) Quem sou eu?";            curl -s "${AUTH[@]}" "$BASE/auth/me"; echo
echo; echo "3) Provas visíveis p/ mim";  curl -s "${AUTH[@]}" "$BASE/provas"; echo
echo; echo "4) Sem token deve dar 401:"; curl -s -w "\nHTTP %{http_code}\n" "$BASE/provas"

echo; echo "5) Renovar: troca o refresh token por um par novo (o antigo é revogado)"
NOVO=$(curl -s -X POST "$BASE/auth/refresh" -H "Content-Type: application/json" -d "{\"refreshToken\":\"$REFRESH\"}")
echo "$NOVO" | cut -c1-120
REFRESH2=$(echo "$NOVO" | campo refreshToken)

echo; echo "6) Reusar o refresh antigo deve dar 401 (e derruba os tokens do usuário):"
curl -s -w "\nHTTP %{http_code}\n" -X POST "$BASE/auth/refresh" -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH\"}"

echo; echo "7) Logout revoga o refresh token"
curl -s -X POST "$BASE/auth/logout" -H "Content-Type: application/json" -d "{\"refreshToken\":\"$REFRESH2\"}"; echo
