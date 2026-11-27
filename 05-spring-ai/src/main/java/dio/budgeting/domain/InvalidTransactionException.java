package dio.budgeting.domain;

/**
 * Regra de negócio violada ao criar uma transação.
 * A mensagem é pensada para ser lida tanto pela pessoa usuária (REST) quanto pelo modelo de IA (tool calling).
 */
public class InvalidTransactionException extends RuntimeException {
    public InvalidTransactionException(String message) {
        super(message);
    }
}
