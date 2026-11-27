package dio.budgeting.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class Transaction {
    public static final int DESCRIPTION_MAX_LENGTH = 255;

    private TransactionId id;
    private String description;
    private long amount;
    private Category category;

    /**
     * Cria uma nova transação validando as regras de negócio.
     * O construtor completo (gerado pelo Lombok) continua sendo usado para reconstruir
     * transações já persistidas, que não passam pela validação novamente.
     */
    public Transaction(String description, long amount, Category category) {
        validate(description, amount, category);
        this.id = new TransactionId();
        this.description = description.strip();
        this.amount = amount;
        this.category = category;
    }

    private static void validate(String description, long amount, Category category) {
        if (description == null || description.isBlank()) {
            throw new InvalidTransactionException("A descrição da transação é obrigatória.");
        }
        if (description.strip().length() > DESCRIPTION_MAX_LENGTH) {
            throw new InvalidTransactionException(
                    "A descrição da transação deve ter no máximo " + DESCRIPTION_MAX_LENGTH + " caracteres.");
        }
        if (amount <= 0) {
            throw new InvalidTransactionException("O valor da transação deve ser maior que zero.");
        }
        if (category == null) {
            throw new InvalidTransactionException("A categoria da transação é obrigatória.");
        }
    }
}
