package com.example.demo.controller;

import com.example.demo.dto.RiotResponseDTO;
import com.example.demo.service.RiotApiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import reactor.core.publisher.Mono;

import lombok.extern.slf4j.Slf4j;
import jakarta.annotation.PostConstruct;

@Slf4j
@Controller
@RequiredArgsConstructor
public class RiotController {

    private final RiotApiService riotApiService;

    @PostConstruct
    public void init() {
        log.info("RiotController initialized with service: {}", riotApiService.getClass().getName());
    }

    // View: Home (Search Form)
    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/lobby")
    public String lobby() {
        return "lobby";
    }

    @GetMapping("/auction")
    public String auction() {
        return "auction";
    }

    @GetMapping("/auction_result")
    public String auctionResult() {
        return "auction_result";
    }

    // View: Search Result
    @GetMapping("/result")
    public Mono<String> searchResult(@RequestParam String gameName,
            @RequestParam String tagLine,
            Model model) {
        return riotApiService.searchPlayer(gameName, tagLine)
                .map(response -> {
                    model.addAttribute("data", response);
                    return "result";
                });
    }

    // API: JSON Response (As per API Spec)
    @GetMapping("/api/v1/search/player")
    @ResponseBody
    public Mono<RiotResponseDTO> searchPlayerApi(@RequestParam String gameName,
            @RequestParam String tagLine) {
        return riotApiService.searchPlayer(gameName, tagLine);
    }
}
