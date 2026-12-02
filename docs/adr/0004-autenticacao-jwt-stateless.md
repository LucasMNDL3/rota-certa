# 0004. Autenticação stateless com JWT via OAuth2 Resource Server

- **Status:** Aceito
- **Data:** 2026-12-02

## Contexto

A API é consumida por uma SPA e, no futuro, talvez por um app mobile. Ela deve escalar horizontalmente sem sessão compartilhada. Muitos tutoriais implementam JWT com um `OncePerRequestFilter` escrito à mão e a biblioteca `jjwt`, o que duplica o que o Spring Security já oferece e costuma ter falhas sutis (validação de expiração, mensagens de erro, tratamento de token malformado).

## Decisão

- O backend **emite** tokens com o `JwtEncoder` (Nimbus) do Spring Security, assinados com HMAC-SHA256 e uma chave secreta de no mínimo 256 bits (`JWT_SECRET`).
- O backend **valida** tokens com o suporte nativo de **OAuth2 Resource Server** (`.oauth2ResourceServer(jwt)`), sem filtro customizado.
- Claims: `sub` = UUID do entregador, `iss` = `rotacerta`, `exp`, e `nome` para exibição.
- Os controllers recebem o id do entregador por `@IdEntregador UUID`, resolvido a partir do token. Nenhum controller lê o `SecurityContext` diretamente.
- Senhas com `BCryptPasswordEncoder`.

## Alternativas consideradas

- **Sessão com cookie.** Simples para SPA na mesma origem, mas exige proteção CSRF e sessão compartilhada para escalar.
- **Filtro manual + jjwt.** Funciona, mas é mais código para manter e testar.
- **Servidor de autorização dedicado (Keycloak, Spring Authorization Server).** Correto para vários clientes e login social, mas é excessivo para este escopo.

## Consequências

- Sem refresh token na primeira versão: o token expira (padrão de 8 horas, uma jornada de trabalho) e o usuário faz login de novo. Refresh token está no roadmap.
- O frontend guarda o token no `localStorage`. É vulnerável a XSS, risco mitigado por não renderizar HTML vindo do usuário. A alternativa com cookie `HttpOnly` está no roadmap.
- Trocar para chaves assimétricas (RS256) ou para um servidor de autorização externo é configuração, sem impacto nos controllers.
