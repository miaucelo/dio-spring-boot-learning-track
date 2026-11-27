package dio.budgeting.application;

import dio.budgeting.InMemoryTransactionRepository;
import dio.budgeting.application.output.ExpenseSummaryOutput.CategoryTotal;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SummarizeExpensesUseCaseTest {
    private final InMemoryTransactionRepository repository = new InMemoryTransactionRepository();
    private final SummarizeExpensesUseCase useCase = new SummarizeExpensesUseCase(repository);

    @Test
    void should_returnZero_when_thereAreNoTransactions() {
        var summary = useCase.execute();

        assertThat(summary.categories()).isEmpty();
        assertThat(summary.transactionCount()).isZero();
        assertThat(summary.total()).isZero();
    }

    @Test
    void should_sumByCategoryAndTotal_inReais() {
        repository.save(new Transaction("Mercado", 15000, Category.GROCERIES));
        repository.save(new Transaction("Padaria", 1250, Category.GROCERIES));
        repository.save(new Transaction("Farmácia", 4990, Category.PHARMA));

        var summary = useCase.execute();

        assertThat(summary.categories()).containsExactly(
                new CategoryTotal("GROCERIES", 2, 162.50),
                new CategoryTotal("PHARMA", 1, 49.90));
        assertThat(summary.transactionCount()).isEqualTo(3);
        assertThat(summary.total()).isEqualTo(212.40);
    }
}
