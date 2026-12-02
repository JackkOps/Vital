#!/usr/bin/env bash
# Smoke test depois do deploy (Trabalho U2 Parte 3).
# Uso: scripts/smoke-test.sh <url-da-aplicacao> [commit-esperado]
# 1. Espera a versao nova entrar no ar: GET /api/versao devolver o commit esperado
#    (o Render acorda o servico no plano gratuito e troca a versao so quando ela fica saudavel).
# 2. Confere rotas de cada contexto refatorado e o contrato de erro da alocacao.
set -euo pipefail

URL="${1:?informe a URL da aplicacao}"
URL="${URL%/}"
ESPERADO="${2:-}"
LIMITE_SEGUNDOS="${SMOKE_TIMEOUT:-900}"
INTERVALO=15

inicio=$(date +%s)
echo "Smoke test em $URL (commit esperado: ${ESPERADO:-qualquer})"

while true; do
  corpo=$(curl -s --max-time 20 "$URL/api/versao" || true)
  commit=$(printf '%s' "$corpo" | sed -n 's/.*"commit" *: *"\([^"]*\)".*/\1/p')
  if [ -n "$commit" ]; then
    if [ -z "$ESPERADO" ] || [ "$commit" = "$ESPERADO" ]; then
      echo "Versao no ar: $commit"
      break
    fi
    if [ "$commit" = "desconhecida" ]; then
      echo "AVISO: a aplicacao nao informa o commit (RENDER_GIT_COMMIT ausente); seguindo sem conferir a versao."
      break
    fi
    echo "Ainda no ar: $commit; aguardando $ESPERADO..."
  else
    echo "Aplicacao ainda nao respondeu /api/versao; aguardando..."
  fi
  if [ $(( $(date +%s) - inicio )) -ge "$LIMITE_SEGUNDOS" ]; then
    echo "FALHA: a versao esperada nao entrou no ar em ${LIMITE_SEGUNDOS}s"
    exit 1
  fi
  sleep "$INTERVALO"
done

falhas=0
confere() {
  local descricao="$1" metodo="$2" caminho="$3" esperado="$4" trecho="${5:-}"
  local saida status
  saida=$(curl -s --max-time 30 -X "$metodo" -w '\n%{http_code}' "$URL$caminho" || true)
  status=$(printf '%s' "$saida" | tail -n1)
  if [ "$status" != "$esperado" ]; then
    echo "FALHOU  $descricao: HTTP $status (esperado $esperado)"
    falhas=$((falhas + 1))
  elif [ -n "$trecho" ] && ! printf '%s' "$saida" | grep -q "$trecho"; then
    echo "FALHOU  $descricao: resposta sem \"$trecho\""
    falhas=$((falhas + 1))
  else
    echo "ok      $descricao"
  fi
}

confere "Estoque: lista de bolsas"              GET  /api/bolsas                         200
confere "Estoque: alertas de validade"          GET  /api/validade/alertas               200
confere "Atendimento: fila de requisicoes"      GET  /api/solicitacoes/fila              200
confere "Atendimento: alocar em requisicao inexistente" \
                                                POST /api/alocacoes/solicitacoes/999999999/alocar 404 "Solicitação não encontrada"
confere "Logistica: rede de distribuicao"       GET  /api/rotas/rede                     200
confere "Cadeia fria: remessas"                 GET  /api/remessas                       200
confere "Indicadores: painel"                   GET  /api/indicadores                    200

if [ "$falhas" -gt 0 ]; then
  echo "Smoke test falhou em $falhas verificacao(oes)."
  exit 1
fi
echo "Smoke test passou."
