package br.com.rotacerta.compartilhado.seguranca;

import br.com.rotacerta.conta.aplicacao.porta.CodificadorDeSenha;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Adaptador da porta {@link CodificadorDeSenha} usando o {@link PasswordEncoder} (BCrypt) do Spring Security. */
@Component
public class CodificadorDeSenhaBCrypt implements CodificadorDeSenha {

    private final PasswordEncoder passwordEncoder;

    public CodificadorDeSenhaBCrypt(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public String codificar(String senha) {
        return passwordEncoder.encode(senha);
    }

    @Override
    public boolean confere(String senha, String hash) {
        return passwordEncoder.matches(senha, hash);
    }
}
