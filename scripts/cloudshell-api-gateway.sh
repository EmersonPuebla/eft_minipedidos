#!/usr/bin/env bash
# Crea el API Gateway HTTP API de MiniPedidos EFT desde AWS CloudShell.
#
# Uso normal (usa las URLs actuales de la demo):
#   curl -fsSL https://raw.githubusercontent.com/EmersonPuebla/eft_minipedidos/main/scripts/cloudshell-api-gateway.sh | bash
#
# Uso con otras URLs:
#   BACKEND_URL=... KEYCLOAK_ISSUER=... FRONTEND_ORIGIN=... \
#     curl -fsSL .../cloudshell-api-gateway.sh | bash
#
# Requiere una sesion activa de AWS CloudShell en us-east-1.
set -euo pipefail

REGION="${AWS_REGION:-us-east-1}"
STACK_NAME="${STACK_NAME:-minipedidos-eft-api}"
BACKEND_URL="${BACKEND_URL:-https://currency-finance-downtown-wyoming.trycloudflare.com}"
KEYCLOAK_ISSUER="${KEYCLOAK_ISSUER:-https://remarkable-dolls-breakdown-cluster.trycloudflare.com/realms/minipedidos}"
FRONTEND_ORIGIN="${FRONTEND_ORIGIN:-https://currency-finance-downtown-wyoming.trycloudflare.com}"
TEMPLATE_URL="${TEMPLATE_URL:-https://raw.githubusercontent.com/EmersonPuebla/eft_minipedidos/main/infra/api-gateway-httpapi.yml}"

echo "== MiniPedidos EFT / API Gateway =="
echo "Region:   $REGION"
echo "Backend:  $BACKEND_URL"
echo "Issuer:   $KEYCLOAK_ISSUER"
echo "Frontend: $FRONTEND_ORIGIN"
echo

aws sts get-caller-identity >/dev/null
curl -fsSL "$TEMPLATE_URL" -o /tmp/minipedidos-api-gateway.yml

echo "Desplegando CloudFormation..."
aws cloudformation deploy \
  --region "$REGION" \
  --stack-name "$STACK_NAME" \
  --template-file /tmp/minipedidos-api-gateway.yml \
  --parameter-overrides \
    BackendUrl="$BACKEND_URL" \
    KeycloakIssuer="$KEYCLOAK_ISSUER" \
    FrontendOrigin="$FRONTEND_ORIGIN" \
  --no-fail-on-empty-changeset

API_URL=$(aws cloudformation describe-stacks \
  --region "$REGION" \
  --stack-name "$STACK_NAME" \
  --query "Stacks[0].Outputs[?OutputKey=='ApiUrl'].OutputValue" \
  --output text)

echo
echo "=============================================="
echo "API GATEWAY LISTO"
echo "API_URL=$API_URL"
echo "=============================================="
echo
echo "Prueba rapida:"
echo "curl -i $API_URL/api/salud"
