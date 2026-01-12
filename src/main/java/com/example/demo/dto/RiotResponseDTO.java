package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiotResponseDTO {
    private Account account;
    private SoloRank soloRank;
    private List<MostChampion> mostChampions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Account {
        private String gameName;
        private String tagLine;
        private String puuid;
        private long summonerLevel;
        private int profileIconId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SoloRank {
        private boolean hasRank;
        private String tier;
        private String division;
        private int lp;
        private int wins;
        private int losses;
        private double winRate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MostChampion {
        private long championId;
        private String championName;
        private long masteryPoints;
    }
}
