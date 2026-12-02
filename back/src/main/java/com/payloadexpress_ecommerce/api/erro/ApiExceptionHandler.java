package com.payloadexpress_ecommerce.api.erro;

import java.time.Instant;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.payloadexpress_ecommerce.api.dto.ErroResponse;
import com.payloadexpress_ecommerce.excecao.ECommerceException;
import com.payloadexpress_ecommerce.servico.CredenciaisInvalidasException;
import com.payloadexpress_ecommerce.servico.RecursoDuplicadoException;
import com.payloadexpress_ecommerce.servico.RecursoNaoEncontradoException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(CredenciaisInvalidasException.class)
    ResponseEntity<ErroResponse> credenciaisInvalidas(CredenciaisInvalidasException e, HttpServletRequest r) {
        return erro(HttpStatus.UNAUTHORIZED, e.getMessage(), r);
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ResponseEntity<ErroResponse> naoEncontrado(RuntimeException e, HttpServletRequest r) {
        return erro(HttpStatus.NOT_FOUND, e.getMessage(), r);
    }

    @ExceptionHandler({RecursoDuplicadoException.class, DataIntegrityViolationException.class})
    ResponseEntity<ErroResponse> conflito(Exception e, HttpServletRequest r) {
        String mensagem = e instanceof RecursoDuplicadoException ? e.getMessage() : "A operação viola uma regra de integridade dos dados.";
        return erro(HttpStatus.CONFLICT, mensagem, r);
    }

    @ExceptionHandler(ECommerceException.class)
    ResponseEntity<ErroResponse> regraDeNegocio(ECommerceException e, HttpServletRequest r) {
        return erro(HttpStatus.CONFLICT, e.getMessage(), r);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ErroResponse> requisicaoInvalida(IllegalArgumentException e, HttpServletRequest r) {
        return erro(HttpStatus.BAD_REQUEST, e.getMessage(), r);
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<ErroResponse> estadoInvalido(IllegalStateException e, HttpServletRequest r) {
        return erro(HttpStatus.CONFLICT, e.getMessage(), r);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErroResponse> validacao(MethodArgumentNotValidException e, HttpServletRequest r) {
        String mensagem = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).distinct().collect(Collectors.joining("; "));
        return erro(HttpStatus.BAD_REQUEST, mensagem, r);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErroResponse> jsonInvalido(HttpMessageNotReadableException e, HttpServletRequest r) {
        return erro(HttpStatus.BAD_REQUEST, "O corpo JSON está ausente ou malformado.", r);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    ResponseEntity<ErroResponse> rotaInexistente(NoHandlerFoundException e, HttpServletRequest r) {
        return erro(HttpStatus.NOT_FOUND, "Endpoint não encontrado.", r);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErroResponse> metodoNaoPermitido(HttpRequestMethodNotSupportedException e, HttpServletRequest r) {
        return erro(HttpStatus.METHOD_NOT_ALLOWED, "Verbo HTTP não permitido para este endpoint.", r);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErroResponse> falhaInterna(Exception e, HttpServletRequest r) {
        return erro(HttpStatus.INTERNAL_SERVER_ERROR, "Falha interna ao processar a solicitação.", r);
    }

    private ResponseEntity<ErroResponse> erro(HttpStatus status, String mensagem, HttpServletRequest request) {
        return ResponseEntity.status(status).body(new ErroResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), mensagem, request.getRequestURI()));
    }
}
