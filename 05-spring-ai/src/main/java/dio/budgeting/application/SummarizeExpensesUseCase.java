package dio.budgeting.application;

import dio.budgeting.application.output.ExpenseSummaryOutput;
import dio.budgeting.application.output.ExpenseSummaryOutput.CategoryTotal;
import dio.budgeting.application.output.Money;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class SummarizeExpensesUseCase {
    private final TransactionRepository transactionRepository;

    public SummarizeExpensesUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Tool(name = "summarize-expenses",
            description = "Resume os gastos: total gasto em cada categoria e total geral, em reais. "
                    + "Use quando a pessoa perguntar quanto gastou no total ou em qual categoria gastou mais.")
    public ExpenseSummaryOutput execute() {
        List<Transaction> transactions = transactionRepository.findAll();

        // Para cada categoria: quantidade de transações e soma em centavos.
        Map<Category, Long> counts = new EnumMap<>(Category.class);
        Map<Category, Long> cents = new EnumMap<>(Category.class);
        for (Transaction transaction : transactions) {
            counts.merge(transaction.getCategory(), 1L, Long::sum);
            cents.merge(transaction.getCategory(), transaction.getAmount(), Long::sum);
        }

        List<CategoryTotal> categories = counts.keySet().stream()
                .map(category -> new CategoryTotal(
                        category.name(),
                        counts.get(category),
                        Money.centsToReais(cents.get(category))))
                .toList();

        long totalCents = transactions.stream().mapToLong(Transaction::getAmount).sum();
        return new ExpenseSummaryOutput(categories, transactions.size(), Money.centsToReais(totalCents));
    }
}
