#!/usr/bin/env bash
# Abre los puertos necesarios para la demo EFT en la EC2 actual.
# Uso en CloudShell:
#   curl -fsSL https://raw.githubusercontent.com/EmersonPuebla/eft_minipedidos/main/scripts/cloudshell-preparar-nueva-ip.sh | bash
set -euo pipefail

REGION="${AWS_REGION:-us-east-1}"
IP_PUBLICA="${IP_PUBLICA:-54.147.214.36}"
SSH_CIDR="${SSH_CIDR:-45.176.119.74/32}"

echo "== Abriendo puertos para $IP_PUBLICA =="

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

abrir() {
  local puerto="$1" cidr="$2"
  aws ec2 authorize-security-group-ingress \
    --region "$REGION" \
    --group-id "$SG_ID" \
    --protocol tcp \
    --port "$puerto" \
    --cidr "$cidr" >/dev/null 2>&1 && echo "  abierto $puerto para $cidr" \
    || echo "  $puerto ya estaba abierto o no se pudo abrir"
}

abrir 22 "$SSH_CIDR"
for PUERTO in 80 443 8080 8081 15672; do
  abrir "$PUERTO" "0.0.0.0/0"
done

echo
echo "Listo. Puertos abiertos."
echo "SSH: ssh -i minipedidos-p3-key-1796081556.pem ubuntu@$IP_PUBLICA"
