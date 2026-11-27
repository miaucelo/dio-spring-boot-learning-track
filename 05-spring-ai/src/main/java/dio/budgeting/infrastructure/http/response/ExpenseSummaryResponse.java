package dio.budgeting.infrastructure.http.response;

import dio.budgeting.application.output.ExpenseSummaryOutput;

import java.util.List;

public record ExpenseSummaryResponse(List<CategoryTotalResponse> categories, long transactionCount, double total) {

    public record CategoryTotalResponse(String category, long transactionCount, double total) {
    }

    public static ExpenseSummaryResponse from(ExpenseSummaryOutput output) {
        return new ExpenseSummaryResponse(
                output.categories().stream()
                        .map(c -> new CategoryTotalResponse(c.category(), c.transactionCount(), c.total()))
                        .toList(),
                output.transactionCount(),
                output.total());
    }
}
