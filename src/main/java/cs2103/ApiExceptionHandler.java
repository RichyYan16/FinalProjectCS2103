package cs2103;

import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;

/**
 * Converts common request and upload failures into consistent problem responses.
 */
@RestControllerAdvice
public final class ApiExceptionHandler {
    /**
     * Maps invalid arguments to a bad-request problem response.
     *
     * @param ex the ex value.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalid(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Maps unreadable CSV input to a bad-request problem response.
     *
     * @param ex the ex value.
     */
    @ExceptionHandler(IOException.class)
    public ProblemDetail input(IOException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Unable to read CSV. Check the file encoding and CSV format.");
    }

    /**
     * Maps bean-validation failures to a bad-request problem response.
     *
     * @param ex the ex value.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage()).sorted()
            .collect(java.util.stream.Collectors.joining("; "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    }

    /**
     * Maps malformed JSON to a bad-request problem response.
     *
     * @param ex the ex value.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail json(HttpMessageNotReadableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid JSON. Check field types, ISO dates and strategy names.");
    }

    /**
     * Maps oversized uploads to a payload-too-large problem response.
     *
     * @param ex the ex value.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail size(MaxUploadSizeExceededException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, "Upload exceeds the file or request size limit.");
    }
}
