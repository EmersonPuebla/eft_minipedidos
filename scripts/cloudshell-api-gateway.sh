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
BACKEND_URL="${BACKEND_URL:-https://api.13-219-65-98.sslip.io}"
KEYCLOAK_ISSUER="${KEYCLOAK_ISSUER:-https://keycloak.13-219-65-98.sslip.io/realms/minipedidos}"
FRONTEND_ORIGIN="${FRONTEND_ORIGIN:-https://app.13-219-65-98.sslip.io}"
TEMPLATE_URL="${TEMPLATE_URL:-https://raw.githubusercontent.com/EmersonPuebla/eft_minipedidos/main/infra/api-gateway-httpapi.yml}"

echo "== MiniPedidos EFT / API Gateway =="
echo "Region:   $REGION"
echo "Backend:  $BACKEND_URL"
echo "Issuer:   $KEYCLOAK_ISSUER"
echo "Frontend: $FRONTEND_ORIGIN"
echo

aws sts get-caller-identity >/dev/null
curl -fsSL "${TEMPLATE_URL}?v=$(date +%s)" -o /tmp/minipedidos-api-gateway.yml

# Si el stack quedo en rollback, CloudFormation no permite actualizarlo.
ESTADO=$(aws cloudformation describe-stacks --region "$REGION" --stack-name "$STACK_NAME" \
  --query "Stacks[0].StackStatus" --output text 2>/dev/null || echo "NO_EXISTE")

if [[ "$ESTADO" == *"ROLLBACK"* ]]; then
  echo "El stack esta en $ESTADO; eliminando antes de reintentar..."
  aws cloudformation delete-stack --region "$REGION" --stack-name "$STACK_NAME"
  aws cloudformation wait stack-delete-complete --region "$REGION" --stack-name "$STACK_NAME"
  echo "Stack eliminado."
fi

echo "Desplegando CloudFormation..."
aws cloudformation deploy \
  --region "$REGION" \
  --stack-name "$STACK_NAME" \
  --template-file /tmp/minipedidos-api-gateway.yml \
  --parameter-overrides \
    BackendUrl="$BACKEND_URL" \
    KeycloakIssuer="$KEYCLOAK_ISSUER" \
    FrontendOrigin="$FRONTEND_ORIGIN" \
  --no-fail-on-empty-changeset || {
    echo
    echo "=== ERROR: eventos CREATE_FAILED ==="
    aws cloudformation describe-stack-events \
      --region "$REGION" \
      --stack-name "$STACK_NAME" \
      --query "StackEvents[?ResourceStatus=='CREATE_FAILED'].[LogicalResourceId,ResourceStatusReason]" \
      --output table || true
    exit 1
  }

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
