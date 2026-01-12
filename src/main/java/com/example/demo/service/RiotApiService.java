package com.example.demo.service;

import com.example.demo.dto.RiotResponseDTO;
import reactor.core.publisher.Mono;

public interface RiotApiService {
    /**
     * Search for a player by Game Name and Tag Line.
     * 
     * @param gameName Riot ID Game Name
     * @param tagLine  Riot ID Tag Line
     * @return Mono of RiotResponseDTO
     */
    Mono<RiotResponseDTO> searchPlayer(String gameName, String tagLine);
}
