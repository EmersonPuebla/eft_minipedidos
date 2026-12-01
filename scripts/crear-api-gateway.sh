#!/usr/bin/env bash
# Crea/actualiza el API Gateway HTTP API de MiniPedidos EFT.
#
# Requisitos:
#   - AWS CLI configurado con credenciales temporales del Learner Lab.
#   - Backend publico (por ejemplo Cloudflare Tunnel o EC2 con HTTPS).
#   - Keycloak publico con HTTPS.
#
# Uso:
#   BACKEND_URL="https://backend.example.com" \
#   KEYCLOAK_ISSUER="https://keycloak.example.com/realms/minipedidos" \
#   FRONTEND_ORIGIN="https://frontend.example.com" \
#   ./scripts/crear-api-gateway.sh
set -euo pipefail

: "${BACKEND_URL:?Define BACKEND_URL}"
: "${KEYCLOAK_ISSUER:?Define KEYCLOAK_ISSUER}"
: "${FRONTEND_ORIGIN:?Define FRONTEND_ORIGIN}"

STACK_NAME="${STACK_NAME:-minipedidos-eft-api}"
REGION="${AWS_REGION:-us-east-1}"
TEMPLATE="$(cd "$(dirname "$0")/.." && pwd)/infra/api-gateway-httpapi.yml"

echo "Desplegando $STACK_NAME en $REGION..."
aws cloudformation deploy \
  --region "$REGION" \
  --stack-name "$STACK_NAME" \
  --template-file "$TEMPLATE" \
  --parameter-overrides \
    BackendUrl="$BACKEND_URL" \
    KeycloakIssuer="$KEYCLOAK_ISSUER" \
    FrontendOrigin="$FRONTEND_ORIGIN" \
  --no-fail-on-empty-changeset

echo
echo "API Gateway listo:"
aws cloudformation describe-stacks \
  --region "$REGION" \
  --stack-name "$STACK_NAME" \
  --query "Stacks[0].Outputs" \
  --output table
