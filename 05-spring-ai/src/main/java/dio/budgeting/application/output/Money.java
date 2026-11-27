package dio.budgeting.application.output;

import java.math.BigDecimal;

/**
 * Os valores são guardados em centavos (long) para evitar erros de arredondamento.
 * Esta classe converte centavos para reais apenas na saída.
 */
public final class Money {
    private Money() {
    }

    public static double centsToReais(long cents) {
        return BigDecimal.valueOf(cents, 2).doubleValue();
    }
}
