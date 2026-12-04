package br.com.rotacerta.compartilhado.seguranca;

import br.com.rotacerta.conta.aplicacao.TokenEmitido;
import br.com.rotacerta.conta.aplicacao.porta.GeradorDeToken;
import br.com.rotacerta.conta.dominio.Administrador;
import java.time.Clock;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Adaptador da porta {@link GeradorDeToken}: emite JWT HS256 com o {@link JwtEncoder} do Spring Security. */
@Component
public class GeradorDeTokenJwt implements GeradorDeToken {

    private final JwtEncoder encoder;
    private final PropriedadesJwt propriedades;
    private final Clock relogio;

    public GeradorDeTokenJwt(JwtEncoder encoder, PropriedadesJwt propriedades, Clock relogio) {
        this.encoder = encoder;
        this.propriedades = propriedades;
        this.relogio = relogio;
    }

    @Override
    public TokenEmitido gerar(Administrador administrador) {
        Instant agora = relogio.instant();
        Instant expiraEm = agora.plus(propriedades.expiracao());

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(propriedades.emissor())
                .subject(administrador.id().toString())
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .claim("nome", administrador.nome())
                .claim(ConfiguracaoSeguranca.CLAIM_PAPEL, ConfiguracaoSeguranca.PAPEL_ADMINISTRADOR)
                .build();

        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
        return new TokenEmitido(token, expiraEm);
    }
}
