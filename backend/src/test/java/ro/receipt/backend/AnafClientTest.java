package ro.receipt.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestClient;
import ro.receipt.backend.client.AnafClient;
import ro.receipt.backend.dtos.ClientInfoDto;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class AnafClientTest {

    @Autowired
    private AnafClient anafClient;

    @Test
        //@Disabled("Hits live ANAF API - ran manually")
    void liveAnafTest(){
        Optional<ClientInfoDto> clientInfo = anafClient.getClientInfo("RO14399840");
        System.out.println(clientInfo);
        //assertThat(clientInfo).isPresent();
        //Test caching - only the first call should display the Cache miss log
        clientInfo = anafClient.getClientInfo("RO14399840");
        System.out.println(clientInfo);

    }
}
