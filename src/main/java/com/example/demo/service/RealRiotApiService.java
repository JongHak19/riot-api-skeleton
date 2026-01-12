package com.example.demo.service;

import com.example.demo.dto.RiotResponseDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.annotation.PostConstruct;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@ConditionalOnProperty(name = "riot.api.mode", havingValue = "REAL")
public class RealRiotApiService implements RiotApiService {

        @Value("${riot.api.key}")
        private String apiKey;

        private final WebClient webClient;
        private Map<Long, String> championIdMap = Collections.emptyMap();

        public RealRiotApiService() {
                this.webClient = WebClient.create();
        }

        @PostConstruct
        public void initChampionData() {
                fetchChampionData().subscribe(
                                map -> {
                                        this.championIdMap = map;
                                        log.info("Champion Data Loaded: {} champions mapped.", map.size());
                                },
                                e -> log.error("Failed to load Champion Data from Data Dragon", e));
        }

        @Override
        public Mono<RiotResponseDTO> searchPlayer(String gameName, String tagLine) {
                log.info("RealRiotApiService.searchPlayer called for {} #{}", gameName, tagLine);

                return getAccount(gameName, tagLine)
                                .flatMap(accountMap -> {
                                        String puuid = (String) accountMap.get("puuid");
                                        String name = (String) accountMap.get("gameName");
                                        String tag = (String) accountMap.get("tagLine");

                                        if (puuid == null) {
                                                return Mono.error(
                                                                new RuntimeException("PUUID is null in Account Data"));
                                        }

                                        // Parallel: Get Summoner & Mastery
                                        Mono<Map<String, Object>> summonerMono = getSummonerWithFallback(puuid);
                                        Mono<List<Map<String, Object>>> masteryMono = getChampionMastery(puuid);

                                        return Mono.zip(summonerMono, masteryMono)
                                                        .flatMap(tuple -> {
                                                                Map<String, Object> summonerData = tuple.getT1();
                                                                List<Map<String, Object>> masteryData = tuple.getT2();

                                                                String encryptedSummonerId = (String) summonerData
                                                                                .get("id");

                                                                // Since we know ID is often missing, we skip Rank if ID
                                                                // is null
                                                                if (encryptedSummonerId == null
                                                                                || encryptedSummonerId.isEmpty()) {
                                                                        log.warn("Summoner ID missing. Skipping League lookup.");
                                                                        return Mono.just(buildResponse(name, tag, puuid,
                                                                                        summonerData,
                                                                                        Collections.emptyMap(),
                                                                                        masteryData));
                                                                }

                                                                return getLeagueEntry(encryptedSummonerId)
                                                                                .map(leagueEntry -> buildResponse(name,
                                                                                                tag, puuid,
                                                                                                summonerData,
                                                                                                leagueEntry,
                                                                                                masteryData));
                                                        });
                                })
                                .doOnError(e -> {
                                        if (e instanceof WebClientResponseException) {
                                                WebClientResponseException ex = (WebClientResponseException) e;
                                                log.error("Riot API Error: {} - Body: {}", ex.getStatusCode(),
                                                                ex.getResponseBodyAsString());
                                        } else {
                                                log.error("Unknown Error during Riot API call", e);
                                        }
                                });
        }

        // --- Core API Calls ---

        private Mono<Map<String, Object>> getAccount(String gameName, String tagLine) {
                return webClient.get()
                                .uri("https://asia.api.riotgames.com/riot/account/v1/accounts/by-riot-id/{gameName}/{tagLine}",
                                                gameName, tagLine)
                                .header("X-Riot-Token", apiKey)
                                .retrieve()
                                .bodyToMono(Map.class)
                                .map(map -> (Map<String, Object>) map);
        }

        private Mono<Map<String, Object>> getSummonerWithFallback(String puuid) {
                return getSummoner(puuid)
                                .onErrorResume(e -> {
                                        log.error("LoL Summoner V4 failed, trying TFT fallback", e);
                                        return getTFTSummoner(puuid);
                                });
        }

        private Mono<Map<String, Object>> getSummoner(String puuid) {
                return webClient.get()
                                .uri("https://kr.api.riotgames.com/lol/summoner/v4/summoners/by-puuid/{puuid}", puuid)
                                .header("X-Riot-Token", apiKey)
                                .retrieve()
                                .bodyToMono(Map.class)
                                .map(map -> (Map<String, Object>) map);
        }

