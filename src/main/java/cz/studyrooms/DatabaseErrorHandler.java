package cz.studyrooms;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice(annotations = Controller.class)
class DatabaseErrorHandler {
    private static final Logger LOG = LoggerFactory.getLogger(DatabaseErrorHandler.class);

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    String databaseUnavailable(Exception error, HttpServletResponse response) {
        LOG.error("A booking database operation failed", error);
        response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
        return "error/503";
    }
}
