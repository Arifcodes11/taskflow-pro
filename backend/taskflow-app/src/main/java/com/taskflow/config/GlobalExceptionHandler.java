package com.taskflow.config;
import com.taskflow.service.ApiException;
import org.springframework.http.*; import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*; import org.springframework.web.multipart.MaxUploadSizeExceededException;
import java.util.Map;
@RestControllerAdvice
public class GlobalExceptionHandler{
 private static final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class);
 @ExceptionHandler(Exception.class)
 ResponseEntity<Map<String,Object>> unhandled(Exception e){
   log.error("Unhandled exception",e);
   return body(HttpStatus.INTERNAL_SERVER_ERROR,"Something went wrong on the server. Please try again."); }
 @ExceptionHandler(ApiException.class)
 ResponseEntity<Map<String,Object>> api(ApiException e){ return body(e.status(),e.getMessage()); }
 @ExceptionHandler(MethodArgumentNotValidException.class)
 ResponseEntity<Map<String,Object>> validation(MethodArgumentNotValidException e){
   String m=e.getBindingResult().getFieldErrors().stream().findFirst()
     .map(f->f.getField()+" "+f.getDefaultMessage()).orElse("Validation failed");
   return body(HttpStatus.BAD_REQUEST,m); }
 @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
 ResponseEntity<Map<String,Object>> optimistic(Exception e){
   return body(HttpStatus.CONFLICT,"This issue was changed by someone else. Reload and try again."); }
 @ExceptionHandler(MaxUploadSizeExceededException.class)
 ResponseEntity<Map<String,Object>> upload(Exception e){ return body(HttpStatus.PAYLOAD_TOO_LARGE,"Attachment exceeds the 5MB limit"); }
 @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
 ResponseEntity<Map<String,Object>> unreadable(Exception e){
   return body(HttpStatus.BAD_REQUEST,"Request body is not valid JSON"); }
 @ExceptionHandler(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class)
 ResponseEntity<Map<String,Object>> typeMismatch(Exception e){
   return body(HttpStatus.BAD_REQUEST,"Invalid value in request path or query"); }
 @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
 ResponseEntity<Map<String,Object>> noResource(Exception e){
   return body(HttpStatus.NOT_FOUND,"Resource not found"); }
 @ExceptionHandler(IllegalArgumentException.class)
 ResponseEntity<Map<String,Object>> illegal(IllegalArgumentException e){ return body(HttpStatus.BAD_REQUEST,e.getMessage()); }
 private ResponseEntity<Map<String,Object>> body(HttpStatus s,String m){
   return ResponseEntity.status(s).body(Map.of("error",s.getReasonPhrase(),"message",m==null?"":m,"status",s.value())); }
}
