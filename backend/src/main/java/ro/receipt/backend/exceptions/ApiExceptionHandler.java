package ro.receipt.backend.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import ro.receipt.backend.exceptions.anaf.AnafNotFoundException;
import ro.receipt.backend.exceptions.anaf.AnafUnavailableException;

//Maps the Anaf exceptions into readable responses
@RestControllerAdvice
public class ApiExceptionHandler {

    //handles the exceptions thrown by bean validation (ex: @Valid / @Size(min = 8))
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleMethodArgumentNotValid(MethodArgumentNotValidException e){
        return ProblemDetail.forStatusAndDetail(e.getStatusCode(), e.getMessage());
    }

    //handles ResponseStatusException
    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail handleResponseStatus(ResponseStatusException e){
        return ProblemDetail.forStatusAndDetail(e.getStatusCode(), e.getReason());
    }

    //handle the anaf exceptions
    @ExceptionHandler(AnafNotFoundException.class)
    ProblemDetail anafNotFound(AnafNotFoundException e){
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, "CUI not found at ANAF");
    }

    @ExceptionHandler(AnafUnavailableException.class)
    ProblemDetail anafNotAvailable(AnafUnavailableException e){
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "ANAF is unavailable, try again");
    }
}
