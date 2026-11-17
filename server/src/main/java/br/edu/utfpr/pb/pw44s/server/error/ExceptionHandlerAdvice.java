package br.edu.utfpr.pb.pw44s.server.error;


import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import jakarta.validation.ConstraintViolationException;
import java.util.*;

@RestControllerAdvice
public class ExceptionHandlerAdvice {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> status(ResponseStatusException e) { return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",Objects.toString(e.getReason(),"Requisicao invalida."))); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> validation(MethodArgumentNotValidException e) {
        Map<String,String> fields=new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> fields.put(f.getField(),f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(Map.of("message","Verifique os dados informados.","validationErrors",fields));
    }
    @ExceptionHandler({IllegalArgumentException.class,IllegalStateException.class,ConstraintViolationException.class,MethodArgumentTypeMismatchException.class,HandlerMethodValidationException.class,HttpMessageNotReadableException.class,org.springframework.web.bind.MissingServletRequestParameterException.class,org.springframework.web.multipart.support.MissingServletRequestPartException.class})
    public ResponseEntity<?> invalid(Exception e) { return ResponseEntity.badRequest().body(Map.of("message",e instanceof IllegalStateException ? e.getMessage() : "Parametros invalidos. Verifique os campos, datas e valores.")); }
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<?> tooLarge(Exception e) { return ResponseEntity.status(413).body(Map.of("message","O arquivo excede o limite de 10 MB.")); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> conflict(Exception e) { return ResponseEntity.status(409).body(Map.of("message","Os dados entram em conflito com um registro existente.")); }
    @ExceptionHandler(java.io.IOException.class)
    public ResponseEntity<?> storage(Exception e) { return ResponseEntity.internalServerError().body(Map.of("message","Nao foi possivel acessar o arquivo. Tente novamente.")); }
}
