package br.com.rotacerta.compartilhado.seguranca;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Injeta no parâmetro do controller o UUID do entregador autenticado, lido da claim {@code sub} do JWT.
 *
 * <pre>{@code
 * @GetMapping
 * List<VeiculoResponse> listar(@IdEntregador UUID entregadorId) { ... }
 * }</pre>
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface IdEntregador {
}
