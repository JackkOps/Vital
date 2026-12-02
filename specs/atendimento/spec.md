# Spec · Atendimento · Alocação de bolsas a uma requisição

Contexto: **Atendimento** (core). Agregado: `Requisicao`. Plano de origem: [docs/arquitetura](../../docs/arquitetura/README.md) (Parte 2).

Esta spec foi escrita antes do código da Parte 3. Os testes do domínio e o cenário Gherkin são a forma executável dela.

## Objetivo

Marina, operadora do banco de sangue, aloca bolsas a uma requisição hospitalar. O sistema só pode alocar bolsas compatíveis, na quantidade pedida, sempre a que vence primeiro entre as que ainda têm a validade mínima.

## Linguagem (termos do glossário usados no código)

| Termo | Classe | Contexto |
|---|---|---|
| Requisição | `Requisicao` (raiz do agregado) | Atendimento |
| Alocação | `Alocacao` (entidade dentro do agregado) | Atendimento |
| Bolsa candidata | `BolsaCandidata` (objeto de valor) | Atendimento |
| Quantidade | `Quantidade` (objeto de valor, 1 a 10) | Atendimento |
| Nível de urgência | `NivelUrgencia` | Atendimento |
| Status da requisição | `StatusRequisicao` | Atendimento |
| Seleção FEFO | `SeletorFefo` (serviço de domínio) | Atendimento |
| Tipo sanguíneo | `TipoSanguineo` (shared kernel) | Estoque e Atendimento |
| Componente | `TipoComponente` (shared kernel) | Estoque e Atendimento |
| Validade | `Validade` (objeto de valor) | Estoque |
| Requisição atendida | `RequisicaoAtendida` (evento de domínio) | Atendimento → Logística |

## Invariantes

| Id | Regra | Onde é garantida |
|---|---|---|
| I1 | A quantidade pedida vai de 1 a 10 bolsas. | Construtor de `Quantidade` |
| I2 | A requisição nunca recebe mais alocações que a quantidade pedida. | `Requisicao.alocar` |
| I3 | Só entra bolsa do mesmo componente e com tipo sanguíneo compatível (ABO/Rh). | `Requisicao.alocar` + `TipoSanguineo.podeReceberDe` |
| I4 | Só entra bolsa que ainda tem a validade mínima (vence depois de hoje + margem). | `Requisicao.alocar` + `Validade` |
| I5 | Requisição cancelada não recebe bolsas; atendida não recebe mais. Transições: PENDENTE → EM_ATENDIMENTO → ATENDIDA; PENDENTE ou EM_ATENDIMENTO → CANCELADA. | `Requisicao` |
| I6 | A mesma bolsa não é alocada duas vezes na mesma requisição. | `Requisicao.alocar` |

## Comportamento

1. `alocar(bolsa, validadeMinima)` grava a alocação. A primeira leva a requisição para EM_ATENDIMENTO; a que completa a quantidade leva para ATENDIDA, registra `atendidaEm` e gera o evento `RequisicaoAtendida`.
2. `cancelarAlocacao(bolsaId)` desfaz uma alocação. Se a requisição estava ATENDIDA, volta para EM_ATENDIMENTO e `atendidaEm` é limpo.
3. `cancelar()` só vale para PENDENTE ou EM_ATENDIMENTO. A requisição vira CANCELADA e devolve as bolsas que estavam alocadas, para o Estoque liberar.
4. `iniciarAtendimento()` tira a requisição da fila: PENDENTE → EM_ATENDIMENTO.
5. `SeletorFefo.escolher(candidatas, requisicao, validadeMinima)` devolve a candidata aceita pelo agregado que vence primeiro.

## Mensagens (contrato atual da API, mantido)

- I2/I5 (atendida): `Solicitação já recebeu a quantidade de bolsas pedida`
- I5 (cancelada): `Solicitação cancelada não recebe bolsas`
- Cancelar duas vezes: `Solicitação já está cancelada`
- Cancelar atendida: `Solicitação já atendida não pode ser cancelada`
- Cancelar alocação que não existe: `Bolsa não está alocada`

## Fora do escopo desta entrega

- Outbox transacional para os eventos (ADR 0002): os eventos são publicados em processo, depois do commit.
- Reescrever cadastro, edição e exclusão de requisição: continuam como CRUD sobre o modelo de persistência.

## Critérios de aceite

- Testes unitários do agregado e dos objetos de valor, sem Spring e sem banco, cobrindo I1 a I6.
- O cenário de `docs/arquitetura/bdd/alocacao-requisicao.feature` roda no Cucumber e passa.
- A esteira roda os testes em todo push e um teste vermelho impede o deploy.
