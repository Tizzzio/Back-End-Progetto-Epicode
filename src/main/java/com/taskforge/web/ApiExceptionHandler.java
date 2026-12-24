package com.taskforge.web;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.time.Instant;
import java.util.*;
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(NoSuchElementException.class) ResponseEntity<Map<String,Object>> notFound(NoSuchElementException e){return error(HttpStatus.NOT_FOUND,e.getMessage());}
    @ExceptionHandler({IllegalArgumentException.class,ConstraintViolationException.class}) ResponseEntity<Map<String,Object>> badRequest(Exception e){return error(HttpStatus.BAD_REQUEST,e.getMessage());}
    @ExceptionHandler(MethodArgumentTypeMismatchException.class) ResponseEntity<Map<String,Object>> typeMismatch(MethodArgumentTypeMismatchException e){return error(HttpStatus.BAD_REQUEST,"Invalid value for parameter: "+e.getName());}
    @ExceptionHandler(AuthenticationException.class) ResponseEntity<Map<String,Object>> unauthorized(){return error(HttpStatus.UNAUTHORIZED,"Invalid credentials");}
    @ExceptionHandler(AccessDeniedException.class) ResponseEntity<Map<String,Object>> forbidden(){return error(HttpStatus.FORBIDDEN,"You do not have permission to perform this action");}
    @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<Map<String,Object>> conflict(){return error(HttpStatus.CONFLICT,"The request conflicts with existing data");}
    @ExceptionHandler(HttpMessageNotReadableException.class) ResponseEntity<Map<String,Object>> unreadable(){return error(HttpStatus.BAD_REQUEST,"Malformed request body or unsupported value");}
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<Map<String,Object>> validation(MethodArgumentNotValidException e){var errors=new HashMap<String,String>(); e.getBindingResult().getFieldErrors().forEach(x->errors.put(x.getField(),x.getDefaultMessage())); return ResponseEntity.badRequest().body(Map.of("timestamp",Instant.now(),"status",400,"error","Validation failed","fields",errors));}
    @ExceptionHandler(Exception.class) ResponseEntity<Map<String,Object>> generic(Exception e){log.error("Unexpected API error",e);return error(HttpStatus.INTERNAL_SERVER_ERROR,"Unexpected server error");}
    private ResponseEntity<Map<String,Object>> error(HttpStatus status,String message){return ResponseEntity.status(status).body(Map.of("timestamp",Instant.now(),"status",status.value(),"error",message==null?"Invalid request":message));}
}
