#!/usr/bin/env bash
# Prepara la EC2 de MiniPedidos EFT para HTTPS con Caddy:
# - abre 80 y 443 en el Security Group;
# - elimina el stack fallido de API Gateway si existe.
#
# Uso en AWS CloudShell (us-east-1):
#   curl -fsSL https://raw.githubusercontent.com/EmersonPuebla/eft_minipedidos/main/scripts/cloudshell-preparar-https.sh | bash
set -euo pipefail

REGION="${AWS_REGION:-us-east-1}"
IP_PUBLICA="${IP_PUBLICA:-13.219.65.98}"
STACK_NAME="${STACK_NAME:-minipedidos-eft-api}"

echo "== Preparando HTTPS para la EC2 $IP_PUBLICA =="

INSTANCE_ID=$(aws ec2 describe-instances \
  --region "$REGION" \
  --filters "Name=ip-address,Values=$IP_PUBLICA" \
  --query "Reservations[0].Instances[0].InstanceId" \
  --output text)

if [ -z "$INSTANCE_ID" ] || [ "$INSTANCE_ID" = "None" ]; then
  echo "ERROR: no encontre la instancia con IP $IP_PUBLICA" >&2
  exit 1
fi

SG_ID=$(aws ec2 describe-instances \
  --region "$REGION" \
  --instance-ids "$INSTANCE_ID" \
  --query "Reservations[0].Instances[0].SecurityGroups[0].GroupId" \
  --output text)

echo "Instancia: $INSTANCE_ID"
echo "Security Group: $SG_ID"

for PUERTO in 80 443; do
  echo "Abriendo TCP $PUERTO..."
  aws ec2 authorize-security-group-ingress \
    --region "$REGION" \
    --group-id "$SG_ID" \
    --protocol tcp \
    --port "$PUERTO" \
    --cidr 0.0.0.0/0 >/dev/null 2>&1 || \
    echo "  (ya estaba abierto o no se pudo abrir; continuando)"
done

echo
echo "Puertos actuales:"
aws ec2 describe-security-groups \
  --region "$REGION" \
  --group-ids "$SG_ID" \
  --query "SecurityGroups[0].IpPermissions[?FromPort==\`80\` || FromPort==\`443\`].[FromPort,ToPort,IpRanges[0].CidrIp]" \
  --output table

echo
if aws cloudformation describe-stacks --region "$REGION" --stack-name "$STACK_NAME" >/dev/null 2>&1; then
  echo "Eliminando stack fallido $STACK_NAME..."
  aws cloudformation delete-stack --region "$REGION" --stack-name "$STACK_NAME"
  aws cloudformation wait stack-delete-complete --region "$REGION" --stack-name "$STACK_NAME"
  echo "Stack eliminado."
else
  echo "No existe el stack $STACK_NAME; nada que eliminar."
fi

echo
echo "=============================================="
echo "LISTO: puertos 80/443 abiertos y stack limpio."
echo "=============================================="
