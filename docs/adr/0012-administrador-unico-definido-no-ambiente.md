# 0012. Administrador único, definido nas variáveis de ambiente

- **Status:** Aceito
- **Data:** 2026-12-04

## Contexto

Na versão 0.x qualquer pessoa criava conta, e cada entregador via só os próprios dados. Na gestão de frota, só uma pessoa organiza a agenda; motoristas não entram no sistema. Um cadastro público passaria a ser uma brecha: qualquer um criaria conta e veria a frota inteira.

## Decisão

1. Não existe cadastro pela API. O endpoint `POST /api/auth/registro` foi removido.
2. Na inicialização, o `AdministradorInicial` chama `ContaServico.garantirAdministrador` com `ADMIN_NOME`, `ADMIN_EMAIL` e `ADMIN_SENHA`: cria o administrador se não existir, atualiza nome e senha se mudaram e **remove qualquer outro**. A senha do `.env` é sempre a que vale. Para trocar, muda-se o `.env` e reinicia.
3. Sem `ADMIN_SENHA`, o sistema sobe com uma senha padrão de demonstração e registra um aviso no log.
4. O token JWT ganha o claim `papel = ADMIN`, e o decoder recusa tokens sem ele. Assim, tokens emitidos para entregadores na versão 0.x param de valer na hora, sem esperar expirar.
5. Os dados deixam de ter dono por usuário: as colunas `entregador_id` saem do banco.

## Alternativas consideradas

- **Tela de "primeiro acesso" que cria o administrador.** Mais amigável, mas abre uma janela em que qualquer um que chegue primeiro vira administrador.
- **Vários administradores com perfis.** Fica para quando houver mais de uma pessoa organizando a frota (roadmap).

## Consequências

- Sem tela de troca de senha: a troca é pelo `.env`, o que é aceitável para um administrador técnico, mas não para um cliente leigo.
- O backend não sobe com `ADMIN_SENHA` fora de 8 a 72 caracteres, o que evita deixar uma senha fraca sem perceber.