        private Mono<Map<String, Object>> getTFTSummoner(String puuid) {
                return webClient.get()
                                .uri("https://kr.api.riotgames.com/tft/summoner/v1/summoners/by-puuid/{puuid}", puuid)
                                .header("X-Riot-Token", apiKey)
                                .retrieve()
                                .bodyToMono(Map.class)
                                .map(map -> (Map<String, Object>) map);
        }

        private Mono<List<Map<String, Object>>> getChampionMastery(String puuid) {
                return webClient.get()
                                .uri("https://kr.api.riotgames.com/lol/champion-mastery/v4/champion-masteries/by-puuid/{puuid}",
                                                puuid)
                                .header("X-Riot-Token", apiKey)
                                .retrieve()
                                .bodyToFlux(Map.class)
                                .map(map -> (Map<String, Object>) map)
                                .collectList();
        }

        private Mono<Map<String, Object>> getLeagueEntry(String encryptedSummonerId) {
                return webClient.get()
                                .uri("https://kr.api.riotgames.com/lol/league/v4/entries/by-summoner/{encryptedSummonerId}",
                                                encryptedSummonerId)
                                .header("X-Riot-Token", apiKey)
                                .retrieve()
                                .bodyToFlux(Map.class)
                                .map(map -> (Map<String, Object>) map)
                                .filter(entry -> "RANKED_SOLO_5x5".equals(entry.get("queueType")))
                                .next()
                                .defaultIfEmpty(Collections.emptyMap());
        }

        // --- Data Dragon Integration ---
        private Mono<Map<Long, String>> fetchChampionData() {
                return webClient.get()
                                .uri("https://ddragon.leagueoflegends.com/cdn/14.2.1/data/en_US/champion.json") // Using
                                                                                                                // a
                                                                                                                // recent
                                                                                                                // version
                                .retrieve()
                                .bodyToMono(Map.class)
                                .map(response -> {
                                        Map<String, Object> data = (Map<String, Object>) response.get("data");
                                        return data.values().stream()
                                                        .map(obj -> (Map<String, Object>) obj)
                                                        .collect(Collectors.toMap(
                                                                        c -> Long.parseLong((String) c.get("key")),
                                                                        c -> (String) c.get("name")));
                                });
        }

        // --- DTO Builder ---

        private RiotResponseDTO buildResponse(String gameName, String tagLine, String puuid,
                        Map<String, Object> summoner, Map<String, Object> league, List<Map<String, Object>> masteries) {
                long level = 0;
                int iconId = 0;
                if (summoner.containsKey("summonerLevel"))
                        level = ((Number) summoner.get("summonerLevel")).longValue();
                if (summoner.containsKey("profileIconId"))
                        iconId = ((Number) summoner.get("profileIconId")).intValue();

                RiotResponseDTO.Account account = RiotResponseDTO.Account.builder()
                                .gameName(gameName)
                                .tagLine(tagLine)
                                .puuid(puuid)
                                .summonerLevel(level)
                                .profileIconId(iconId)
                                .build();

                RiotResponseDTO.SoloRank soloRank;
                if (league.isEmpty()) {
                        soloRank = RiotResponseDTO.SoloRank.builder().hasRank(false).build();
                } else {
                        int wins = ((Number) league.get("wins")).intValue();
                        int losses = ((Number) league.get("losses")).intValue();
                        double winRate = (double) wins / (wins + losses) * 100;

                        soloRank = RiotResponseDTO.SoloRank.builder()
                                        .hasRank(true)
                                        .tier((String) league.get("tier"))
                                        .division((String) league.get("rank"))
                                        .lp(((Number) league.get("leaguePoints")).intValue())
                                        .wins(wins)
                                        .losses(losses)
                                        .winRate(Math.round(winRate * 10.0) / 10.0)
                                        .build();
                }

                List<RiotResponseDTO.MostChampion> top3 = masteries.stream()
                                .limit(3)
                                .map(m -> {
                                        long champId = ((Number) m.get("championId")).longValue();
                                        String champName = championIdMap.getOrDefault(champId, "ID-" + champId);
                                        return new RiotResponseDTO.MostChampion(
                                                        champId,
                                                        champName,
                                                        ((Number) m.get("championPoints")).longValue());
                                })
                                .collect(Collectors.toList());

                return RiotResponseDTO.builder()
                                .account(account)
                                .soloRank(soloRank)
                                .mostChampions(top3)
                                .build();
        }
}
