package dio.budgeting.application.output;

import java.util.List;

/**
 * Resumo de gastos: total por categoria e total geral, em reais.
 */
public record ExpenseSummaryOutput(List<CategoryTotal> categories, long transactionCount, double total) {

    public record CategoryTotal(String category, long transactionCount, double total) {
    }
}
