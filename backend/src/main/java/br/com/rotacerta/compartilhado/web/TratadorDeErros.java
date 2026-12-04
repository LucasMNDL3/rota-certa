package br.com.rotacerta.compartilhado.web;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.compartilhado.excecao.ConflitoDeAgendaException;
import br.com.rotacerta.compartilhado.excecao.ConflitoException;
import br.com.rotacerta.compartilhado.excecao.CredenciaisInvalidasException;
import br.com.rotacerta.compartilhado.excecao.RecursoNaoEncontradoException;
import br.com.rotacerta.compartilhado.excecao.ServicoExternoIndisponivelException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte exceções em respostas no formato Problem Details (RFC 9457).
 * Tabela completa de exceções e status em docs/arquitetura.md, seção 3.6.
 */
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);

    /**
     * Restrições do banco e a mensagem para cada uma. A aplicação confere essas regras antes de salvar;
     * o banco é a última barreira quando duas pessoas salvam ao mesmo tempo (ADR 0011).
     */
    private static final Map<String, String> RESTRICOES = Map.of(
            "ex_viagem_veiculo_sem_choque", "O veículo já está em uso nesse horário.",
            "ex_viagem_motorista_sem_choque", "O motorista já tem uma viagem nesse horário.",
            "ex_afastamento_sem_sobreposicao", "O motorista já tem um afastamento nesse período.",
            "uk_veiculo_prefixo", "Já existe um veículo com esse prefixo.",
            "uk_passageiro_documento", "Já existe um passageiro com esse documento.",
            "uk_viagem_portaria", "Já existe uma viagem com essa portaria.");

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> erros = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(erro -> erros.putIfAbsent(erro.getField(), erro.getDefaultMessage()));

        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "Um ou mais campos estão inválidos.");
        problema.setProperty("erros", erros);
        return ResponseEntity.badRequest().body(problema);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Requisição inválida",
                "O corpo da requisição está mal formatado ou contém valores inválidos."));
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    ProblemDetail credenciaisInvalidas(CredenciaisInvalidasException ex) {
        return problema(HttpStatus.UNAUTHORIZED, "Não autorizado", ex.getMessage());
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ProblemDetail naoEncontrado(RecursoNaoEncontradoException ex) {
        return problema(HttpStatus.NOT_FOUND, "Não encontrado", ex.getMessage());
    }

    @ExceptionHandler(ConflitoException.class)
    ProblemDetail conflito(ConflitoException ex) {
        return problema(HttpStatus.CONFLICT, "Conflito", ex.getMessage());
    }

    @ExceptionHandler(ConflitoDeAgendaException.class)
    ProblemDetail choqueDeHorario(ConflitoDeAgendaException ex) {
        ProblemDetail problema = problema(HttpStatus.CONFLICT, "Choque de horário", ex.getMessage());
        problema.setProperty("choques", ex.choques());
        return problema;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail integridade(DataIntegrityViolationException ex) {
        String causa = String.valueOf(ex.getMostSpecificCause().getMessage());
        log.warn("Violação de integridade no banco: {}", causa);
        String minusculo = causa.toLowerCase(Locale.ROOT);
        String mensagem = RESTRICOES.entrySet().stream()
                .filter(restricao -> minusculo.contains(restricao.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("A operação conflita com um registro existente.");
        return problema(HttpStatus.CONFLICT, "Conflito", mensagem);
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    ProblemDetail regraDeNegocio(RegraDeNegocioException ex) {
        return problema(HttpStatus.UNPROCESSABLE_ENTITY, "Regra de negócio violada", ex.getMessage());
    }

    @ExceptionHandler(ServicoExternoIndisponivelException.class)
    ProblemDetail servicoExterno(ServicoExternoIndisponivelException ex) {
        log.warn("Serviço externo indisponível: {}", ex.getMessage(), ex.getCause());
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "Serviço indisponível", ex.getMessage());
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        return problema;
    }
}
