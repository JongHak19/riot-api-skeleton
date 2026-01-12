package com.example.demo.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import reactor.test.StepVerifier;

@SpringBootTest
@TestPropertySource(properties = "riot.api.mode=MOCK")
class RiotServiceTest {

    @Autowired
    private RiotApiService riotApiService;

    @Test
    void testMockServiceReturnsExpectedData() {
        String inputName = "Hide on bush";
        String inputTag = "KR1";

        StepVerifier.create(riotApiService.searchPlayer(inputName, inputTag))
                .expectNextMatches(response -> inputName.equals(response.getAccount().getGameName()) &&
                        response.getSoloRank().isHasRank() &&
                        response.getMostChampions().size() == 3)
                .verifyComplete();
    }
}
