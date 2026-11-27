package dio.budgeting;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Sobe o contexto completo: precisa da chave da OpenAI e do MySQL (Docker) rodando.
 * Sem a chave, o teste é ignorado, assim como os testes de integração *IT.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".+")
class BudgetingApplicationTests {

    @Test
    void contextLoads() {
    }

}
