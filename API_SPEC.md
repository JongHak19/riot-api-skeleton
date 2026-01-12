

# 📄 API Specification: Auction User Search

> **Project:** Antigravity (Draft System POC)
> **Description:** Riot ID를 입력받아 플레이어의 기본 정보, 랭크(티어), 모스트 챔피언 정보를 통합 조회합니다.

## 1. Endpoint Info

* **Method:** `GET`
* **URL:** `/api/v1/search/player`
* **Description:** 드래프트 경매 대상자를 검색하고 상세 정보를 반환합니다.

## 2. Request Parameters

| Parameter | Type | Required | Description | Example |
| --- | --- | --- | --- | --- |
| `gameName` | String | Yes | 플레이어 닉네임 | `Hide on bush` |
| `tagLine` | String | Yes | 태그 라인 ( # 제외) | `KR1` |

> **Request Example:**
> `GET /api/v1/search/player?gameName=Hide on bush&tagLine=KR1`

## 3. Response Structure (Success)

`HTTP 200 OK`

```json
{
  "account": {
    "gameName": "Hide on bush",
    "tagLine": "KR1",
    "puuid": "ab1234-riot-puuid-string...",
    "summonerLevel": 684,
    "profileIconId": 6
  },
  "soloRank": {
    "hasRank": true,
    "tier": "CHALLENGER",
    "division": "I",
    "lp": 1250,
    "wins": 150,
    "losses": 120,
    "winRate": 55.5
  },
  "mostChampions": [
    {
      "championId": 103,
      "championName": "Ahri",
      "masteryPoints": 154000
    },
    {
      "championId": 81,
      "championName": "Ezreal",
      "masteryPoints": 120000
    },
    {
      "championId": 64,
      "championName": "LeeSin",
      "masteryPoints": 98000
    }
  ]
}

```

## 4. Internal Implementation Guide (Backend Logic)

이 API 하나를 응답하기 위해 백엔드 내부에서는 다음 **4단계의 Riot API 호출**이 순차적으로 이루어져야 합니다.

### Step 1. PUUID 조회 (Account-V1)

* **Target:** `asia.api.riotgames.com`
* **Path:** `/riot/account/v1/accounts/by-riot-id/{gameName}/{tagLine}`
* **Goal:** `puuid` 획득

### Step 2. 기본 정보 조회 (Summoner-V4)

* **Target:** `kr.api.riotgames.com`
* **Path:** `/lol/summoner/v4/summoners/by-puuid/{puuid}`
* **Goal:** `id` (Encrypted Summoner ID), `summonerLevel`, `profileIconId` 획득

### Step 3. 랭크 정보 조회 (League-V4)

* **Target:** `kr.api.riotgames.com`
* **Path:** `/lol/league/v4/entries/by-summoner/{encryptedSummonerId}`
* **Logic:**
* 리스트 중 `queueType`이 `"RANKED_SOLO_5x5"`인 항목만 필터링.
* 만약 리스트가 비어있거나 솔로랭크 정보가 없으면 `hasRank: false` 처리 (언랭크).
* 승률 계산: `(wins / (wins + losses)) * 100` (소수점 포맷팅).



### Step 4. 모스트 챔피언 조회 (Champion-Mastery-V4)

* **Target:** `kr.api.riotgames.com`
* **Path:** `/lol/champion-mastery/v4/champion-masteries/by-puuid/{puuid}`
* **Logic:**
* 응답 리스트의 상위 3개(`index 0~2`)만 추출.
* **Data Dragon(선택사항):** `championId`를 사람이 읽을 수 있는 이름(ex: 103 -> Ahri)으로 변환하면 베스트. (일단 ID 그대로 내보내고 프론트에서 처리해도 무방)



## 5. Error Handling

* `404 Not Found`: 존재하지 않는 Riot ID 검색 시.
* `429 Too Many Requests`: Riot API 요청 제한 초과 시 (개발용 Key 사용 시 자주 발생).
* `500 Internal Server Error`: Riot API 서버 장애 또는 내부 로직 오류.
