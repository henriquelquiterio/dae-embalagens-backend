package pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class MyConstraintViolationException extends Exception {
    public MyConstraintViolationException(String message) {
        super(message);
    }
}