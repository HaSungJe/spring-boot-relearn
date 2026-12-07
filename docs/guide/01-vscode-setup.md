# 01. VS Code 개발 환경 구성

## 준비물

| 도구 | 확인 명령 | 비고 |
|---|---|---|
| JDK 25 | `java -version` | Temurin 25 LTS 사용 중 |
| Docker Desktop | `docker info` | PostgreSQL 컨테이너와 테스트용 컨테이너를 띄운다 |
| VS Code | `code --version` | |

Gradle은 따로 설치하지 않는다. 프로젝트에 들어 있는 **Gradle Wrapper**(`gradlew.bat`)가 정해진 버전(9.9.3)을 자동으로 내려받아 쓴다.

## 설치할 확장

| 확장 | ID | 하는 일 |
|---|---|---|
| Extension Pack for Java | `vscjava.vscode-java-pack` | Java 언어 지원(Red Hat), 디버거, 테스트 러너, Gradle/Maven 지원, 프로젝트 관리를 한 번에 설치 |
| Spring Boot Extension Pack | `vmware.vscode-boot-dev-pack` | `application.yml` 자동완성·검증, 빈(Bean) 탐색, Spring Initializr, Spring Boot Dashboard(실행·디버그 패널) |
| Container Tools (선택) | `ms-azuretools.vscode-containers` | 실행 중인 컨테이너 목록, 로그 보기, `compose.yaml` 실행 |

각 줄을 터미널에서 실행하면 설치된다.

```powershell
code --install-extension vscjava.vscode-java-pack
```

```powershell
code --install-extension vmware.vscode-boot-dev-pack
```

```powershell
code --install-extension ms-azuretools.vscode-containers
```

> **Lombok 확장은 따로 필요 없다.** Java 언어 지원 확장(Red Hat)이 Lombok의 `@Getter`, `@RequiredArgsConstructor` 등을 기본으로 이해한다.

## 프로젝트 열기와 JDK 확인

1. VS Code에서 **File → Open Folder**로 저장소 루트(`spring-boot-relearn`)를 연다.
2. 오른쪽 아래에 Java 프로젝트를 불러오는 진행 표시가 뜬다. Gradle이 의존성을 내려받으므로 처음에는 1~2분 걸린다.
3. `Ctrl+Shift+P` → **Java: Configure Java Runtime**에서 프로젝트 `board`가 JDK 25를 쓰는지 확인한다.
   - `build.gradle`의 `toolchain { languageVersion = JavaLanguageVersion.of(25) }`이 이 버전을 정한다.

## 실행·디버그·테스트

| 하고 싶은 것 | VS Code에서 | 터미널에서 |
|---|---|---|
| 앱 실행 | 왼쪽 **Spring Boot Dashboard** → `board` ▶ | `.\gradlew.bat bootRun` |
| 디버그 | Dashboard에서 벌레 아이콘, 또는 `BoardApplication.java`의 `main` 위 **Debug** | — |
| 테스트 | 왼쪽 **Testing**(비커 아이콘) 패널 | `.\gradlew.bat test` |

실행 전에 DB 컨테이너를 먼저 띄워야 한다([04 문서](04-database-jpa.md)).

```powershell
docker compose up -d
```

## 이 프로젝트는 어떻게 만들었나

[Spring Initializr](https://start.spring.io)로 뼈대를 만들었다. 사용한 옵션은 아래와 같다.

| 항목 | 값 |
|---|---|
| Project | Gradle - Groovy |
| Language | Java |
| Spring Boot | 4.2.0 |
| Group / Artifact | `com.example` / `board` |
| Package name | `com.example.board` |
| Java | 25 |
| Dependencies | Spring Web, Validation, Lombok |

나머지 의존성(JPA, PostgreSQL, Security 등)은 단계를 진행하면서 `build.gradle`에 직접 추가했다.

VS Code 안에서 새 프로젝트를 만들려면 `Ctrl+Shift+P` → **Spring Initializr: Create a Gradle Project...** 를 실행하고, 위와 같은 값을 차례로 고르면 된다.

## 자주 겪는 문제

- **빨간 줄이 사라지지 않거나 Lombok 메서드를 못 찾는다:** `Ctrl+Shift+P` → **Java: Clean Java Language Server Workspace** 를 실행한 뒤 다시 로드한다.
- **`build.gradle`을 고쳤는데 반영이 안 된다:** 파일을 저장하면 반영 여부를 묻는 알림이 뜬다. 또는 `Ctrl+Shift+P` → **Java: Reload Projects** 를 실행한다.
- **`.vscode/` 폴더:** 개인 설정이라 `.gitignore`에 들어 있다.
