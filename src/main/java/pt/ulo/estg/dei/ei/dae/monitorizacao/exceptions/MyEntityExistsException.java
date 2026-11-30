package pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class MyEntityExistsException extends Exception {
    public MyEntityExistsException(String message) {
        super(message);
    }
}
