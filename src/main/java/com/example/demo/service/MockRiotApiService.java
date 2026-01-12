package com.example.demo.service;

import com.example.demo.dto.RiotResponseDTO;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
@ConditionalOnProperty(name = "riot.api.mode", havingValue = "MOCK", matchIfMissing = true)
public class MockRiotApiService implements RiotApiService {

        @Override
        public Mono<RiotResponseDTO> searchPlayer(String gameName, String tagLine) {
                // Generate a deterministic random seed based on the username
                long seed = (gameName + tagLine).hashCode();
                java.util.Random random = new java.util.Random(seed);

                // Randomize Rank
                String[] tiers = { "IRON", "BRONZE", "SILVER", "GOLD", "PLATINUM", "EMERALD", "DIAMOND", "MASTER",
                                "GRANDMASTER", "CHALLENGER" };
                String tier = tiers[random.nextInt(tiers.length)];
                String[] divisions = { "I", "II", "III", "IV" };
                String division = divisions[random.nextInt(divisions.length)];
                int lp = random.nextInt(100);
                int wins = random.nextInt(200);
                int losses = random.nextInt(200);
                double winRate = (double) wins / (wins + losses) * 100;

                // Randomize Champions
                List<RiotResponseDTO.MostChampion> champions = new java.util.ArrayList<>();
                String[] champNames = { "Ahri", "Ezreal", "LeeSin", "Yasuo", "Zed", "Thresh", "Lux", "Jinx", "Vayne",
                                "Riven" };
                for (int i = 0; i < 3; i++) {
                        int champIndex = random.nextInt(champNames.length);
                        champions.add(new RiotResponseDTO.MostChampion(
                                        100 + champIndex,
                                        champNames[champIndex],
                                        random.nextLong(1000000)));
                }

                RiotResponseDTO response = RiotResponseDTO.builder()
                                .account(RiotResponseDTO.Account.builder()
                                                .gameName(gameName)
                                                .tagLine(tagLine)
                                                .puuid("mock-puuid-" + Math.abs(seed))
                                                .summonerLevel(random.nextInt(500))
                                                .profileIconId(random.nextInt(29))
                                                .build())
                                .soloRank(RiotResponseDTO.SoloRank.builder()
                                                .hasRank(true)
                                                .tier(tier)
                                                .division(division)
                                                .lp(lp)
                                                .wins(wins)
                                                .losses(losses)
                                                .winRate(Math.round(winRate * 10.0) / 10.0)
                                                .build())
                                .mostChampions(champions)
                                .build();

                return Mono.just(response);
        }
}
