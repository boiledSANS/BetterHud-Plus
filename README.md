# BetterHud-Plus

[BetterHud](https://github.com/toxicity188/BetterHud) 1.14.1의 비공식 포크입니다.
표시할 HUD가 없을 때 화면 위에 남는 빈 보스바(노란 줄)를 숨깁니다.

## 요구 사항

- Paper / Purpur 1.21.11 (다른 버전에서는 보스바가 숨겨지지 않습니다)
- Java 21

## 설치

1. [Releases](../../releases)에서 `BetterHud-bukkit-1.14.1-hidebar.jar`를 받아 기존 BetterHud jar 대신 넣습니다.
2. `plugins/BetterHud/config.yml`을 다음과 같이 설정합니다.
   ```yaml
   merge-boss-bar: false
   default-hud: []
   ```

## 직접 빌드

JDK 24 이상과 공식 [BetterHud 1.14.1](https://github.com/toxicity188/BetterHud/releases/tag/1.14.1) jar가 필요합니다.

```
java patch/PatchBossBar.java BetterHud-bukkit-1.14.1.jar BetterHud-bukkit-1.14.1-hidebar.jar
```

## 알려진 제한

- `merge-boss-bar: false`이므로 다른 플러그인의 보스바가 함께 표시되면 HUD 위치가 밀릴 수 있습니다.

## 라이선스

MIT. 원본 BetterHud © toxicity188 ([LICENSE](LICENSE))
