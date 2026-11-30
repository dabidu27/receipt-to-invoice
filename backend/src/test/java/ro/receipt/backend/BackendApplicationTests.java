package ro.receipt.backend;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestClient;
import ro.receipt.backend.client.AnafClient;
import ro.receipt.backend.dtos.ClientInfoDto;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
