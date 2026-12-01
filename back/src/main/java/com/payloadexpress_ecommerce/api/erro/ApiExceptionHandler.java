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
import com.payloadexpress_ecommerce.servico.RecursoDuplicadoException;
import com.payloadexpress_ecommerce.servico.RecursoNaoEncontradoException;

@RestControllerAdvice
public class ApiExceptionHandler {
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

    @ExceptionHandler({NoHandlerFoundException.class, org.springframework.web.servlet.resource.NoResourceFoundException.class})
    ResponseEntity<ErroResponse> rotaInexistente(Exception e, HttpServletRequest r) {
        return erro(HttpStatus.NOT_FOUND, "Endpoint não encontrado.", r);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErroResponse> metodoNaoPermitido(HttpRequestMethodNotSupportedException e, HttpServletRequest r) {
        return erro(HttpStatus.METHOD_NOT_ALLOWED, "Verbo HTTP não permitido para este endpoint.", r);
    }

    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    ResponseEntity<ErroResponse> autenticacao(Exception e, HttpServletRequest r) {
        return erro(HttpStatus.UNAUTHORIZED, "Credenciais inválidas ou sessão expirada.", r);
    }
    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    ResponseEntity<ErroResponse> proibido(Exception e, HttpServletRequest r) {
        return erro(HttpStatus.FORBIDDEN, "Acesso não permitido.", r);
    }
    @ExceptionHandler(org.springframework.dao.PessimisticLockingFailureException.class)
    ResponseEntity<ErroResponse> bloqueio(Exception e, HttpServletRequest r) {
        return erro(HttpStatus.CONFLICT, "Recurso em atualização. Tente novamente com a mesma chave.", r);
    }
    @ExceptionHandler({org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
            org.springframework.data.mapping.PropertyReferenceException.class})
    ResponseEntity<ErroResponse> parametroInvalido(Exception e, HttpServletRequest r) {
        return erro(HttpStatus.BAD_REQUEST, "Parâmetro de consulta inválido.", r);
    }
    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ErroResponse> midiaInvalida(Exception e, HttpServletRequest r) {
        return erro(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Use Content-Type application/json.", r);
    }
    @ExceptionHandler(org.springframework.dao.OptimisticLockingFailureException.class)
    ResponseEntity<ErroResponse> versaoDesatualizada(Exception e, HttpServletRequest r) {
        return erro(HttpStatus.CONFLICT, "Recurso atualizado por outra operação. Recarregue e tente novamente.", r);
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
