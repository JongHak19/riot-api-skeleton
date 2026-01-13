# 🦅 Riot API Specification (Team Share)

팀 공유용 API 분석 문서입니다. 현재 사용 가능한 핵심 API와 추후 권한 획득 후 사용해야 할 자동화 API를 분류하였습니다.

---

## 1. ✅ 즉시 사용 가능 (Essential APIs)
*개발 키(Development Key)로 즉시 구현 및 테스트 가능한 필수 API 목록입니다.*

### **A. 계정 식별 (Account-V1)**
*사용자 닉네임을 통해 시스템 내부 식별자(PUUID)를 획득합니다.*
*   **URL:** `GET /riot/account/v1/accounts/by-riot-id/{gameName}/{tagLine}` (Region: ASIA)
*   **Request:**
    *   `gameName`: 소환사명 (예: Hide on bush)
    *   `tagLine`: 태그 (예: KR1)
*   **Response (JSON):**
    ```json
    {
      "puuid": "ptxnOLL...",  // ⭐ [중요] 불변 고유 ID (DB 저장용 PK)
      "gameName": "Hide on bush",
      "tagLine": "KR1"
    }
    ```

### **B. 랭크 정보 (League-V4)**
*경매 시작가 산정을 위한 티어 정보를 조회합니다. (과거 SummonerID 방식 아님)*
*   **URL:** `GET /lol/league/v4/entries/by-puuid/{encryptedPUUID}` (Platform: KR)
*   **Response (JSON List):**
    ```json
    [
      {
        "queueType": "RANKED_SOLO_5x5", // ⭐ 솔로랭크 필터링 필수
        "tier": "CHALLENGER",           // ⭐ 티어
        "rank": "I",                    // ⭐ 단계
        "leaguePoints": 1116,           // ⭐ LP
        "wins": 78,                     // ⭐ 승수 (승률 계산: wins / (wins+losses))
        "losses": 58
      }
    ]
    ```

### **C. 숙련도 (Champion-Mastery-V4)**
*모스트 챔피언(장인 챔) 3개를 추출합니다.*
*   **URL:** `GET /lol/champion-mastery/v4/champion-masteries/by-puuid/{encryptedPUUID}/top`
*   **Response (JSON List):**
    ```json
    [
      {
        "championId": 157,       // ⭐ 챔피언 ID (DataDragon 매핑 필요)
        "championPoints": 125000 // ⭐ 숙련도 점수
      }
    ]
    ```

### **D. 최근 전적 및 승률 (Match-V5)**
*최근 퍼포먼스 분석을 위해 사용합니다.*
*   **URL 1 (목록):** `GET /lol/match/v5/matches/by-puuid/{puuid}/ids` (Region: ASIA)
*   **URL 2 (상세):** `GET /lol/match/v5/matches/{matchId}`
*   **Response (상세 JSON):** (매우 큼, 필요한 것만 파싱)
    ```json
    {
      "info": {
        "participants": [
          {
            "puuid": "Target_PUUID",
            "win": true,            // ⭐ 승패 (최근 승률 계산)
            "teamPosition": "MIDDLE", // ⭐ 주 포지션 분석
            "championName": "Yasuo",
            "kills": 10, "deaths": 2, "assists": 5
          }
        ]
      }
    }
    ```

---

## 2. 🚧 추후 도입 예정 (Blocked APIs)
*현재 개발 키로는 권한이 없어 사용할 수 없으나, **자동화 시스템 구축을 위해 필수적인** API입니다. (Production Key 필요)*

### **E. 토너먼트 자동화 (Tournament-V5)**
*(주의: Stub 아님. 실제 라이브 서버용 API)*
*   **목적:** 경매 낙찰 즉시, 해당 인원들이 참여할 수 있는 **비공개 사용자 설정 게임(Custom Game)** 방을 시스템이 자동으로 생성.
*   **URL:** `POST /lol/tournament/v5/codes`
*   **Request:**
    ```json
    {
        "mapType": "SUMMONERS_RIFT",
        "pickType": "TOURNAMENT_DRAFT", // ⭐ 대회용 드래프트 모드
        "spectatorType": "ALL",
        "teamSize": 5,
        "metadata": "AuctionMatch_#123" // ⭐ 우리 시스템의 매치 ID 메타데이터
    }
    ```
*   **Response:**
    *   `"KR_123456"` (토너먼트 코드 문자열 반환)
*   **활용:** 이 코드를 유저 클라이언트에 입력하면 바로 대기방으로 입장됨.
*   **상태:** 현재는 `403 Forbidden` 발생. **Production Key 승인 후 사용 가능.** (Stub API로 로직만 선개발 가능)
